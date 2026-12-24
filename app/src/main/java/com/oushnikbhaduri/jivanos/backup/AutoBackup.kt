package com.oushnikbhaduri.jivanos.backup

import android.content.Context
import com.oushnikbhaduri.jivanos.data.BackupFile
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.reminders.Notifier
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AutoBackupState(
    val folder: String? = null,
    val withUsage: Boolean = true,
    val lastSuccess: Long? = null,
    val failed: Boolean = false,
)

/** Saves an encrypted backup about once a day to a folder the user chose. */
class AutoBackup(
    context: Context,
    private val backups: BackupRepository,
    private val vault: PasswordVault,
    private val notifier: Notifier,
    private val now: () -> Long = System::currentTimeMillis,
    private val open: (String) -> BackupFolder,
) {
    private val stored = context.getSharedPreferences("auto-backup", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow(load())
    val state = mutableState.asStateFlow()

    private fun load() = AutoBackupState(
        stored.getString("folder", null),
        stored.getBoolean("withUsage", true),
        stored.getLong("lastSuccess", 0).takeIf { it > 0 },
        stored.getBoolean("failed", false),
    )

    fun setFolder(folder: String?) {
        stored.edit().putString("folder", folder).putBoolean("failed", false).remove("lastTry").remove("lastSuccess").apply()
        mutableState.value = load()
    }

    fun setWithUsage(withUsage: Boolean) {
        stored.edit().putBoolean("withUsage", withUsage).apply()
        mutableState.value = load()
    }

    suspend fun runIfDue() {
        val state = state.value
        notifier.setBackupChecks(state.folder != null)
        val time = now()
        val sinceSuccess = time - (state.lastSuccess ?: 0)
        val sinceTry = time - stored.getLong("lastTry", 0)
        // A clock moved backwards gives a negative age, which also counts as due.
        if (sinceSuccess in 0 until DAY || (state.failed && sinceTry in 0 until RETRY)) return
        run()
    }

    /** Returns true if a new, checked backup is in the folder. */
    suspend fun run(): Boolean = mutex.withLock {
        val folder = state.value.folder ?: return false
        val time = now()
        val saved = try {
            val password = vault.get() ?: throw IllegalStateException("No backup password")
            withContext(Dispatchers.IO) { save(open(folder), password, time) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Storage apps fail in many ways. Whatever happened, the older copies are still there.
            false
        }
        val failedBefore = state.value.failed
        val edit = stored.edit().putLong("lastTry", time).putBoolean("failed", !saved)
        if (saved) edit.putLong("lastSuccess", time)
        edit.apply()
        mutableState.value = load()
        if (!saved && !failedBefore) {
            notifier.post("backup", "Automatic backup failed", "Your data is safe on the phone. Open JivanOS to check.", TARGET)
        }
        saved
    }

    private suspend fun save(folder: BackupFolder, password: String, time: Long) {
        val backup = backups.createBackup(state.value.withUsage)
        val stamp = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(NAME_TIME)
        val file = folder.write("$PREFIX$stamp.json", BackupFile.seal(backup, password))
        check(BackupFile.open(folder.read(file), password) == backup) { "The saved file differs" }
        // Only now, with a good new copy, may old ones go. Names sort by time.
        folder.files().filter { it.name.startsWith(PREFIX) }.sortedByDescending { it.name }.drop(COPIES_KEPT)
            .forEach(folder::delete)
    }

    companion object {
        const val TARGET = "BACKUP"
        const val COPIES_KEPT = 7
        private const val PREFIX = "jivanos-auto-"
        private const val DAY = 24 * 60 * 60_000L
        private const val RETRY = 6 * 60 * 60_000L
        private val NAME_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
    }
}
