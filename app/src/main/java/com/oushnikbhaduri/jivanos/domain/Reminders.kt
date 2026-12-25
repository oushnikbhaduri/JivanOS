package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class ReminderOwner { EVENT, BLOCK, TASK, HABIT, REFLECTION, SLEEP }

/** Owner IDs for the two gentle reflection reminders. */
const val MORNING = "morning"
const val EVENING = "evening"

/** Owner ID of the one bedtime reminder. */
const val BEDTIME = "bedtime"

/** Everything that can have a reminder. */
data class ReminderSource(
    val events: List<CalendarEvent> = emptyList(),
    val skips: Set<Pair<String, LocalDate>> = emptySet(),
    val blocks: List<TimeBlock> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val reflections: List<Reflection> = emptyList(),
    val asleep: Boolean = false,
)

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

/**
 * Works out when reminders are due, from two days before [day] onwards. Finished, archived,
 * skipped and deleted items have none. Repeating items include their next few occurrences.
 */
fun buildAlerts(
    reminders: List<Reminder>,
    source: ReminderSource,
    day: LocalDate,
    zone: ZoneId,
): List<ReminderAlert> {
    val events = source.events.associateBy { it.id }
    val blocks = source.blocks.associateBy { it.id }
    val tasks = source.tasks.filter { !it.isDone && it.archivedAt == null }.associateBy { it.id }
    val habits = source.habits.filter { it.archivedAt == null }.associateBy { it.id }

    return reminders.flatMap { reminder ->
        val time = reminder.time
        fun alert(title: String, startAt: Long?, onDay: LocalDate?, changedAt: Long): ReminderAlert? {
            val trigger = when {
                time.minutesBefore != null && startAt != null -> startAt - time.minutesBefore * 60_000L
                time.minuteOfDay != null && onDay != null ->
                    onDay.atTime(LocalTime.ofSecondOfDay(time.minuteOfDay * 60L)).toMillis(zone)
                else -> return null
            }
            return ReminderAlert(
                reminder.id, reminder.owner, reminder.ownerId, title, trigger, maxOf(changedAt, reminder.updatedAt),
            )
        }
        when (reminder.owner) {
            ReminderOwner.EVENT -> events[reminder.ownerId]?.let { event ->
                event.occurrencesAround(day, source.skips, zone, daysAhead = LOOK_AHEAD_DAYS).map {
                    alert(event.title, it.startAt.takeIf { !event.allDay }, it.day.takeIf { event.allDay }, event.updatedAt)
                }
            }
            ReminderOwner.BLOCK -> blocks[reminder.ownerId]?.let { block ->
                tasks[block.taskId]?.let { listOf(alert(it.title, block.startAt, null, block.updatedAt)) }
            }
            ReminderOwner.TASK -> tasks[reminder.ownerId]?.let { task ->
                val later = task.recurrence?.between(maxOf(day, task.occurrenceDay ?: day), day.plusDays(LOOK_AHEAD_DAYS))
                (listOf(task.dueDate) + later.orEmpty()).distinct().map { alert(task.title, null, it, task.updatedAt) }
            }
            ReminderOwner.HABIT -> habits[reminder.ownerId]?.let { habit ->
                (0L..LOOK_AHEAD_DAYS).map(day::plusDays)
                    .filter { habit.isDueOn(it) && !habit.isDoneOn(it) && habit.resultOn(it) != HabitResult.SKIPPED }
                    .map { alert(habit.name, null, it, 0) }
            }
            // Silent once written. The text itself is never shown in a notification.
            ReminderOwner.REFLECTION -> (0L..LOOK_AHEAD_DAYS).map(day::plusDays).filter { date ->
                val written = source.reflections.find { it.day == date }
                if (reminder.ownerId == MORNING) written?.intention.isNullOrBlank() else written?.hasEvening != true
            }.map { alert(if (reminder.ownerId == MORNING) "Set an intention for today" else "Look back on your day", null, it, 0) }
            // Silent once the owner is in bed. It never mentions how long he slept.
            ReminderOwner.SLEEP -> (0L..LOOK_AHEAD_DAYS).map(day::plusDays).filter { !source.asleep }
                .map { alert("Time to wind down", null, it, 0) }
        }.orEmpty().filterNotNull()
    }
}

/** Longer than any gap between checks, because the app also checks at least once a day. */
private const val LOOK_AHEAD_DAYS = 40L

/**
 * Alerts to show now: due since the last check, but not ones that were already in the past
 * when the user set them.
 */
fun List<ReminderAlert>.dueBetween(lastCheck: Long, now: Long): List<ReminderAlert> =
    filter { it.triggerAt > lastCheck && it.triggerAt <= now && it.triggerAt > it.changedAt }

fun List<ReminderAlert>.nextAfter(now: Long): Long? = filter { it.triggerAt > now }.minOfOrNull { it.triggerAt }
