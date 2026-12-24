package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.ZoneId

enum class FocusEventType { PAUSE, RESUME, INTERRUPTION }

data class FocusEvent(val type: FocusEventType, val at: Long, val note: String = "")

/**
 * One focus session. All times are UTC milliseconds, and focused time is always worked out from
 * them. Nothing counts seconds, so closing the app or turning off the screen changes nothing.
 */
data class FocusSession(
    val id: String,
    val taskId: String? = null,
    val projectId: String? = null,
    /** Null for an open-ended session. */
    val plannedMinutes: Int?,
    val breakMinutes: Int = 0,
    val startedAt: Long,
    val endedAt: Long? = null,
    val breakUntil: Long? = null,
    val cancelled: Boolean = false,
    /** Ended while the phone was off, so the user is asked whether to keep it. */
    val needsReview: Boolean = false,
    /** The phone's clock was changed during the session. */
    val clockChanged: Boolean = false,
    val events: List<FocusEvent> = emptyList(),
)

val FocusSession.isActive: Boolean get() = endedAt == null && !cancelled

val FocusSession.isPaused: Boolean
    get() = isActive && events.lastOrNull { it.type != FocusEventType.INTERRUPTION }?.type == FocusEventType.PAUSE

fun FocusSession.isOnBreak(now: Long): Boolean = !cancelled && breakUntil != null && now < breakUntil

/** The stretches of real focus, without pauses and never past the planned length. */
fun FocusSession.spans(now: Long): List<LongRange> {
    if (cancelled) return emptyList()
    val limit = endedAt ?: now
    val spans = mutableListOf<LongRange>()
    var from: Long? = startedAt
    for (event in events.sortedBy { it.at }) {
        when (event.type) {
            FocusEventType.PAUSE -> {
                from?.let { spans += it..event.at }
                from = null
            }
            FocusEventType.RESUME -> if (from == null) from = event.at
            FocusEventType.INTERRUPTION -> Unit
        }
    }
    from?.let { spans += it..limit }

    var left = plannedMinutes?.let { it * MINUTE } ?: Long.MAX_VALUE
    return spans.mapNotNull { span ->
        val length = (minOf(span.last, limit) - span.first).coerceIn(0, left)
        left -= length
        if (length > 0) span.first..span.first + length else null
    }
}

fun FocusSession.focusedMillis(now: Long): Long = spans(now).sumOf { it.last - it.first }

/** When a running session reaches its planned length. Null if paused, open-ended or over. */
fun FocusSession.targetEnd(): Long? {
    val planned = plannedMinutes ?: return null
    if (!isActive || isPaused) return null
    val running = events.filter { it.type == FocusEventType.RESUME }.maxOfOrNull { it.at } ?: startedAt
    val before = copy(events = events, endedAt = running).focusedMillis(running)
    return running + planned * MINUTE - before
}

/** Focused time that falls on one day. A session over midnight is divided between both days. */
fun List<FocusSession>.focusedOn(day: LocalDate, zone: ZoneId, now: Long): Long {
    val from = day.atStartOfDay().toMillis(zone)
    val until = day.plusDays(1).atStartOfDay().toMillis(zone)
    return filter { !it.needsReview }.flatMap { it.spans(now) }
        .sumOf { (minOf(it.last, until) - maxOf(it.first, from)).coerceAtLeast(0) }
}

fun List<FocusSession>.focusedOnTask(taskId: String, now: Long): Long =
    filter { it.taskId == taskId && !it.needsReview }.sumOf { it.focusedMillis(now) }

fun formatFocus(millis: Long): String = formatMinutes((millis / MINUTE).toInt())

/** Such as 24:59, or 1:05:00. */
fun formatTimer(millis: Long): String {
    val seconds = (millis.coerceAtLeast(0) + 999) / 1000
    val text = "%02d:%02d".format(seconds / 60 % 60, seconds % 60)
    return if (seconds >= 3600) "${seconds / 3600}:$text" else text
}

private const val MINUTE = 60_000L
