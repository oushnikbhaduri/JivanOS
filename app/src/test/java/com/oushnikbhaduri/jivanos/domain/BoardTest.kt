package com.oushnikbhaduri.jivanos.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class BoardTest {
    private val day = LocalDate.of(2026, 12, 25)
    private fun task(id: String, doing: Long? = null, done: Long? = null, due: LocalDate? = null, archived: Long? = null) =
        Task(id, id, doingAt = doing, completedAt = done, dueDate = due, archivedAt = archived)

    @Test
    fun `a task sits in exactly one column`() {
        assertEquals(Stage.TODO, task("a").stage)
        assertEquals(Stage.DOING, task("a", doing = 1).stage)
        assertEquals(Stage.DONE, task("a", doing = 1, done = 2).stage)
        assertFalse(task("a", doing = 1, done = 2).isDoing)
    }

    @Test
    fun `columns are ordered and leave out old and archived tasks`() {
        val tasks = listOf(
            task("later", due = day.plusDays(3)), task("none"), task("soon", due = day),
            task("second", doing = 5), task("first", doing = 2),
            task("old", done = 10), task("new", done = 90), task("newest", done = 95), task("gone", archived = 1),
        )
        assertEquals(listOf("soon", "later", "none"), tasks.onBoard(Stage.TODO, 50).map { it.id })
        assertEquals(listOf("first", "second"), tasks.onBoard(Stage.DOING, 50).map { it.id })
        assertEquals(listOf("newest", "new"), tasks.onBoard(Stage.DONE, 50).map { it.id })
    }

    @Test
    fun `the next day of a repeating task starts again at To do`() {
        val task = Task("a", "a", dueDate = day, recurrence = Recurrence(day, Frequency.DAILY), occurrenceDay = day, doingAt = 5)
        assertNull(task.advanced()!!.doingAt)
    }
}
