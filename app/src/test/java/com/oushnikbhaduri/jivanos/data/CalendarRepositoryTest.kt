package com.oushnikbhaduri.jivanos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.deferredTo
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
    private var time = 1_000L
    private val calendar = CalendarRepository(database.calendarDao()) { time++ }
    private val tasks = TaskRepository(database.taskDao()) { time++ }
    private val backups = BackupRepository(database.backupDao()) { time++ }
    private val event = CalendarEvent("e", "Class", false, startAt = 10, endAt = 20, zone = "Asia/Kolkata")

    @After
    fun close() = database.close()

    @Test
    fun `an event keeps its details and can be deleted and restored`() = runBlocking {
        calendar.saveEvent(event.copy(category = "College", notes = "Room 4"), emptySet())
        val saved = calendar.findEvent("e")!!
        assertEquals(event.copy(category = "College", notes = "Room 4", updatedAt = saved.updatedAt), saved)
        calendar.setEventDeleted("e", true)
        assertNull(calendar.findEvent("e"))
        calendar.setEventDeleted("e", false)
        assertEquals("Class", calendar.observeEvents().first().single().title)
    }

    @Test
    fun `changing reminders keeps the ones still wanted`() = runBlocking {
        val five = ReminderTime(minutesBefore = 5)
        val hour = ReminderTime(minutesBefore = 60)
        calendar.saveEvent(event, setOf(five))
        val kept = calendar.observeReminders().first().single().id
        calendar.saveEvent(event, setOf(five, hour))
        assertEquals(setOf(five, hour), calendar.reminderTimes(ReminderOwner.EVENT, "e"))
        calendar.saveEvent(event, setOf(five))
        assertEquals(listOf(kept), calendar.observeReminders().first().map { it.id })
    }

    @Test
    fun `planning time never changes the deadline and moving it is remembered`() = runBlocking {
        val due = LocalDate.of(2026, 12, 31)
        val task = tasks.capture("Essay", due)
        calendar.saveBlock(TimeBlock("b1", task.id, 10, 20, "UTC"), emptySet())
        calendar.saveBlock(TimeBlock("b2", task.id, 30, 40, "UTC"), emptySet())
        assertEquals(due, tasks.find(task.id)!!.dueDate)
        assertEquals(2, calendar.observeBlocks().first().size)

        tasks.save(task.deferredTo(due.plusDays(1)))
        tasks.save(tasks.find(task.id)!!.copy(title = "Long essay"))
        val change = tasks.observeDateChanges(task.id).first().single()
        assertEquals(due to due.plusDays(1), change.oldDue to change.newDue)
    }

    @Test
    fun `the calendar is part of a backup`() = runBlocking {
        val task = tasks.capture("Essay", LocalDate.of(2026, 12, 31))
        tasks.save(task.copy(dueDate = null))
        calendar.saveEvent(event, setOf(ReminderTime(minutesBefore = 5)))
        calendar.saveBlock(TimeBlock("b", task.id, 10, 20, "UTC"), emptySet())
        val saved = BackupCodec.decode(BackupCodec.encode(backups.createBackup()))
        calendar.setEventDeleted("e", true)
        calendar.saveEvent(event.copy(id = "later"), emptySet())
        backups.restore(saved)
        assertEquals(saved, backups.createBackup().copy(exportedAt = saved.exportedAt))
    }
}
