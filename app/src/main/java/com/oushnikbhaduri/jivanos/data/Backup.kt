package com.oushnikbhaduri.jivanos.data

import java.time.LocalDate
import java.time.ZoneId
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
    // Added in version 2. Older files do not have them.
    val taskDateChanges: List<TaskDateChangeEntity> = emptyList(),
    val events: List<EventEntity> = emptyList(),
    val timeBlocks: List<TimeBlockEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
) {
    val visibleTaskCount: Int get() = tasks.count { it.deletedAt == null }
    val visibleEventCount: Int get() = events.count { it.deletedAt == null }

    /** Such as "12 tasks and 3 events". */
    val contents: String get() = "${counted(visibleTaskCount, "task")} and ${counted(visibleEventCount, "event")}"

    private fun counted(count: Int, name: String) = if (count == 1) "1 $name" else "$count ${name}s"

    companion object {
        const val FORMAT = "jivanos-backup"
        const val VERSION = 2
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
            backup.subtasks.all { it.title.isNotBlank() } &&
            backup.hasValidCalendar(taskIds)
        if (!consistent) throw BackupException("This backup is damaged, so nothing was changed.")
        return backup
    }

    private fun TaskEntity.isValid(): Boolean = title.isNotBlank() &&
        startDate.isDateOrNull() &&
        dueDate.isDateOrNull() &&
        (estimateMinutes == null || estimateMinutes > 0)

    private fun Backup.hasValidCalendar(taskIds: Set<String>): Boolean {
        val idLists = listOf(
            taskDateChanges.map { it.id }, events.map { it.id }, timeBlocks.map { it.id }, reminders.map { it.id },
        )
        return idLists.all { it.toSet().size == it.size } &&
            taskDateChanges.all { change ->
                change.taskId in taskIds &&
                    listOf(change.oldStart, change.oldDue, change.newStart, change.newDue).all { it.isDateOrNull() }
            } &&
            events.all { it.isValid() } &&
            timeBlocks.all { it.taskId in taskIds && it.endAt > it.startAt && it.zone.isZone() } &&
            reminders.all { it.isValid() }
    }

    private fun EventEntity.isValid(): Boolean = title.isNotBlank() && zone.isZone() && if (allDay) {
        startDate != null && endDate != null && startDate.isDateOrNull() && endDate.isDateOrNull() &&
            LocalDate.parse(startDate) <= LocalDate.parse(endDate)
    } else {
        startAt != null && endAt != null && endAt > startAt
    }

    private fun ReminderEntity.isValid(): Boolean =
        (minutesBefore == null) != (minuteOfDay == null) &&
            (minutesBefore == null || minutesBefore >= 0) &&
            (minuteOfDay == null || minuteOfDay in 0..1439)

    private fun String.isZone(): Boolean = runCatching { ZoneId.of(this) }.isSuccess

    private fun String?.isDateOrNull(): Boolean =
        this == null || runCatching { LocalDate.parse(this) }.isSuccess
}
