package com.oushnikbhaduri.jivanos.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Subtask
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
    private var time = 1_000L
    private val repository = TaskRepository(database.taskDao()) { time++ }

    @After
    fun close() = database.close()

    @Test
    fun `a captured task keeps every edited field`() = runBlocking {
        val captured = repository.capture("  Maths  ", LocalDate.of(2026, 12, 31))
        assertEquals("Maths", captured.title)
        val edited = captured.copy(
            notes = "Chapter 4", priority = Priority.URGENT, category = "College", tags = listOf("exam", "a,b"),
            startDate = LocalDate.of(2026, 12, 25), estimateMinutes = 45,
            subtasks = listOf(Subtask("b", "Second"), Subtask("a", "First", true)),
        )
        repository.save(edited)
        assertEquals(edited, repository.find(captured.id))
    }

    @Test
    fun `a removed subtask is hidden but remembered`() = runBlocking {
        val task = repository.capture("Task").copy(subtasks = listOf(Subtask("a", "A"), Subtask("b", "B")))
        repository.save(task)
        repository.save(task.copy(subtasks = listOf(Subtask("b", "B"))))
        assertEquals(listOf("b"), repository.find(task.id)!!.subtasks.map { it.id })
        assertTrue(repository.createBackup().subtasks.single { it.id == "a" }.deletedAt != null)
    }

    @Test
    fun `complete archive and delete can all be undone`() = runBlocking {
        val task = repository.capture("Task")
        repository.setDone(task.id, true)
        assertTrue(repository.find(task.id)!!.isDone)
        repository.setCompletedAt(task.id, null)
        repository.setArchived(task.id, true)
        assertTrue(repository.find(task.id)!!.archivedAt != null)
        repository.setArchived(task.id, false)
        repository.setDeleted(task.id, true)
        assertNull(repository.find(task.id))
        assertTrue(repository.observeTasks().first().isEmpty())
        repository.setDeleted(task.id, false)
        assertEquals(task, repository.find(task.id))
    }

    @Test
    fun `an export restores identical records after everything changed`() = runBlocking {
        val task = repository.capture("Keep").copy(subtasks = listOf(Subtask("a", "A", true)))
        repository.save(task)
        val removed = repository.capture("Removed")
        repository.setDeleted(removed.id, true)
        val exported = BackupCodec.decode(BackupCodec.encode(repository.createBackup()))

        repository.setDeleted(task.id, true)
        repository.capture("Added later")
        repository.restore(exported)

        val restored = repository.createBackup()
        assertEquals(exported.tasks, restored.tasks)
        assertEquals(exported.subtasks, restored.subtasks)
        assertEquals(listOf("Keep"), repository.observeTasks().first().map { it.title })
    }

    @Test
    fun `a restore that fails halfway changes nothing`() = runBlocking {
        repository.capture("Safe")
        val before = repository.createBackup()
        val orphan = SubtaskEntity("x", "missing", "Orphan", false, 0, 1, 1, null)
        val result = runCatching { repository.restore(Backup(exportedAt = 1, tasks = emptyList(), subtasks = listOf(orphan))) }
        assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
        assertEquals(before.tasks, repository.createBackup().tasks)
    }
}
