package com.oushnikbhaduri.jivanos.ui.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.Backup
import com.oushnikbhaduri.jivanos.data.BackupCodec
import com.oushnikbhaduri.jivanos.data.BackupException
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupState(
    /** A checked file, waiting for the user to confirm the restore. */
    val pending: Backup? = null,
    val message: String? = null,
    val busy: Boolean = false,
)

class BackupViewModel(
    private val repository: BackupRepository,
    private val messenger: Messenger,
    private val files: ContentResolver,
) : ViewModel() {
    private val mutableState = MutableStateFlow(BackupState())
    val state = mutableState.asStateFlow()

    fun export(uri: Uri, withUsage: Boolean) = run("The backup could not be saved. Try another folder.") {
        val backup = repository.createBackup(withUsage)
        withContext(Dispatchers.IO) {
            // "wt" empties an existing file first, so no old text is left at the end.
            val output = files.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
            output.use { it.write(BackupCodec.encode(backup).encodeToByteArray()) }
            if (read(uri) != backup) throw IOException("The saved file differs from the data")
        }
        BackupState(message = "Backup saved and checked: ${backup.contents}.")
    }

    fun open(uri: Uri) = run("The file could not be opened.") {
        BackupState(pending = withContext(Dispatchers.IO) { read(uri) })
    }

    fun cancelRestore() {
        mutableState.value = BackupState()
    }

    fun confirmRestore() {
        val backup = mutableState.value.pending ?: return
        run("The backup could not be restored. Your current data is unchanged.") {
            val previous = repository.createBackup()
            repository.restore(backup)
            messenger.show("Backup restored") { repository.restore(previous) }
            BackupState(message = "Restored ${backup.contents}.")
        }
    }

    private fun run(failure: String, action: suspend () -> BackupState) {
        if (mutableState.value.busy) return
        mutableState.value = BackupState(busy = true)
        viewModelScope.launch {
            mutableState.value = try {
                action()
            } catch (e: BackupException) {
                BackupState(message = e.message)
            } catch (_: IOException) {
                BackupState(message = failure)
            } catch (_: SecurityException) {
                BackupState(message = failure)
            } catch (_: android.database.SQLException) {
                BackupState(message = failure)
            }
        }
    }

    private fun read(uri: Uri): Backup {
        val input = files.openInputStream(uri) ?: throw IOException("No input stream")
        return BackupCodec.decode(input.use { it.readLimited() }.decodeToString())
    }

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
