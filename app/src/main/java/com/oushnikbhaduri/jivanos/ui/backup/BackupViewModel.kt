package com.oushnikbhaduri.jivanos.ui.backup

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.backup.AutoBackup
import com.oushnikbhaduri.jivanos.backup.PasswordVault
import com.oushnikbhaduri.jivanos.data.Backup
import com.oushnikbhaduri.jivanos.data.BackupException
import com.oushnikbhaduri.jivanos.data.BackupFile
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.data.PasswordNeeded
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupState(
    val hasPassword: Boolean = false,
    /** A checked file, waiting for the user to confirm the restore. */
    val pending: Backup? = null,
    /** The chosen file is encrypted, and the saved password does not open it. */
    val needsPassword: Boolean = false,
    val message: String? = null,
    val busy: Boolean = false,
)

class BackupViewModel(
    private val repository: BackupRepository,
    private val messenger: Messenger,
    private val files: ContentResolver,
    private val vault: PasswordVault,
    private val auto: AutoBackup,
    private val erase: suspend () -> Unit,
) : ViewModel() {
    private val mutableState = MutableStateFlow(BackupState())
    val state = mutableState.asStateFlow()
    val autoState = auto.state
    private var chosen: ByteArray? = null

    init {
        viewModelScope.launch {
            val known = withContext(Dispatchers.IO) { vault.get() != null }
            mutableState.update { it.copy(hasPassword = known) }
        }
    }

    fun setPassword(password: String) = run("The password could not be saved on this phone.") {
        withContext(Dispatchers.IO) { vault.set(password) }
        BackupState(hasPassword = true, message = "Password saved. New backups use it.")
    }

    fun export(uri: Uri) = run("The backup could not be saved. Try another folder.") {
        val backup = repository.createBackup(autoState.value.withUsage)
        withContext(Dispatchers.IO) {
            val password = vault.get() ?: throw BackupException("Set a backup password first.")
            // "wt" empties an existing file first, so no old text is left at the end.
            val output = files.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
            output.use { it.write(BackupFile.seal(backup, password)) }
            if (BackupFile.open(read(uri), password) != backup) throw IOException("The saved file differs from the data")
        }
        BackupState(message = "Backup saved and checked: ${backup.contents}.")
    }

    fun setAutoFolder(uri: Uri?) = run("This folder cannot be used. Try another one.") {
        if (uri == null) {
            auto.setFolder(null)
            return@run BackupState(message = "Automatic backup is off. Saved files stay in the folder.")
        }
        files.takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        auto.setFolder(uri.toString())
        if (!auto.run()) throw IOException("The first backup failed")
        BackupState(message = "Automatic backup is on, and the first one is saved.")
    }

    fun setWithUsage(withUsage: Boolean) = auto.setWithUsage(withUsage)

    fun open(uri: Uri) = run("The file could not be opened.") {
        val bytes = withContext(Dispatchers.IO) { read(uri) }
        chosen = bytes
        val saved = withContext(Dispatchers.IO) { vault.get() }
        try {
            BackupState(pending = decrypt(bytes, null))
        } catch (_: PasswordNeeded) {
            val opened = saved?.let { password ->
                try {
                    decrypt(bytes, password)
                } catch (_: BackupException) {
                    null // Made with another password, so the user is asked.
                }
            }
            BackupState(pending = opened, needsPassword = opened == null)
        }
    }

    fun unlock(password: String) = run("The file could not be opened.") {
        BackupState(pending = decrypt(chosen ?: throw IOException("No file"), password))
    }

    private suspend fun decrypt(bytes: ByteArray, password: String?) =
        withContext(Dispatchers.Default) { BackupFile.open(bytes, password) }

    fun cancelRestore() {
        chosen = null
        mutableState.value = BackupState(hasPassword = mutableState.value.hasPassword)
    }

    fun confirmRestore() {
        val backup = mutableState.value.pending ?: return
        run("The backup could not be restored. Your current data is unchanged.") {
            val previous = repository.createBackup()
            repository.restore(backup)
            chosen = null
            messenger.show("Backup restored") { repository.restore(previous) }
            BackupState(message = "Restored ${backup.contents}.")
        }
    }

    fun eraseEverything() = run("Not everything could be deleted. Try again.") {
        erase()
        mutableState.update { it.copy(hasPassword = false) }
        BackupState(message = "Everything was deleted from this phone.")
    }

    private fun run(failure: String, action: suspend () -> BackupState) {
        if (mutableState.value.busy) return
        mutableState.value = BackupState(hasPassword = mutableState.value.hasPassword, busy = true)
        viewModelScope.launch {
            val result = try {
                action()
            } catch (e: BackupException) {
                BackupState(message = e.message)
            } catch (_: IOException) {
                BackupState(message = failure)
            } catch (_: SecurityException) {
                BackupState(message = failure)
            } catch (_: java.security.GeneralSecurityException) {
                BackupState(message = failure)
            } catch (_: android.database.SQLException) {
                BackupState(message = failure)
            }
            mutableState.update { result.copy(hasPassword = result.hasPassword || it.hasPassword) }
        }
    }

    private fun read(uri: Uri): ByteArray =
        (files.openInputStream(uri) ?: throw IOException("No input stream")).use { it.readLimited() }

    /** Stops early on a huge file picked by mistake, such as a video. */
    private fun InputStream.readLimited(): ByteArray {
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = read(buffer)
            if (count < 0) return result.toByteArray()
            result.write(buffer, 0, count)
            if (result.size() > MAX_BYTES) throw BackupException("This file is too large to be a JivanOS backup.")
        }
    }

    private companion object {
        const val MAX_BYTES = 50 * 1024 * 1024
    }
}
