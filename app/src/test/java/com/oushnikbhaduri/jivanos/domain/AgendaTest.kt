package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgendaTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val day = LocalDate.of(2026, 12, 31)

    private fun item(id: String, from: LocalDateTime, to: LocalDateTime) =
        AgendaItem(AgendaKind.EVENT, id, id, from, to, allDay = false)

    private fun item(id: String, from: Int, to: Int) = item(id, day.atTime(from, 0), day.atTime(to, 0))

    @Test
    fun `touching items do not overlap but shared time does`() {
        val items = listOf(item("a", 9, 10), item("b", 11, 12))
        assertEquals(emptyList<AgendaItem>(), items.overlapping(day.atTime(10, 0), day.atTime(11, 0), null))
        assertEquals(listOf("a"), items.overlapping(day.atTime(9, 59), day.atTime(11, 0), null).map { it.id })
        assertEquals(emptyList<AgendaItem>(), items.overlapping(day.atTime(9, 0), day.atTime(10, 0), "a"))
    }

    @Test
    fun `an event over midnight belongs to both days and overlaps across it`() {
        val party = item("party", day.atTime(22, 0), day.plusDays(1).atTime(1, 0))
        assertEquals(listOf(true, true, false), (0L..2L).map { party.occursOn(day.plusDays(it)) })
        val early = day.plusDays(1).atStartOfDay()
        assertEquals(1, listOf(party).overlapping(early, early.plusHours(1), null).size)
        assertEquals("10:00 PM to 1:00 AM on Fri 1 Jan", party.timeText(day))
        assertEquals("earlier to 1:00 AM", party.timeText(day.plusDays(1)))
    }

    @Test
    fun `an event ending at midnight stays on its own day`() {
        val item = item("late", day.atTime(23, 0), day.plusDays(1).atStartOfDay())
        assertEquals(false, item.occursOn(day.plusDays(1)))
        assertEquals("11:00 PM to 12:00 AM", item.timeText(day))
    }

    @Test
    fun `agenda joins events planned tasks and open deadlines`() {
        val nine = day.atTime(9, 0).toMillis(zone)
        val open = Task("open", "Open", dueDate = day)
        val done = Task("done", "Done", dueDate = day, completedAt = 1)
        val archived = Task("old", "Old", dueDate = day, archivedAt = 1)
        val events = listOf(CalendarEvent("e", "Trip", true, day, day.plusDays(1), zone = zone.id))
        val blocks = listOf("open", "done", "old", "deleted").map { TimeBlock("b-$it", it, nine, nine + 60_000, zone.id) }
        val agenda = Agenda(events, blocks, listOf(open, done, archived), zone = zone).on(day)
        assertEquals(listOf("open", "e", "b-done", "b-open"), agenda.map { it.id })
    }

    @Test
    fun `next activity skips finished and all-day items`() {
        val items = listOf(item("past", 8, 9), item("now", 9, 11), item("later", 12, 13))
        assertEquals("now", items.nextActivity(day.atTime(10, 0))?.id)
        assertEquals("later", items.nextActivity(day.atTime(11, 0))?.id)
        assertNull(items.nextActivity(day.atTime(13, 0)))
    }

    @Test
    fun `overlapping items get their own columns`() {
        val lanes = listOf(item("a", 9, 12), item("b", 10, 11), item("c", 11, 12), item("d", 12, 13)).inLanes()
        assertEquals(
            listOf("a 0/2", "b 1/2", "c 1/2", "d 0/1"),
            lanes.map { "${it.item.id} ${it.column}/${it.columns}" },
        )
    }

    @Test
    fun `deferring moves only the dates that are too early`() {
        val target = day.plusDays(1)
        assertEquals(target, Task("t", "t").deferredTo(target).dueDate)
        val started = Task("t", "t", startDate = day, dueDate = day.plusDays(5)).deferredTo(target)
        assertEquals(target to day.plusDays(5), started.startDate to started.dueDate)
        val overdue = Task("t", "t", dueDate = day.minusDays(3)).deferredTo(target)
        assertEquals(null to target, overdue.startDate to overdue.dueDate)
        assertEquals(TaskList.UPCOMING, overdue.listOn(day))
    }

    private val monday = LocalDate.of(2026, 12, 28)
    private val weekly = CalendarEvent(
        "w", "Class", false,
        startAt = monday.atTime(9, 0).toMillis(zone), endAt = monday.atTime(10, 0).toMillis(zone), zone = zone.id,
        recurrence = Recurrence(monday, Frequency.WEEKLY),
    )

    @Test
    fun `a repeating event appears on its days except the ones left out`() {
        val agenda = Agenda(listOf(weekly), skips = setOf("w" to monday.plusWeeks(1)), zone = zone)
        val shown = (0L..3L).filter { agenda.on(monday.plusWeeks(it)).isNotEmpty() }
        assertEquals(listOf(0L, 2L, 3L), shown)
        assertEquals(emptyList<AgendaItem>(), agenda.on(monday.plusDays(1)))
        assertEquals(monday.plusWeeks(2), agenda.on(monday.plusWeeks(2)).single().occurrenceDay)
    }

    @Test
    fun `a repeating event keeps its clock time when the clocks change`() {
        val london = ZoneId.of("Europe/London")
        val start = LocalDate.of(2026, 3, 23)
        val event = CalendarEvent(
            "l", "Call", false, startAt = start.atTime(9, 0).toMillis(london),
            endAt = start.atTime(10, 0).toMillis(london), zone = london.id,
            recurrence = Recurrence(start, Frequency.WEEKLY),
        )
        val next = start.plusWeeks(1)
        assertEquals(next.atTime(9, 0), Agenda(listOf(event), zone = london).on(next).single().start)
        // Seen from India, which does not change its clocks, the call moves by one hour.
        assertEquals(listOf("14:30", "13:30"), listOf(start, next).map {
            Agenda(listOf(event), zone = zone).on(it).single().start.toLocalTime().toString()
        })
    }

    @Test
    fun `later days of a repeating task are shown as deadlines`() {
        val task = Task("t", "Read", dueDate = day, recurrence = Recurrence(day, Frequency.DAILY), occurrenceDay = day)
        val agenda = Agenda(tasks = listOf(task), zone = zone)
        assertEquals(listOf(0, 1, 1), (-1L..1L).map { agenda.on(day.plusDays(it)).size })
    }
}
