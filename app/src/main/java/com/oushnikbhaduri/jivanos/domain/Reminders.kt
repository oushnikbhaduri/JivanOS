package com.oushnikbhaduri.jivanos.domain

import java.time.LocalTime
import java.time.ZoneId

enum class ReminderOwner { EVENT, BLOCK, TASK }

/** Exactly one is set: minutes before a timed start, or a time on the first or due day. */
data class ReminderTime(val minutesBefore: Int? = null, val minuteOfDay: Int? = null)

data class Reminder(
    val id: String,
    val owner: ReminderOwner,
    val ownerId: String,
    val time: ReminderTime,
    val updatedAt: Long = 0,
)

data class ReminderAlert(
    val reminderId: String,
    val owner: ReminderOwner,
    val ownerId: String,
    val title: String,
    val triggerAt: Long,
    /** When the reminder or its owner last changed. */
    val changedAt: Long,
)

/** Works out when each reminder is due. Finished, archived and deleted items have none. */
fun buildAlerts(
    reminders: List<Reminder>,
    events: List<CalendarEvent>,
    blocks: List<TimeBlock>,
    tasks: List<Task>,
    zone: ZoneId,
): List<ReminderAlert> {
    val eventsById = events.associateBy { it.id }
    val blocksById = blocks.associateBy { it.id }
    val openTasks = tasks.filter { !it.isDone && it.archivedAt == null }.associateBy { it.id }

    return reminders.mapNotNull { reminder ->
        val time = reminder.time
        fun alert(title: String, startAt: Long?, day: java.time.LocalDate?, changedAt: Long): ReminderAlert? {
            val trigger = when {
                time.minutesBefore != null && startAt != null -> startAt - time.minutesBefore * 60_000L
                time.minuteOfDay != null && day != null ->
                    day.atTime(LocalTime.ofSecondOfDay(time.minuteOfDay * 60L)).toMillis(zone)
                else -> return null
            }
            return ReminderAlert(
                reminder.id, reminder.owner, reminder.ownerId, title, trigger, maxOf(changedAt, reminder.updatedAt),
            )
        }
        when (reminder.owner) {
            ReminderOwner.EVENT -> eventsById[reminder.ownerId]?.let { event ->
                alert(event.title, event.startAt, event.startDate.takeIf { event.allDay }, event.updatedAt)
            }
            ReminderOwner.BLOCK -> blocksById[reminder.ownerId]?.let { block ->
                openTasks[block.taskId]?.let { alert(it.title, block.startAt, null, block.updatedAt) }
            }
            ReminderOwner.TASK -> openTasks[reminder.ownerId]?.let { alert(it.title, null, it.dueDate, it.updatedAt) }
        }
    }
}

/**
 * Alerts to show now: due since the last check, but not ones that were already in the past
 * when the user set them.
 */
fun List<ReminderAlert>.dueBetween(lastCheck: Long, now: Long): List<ReminderAlert> =
    filter { it.triggerAt > lastCheck && it.triggerAt <= now && it.triggerAt > it.changedAt }

fun List<ReminderAlert>.nextAfter(now: Long): Long? = filter { it.triggerAt > now }.minOfOrNull { it.triggerAt }
