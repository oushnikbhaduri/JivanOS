package com.oushnikbhaduri.jivanos.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitTest {
    private val monday = LocalDate.of(2026, 12, 21)
    private val thursday = monday.plusDays(3)

    private fun habit(schedule: HabitSchedule, vararg entries: HabitEntry) = Habit(
        "h", "Read", "pages", minimum = 10, ideal = 30, schedules = listOf(schedule), entries = entries.associateBy { it.day },
    )
    private fun done(day: LocalDate) = HabitEntry(day, 10)
    private val daily = HabitSchedule(monday, ScheduleKind.DAILY)

    @Test
    fun `the amount decides the result`() {
        val results = listOf(0, 5, 10, 29, 30).map { habit(daily, HabitEntry(monday, it)).resultOn(monday) }
        assertEquals(
            listOf(HabitResult.OPEN, HabitResult.PARTIAL, HabitResult.DONE, HabitResult.DONE, HabitResult.IDEAL), results,
        )
        assertEquals(HabitResult.SKIPPED, habit(daily, HabitEntry(monday, 30, skipped = true)).resultOn(monday))
    }

    @Test
    fun `a skipped day keeps the streak and leaves the count`() {
        val item = habit(daily, done(monday), HabitEntry(monday.plusDays(1), 0, skipped = true), done(monday.plusDays(2)))
        assertEquals(2, item.streak(thursday))
        assertEquals(Consistency(2, 2), item.consistency(monday, thursday, thursday))
    }

    @Test
    fun `a missed day ends the streak but not the history`() {
        val item = habit(daily, done(monday), done(monday.plusDays(2)))
        assertEquals(1, item.streak(thursday))
        assertEquals(Consistency(2, 3), item.consistency(monday, thursday, thursday))
        assertEquals(2, item.entries.size)
    }

    @Test
    fun `chosen days ignore the others`() {
        val schedule = HabitSchedule(monday, ScheduleKind.WEEKDAYS, setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        val item = habit(schedule, done(monday), done(thursday))
        assertEquals(false, item.isDueOn(monday.plusDays(1)))
        assertEquals(2, item.streak(thursday))
        assertEquals(Consistency(2, 2), item.consistency(monday, monday.plusDays(6), thursday))
    }

    @Test
    fun `times a week are counted by week`() {
        val schedule = HabitSchedule(monday.minusWeeks(1), ScheduleKind.TIMES_PER_WEEK, timesPerWeek = 2)
        val last = monday.minusWeeks(1)
        val item = habit(schedule, done(last), done(last.plusDays(4)), done(monday))
        assertEquals(true, item.isDueOn(thursday))
        assertEquals(1, item.streak(thursday))
        assertEquals(Consistency(1, 2), item.consistency(monday, thursday, thursday))
        val finished = habit(schedule, done(monday), done(monday.plusDays(1)))
        assertEquals(false, finished.isDueOn(thursday))
    }

    @Test
    fun `a new schedule leaves earlier days alone`() {
        val item = habit(daily).copy(
            schedules = listOf(daily, HabitSchedule(thursday, ScheduleKind.WEEKDAYS, setOf(DayOfWeek.SUNDAY))),
        )
        assertEquals(listOf(true, false), listOf(monday, thursday).map(item::isDueOn))
    }
}
