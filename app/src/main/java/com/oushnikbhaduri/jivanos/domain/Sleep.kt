package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class Feeling(val label: String) { RESTED("Rested"), OKAY("Okay"), TIRED("Tired") }

/** One stretch of sleep. [upAt] is null while the owner is still in bed. */
data class Night(val id: String, val bedAt: Long, val upAt: Long?, val feeling: Feeling? = null)

/** A longer sleep is possible but rare, and usually means that "I'm awake" was forgotten. */
const val LONG_SLEEP = 16 * 60 * 60_000L

/** A night belongs to the day of waking up. It has no day while it is still going on. */
fun Night.day(zone: ZoneId): LocalDate? = upAt?.toLocal(zone)?.toLocalDate()

val Night.length: Long get() = (upAt ?: bedAt) - bedAt

/** Why these times cannot be saved, or null. A very long sleep is allowed, but asked about elsewhere. */
fun sleepProblem(id: String, bedAt: Long, upAt: Long, others: List<Night>, now: Long): String? = when {
    upAt <= bedAt -> "Waking up must come after going to bed."
    upAt > now -> "Waking up is still in the future."
    others.any { it.id != id && bedAt < (it.upAt ?: Long.MAX_VALUE) && it.bedAt < upAt } -> "Another sleep is already saved for this time."
    else -> null
}

/** Finds the moment of going to bed from its clock time: on the waking day, or the evening before. */
fun bedOn(wakingDay: LocalDate, bed: LocalTime, up: LocalTime, zone: ZoneId): Long =
    (if (bed < up) wakingDay else wakingDay.minusDays(1)).atTime(bed).toMillis(zone)

/** Sleep by waking day. Naps are added to the night. Days without a record are not in the map. */
fun List<Night>.byDay(zone: ZoneId): Map<LocalDate, List<Night>> =
    filter { it.upAt != null }.sortedBy { it.bedAt }.groupBy { it.day(zone)!! }

data class SleepFigures(
    /** Average of the recorded days only, or null without any. */
    val average: Long?,
    val recorded: Int,
    /** Minutes between the earliest and the latest bedtime, or null with fewer than two nights. */
    val bedtimeSpread: Int?,
)

fun List<Night>.figures(days: List<LocalDate>, zone: ZoneId): SleepFigures {
    val known = byDay(zone).filterKeys { it in days }
    // Counted from noon, so that 11 PM and 1 AM are two hours apart. The longest sleep is the night.
    val bedtimes = known.values.map { own ->
        val time = own.maxBy { it.length }.bedAt.toLocal(zone).toLocalTime()
        (time.toSecondOfDay() / 60 - NOON + DAY_MINUTES) % DAY_MINUTES
    }
    return SleepFigures(
        average = if (known.isEmpty()) null else known.values.sumOf { day -> day.sumOf { it.length } } / known.size,
        recorded = known.size,
        bedtimeSpread = if (bedtimes.size < 2) null else bedtimes.max() - bedtimes.min(),
    )
}

/**
 * The longest time without the phone between [from], 6 PM, and [until]. A glance of a few minutes
 * before 5 AM does not end it. After that, even a short use counts as waking up. It must begin after real use, because otherwise its start is unknown.
 */
fun List<UsageEvent>.longestQuiet(from: Long, until: Long): LongRange? {
    val uses = screenSpans(until).filter { it.last > from }
    if (uses.isEmpty()) return null
    val quiet = uses.indices.map { uses[it].last..(uses.getOrNull(it + 1)?.first ?: until) }.filter { it.last > it.first }
    val joined = mutableListOf<LongRange>()
    for (next in quiet) {
        val before = joined.lastOrNull()
        val glance = before != null && next.first - before.last <= GLANCE && next.first < from + 11 * HOUR &&
            before.last - before.first >= 2 * HOUR && next.last - next.first >= HOUR
        if (glance) joined[joined.lastIndex] = before!!.first..next.last else joined += next
    }
    return joined.maxByOrNull { it.last - it.first }?.takeIf { it.last - it.first in 3 * HOUR..14 * HOUR }
}

/** When any app was on screen, with uses that touch each other joined. */
private fun List<UsageEvent>.screenSpans(until: Long): List<LongRange> {
    val spans = mutableListOf<LongRange>()
    var app: String? = null
    var since = 0L
    fun close(at: Long) {
        if (app == null) return
        val last = spans.lastOrNull()
        if (last != null && since - last.last <= 60_000L) spans[spans.lastIndex] = last.first..at else spans += since..at
        app = null
    }
    for (event in sortedBy { it.at }) {
        if (event.at >= until) break
        when (event.type) {
            UsageEventType.OPENED -> {
                if (app == null) since = event.at
                app = event.app
            }
            UsageEventType.LEFT -> if (app == event.app) close(event.at)
            UsageEventType.SCREEN_OFF -> close(event.at)
        }
    }
    close(until)
    return spans
}

private const val HOUR = 60 * 60_000L
private const val GLANCE = 5 * 60_000L
private const val DAY_MINUTES = 24 * 60
private const val NOON = 12 * 60
