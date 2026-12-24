package com.oushnikbhaduri.jivanos.data

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The whole database as one readable JSON file, including deleted markers. */
@Serializable
data class Backup(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity>,
) {
    val visibleTaskCount: Int get() = tasks.count { it.deletedAt == null }

    companion object {
        const val FORMAT = "jivanos-backup"
        const val VERSION = 1
    }
}

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(backup: Backup): String = json.encodeToString(backup)

    /** Checks everything before returning, so a damaged file never reaches the database. */
    fun decode(text: String): Backup {
        val backup = try {
            json.decodeFromString<Backup>(text)
        } catch (e: IllegalArgumentException) {
            throw BackupException("This file is not a readable JivanOS backup.", e)
        }
        if (backup.format != Backup.FORMAT) {
            throw BackupException("This file is not a JivanOS backup.")
        }
        if (backup.version > Backup.VERSION) {
            throw BackupException("This backup was made by a newer version of JivanOS. Update the app first.")
        }
        val taskIds = backup.tasks.map { it.id }.toSet()
        val consistent = taskIds.size == backup.tasks.size &&
            backup.subtasks.map { it.id }.toSet().size == backup.subtasks.size &&
            backup.subtasks.all { it.taskId in taskIds } &&
            backup.tasks.all { it.isValid() } &&
            backup.subtasks.all { it.title.isNotBlank() }
        if (!consistent) throw BackupException("This backup is damaged, so nothing was changed.")
        return backup
    }

    private fun TaskEntity.isValid(): Boolean = title.isNotBlank() &&
        startDate.isDateOrNull() &&
        dueDate.isDateOrNull() &&
        (estimateMinutes == null || estimateMinutes > 0)

    private fun String?.isDateOrNull(): Boolean =
        this == null || runCatching { LocalDate.parse(this) }.isSuccess
}
