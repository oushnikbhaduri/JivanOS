package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM")
private val shortDateWithYear = DateTimeFormatter.ofPattern("d MMM yyyy")

fun formatDay(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "today"
    today.plusDays(1) -> "tomorrow"
    today.minusDays(1) -> "yesterday"
    else -> date.format(if (date.year == today.year) shortDate else shortDateWithYear)
}

private val clock = DateTimeFormatter.ofPattern("h:mm a")

fun formatTime(time: LocalTime): String = time.format(clock)

/** The time shown beside an agenda item on one day. A part that runs past the day is written out. */
fun AgendaItem.timeText(day: LocalDate): String = when {
    kind == AgendaKind.DEADLINE -> "Any time"
    allDay -> "All day"
    else -> {
        val from = if (start.toLocalDate() < day) "earlier" else formatTime(start.toLocalTime())
        val lastDay = end.minusNanos(1).toLocalDate()
        val until = formatTime(end.toLocalTime()) + if (lastDay > day) " on ${lastDay.format(shortDate)}" else ""
        "$from to $until"
    }
}

fun TaskDateChange.describe(today: LocalDate): String {
    fun line(name: String, old: LocalDate?, new: LocalDate?): String? = when {
        old == new -> null
        old == null -> "$name set to ${formatDay(new!!, today)}"
        new == null -> "$name removed, was ${formatDay(old, today)}"
        else -> "$name moved from ${formatDay(old, today)} to ${formatDay(new, today)}"
    }
    return listOfNotNull(line("Start", oldStart, newStart), line("Due", oldDue, newDue)).joinToString(". ")
}

fun formatMinutes(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}

/** The line under a task title. Overdue is written out, so colour is never the only sign. */
fun Task.summary(today: LocalDate): String = buildList {
    val due = dueDate
    val start = startDate
    if (due != null) {
        val prefix = if (isOverdueOn(today)) "Overdue, was due" else "Due"
        add("$prefix ${formatDay(due, today)}")
    }
    if (start != null && (due == null || start > today)) {
        add("${if (start > today) "Starts" else "Started"} ${formatDay(start, today)}")
    }
    estimateMinutes?.let { add(formatMinutes(it)) }
    if (subtasks.isNotEmpty()) add("${subtasks.count { it.isDone }}/${subtasks.size} subtasks")
    recurrence?.let { add(it.describe()) }
    if (waitingFor.isNotEmpty() && !isDone) add("Waiting for ${waitingFor.joinToString()}")
    category?.let { add(it) }
}.joinToString(" · ")

/** Turns "maths, exam, Maths" into [maths, exam]. */
fun parseTags(text: String): List<String> = text.split(",")
    .map { it.trim().removePrefix("#") }
    .filter { it.isNotEmpty() }
    .distinctBy { it.lowercase() }
