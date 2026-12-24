package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemindersTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val day = LocalDate.of(2026, 12, 31)
    private val ten = day.atTime(10, 0).toMillis(zone)
    private val minute = 60_000L

    private val event = CalendarEvent("e", "Class", false, startAt = ten, endAt = ten + 60 * minute, zone = zone.id)
    private fun before(owner: ReminderOwner, id: String, minutes: Int) =
        Reminder("r-$id", owner, id, ReminderTime(minutesBefore = minutes))
    private fun at(owner: ReminderOwner, id: String, minuteOfDay: Int) =
        Reminder("r-$id", owner, id, ReminderTime(minuteOfDay = minuteOfDay))

    @Test
    fun `each kind of reminder gets the right time`() {
        val allDay = CalendarEvent("a", "Trip", true, day, day, zone = zone.id)
        val task = Task("t", "Essay", dueDate = day)
        val alerts = buildAlerts(
            listOf(
                before(ReminderOwner.EVENT, "e", 15), at(ReminderOwner.EVENT, "a", 480),
                before(ReminderOwner.BLOCK, "b", 0), at(ReminderOwner.TASK, "t", 540),
            ),
            ReminderSource(listOf(event, allDay), emptySet(), listOf(TimeBlock("b", "t", ten, ten + minute, zone.id)), listOf(task)),
            day, zone,
        ).associate { it.ownerId to it.triggerAt }
        assertEquals(
            mapOf(
                "e" to ten - 15 * minute, "a" to day.atTime(8, 0).toMillis(zone),
                "b" to ten, "t" to day.atTime(9, 0).toMillis(zone),
            ),
            alerts,
        )
    }

    @Test
    fun `finished archived and missing items have no reminder`() {
        val reminders = listOf(
            at(ReminderOwner.TASK, "done", 540), at(ReminderOwner.TASK, "old", 540),
            at(ReminderOwner.TASK, "missing", 540), before(ReminderOwner.BLOCK, "b", 0),
        )
        val tasks = listOf(
            Task("done", "Done", dueDate = day, completedAt = 1), Task("old", "Old", dueDate = day, archivedAt = 1),
        )
        val blocks = listOf(TimeBlock("b", "done", ten, ten + minute, zone.id))
        assertEquals(emptyList<ReminderAlert>(), buildAlerts(reminders, ReminderSource(blocks = blocks, tasks = tasks), day, zone))
    }

    @Test
    fun `a due alert is shown once and a later one is next`() {
        val alerts = buildAlerts(
            listOf(before(ReminderOwner.EVENT, "e", 0), before(ReminderOwner.EVENT, "e", 30)),
            ReminderSource(listOf(event)), day, zone,
        )
        val first = ten - 30 * minute
        assertEquals(1, alerts.dueBetween(first - 1, first).size)
        assertEquals(0, alerts.dueBetween(first, first + 1).size)
        assertEquals(ten, alerts.nextAfter(first))
        assertNull(alerts.nextAfter(ten))
        // After a day switched off, both missed reminders are shown.
        assertEquals(2, alerts.dueBetween(first - 1, ten + 600 * minute).size)
    }

    @Test
    fun `a reminder set after its own time stays silent`() {
        val late = before(ReminderOwner.EVENT, "e", 30).copy(updatedAt = ten - 10 * minute)
        val alerts = buildAlerts(listOf(late), ReminderSource(listOf(event)), day, zone)
        assertEquals(0, alerts.dueBetween(0, ten).size)
    }

    @Test
    fun `repeating items remind on each day but not on finished habit days`() {
        val rule = Recurrence(day, Frequency.DAILY)
        val task = Task("t", "Read", dueDate = day, recurrence = rule, occurrenceDay = day)
        val habit = Habit(
            "h", "Walk", "minutes", 10, schedules = listOf(HabitSchedule(day, ScheduleKind.DAILY)),
            entries = mapOf(day to HabitEntry(day, 10)),
        )
        val source = ReminderSource(listOf(event.copy(recurrence = rule)), setOf("e" to day.plusDays(1)), tasks = listOf(task), habits = listOf(habit))
        fun daysOf(reminder: Reminder) = buildAlerts(listOf(reminder), source, day, zone)
            .map { it.triggerAt.toLocal(zone).toLocalDate().toEpochDay() - day.toEpochDay() }.take(3)
        assertEquals(listOf(0L, 2L, 3L), daysOf(before(ReminderOwner.EVENT, "e", 0)))
        assertEquals(listOf(0L, 1L, 2L), daysOf(at(ReminderOwner.TASK, "t", 540)))
        assertEquals(listOf(1L, 2L, 3L), daysOf(at(ReminderOwner.HABIT, "h", 540)))
    }

    @Test
    fun `reflection reminders are silent once written and never show the text`() {
        val written = Reflection(day, intention = "Be patient with Ma")
        val reminders = listOf(at(ReminderOwner.REFLECTION, MORNING, 420), at(ReminderOwner.REFLECTION, EVENING, 1260))
        val alerts = buildAlerts(reminders, ReminderSource(reflections = listOf(written)), day, zone)
        val today = alerts.filter { it.triggerAt.toLocal(zone).toLocalDate() == day }
        assertEquals(listOf("Look back on your day"), today.map { it.title })
        assertEquals(true, alerts.none { "patient" in it.title })
    }
}
