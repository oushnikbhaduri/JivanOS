package com.oushnikbhaduri.jivanos.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecurrenceTest {
    private fun day(text: String) = LocalDate.parse(text)
    private fun Recurrence.first(count: Int) = days().take(count).map { it.toString() }.toList()

    @Test
    fun `monthly on the 31st uses the last day of shorter months`() {
        val rule = Recurrence(day("2027-12-31"), Frequency.MONTHLY)
        assertEquals(listOf("2027-12-31", "2028-01-31", "2028-02-29", "2028-03-31", "2028-04-30"), rule.first(5))
    }

    @Test
    fun `weekly rules follow the chosen days from the start day`() {
        val thursday = day("2026-12-24")
        val rule = Recurrence(thursday, Frequency.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        assertEquals(listOf("2026-12-25", "2026-12-28", "2027-01-01"), rule.first(3))
        assertEquals(listOf("2026-12-24", "2026-12-31"), rule.copy(weekdays = emptySet()).first(2))
    }

    @Test
    fun `rules end on the last day or after a number of times`() {
        val rule = Recurrence(day("2026-02-27"), Frequency.DAILY, interval = 2)
        assertEquals(listOf("2026-02-27", "2026-03-01", "2026-03-03"), rule.copy(until = day("2026-03-04")).first(9))
        assertEquals(2, rule.copy(count = 2).days().count())
        assertNull(rule.copy(count = 2).nextAfter(day("2026-03-01")))
    }

    @Test
    fun `rules survive storage and bad text is refused`() {
        val rule = Recurrence(day("2026-12-24"), Frequency.WEEKLY, 2, setOf(DayOfWeek.SUNDAY), day("2027-01-31"))
        assertEquals(rule, Recurrence.parse(rule.encode()))
        listOf("", "x|DAILY|1|||", "2026-12-24|DAILY|0|||", "2026-12-24|DAILY|1|||0").forEach { assertNull(it, Recurrence.parse(it)) }
    }

    private val start = day("2026-12-20")
    private val daily = Task(
        "t", "Read", startDate = start.minusDays(1), dueDate = start, subtasks = listOf(Subtask("s", "s", true)),
        recurrence = Recurrence(start, Frequency.DAILY), occurrenceDay = start,
    )

    @Test
    fun `finishing moves one occurrence ahead with open subtasks`() {
        val next = daily.advanced()!!
        assertEquals(start.plusDays(1) to start, next.dueDate to next.startDate)
        assertEquals(false, next.subtasks.single().isDone)
        assertNull(daily.copy(recurrence = daily.recurrence!!.copy(count = 1)).advanced())
    }

    @Test
    fun `missed days do not pile up`() {
        val (task, missed) = daily.rolledTo(start.plusDays(3))!!
        assertEquals(start.plusDays(3), task.dueDate)
        assertEquals((0L..2L).map(start::plusDays), missed)
        assertNull(daily.rolledTo(start))
    }

    @Test
    fun `an occurrence moved ahead stays there until the next one comes`() {
        val weekly = daily.copy(recurrence = Recurrence(start, Frequency.WEEKLY))
        val moved = weekly.deferredTo(start.plusDays(2))
        assertNull(moved.rolledTo(start.plusDays(6)))
        assertEquals(start.plusDays(7), moved.rolledTo(start.plusDays(7))!!.first.dueDate)
        assertEquals(start.plusDays(7), moved.advanced()!!.dueDate)
    }
}
