package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskListsTest {
    private val today = LocalDate.of(2026, 12, 31)
    private val yesterday = today.minusDays(1)
    private val tomorrow = today.plusDays(1)

    private fun task(
        id: String = "t",
        start: LocalDate? = null,
        due: LocalDate? = null,
        priority: Priority = Priority.NORMAL,
        completedAt: Long? = null,
        archivedAt: Long? = null,
    ) = Task(id, id, startDate = start, dueDate = due, priority = priority, completedAt = completedAt, archivedAt = archivedAt)

    @Test
    fun `dates decide the list`() {
        assertEquals(TaskList.INBOX, task().listOn(today))
        assertEquals(TaskList.TODAY, task(due = today).listOn(today))
        assertEquals(TaskList.TODAY, task(due = yesterday).listOn(today))
        assertEquals(TaskList.TODAY, task(start = yesterday, due = tomorrow).listOn(today))
        assertEquals(TaskList.UPCOMING, task(due = tomorrow).listOn(today))
        assertEquals(TaskList.UPCOMING, task(start = tomorrow).listOn(today))
    }

    @Test
    fun `an upcoming task moves to today across the new year`() {
        assertEquals(TaskList.TODAY, task(due = tomorrow).listOn(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `archive wins over done and done wins over dates`() {
        assertEquals(TaskList.DONE, task(due = today, completedAt = 1).listOn(today))
        assertEquals(TaskList.ARCHIVE, task(due = today, completedAt = 1, archivedAt = 2).listOn(today))
    }

    @Test
    fun `today shows overdue first and then higher priority`() {
        val tasks = listOf(
            task("normal", due = today),
            task("urgent", due = today, priority = Priority.URGENT),
            task("overdue", due = yesterday, priority = Priority.LOW),
        )
        assertEquals(listOf("overdue", "urgent", "normal"), tasks.inList(TaskList.TODAY, today).map { it.id })
    }

    @Test
    fun `a finished or due today task is not overdue`() {
        assertTrue(task(due = yesterday).isOverdueOn(today))
        assertFalse(task(due = today).isOverdueOn(today))
        assertFalse(task(due = yesterday, completedAt = 1).isOverdueOn(today))
    }

    @Test
    fun `done today uses the local day and not the UTC day`() {
        val kolkata = ZoneId.of("Asia/Kolkata")
        // 00:30 in Kolkata is still the previous day in UTC.
        val justAfterMidnight = ZonedDateTime.of(2026, 12, 31, 0, 30, 0, 0, kolkata).toInstant().toEpochMilli()
        val tasks = listOf(task(completedAt = justAfterMidnight))
        assertEquals(1, tasks.completedOn(today, kolkata))
        assertEquals(0, tasks.completedOn(yesterday, kolkata))
    }

    @Test
    fun `summary writes out what matters`() {
        val item = task(due = yesterday).copy(
            estimateMinutes = 90,
            subtasks = listOf(Subtask("a", "a", true), Subtask("b", "b")),
            category = "College",
        )
        assertEquals("Overdue, was due yesterday · 1 h 30 min · 1/2 subtasks · College", item.summary(today))
        assertEquals("", task().summary(today))
    }

    @Test
    fun `tags are cleaned and unique`() {
        assertEquals(listOf("maths", "exam"), parseTags(" #maths, exam ,Maths,, "))
    }
}
