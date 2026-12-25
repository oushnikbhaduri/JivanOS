package com.oushnikbhaduri.jivanos.domain

import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class Frequency { DAILY, WEEKLY, MONTHLY }

/** A repeating rule. [start] is its first day. At most one of [until] and [count] is set. */
data class Recurrence(
    val start: LocalDate,
    val frequency: Frequency,
    val interval: Int = 1,
    /** For weekly rules. Empty means the weekday of [start]. */
    val weekdays: Set<DayOfWeek> = emptySet(),
    val until: LocalDate? = null,
    val count: Int? = null,
    /** For monthly rules on a weekday: 1 to 4, or [LAST_WEEK]. Null repeats on the day of the month. */
    val monthWeek: Int? = null,
) : Serializable {
    /** Every day of the rule in order. Endless unless [until] or [count] is set. */
    fun days(): Sequence<LocalDate> {
        val all = when (frequency) {
            Frequency.DAILY -> generateSequence(start) { it.plusDays(interval.toLong()) }
            Frequency.WEEKLY -> {
                val days = weekdays.ifEmpty { setOf(start.dayOfWeek) }.sorted()
                generateSequence(start.monday()) { it.plusWeeks(interval.toLong()) }
                    .flatMap { monday -> days.map { monday.plusDays(it.value - 1L) } }
                    .dropWhile { it < start }
            }
            // Counted from the first day each time, so the 31st returns after a shorter month.
            Frequency.MONTHLY -> generateSequence(0L) { it + interval }.map { months ->
                if (monthWeek == null) start.plusMonths(months) else YearMonth.from(start).plusMonths(months).weekday()
            }.dropWhile { it < start }
        }
        val limited = if (count == null) all else all.take(count)
        return if (until == null) limited else limited.takeWhile { it <= until }
    }

    private fun YearMonth.weekday(): LocalDate = atDay(1).with(
        if (monthWeek == LAST_WEEK) {
            TemporalAdjusters.lastInMonth(start.dayOfWeek)
        } else {
            TemporalAdjusters.dayOfWeekInMonth(monthWeek ?: 1, start.dayOfWeek)
        },
    )

    fun nextAfter(day: LocalDate): LocalDate? = days().firstOrNull { it > day }

    fun between(from: LocalDate, to: LocalDate): List<LocalDate> =
        days().dropWhile { it < from }.takeWhile { it <= to }.toList()

    fun describe(): String {
        val names = weekdays.ifEmpty { setOf(start.dayOfWeek) }.sorted()
            .joinToString(", ") { it.shortName() }
        val rule = when (frequency) {
            Frequency.DAILY -> if (interval == 1) "Every day" else "Every $interval days"
            Frequency.WEEKLY -> if (interval == 1) "Weekly on $names" else "Every $interval weeks on $names"
            Frequency.MONTHLY ->
                (if (interval == 1) "Monthly" else "Every $interval months") + " on ${monthDayName()}"
        }
        return rule + (count?.let { ", $it times" } ?: until?.let { ", until $it" }.orEmpty())
    }

    /** Such as "day 24" or "the last Friday". */
    fun monthDayName(): String = monthWeek?.let { week ->
        val name = start.dayOfWeek.fullName()
        "the ${if (week == LAST_WEEK) "last" else listOf("first", "second", "third", "fourth")[week - 1]} $name"
    } ?: "day ${start.dayOfMonth}"

    /** One line of text for storage. */
    fun encode(): String =
        listOf(start, frequency, interval, weekdays.sorted().joinToString(","), until ?: "", count ?: "", monthWeek ?: "")
            .joinToString("|")

    companion object {
        const val LAST_WEEK = -1

        /** Returns null for text that is not a valid rule. */
        fun parse(text: String): Recurrence? = runCatching {
            val part = text.split("|")
            Recurrence(
                start = LocalDate.parse(part[0]),
                frequency = Frequency.valueOf(part[1]),
                interval = part[2].toInt(),
                weekdays = part[3].split(",").filter { it.isNotEmpty() }.map(DayOfWeek::valueOf).toSet(),
                until = part[4].ifEmpty { null }?.let(LocalDate::parse),
                count = part[5].ifEmpty { null }?.toInt(),
                // Rules saved before version 1.1 end here.
                monthWeek = part.getOrNull(6)?.ifEmpty { null }?.toInt(),
            )
        }.getOrNull()?.takeIf { it.interval in 1..999 && (it.count ?: 1) in 1..9999 && (it.monthWeek ?: 1) in setOf(LAST_WEEK, 1, 2, 3, 4) }
    }
}

fun DayOfWeek.shortName(): String = getDisplayName(TextStyle.SHORT, Locale.getDefault())

fun DayOfWeek.fullName(): String = getDisplayName(TextStyle.FULL, Locale.getDefault())

/** Weeks start on Monday. */
fun LocalDate.monday(): LocalDate = minusDays(dayOfWeek.value - 1L)

/** The task moved on to [day] of its series, with its subtasks open again. */
private fun Task.at(day: LocalDate): Task {
    val shift = day.toEpochDay() - (occurrenceDay ?: day).toEpochDay()
    return copy(
        startDate = startDate?.plusDays(shift),
        dueDate = day,
        occurrenceDay = day,
        subtasks = subtasks.map { it.copy(isDone = false) },
        doingAt = null,
    )
}

/** The next occurrence, or null when the series has ended. */
fun Task.advanced(): Task? {
    val current = occurrenceDay ?: return null
    return recurrence?.nextAfter(current)?.let(::at)
}

/**
 * When later occurrences have already come, only the latest stays open, so missed days never pile
 * up. Returns that occurrence and the days passed over, or null when nothing changes.
 */
fun Task.rolledTo(today: LocalDate): Pair<Task, List<LocalDate>>? {
    val rule = recurrence ?: return null
    val current = occurrenceDay ?: return null
    if (isDone || archivedAt != null) return null
    val later = rule.between(current.plusDays(1), today)
    val latest = later.lastOrNull() ?: return null
    // A copy moved further ahead by hand is left where the user put it.
    if ((dueDate ?: current) >= latest) return null
    return at(latest) to (listOf(current) + later.dropLast(1))
}
