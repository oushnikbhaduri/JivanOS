package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SummaryTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val monday = LocalDate.of(2026, 12, 21)
    private val sunday = monday.plusDays(6)
    private val hour = 3_600_000L
    private fun at(day: LocalDate, hour: Int, minute: Int = 0) = day.atTime(hour, minute).toMillis(zone)
    private val now = at(monday.plusDays(3), 12)

    @Test
    fun `numbers equal their records and stay inside the week`() {
        val source = SummarySource(
            tasks = listOf(
                Task("a", "Essay", completedAt = at(monday, 0, 10)),
                Task("b", "Old", completedAt = at(monday.minusDays(1), 23, 50)),
                Task("r", "Read", recurrence = Recurrence(monday, Frequency.DAILY), occurrenceDay = monday.plusDays(2)),
            ),
            occurrences = listOf(
                TaskOccurrence("r", monday, OccurrenceState.DONE, at(monday, 9)),
                TaskOccurrence("r", monday.plusDays(1), OccurrenceState.MISSED, at(monday.plusDays(2), 9)),
            ),
            habits = listOf(
                Habit(
                    "h", "Walk", "minutes", 10, schedules = listOf(HabitSchedule(monday, ScheduleKind.DAILY)),
                    entries = mapOf(monday to HabitEntry(monday, 10)),
                ),
            ),
            sessions = listOf(
                // Half of this session belongs to the Sunday before.
                FocusSession("s", "a", null, 60, startedAt = at(monday.minusDays(1), 23, 30), endedAt = at(monday, 0, 30)),
                FocusSession("t", null, null, null, startedAt = at(monday, 10), endedAt = at(monday, 11)),
                FocusSession("u", "a", null, null, startedAt = at(monday, 10), endedAt = at(monday, 11), needsReview = true),
            ),
            blocks = listOf(
                TimeBlock("x", "a", at(monday, 14), at(monday, 16), zone.id),
                TimeBlock("y", "a", at(monday.plusDays(4), 14), at(monday.plusDays(4), 16), zone.id),
            ),
            usage = listOf(AppUsage(monday, "chat", 2 * hour, true), AppUsage(monday.plusDays(1), "chat", hour, false)),
            reflections = listOf(Reflection(monday, intention = "Calm"), Reflection(monday.plusDays(1))),
        )
        val summary = source.summarize(monday, sunday, now, zone)
        assertEquals(listOf("Essay", "Read"), summary.finished.map { it.title })
        assertEquals(Consistency(1, 3), summary.habitTotal)
        assertEquals(hour + hour / 2, summary.focusMillis)
        assertEquals(listOf("Other focus", "Essay"), summary.focus.map { it.title })
        assertEquals(2 * hour, summary.plannedMillis)
        assertEquals(1, summary.planned.size)
        assertEquals(2 * hour, summary.screenAverage)
        assertEquals(2, summary.screenDaysMissing)
        assertEquals(1, summary.reflectionDays)
    }

    @Test
    fun `an empty week is empty and not zero screen time`() {
        val summary = SummarySource().summarize(monday, sunday, now, zone)
        assertEquals(0, summary.finished.size)
        assertEquals(Consistency(0, 0), summary.habitTotal)
        assertNull(summary.screenAverage)
    }

    @Test
    fun `journal search needs every word`() {
        val entries = listOf(
            JournalEntry("1", monday, "Long walk by the river", listOf("health")), JournalEntry("2", monday, "River festival"),
        )
        assertEquals(listOf("1", "2"), entries.search("river").map { it.id })
        assertEquals(listOf("1"), entries.search("river #health").map { it.id })
        assertEquals(2, entries.search(" ").size)
    }
}
