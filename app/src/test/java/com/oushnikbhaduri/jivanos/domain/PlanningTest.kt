package com.oushnikbhaduri.jivanos.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanningTest {
    private val monday = LocalDate.of(2026, 12, 21)
    private val hours = DayOfWeek.entries.associateWith { WorkDay.default(it) }

    private fun event(id: String, start: LocalDateTime, end: LocalDateTime) = CalendarEvent(
        id, id, false, startAt = start.toMillis(ZoneOffset.UTC), endAt = end.toMillis(ZoneOffset.UTC), zone = "UTC",
    )

    private fun agenda(vararg events: CalendarEvent) = Agenda(events.toList(), zone = ZoneOffset.UTC)

    @Test
    fun `free times avoid what is planned and stay in working hours`() {
        val busy = agenda(
            event("Class", monday.atTime(9, 30), monday.atTime(11, 10)),
            event("Lab", monday.atTime(12, 0), monday.atTime(17, 30)),
        )
        val slots = busy.freeSlots(hours, 45, monday.atTime(8, 0), monday.plusDays(1))
        val expected = listOf(monday.atTime(11, 15), monday.plusDays(1).atTime(9, 0))
        assertEquals(expected, slots.map { it.start })
    }

    @Test
    fun `free times start later today on a quarter hour and skip days off`() {
        val saturday = monday.plusDays(5)
        val slots = agenda().freeSlots(hours, 60, saturday.atTime(16, 50), saturday.plusDays(2))
        assertEquals(listOf(saturday.atTime(17, 0), saturday.plusDays(2).atTime(9, 0)), slots.map { it.start })
        assertTrue(agenda().freeSlots(hours, 60, saturday.atTime(17, 1), saturday.plusDays(1)).isEmpty())
        assertTrue(agenda().freeSlots(hours, 10 * 60, monday.atTime(8, 0), monday).isEmpty())
    }

    @Test
    fun `no suggestion ever overlaps or leaves the hours`() {
        val random = Random(7)
        repeat(300) {
            val events = List(random.nextInt(12)) { index ->
                val start = monday.atStartOfDay().plusMinutes(random.nextLong(0, 5 * 1440))
                event("$index", start, start.plusMinutes(random.nextLong(1, 600)))
            }
            val minutes = random.nextInt(5, 300)
            val from = monday.atStartOfDay().plusMinutes(random.nextLong(0, 3 * 1440))
            val agenda = agenda(*events.toTypedArray())
            agenda.freeSlots(hours, minutes, from, monday.plusDays(4), limit = 20).forEach { slot ->
                val overlaps = events.any {
                    it.startAt!! < slot.end.toMillis(ZoneOffset.UTC) && it.endAt!! > slot.start.toMillis(ZoneOffset.UTC)
                }
                assertFalse(overlaps)
                assertTrue(slot.start >= from && slot.start.toLocalDate() == slot.end.toLocalDate())
                assertTrue(slot.start.toLocalTime() >= LocalTime.of(9, 0) && slot.end.toLocalTime() <= LocalTime.of(18, 0))
            }
        }
    }

    @Test
    fun `dragging lands on quarter hours inside the day`() {
        val slot = Slot(monday.atTime(12, 0), monday.atTime(13, 0))
        assertEquals(Slot(monday.atTime(12, 45), monday.atTime(13, 45)), slot.dragged(50, false, monday))
        assertEquals(Slot(monday.atTime(0, 0), monday.atTime(1, 0)), slot.dragged(-2_000, false, monday))
        assertEquals(monday.plusDays(1).atStartOfDay(), slot.dragged(2_000, false, monday).end)
        assertEquals(Slot(slot.start, monday.atTime(13, 30)), slot.dragged(31, true, monday))
        assertEquals(Slot(slot.start, monday.atTime(12, 15)), slot.dragged(-500, true, monday))
    }

    @Test
    fun `a week template starts on monday and shows conflicts`() {
        val source = agenda(event("Class", monday.atTime(9, 0), monday.atTime(10, 0)), event("Gym", monday.plusDays(2).atTime(17, 0), monday.plusDays(2).atTime(18, 0)))
        val template = PlanTemplate("t", "Usual", 7, source.templateItems(monday, 7))
        assertEquals(listOf(0, 2), template.items.map { it.dayOffset })
        val friday = monday.plusDays(11)
        val next = agenda(event("Exam", monday.plusDays(7).atTime(9, 30), monday.plusDays(7).atTime(12, 0)))
        val placed = template.placedOn(friday, next)
        assertEquals(listOf(monday.plusDays(7).atTime(9, 0), monday.plusDays(9).atTime(17, 0)), placed.map { it.slot.start })
        assertEquals(listOf(listOf("Exam"), emptyList()), placed.map { it.conflicts.map { item -> item.title } })
    }

    @Test
    fun `tasks can never wait for each other in a circle`() {
        val links = mapOf("a" to setOf("b"), "b" to setOf("c"))
        assertTrue(wouldLoop(links, "c", "a"))
        assertTrue(wouldLoop(links, "a", "a"))
        assertFalse(wouldLoop(links, "a", "c"))
        val tasks = listOf(Task("a", "A", waitsFor = setOf("b")), Task("b", "B", waitsFor = setOf("c")), Task("c", "C"), Task("d", "D"))
        assertEquals(listOf("d"), tasks.possibleBlockers("c").map { it.id })
    }

    @Test
    fun `months can repeat on a weekday`() {
        val friday = LocalDate.of(2026, 12, 25)
        val last = Recurrence(friday, Frequency.MONTHLY, monthWeek = Recurrence.LAST_WEEK)
        assertEquals(
            listOf(friday, LocalDate.of(2027, 1, 29), LocalDate.of(2027, 2, 26), LocalDate.of(2027, 3, 26)),
            last.days().take(4).toList(),
        )
        assertEquals("Monthly on the last Friday", last.describe())
        assertEquals(last, Recurrence.parse(last.encode()))
        val second = Recurrence(LocalDate.of(2026, 12, 20), Frequency.MONTHLY, interval = 2, monthWeek = 2, count = 2)
        // The second Sunday of December has passed, so the first one is in February.
        assertEquals(listOf(LocalDate.of(2027, 2, 14), LocalDate.of(2027, 4, 11)), second.days().toList())
    }

    @Test
    fun `rules from earlier versions are still read`() {
        val rule = Recurrence.parse("2026-12-24|MONTHLY|1|||")
        assertEquals(Recurrence(LocalDate.of(2026, 12, 24), Frequency.MONTHLY), rule)
        assertEquals(null, Recurrence.parse("2026-12-24|MONTHLY|1||||7"))
    }

    @Test
    fun `every second week keeps its weeks`() {
        val rule = Recurrence(monday, Frequency.WEEKLY, 2, setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        assertEquals(listOf(0L, 3L, 14L, 17L), rule.days().take(4).map { it.toEpochDay() - monday.toEpochDay() }.toList())
    }
}
