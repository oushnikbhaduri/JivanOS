package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusTest {
    private val minute = 60_000L
    private val session = FocusSession("f", plannedMinutes = 25, startedAt = 0)
    private fun pause(at: Int) = FocusEvent(FocusEventType.PAUSE, at * minute)
    private fun resume(at: Int) = FocusEvent(FocusEventType.RESUME, at * minute)

    @Test
    fun `time runs from the start and stops at the planned length`() {
        assertEquals(10 * minute, session.focusedMillis(10 * minute))
        assertEquals(25 * minute, session.focusedMillis(90 * minute))
        assertEquals(25 * minute, session.targetEnd())
        assertEquals(90 * minute, session.copy(plannedMinutes = null).focusedMillis(90 * minute))
        assertEquals(0L, session.copy(cancelled = true).focusedMillis(10 * minute))
    }

    @Test
    fun `pauses do not count and move the end`() {
        val paused = session.copy(events = listOf(pause(10)))
        assertEquals(10 * minute, paused.focusedMillis(60 * minute))
        assertNull(paused.targetEnd())
        val resumed = paused.copy(events = paused.events + resume(40) + FocusEvent(FocusEventType.INTERRUPTION, 45 * minute))
        assertEquals(20 * minute, resumed.focusedMillis(50 * minute))
        assertEquals(55 * minute, resumed.targetEnd())
        val again = resumed.copy(events = resumed.events + pause(50) + resume(60))
        assertEquals(65 * minute, again.targetEnd())
    }

    @Test
    fun `a session over midnight is divided between days`() {
        val zone = ZoneId.of("Asia/Kolkata")
        val day = LocalDate.of(2026, 12, 24)
        val start = day.atTime(23, 50).toMillis(zone)
        val late = session.copy(startedAt = start, endedAt = start + 25 * minute)
        assertEquals(10 * minute, listOf(late).focusedOn(day, zone, start * 2))
        assertEquals(15 * minute, listOf(late).focusedOn(day.plusDays(1), zone, start * 2))
        assertEquals(0L, listOf(late.copy(needsReview = true)).focusedOn(day, zone, start * 2))
    }

    @Test
    fun `timer text`() {
        assertEquals(listOf("25:00", "00:01", "1:00:00", "00:00"), listOf(25 * minute, 1L, 60 * minute, -5L).map(::formatTimer))
    }
}
