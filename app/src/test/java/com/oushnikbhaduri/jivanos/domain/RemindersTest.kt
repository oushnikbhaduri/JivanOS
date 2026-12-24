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
            listOf(event, allDay), listOf(TimeBlock("b", "t", ten, ten + minute, zone.id)), listOf(task), zone,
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
        assertEquals(emptyList<ReminderAlert>(), buildAlerts(reminders, emptyList(), blocks, tasks, zone))
    }

    @Test
    fun `a due alert is shown once and a later one is next`() {
        val alerts = buildAlerts(
            listOf(before(ReminderOwner.EVENT, "e", 0), before(ReminderOwner.EVENT, "e", 30)),
            listOf(event), emptyList(), emptyList(), zone,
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
        val alerts = buildAlerts(listOf(late), listOf(event), emptyList(), emptyList(), zone)
        assertEquals(0, alerts.dueBetween(0, ten).size)
    }
}
