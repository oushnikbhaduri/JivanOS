package com.oushnikbhaduri.jivanos.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** An all-day event uses the days. A timed event uses the instants, in UTC milliseconds. */
data class CalendarEvent(
    val id: String,
    val title: String,
    val allDay: Boolean,
    val startDate: LocalDate? = null,
    /** The last day, included. */
    val endDate: LocalDate? = null,
    val startAt: Long? = null,
    val endAt: Long? = null,
    /** Where the event was planned, such as Asia/Kolkata. */
    val zone: String,
    val category: String? = null,
    val notes: String = "",
    val updatedAt: Long = 0,
)

/** Time set aside to work on a task. It never changes the task's deadline. */
data class TimeBlock(
    val id: String,
    val taskId: String,
    val startAt: Long,
    val endAt: Long,
    val zone: String,
    val updatedAt: Long = 0,
)

enum class AgendaKind(val label: String) {
    EVENT("Event"),
    BLOCK("Planned task"),
    DEADLINE("Deadline"),
}

/** One line in the calendar, in the phone's current time zone. [end] is not included. */
data class AgendaItem(
    val kind: AgendaKind,
    val id: String,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val allDay: Boolean,
    val taskId: String? = null,
    val category: String? = null,
    val isDone: Boolean = false,
)

fun Long.toLocal(zone: ZoneId): LocalDateTime = Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()

fun LocalDateTime.toMillis(zone: ZoneId): Long = atZone(zone).toInstant().toEpochMilli()

fun buildAgenda(
    events: List<CalendarEvent>,
    blocks: List<TimeBlock>,
    tasks: List<Task>,
    zone: ZoneId,
): List<AgendaItem> {
    val visibleTasks = tasks.filter { it.archivedAt == null }.associateBy { it.id }
    val eventItems = events.mapNotNull { event ->
        val start = if (event.allDay) event.startDate?.atStartOfDay() else event.startAt?.toLocal(zone)
        val end = if (event.allDay) event.endDate?.plusDays(1)?.atStartOfDay() else event.endAt?.toLocal(zone)
        if (start == null || end == null) return@mapNotNull null
        AgendaItem(AgendaKind.EVENT, event.id, event.title, start, end, event.allDay, category = event.category)
    }
    val blockItems = blocks.mapNotNull { block ->
        val task = visibleTasks[block.taskId] ?: return@mapNotNull null
        AgendaItem(
            AgendaKind.BLOCK, block.id, task.title, block.startAt.toLocal(zone), block.endAt.toLocal(zone),
            allDay = false, taskId = task.id, category = task.category, isDone = task.isDone,
        )
    }
    val deadlines = visibleTasks.values.mapNotNull { task ->
        val due = task.dueDate?.takeIf { !task.isDone } ?: return@mapNotNull null
        AgendaItem(
            AgendaKind.DEADLINE, task.id, task.title, due.atStartOfDay(), due.plusDays(1).atStartOfDay(),
            allDay = true, taskId = task.id, category = task.category,
        )
    }
    return (eventItems + blockItems + deadlines)
        .sortedWith(compareBy<AgendaItem> { it.start }.thenByDescending { it.allDay }.thenBy { it.end }.thenBy { it.title })
}

fun AgendaItem.occursOn(day: LocalDate): Boolean =
    start < day.plusDays(1).atStartOfDay() && end > day.atStartOfDay()

fun List<AgendaItem>.on(day: LocalDate): List<AgendaItem> = filter { it.occursOn(day) }

/** The timed item happening now, or else the next one today. */
fun List<AgendaItem>.nextActivity(now: LocalDateTime): AgendaItem? =
    filter { !it.allDay && !it.isDone && it.end > now && it.occursOn(now.toLocalDate()) }.minByOrNull { it.start }

/** Timed items that share time with the span. Items that only touch do not overlap. */
fun List<AgendaItem>.overlapping(start: LocalDateTime, end: LocalDateTime, exceptId: String?): List<AgendaItem> =
    filter { !it.allDay && !it.isDone && it.id != exceptId && it.start < end && it.end > start }

data class Lane(val item: AgendaItem, val column: Int, val columns: Int)

/** Places overlapping items side by side for the day timeline. */
fun List<AgendaItem>.inLanes(): List<Lane> {
    val result = mutableListOf<Lane>()
    val group = mutableListOf<Pair<AgendaItem, Int>>()
    var groupEnd = LocalDateTime.MIN

    fun closeGroup() {
        val columns = (group.maxOfOrNull { it.second } ?: 0) + 1
        group.mapTo(result) { (item, column) -> Lane(item, column, columns) }
        group.clear()
    }
    for (item in sortedWith(compareBy({ it.start }, { it.end }))) {
        if (item.start >= groupEnd) closeGroup()
        val busy = group.filter { it.first.end > item.start }.map { it.second }.toSet()
        group += item to generateSequence(0) { it + 1 }.first { it !in busy }
        groupEnd = maxOf(groupEnd, item.end)
    }
    closeGroup()
    return result
}

/** Moves only the dates that are too early, so the task leaves Today until [target]. */
fun Task.deferredTo(target: LocalDate): Task = if (startDate == null && dueDate == null) {
    copy(dueDate = target)
} else {
    copy(startDate = startDate?.let { maxOf(it, target) }, dueDate = dueDate?.let { maxOf(it, target) })
}
