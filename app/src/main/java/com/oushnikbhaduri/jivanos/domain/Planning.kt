package com.oushnikbhaduri.jivanos.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

const val STEP_MINUTES = 15L

/** When the user is willing to plan work on a weekday, in minutes of the day. */
data class WorkDay(val day: DayOfWeek, val isOn: Boolean, val start: Int, val end: Int) {
    companion object {
        fun default(day: DayOfWeek) = WorkDay(day, isOn = day != DayOfWeek.SUNDAY, start = 9 * 60, end = 18 * 60)
    }
}

data class Slot(val start: LocalDateTime, val end: LocalDateTime)

private fun LocalDate.atMinute(minute: Int): LocalDateTime = atStartOfDay().plusMinutes(minute.toLong())

/** Moves up to the next quarter of an hour. */
private fun LocalDateTime.roundedUp(): LocalDateTime {
    val whole = truncatedTo(ChronoUnit.HOURS)
    val seconds = Duration.between(whole, this).seconds
    val step = STEP_MINUTES * 60
    return whole.plusSeconds((seconds + step - 1) / step * step)
}

/**
 * The first free times of [minutes] inside working hours, from [from] to the end of [lastDay].
 * [exceptId] is the planned time being moved, which must not block itself.
 */
fun Agenda.freeSlots(
    workDays: Map<DayOfWeek, WorkDay>,
    minutes: Int,
    from: LocalDateTime,
    lastDay: LocalDate,
    exceptId: String? = null,
    limit: Int = 4,
): List<Slot> = generateSequence(from.toLocalDate()) { it.plusDays(1) }.takeWhile { it <= lastDay }.flatMap { day ->
    val hours = workDays[day.dayOfWeek] ?: WorkDay.default(day.dayOfWeek)
    if (!hours.isOn) return@flatMap emptySequence()
    val close = day.atMinute(hours.end)
    var next = maxOf(day.atMinute(hours.start), from.roundedUp())
    val gaps = mutableListOf<Slot>()
    val busy = on(day).filter { !it.allDay && !it.isDone && it.id != exceptId }.sortedBy { it.start }
    for (item in busy.map { Slot(it.start, it.end) } + Slot(close, close)) {
        val end = next.plusMinutes(minutes.toLong())
        if (end <= minOf(item.start, close)) gaps += Slot(next, end)
        next = maxOf(next, item.end.roundedUp())
    }
    // Two from one day at most, so there is a choice of days.
    gaps.take(2).asSequence()
}.take(limit).toList()

/** Where a dragged item lands: whole quarter hours, inside [day] and at least one step long. */
fun Slot.dragged(minutes: Long, resize: Boolean, day: LocalDate): Slot {
    val steps = Math.round(minutes.toDouble() / STEP_MINUTES) * STEP_MINUTES
    val midnight = day.plusDays(1).atStartOfDay()
    if (resize) return copy(end = end.plusMinutes(steps).coerceIn(start.plusMinutes(STEP_MINUTES), midnight))
    val length = Duration.between(start, end)
    val moved = start.plusMinutes(steps).coerceIn(day.atStartOfDay(), midnight.minus(length))
    return Slot(moved, moved.plus(length))
}

/** One line of a day or week template. [dayOffset] is 0 for the first day. */
data class TemplateItem(
    val title: String,
    val category: String?,
    val dayOffset: Int,
    val startMinute: Int,
    val minutes: Int,
)

data class PlanTemplate(val id: String, val name: String, val days: Int, val items: List<TemplateItem>)

/** A template line on a real day, with what is already there. */
data class Placement(val item: TemplateItem, val slot: Slot, val conflicts: List<AgendaItem>)

/** A week template always starts on Monday. */
fun PlanTemplate.firstDay(day: LocalDate): LocalDate = if (days == 7) day.monday() else day

fun PlanTemplate.placedOn(day: LocalDate, agenda: Agenda): List<Placement> = items.map { item ->
    val start = firstDay(day).plusDays(item.dayOffset.toLong()).atMinute(item.startMinute)
    val slot = Slot(start, start.plusMinutes(item.minutes.toLong()))
    Placement(item, slot, agenda.between(slot.start, slot.end).overlapping(slot.start, slot.end, null))
}.sortedBy { it.slot.start }

/** The timed items of one day or week, ready to save as a template. All-day items stay out. */
fun Agenda.templateItems(first: LocalDate, days: Int): List<TemplateItem> = (0 until days).flatMap { offset ->
    val day = first.plusDays(offset.toLong())
    on(day).filter { !it.allDay && it.start.toLocalDate() == day }.map {
        TemplateItem(
            it.title, it.category, offset, it.start.toLocalTime().toSecondOfDay() / 60,
            Duration.between(it.start, it.end).toMinutes().toInt().coerceAtLeast(1),
        )
    }
}

/** True if [task] waiting for [other] would make a circle. [links] maps a task to those it waits for. */
fun wouldLoop(links: Map<String, Set<String>>, task: String, other: String): Boolean {
    val seen = mutableSetOf<String>()
    val open = ArrayDeque(listOf(other))
    while (open.isNotEmpty()) {
        val next = open.removeFirst()
        if (next == task) return true
        if (seen.add(next)) open += links[next].orEmpty()
    }
    return false
}

/** Tasks that [taskId] can wait for. A repeating task is left out, because it is never finished. */
fun List<Task>.possibleBlockers(taskId: String): List<Task> {
    val links = associate { it.id to it.waitsFor }
    return filter {
        !it.isDone && it.archivedAt == null && it.recurrence == null && !wouldLoop(links, taskId, it.id)
    }.sortedBy { it.title.lowercase() }
}
