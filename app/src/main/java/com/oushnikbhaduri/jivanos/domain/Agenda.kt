package com.oushnikbhaduri.jivanos.domain

import java.time.Duration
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
    val recurrence: Recurrence? = null,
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
    /** Set for one day of a repeating event. */
    val occurrenceDay: LocalDate? = null,
)

fun Long.toLocal(zone: ZoneId): LocalDateTime = Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()

fun LocalDateTime.toMillis(zone: ZoneId): Long = atZone(zone).toInstant().toEpochMilli()

/** Looks up what happens on a day. Repeating items are worked out only for the days asked for. */
class Agenda(
    private val events: List<CalendarEvent> = emptyList(),
    private val blocks: List<TimeBlock> = emptyList(),
    tasks: List<Task> = emptyList(),
    /** Event IDs with the days left out of their series. */
    private val skips: Set<Pair<String, LocalDate>> = emptySet(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val tasks = tasks.filter { it.archivedAt == null }.associateBy { it.id }
    private val days = HashMap<LocalDate, List<AgendaItem>>()

    val plannedTime: List<AgendaItem> = blocks.mapNotNull { block ->
        val task = this.tasks[block.taskId] ?: return@mapNotNull null
        AgendaItem(
            AgendaKind.BLOCK, block.id, task.title, block.startAt.toLocal(zone), block.endAt.toLocal(zone),
            allDay = false, taskId = task.id, category = task.category, isDone = task.isDone,
        )
    }.sortedBy { it.start }

    fun on(day: LocalDate): List<AgendaItem> = days.getOrPut(day) {
        val items = events.flatMap { event ->
            event.occurrencesAround(day, skips, zone).map { it.toItem(event, zone) }
        } + plannedTime + tasks.values.mapNotNull { it.deadlineOn(day) }
        items.filter { it.occursOn(day) }.sortedWith(
            compareBy<AgendaItem> { it.start }.thenByDescending { it.allDay }.thenBy { it.end }.thenBy { it.title },
        )
    }

    fun between(start: LocalDateTime, end: LocalDateTime): List<AgendaItem> =
        generateSequence(start.toLocalDate()) { it.plusDays(1) }
            .takeWhile { it <= end.toLocalDate() }
            .flatMap(::on).distinct().toList()

    private fun Task.deadlineOn(day: LocalDate): AgendaItem? {
        val later = occurrenceDay?.let { day > it && recurrence?.between(day, day)?.isNotEmpty() == true } == true
        if (isDone || (dueDate != day && !later)) return null
        return AgendaItem(
            AgendaKind.DEADLINE, id, title, day.atStartOfDay(), day.plusDays(1).atStartOfDay(),
            allDay = true, taskId = id, category = category,
        )
    }
}

/** One happening of an event. [day] identifies it within a series. */
data class EventOccurrence(val day: LocalDate, val startAt: Long, val endAt: Long)

/** The occurrences that could touch [day]. An event that does not repeat has exactly one. */
fun CalendarEvent.occurrencesAround(
    day: LocalDate,
    skips: Set<Pair<String, LocalDate>>,
    zone: ZoneId,
    daysAhead: Long = 1,
): List<EventOccurrence> {
    // An all-day event follows the phone's days. A timed one keeps its own clock time and zone.
    val home = if (allDay) zone else ZoneId.of(this.zone)
    val first = (if (allDay) startDate?.atStartOfDay() else startAt?.toLocal(home)) ?: return emptyList()
    val last = (if (allDay) endDate?.plusDays(1)?.atStartOfDay() else endAt?.toLocal(home)) ?: return emptyList()
    val length = Duration.between(first, last)
    val rule = recurrence
    val starts = if (rule == null) {
        listOf(first.toLocalDate())
    } else {
        rule.between(day.minusDays(length.toDays() + 2), day.plusDays(daysAhead)).filter { (id to it) !in skips }
    }
    return starts.map { start ->
        val from = start.atTime(first.toLocalTime())
        EventOccurrence(start, from.toMillis(home), from.plus(length).toMillis(home))
    }
}

private fun EventOccurrence.toItem(event: CalendarEvent, zone: ZoneId) = AgendaItem(
    AgendaKind.EVENT, event.id, event.title, startAt.toLocal(zone), endAt.toLocal(zone), event.allDay,
    category = event.category, occurrenceDay = day.takeIf { event.recurrence != null },
)

fun AgendaItem.occursOn(day: LocalDate): Boolean =
    start < day.plusDays(1).atStartOfDay() && end > day.atStartOfDay()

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
