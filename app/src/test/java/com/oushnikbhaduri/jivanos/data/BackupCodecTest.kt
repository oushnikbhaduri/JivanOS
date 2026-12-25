package com.oushnikbhaduri.jivanos.data

import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val task = TaskEntity(
        id = "t1", title = "Café ✓ \"practice\"", notes = "line 1\nline 2", priority = Priority.HIGH,
        category = "College", tags = listOf("maths", "a,b"), startDate = null, dueDate = "2026-12-31",
        estimateMinutes = 60, completedAt = null, archivedAt = null, createdAt = 1, updatedAt = 2, deletedAt = null,
    )
    private val subtask = SubtaskEntity("s1", "t1", "Step", true, 0, 1, 2, null)
    private val backup = Backup(exportedAt = 3, tasks = listOf(task), subtasks = listOf(subtask))

    private fun assertRejected(text: String, reason: String) {
        val error = assertThrows(BackupException::class.java) { BackupCodec.decode(text) }
        assertTrue("Unexpected message: ${error.message}", error.message!!.contains(reason))
    }

    private fun assertDamaged(changed: Backup) = assertRejected(BackupCodec.encode(changed), "damaged")

    @Test
    fun `everything survives a round trip`() {
        assertEquals(backup, BackupCodec.decode(BackupCodec.encode(backup)))
    }

    @Test
    fun `unreadable and unrelated files are rejected`() {
        assertRejected("", "not a readable")
        assertRejected("hello", "not a readable")
        assertRejected("{}", "not a readable")
        assertRejected(BackupCodec.encode(backup).dropLast(20), "not a readable")
        assertRejected(BackupCodec.encode(backup.copy(format = "other")), "not a JivanOS")
    }

    @Test
    fun `a newer backup asks for an app update`() {
        assertRejected(BackupCodec.encode(backup.copy(version = Backup.VERSION + 1)), "newer version")
    }

    @Test
    fun `a version 1 file still opens`() {
        val old = """{"format":"jivanos-backup","version":1,"exportedAt":3,"tasks":[],"subtasks":[]}"""
        assertEquals(Backup(version = 1, exportedAt = 3, tasks = emptyList(), subtasks = emptyList()), BackupCodec.decode(old))
    }

    @Test
    fun `damaged calendar content is rejected`() {
        val event = EventEntity("e", "Class", "", null, false, null, null, 10, 20, "Asia/Kolkata", 1, 1, null)
        val block = TimeBlockEntity("b", "t1", 10, 20, "Asia/Kolkata", 1, 1, null)
        val reminder = ReminderEntity("r", ReminderOwner.EVENT, "e", 5, null, 1, 1, null)
        val good = backup.copy(events = listOf(event), timeBlocks = listOf(block), reminders = listOf(reminder))
        assertEquals(good, BackupCodec.decode(BackupCodec.encode(good)))
        assertDamaged(good.copy(events = listOf(event.copy(endAt = 10))))
        assertDamaged(good.copy(events = listOf(event.copy(zone = "Nowhere"))))
        assertDamaged(good.copy(events = listOf(event.copy(allDay = true))))
        assertDamaged(good.copy(timeBlocks = listOf(block.copy(taskId = "unknown"))))
        assertDamaged(good.copy(reminders = listOf(reminder.copy(minuteOfDay = 5))))
        assertDamaged(good.copy(reminders = listOf(reminder.copy(minutesBefore = -1))))
    }

    @Test
    fun `damaged content is rejected`() {
        assertDamaged(backup.copy(tasks = listOf(task, task)))
        assertDamaged(backup.copy(subtasks = listOf(subtask.copy(taskId = "unknown"))))
        assertDamaged(backup.copy(subtasks = listOf(subtask, subtask)))
        assertDamaged(backup.copy(tasks = listOf(task.copy(dueDate = "2026-02-30"))))
        assertDamaged(backup.copy(tasks = listOf(task.copy(title = " "))))
        assertDamaged(backup.copy(tasks = listOf(task.copy(estimateMinutes = 0))))
    }
}
