package com.oushnikbhaduri.jivanos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.TaskList
import com.oushnikbhaduri.jivanos.domain.inList
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LargeDataTest {
    /** About ten years of heavy use. */
    @Test
    fun `thousands of records are stored sealed and restored`() = runBlocking {
        val day = LocalDate.of(2026, 12, 24)
        val tasks = List(10_000) {
            TaskEntity(
                "t$it", "Task $it", "Notes for task $it", Priority.NORMAL, null, listOf("tag"), null,
                day.plusDays(it % 100L - 50).toString(), 30, null, null, it.toLong(), 1, null,
            )
        }
        val entries = List(5_000) {
            HabitEntryEntity("e$it", "h", day.minusDays(it.toLong()).toString(), 10, false, "", 1, 1, null)
        }
        val habit = HabitEntity("h", "Read", "pages", 10, null, null, 0, null, 1, 1, null)
        val backup = Backup(exportedAt = 1, tasks = tasks, subtasks = emptyList(), habits = listOf(habit), habitEntries = entries)
        val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
        BackupRepository(database.backupDao()).restore(BackupFile.open(BackupFile.seal(backup, "password"), "password"))
        val stored = TaskRepository(database.taskDao()).observeTasks().first()
        assertEquals(10_000, stored.size)
        assertEquals(5_100, stored.inList(TaskList.TODAY, day).size)
        assertEquals(5_000, HabitRepository(database.habitDao()).find("h")!!.entries.size)
        database.close()
    }
}
