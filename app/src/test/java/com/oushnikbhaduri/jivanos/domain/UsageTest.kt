package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageTest {
    private fun opened(app: String, at: Long) = UsageEvent(app, UsageEventType.OPENED, at)
    private fun left(app: String, at: Long) = UsageEvent(app, UsageEventType.LEFT, at)
    private fun off(at: Long) = UsageEvent("", UsageEventType.SCREEN_OFF, at)

    @Test
    fun `only one app is counted at a time`() {
        // Android often reports that the old app left after the new one opened.
        val events = listOf(opened("a", 10), opened("b", 20), left("a", 21), left("b", 50), opened("a", 60), off(70), left("a", 75))
        assertEquals(mapOf("a" to 20L, "b" to 30L), events.timePerApp(0, 100))
    }

    @Test
    fun `use over the edge of a day is divided`() {
        val events = listOf(opened("a", 80), left("a", 130))
        assertEquals(mapOf("a" to 20L), events.timePerApp(0, 100))
        assertEquals(mapOf("a" to 30L), events.timePerApp(100, 200))
        assertEquals(mapOf("a" to 5L), listOf(opened("a", 5)).timePerApp(0, 10))
    }

    @Test
    fun `limits have a warning point and an end`() {
        val limit = AppLimit("a", 60, 45)
        assertEquals(
            listOf(null, LimitPoint.WARNING, LimitPoint.LIMIT), listOf(44, 45, 60).map { limit.pointReached(it * 60_000L) },
        )
    }

    @Test
    fun `averages use only complete days and comparisons are plain`() {
        val day = LocalDate.of(2026, 12, 21)
        val usage = listOf(AppUsage(day, "a", 60, true), AppUsage(day, "b", 40, true), AppUsage(day.plusDays(1), "a", 900, false))
        assertEquals(100L, usage.dailyAverage(day, day.plusDays(6)))
        assertNull(usage.dailyAverage(day.plusDays(1), day.plusDays(6)))
        assertEquals("1 h 5 min less than yesterday", compareUsage(0, 65 * 60_000, "yesterday"))
        assertEquals("About the same as yesterday", compareUsage(100, 0, "yesterday"))
    }
}
