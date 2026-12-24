package com.oushnikbhaduri.jivanos.domain

import java.time.DayOfWeek
import java.time.LocalDate

enum class ScheduleKind(val label: String) {
    DAILY("Every day"),
    WEEKDAYS("Chosen days"),
    TIMES_PER_WEEK("Times a week"),
}

/** Applies from [from] until a later schedule replaces it, so past days keep their old rule. */
data class HabitSchedule(
    val from: LocalDate,
    val kind: ScheduleKind,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val timesPerWeek: Int = 0,
)

data class HabitEntry(
    val day: LocalDate,
    val amount: Int,
    val skipped: Boolean = false,
    val note: String = "",
)

data class Habit(
    val id: String,
    val name: String,
    val unit: String,
    val minimum: Int,
    val ideal: Int? = null,
    val routine: String? = null,
    val sortOrder: Int = 0,
    val archivedAt: Long? = null,
    val schedules: List<HabitSchedule> = emptyList(),
    val entries: Map<LocalDate, HabitEntry> = emptyMap(),
    val updatedAt: Long = 0,
)

enum class HabitResult(val label: String) {
    OPEN("Not yet"),
    PARTIAL("Partly done"),
    DONE("Done"),
    IDEAL("Ideal reached"),
    SKIPPED("Skipped"),
}

data class Consistency(val done: Int, val due: Int)

fun Habit.scheduleOn(day: LocalDate): HabitSchedule? = schedules.filter { it.from <= day }.maxByOrNull { it.from }

fun Habit.resultOn(day: LocalDate): HabitResult {
    val entry = entries[day] ?: return HabitResult.OPEN
    return when {
        entry.skipped -> HabitResult.SKIPPED
        ideal != null && entry.amount >= ideal -> HabitResult.IDEAL
        entry.amount >= minimum -> HabitResult.DONE
        entry.amount > 0 -> HabitResult.PARTIAL
        else -> HabitResult.OPEN
    }
}

fun Habit.isDoneOn(day: LocalDate): Boolean = resultOn(day).let { it == HabitResult.DONE || it == HabitResult.IDEAL }

private fun Habit.doneInWeek(monday: LocalDate): Int = (0L..6L).count { isDoneOn(monday.plusDays(it)) }

/** A habit done some times a week stays due until that week's number is reached. */
fun Habit.isDueOn(day: LocalDate): Boolean {
    val schedule = scheduleOn(day) ?: return false
    return when (schedule.kind) {
        ScheduleKind.DAILY -> true
        ScheduleKind.WEEKDAYS -> day.dayOfWeek in schedule.weekdays
        ScheduleKind.TIMES_PER_WEEK -> isDoneOn(day) || doneInWeek(day.monday()) < schedule.timesPerWeek
    }
}

/**
 * Done days out of due days. Skipped days do not count, and today counts only once it is done.
 * A habit done some times a week is measured in whole weeks that start in the range.
 */
fun Habit.consistency(from: LocalDate, to: LocalDate, today: LocalDate): Consistency {
    var done = 0
    var due = 0
    var day = from
    while (day <= minOf(to, today)) {
        val schedule = scheduleOn(day)
        when {
            schedule == null -> Unit
            schedule.kind == ScheduleKind.TIMES_PER_WEEK -> if (day == day.monday() || day == schedule.from) {
                due += schedule.timesPerWeek
                done += doneInWeek(day.monday()).coerceAtMost(schedule.timesPerWeek)
            }
            !isDueOn(day) || resultOn(day) == HabitResult.SKIPPED -> Unit
            isDoneOn(day) -> {
                done++
                due++
            }
            day < today -> due++
        }
        day = day.plusDays(1)
    }
    return Consistency(done, due)
}

/** Due days in a row, or weeks in a row. Skipped days and an unfinished today do not end it. */
fun Habit.streak(today: LocalDate): Int {
    val first = schedules.minOfOrNull { it.from } ?: return 0
    var streak = 0
    if (scheduleOn(today)?.kind == ScheduleKind.TIMES_PER_WEEK) {
        var week = today.monday()
        while (week.plusDays(6) >= first) {
            val wanted = scheduleOn(week.plusDays(6))?.takeIf { it.kind == ScheduleKind.TIMES_PER_WEEK } ?: break
            if (doneInWeek(week) >= wanted.timesPerWeek) streak++ else if (week != today.monday()) break
            week = week.minusWeeks(1)
        }
        return streak
    }
    var day = today
    while (day >= first) {
        when {
            isDoneOn(day) -> streak++
            !isDueOn(day) || resultOn(day) == HabitResult.SKIPPED || day == today -> Unit
            else -> break
        }
        day = day.minusDays(1)
    }
    return streak
}

fun Habit.scheduleText(day: LocalDate): String {
    val schedule = scheduleOn(day) ?: return "Not started"
    return when (schedule.kind) {
        ScheduleKind.DAILY -> "Every day"
        ScheduleKind.WEEKDAYS -> Recurrence(day, Frequency.WEEKLY, weekdays = schedule.weekdays).describe().removePrefix("Weekly on ")
        ScheduleKind.TIMES_PER_WEEK -> "${schedule.timesPerWeek} times a week"
    }
}

fun Habit.progressText(day: LocalDate): String {
    val amount = entries[day]?.amount ?: 0
    val target = if (ideal == null) "$minimum" else "$minimum, ideal $ideal"
    return "$amount of $target $unit · ${resultOn(day).label}"
}
