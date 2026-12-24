package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate

enum class UsageEventType { OPENED, LEFT, SCREEN_OFF }

data class UsageEvent(val app: String, val type: UsageEventType, val at: Long)

/** How long one app was on screen in one day. [app] is its Android ID, such as com.example.chat. */
data class AppUsage(val day: LocalDate, val app: String, val millis: Long, val complete: Boolean)

data class AppLimit(val app: String, val minutes: Int, val warnMinutes: Int)

/** Adds up time on screen between two moments. One app at a time is counted. */
fun List<UsageEvent>.timePerApp(from: Long, until: Long): Map<String, Long> {
    val totals = HashMap<String, Long>()
    var app: String? = null
    var since = 0L
    fun close(at: Long) {
        app?.let { totals.merge(it, (minOf(at, until) - maxOf(since, from)).coerceAtLeast(0), Long::plus) }
        app = null
    }
    for (event in sortedBy { it.at }) {
        if (event.at >= until) break
        when (event.type) {
            UsageEventType.OPENED -> if (app != event.app) {
                close(event.at)
                app = event.app
                since = event.at
            }
            UsageEventType.LEFT -> if (app == event.app) close(event.at)
            UsageEventType.SCREEN_OFF -> close(event.at)
        }
    }
    close(until)
    return totals.filterValues { it > 0 }
}

enum class LimitPoint { WARNING, LIMIT }

/** The furthest point an app has reached today, or null below the warning point. */
fun AppLimit.pointReached(millis: Long): LimitPoint? = when {
    millis >= minutes * 60_000L -> LimitPoint.LIMIT
    millis >= warnMinutes * 60_000L -> LimitPoint.WARNING
    else -> null
}

/** Average per recorded day, so a week with gaps is not shown as a light one. */
fun List<AppUsage>.dailyAverage(from: LocalDate, to: LocalDate): Long? {
    val days = filter { it.day in from..to && it.complete }.groupBy { it.day }
    return if (days.isEmpty()) null else days.values.sumOf { day -> day.sumOf { it.millis } } / days.size
}

/** Such as "20 min less than yesterday by this time". Differences under a minute are "about the same". */
fun compareUsage(now: Long, before: Long, beforeName: String): String {
    val minutes = (now - before) / 60_000
    return when {
        minutes > 0 -> "${formatMinutes(minutes.toInt())} more than $beforeName"
        minutes < 0 -> "${formatMinutes(-minutes.toInt())} less than $beforeName"
        else -> "About the same as $beforeName"
    }
}
