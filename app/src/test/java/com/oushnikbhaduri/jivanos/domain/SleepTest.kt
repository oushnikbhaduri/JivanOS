package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SleepTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val day = LocalDate.of(2026, 12, 25)
    private val hour = 3_600_000L
    private fun at(date: LocalDate, h: Int, m: Int = 0) = date.atTime(h, m).toMillis(zone)
    private fun night(id: String, bed: Long, up: Long?) = Night(id, bed, up)
    private val now = at(day, 12)

    @Test
    fun `a night over midnight belongs to the day of waking`() {
        val night = night("a", at(day.minusDays(1), 23, 30), at(day, 7))
        assertEquals(day, night.day(zone))
        assertEquals(7 * hour + hour / 2, night.length)
        assertNull(night("b", at(day, 1), null).day(zone))
    }

    @Test
    fun `bedtime is found on the right day`() {
        assertEquals(at(day.minusDays(1), 23), bedOn(day, LocalTime.of(23, 0), LocalTime.of(7, 0), zone))
        assertEquals(at(day, 1), bedOn(day, LocalTime.of(1, 0), LocalTime.of(8, 0), zone))
    }

    @Test
    fun `a clock change is counted in real hours`() {
        val berlin = ZoneId.of("Europe/Berlin")
        // The clock moves from 2 to 3 in this night.
        val up = LocalDate.of(2026, 3, 29)
        val bed = bedOn(up, LocalTime.of(23, 0), LocalTime.of(7, 0), berlin)
        assertEquals(7 * hour, up.atTime(7, 0).toMillis(berlin) - bed)
    }

    @Test
    fun `sleeps never overlap or lie in the future`() {
        val saved = listOf(night("a", at(day, 0), at(day, 7)))
        assertNotNull(sleepProblem("b", at(day, 6), at(day, 8), saved, now))
        assertNull(sleepProblem("b", at(day, 7), at(day, 8), saved, now))
        assertNull(sleepProblem("a", at(day, 1), at(day, 8), saved, now))
        assertNotNull(sleepProblem("b", at(day, 8), at(day, 8), saved, now))
        assertNotNull(sleepProblem("b", at(day, 8), at(day, 13), saved, now))
        // A night that still runs blocks everything after its start.
        assertNotNull(sleepProblem("b", at(day, 9), at(day, 10), listOf(night("c", at(day, 8), null)), now))
    }

    @Test
    fun `missing nights are left out of the average`() {
        val nights = listOf(
            night("a", at(day.minusDays(1), 23), at(day, 7)),
            night("nap", at(day, 10), at(day, 11)),
            night("b", at(day.minusDays(3), 1), at(day.minusDays(3), 6)),
            night("old", at(day.minusDays(30), 1), at(day.minusDays(30), 3)),
            night("open", at(day, 12), null),
        )
        val figures = nights.figures((0L..6L).map(day::minusDays), zone)
        assertEquals(2, figures.recorded)
        assertEquals((9 + 5) * hour / 2, figures.average)
        // 11 PM and 1 AM are two hours apart, not twenty-two.
        assertEquals(120, figures.bedtimeSpread)
        val empty = emptyList<Night>().figures(listOf(day), zone)
        assertNull(empty.average)
        assertNull(empty.bedtimeSpread)
    }

    private fun use(from: LocalDateTime, minutes: Long, app: String = "chat") = listOf(
        UsageEvent(app, UsageEventType.OPENED, from.toMillis(zone)),
        UsageEvent("", UsageEventType.SCREEN_OFF, from.plusMinutes(minutes).toMillis(zone)),
    )

    private val evening = day.minusDays(1).atTime(18, 0).toMillis(zone)
    private fun quiet(vararg uses: List<UsageEvent>, until: Long = now) = uses.toList().flatten().longestQuiet(evening, until)

    @Test
    fun `the longest quiet time is found, with a glance in the night`() {
        val eve = day.minusDays(1)
        val found = quiet(use(eve.atTime(20, 0), 60), use(eve.atTime(22, 30), 50), use(day.atTime(3, 0), 2), use(day.atTime(6, 45), 30))
        assertEquals(at(eve, 23, 20)..at(day, 6, 45), found)
    }

    @Test
    fun `real use in the night splits the quiet time`() {
        val eve = day.minusDays(1)
        val found = quiet(use(eve.atTime(22, 0), 60), use(day.atTime(2, 0), 40), use(day.atTime(8, 0), 5))
        assertEquals(at(day, 2, 40)..at(day, 8), found)
    }

    @Test
    fun `nothing is guessed without a clear night`() {
        val eve = day.minusDays(1)
        assertNull(quiet())
        // Too short.
        assertNull(quiet(use(day.atTime(5, 0), 60), use(day.atTime(8, 0), 240)))
        // Too long, such as a phone left at home.
        assertNull(quiet(use(eve.atTime(18, 5), 5)))
    }

    @Test
    fun `the reminder is daily and silent in bed`() {
        val reminder = Reminder("r", ReminderOwner.SLEEP, BEDTIME, ReminderTime(minuteOfDay = 22 * 60))
        val alerts = buildAlerts(listOf(reminder), ReminderSource(), day, zone)
        assertEquals(at(day, 22), alerts.first().triggerAt)
        assertEquals("Time to wind down", alerts.first().title)
        assertEquals(0, buildAlerts(listOf(reminder), ReminderSource(asleep = true), day, zone).size)
    }

    @Test
    fun `the summary names missing days`() {
        val source = SummarySource(nights = listOf(night("a", at(day.minusDays(1), 23), at(day, 7))))
        val summary = source.summarize(day.minusDays(2), day.plusDays(1), now, zone)
        assertEquals(8 * hour, summary.sleepAverage)
        assertEquals(2, summary.sleepDaysMissing)
        assertNull(SummarySource().summarize(day, day, now, zone).sleepAverage)
    }
}
