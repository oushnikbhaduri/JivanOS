package com.oushnikbhaduri.jivanos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.Agenda
import com.oushnikbhaduri.jivanos.domain.PlanTemplate
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.Slot
import com.oushnikbhaduri.jivanos.domain.TemplateItem
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.WorkDay
import com.oushnikbhaduri.jivanos.domain.placedOn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanningRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
    private val planning = PlanningRepository(database.planningDao())
    private val calendar = CalendarRepository(database.calendarDao())
    private val tasks = TaskRepository(database.taskDao())
    private val backups = BackupRepository(database.backupDao())
    private val day = LocalDate.of(2026, 12, 24)

    @After
    fun close() = database.close()

    @Test
    fun `working hours are kept for each weekday`() = runBlocking {
        val sunday = WorkDay(DayOfWeek.SUNDAY, true, 600, 720)
        planning.saveWorkDay(sunday)
        planning.saveWorkDay(sunday.copy(end = 780))
        val saved = planning.observeWorkDays().first()
        assertEquals(780, saved.getValue(DayOfWeek.SUNDAY).end)
        assertEquals(WorkDay.default(DayOfWeek.MONDAY), saved[DayOfWeek.MONDAY])
        assertEquals(1, backups.createBackup().workingHours.size)
    }

    @Test
    fun `a template is added together and undone together`() = runBlocking {
        planning.createTemplate("Usual", 1, listOf(TemplateItem("Class", null, 0, 540, 60), TemplateItem("Gym", null, 0, 1020, 45)))
        val template: PlanTemplate = planning.observeTemplates().first().single()
        val undo = calendar.addPlacements(template.placedOn(day, Agenda()), ZoneOffset.UTC)
        assertEquals(setOf("Class", "Gym"), calendar.observeEvents().first().map { it.title }.toSet())
        undo()
        assertEquals(0, calendar.observeEvents().first().size)
    }

    @Test
    fun `moved time keeps its reminder and can be put back`() = runBlocking {
        val task = tasks.capture("Essay")
        calendar.saveBlock(TimeBlock("b", task.id, 0, 3_600_000, "UTC"), setOf(ReminderTime(5)))
        val undo = calendar.moveBlock("b", Slot(day.atTime(9, 0), day.atTime(9, 30)), ZoneOffset.UTC)!!
        assertEquals(1_800_000L, calendar.findBlock("b")!!.let { it.endAt - it.startAt })
        assertEquals(setOf(ReminderTime(5)), calendar.reminderTimes(ReminderOwner.BLOCK, "b"))
        undo()
        assertEquals(0L, calendar.findBlock("b")!!.startAt)
    }

    @Test
    fun `a waiting task is marked until the other is done and circles are refused`() = runBlocking {
        val essay = tasks.capture("Essay")
        val reading = tasks.capture("Reading")
        assertEquals(true, tasks.setWaitsFor(essay.id, setOf(reading.id)))
        assertEquals(false, tasks.setWaitsFor(reading.id, setOf(essay.id)))
        suspend fun waiting() = tasks.observeTasks().first().find { it.id == essay.id }!!.waitingFor
        assertEquals(listOf("Reading"), waiting())
        tasks.setDone(reading.id, true)
        assertEquals(emptyList<String>(), waiting())
        tasks.setDone(reading.id, false)
        assertEquals(setOf(reading.id), tasks.find(essay.id)!!.waitsFor)

        val backup = backups.createBackup()
        assertEquals(backup, BackupCodec.decode(BackupCodec.encode(backup)))
        val link = backup.taskLinks.single()
        val circle = backup.copy(taskLinks = listOf(link, link.copy(id = "x", taskId = link.dependsOnId, dependsOnId = link.taskId)))
        assertThrows(BackupException::class.java) { BackupCodec.decode(BackupCodec.encode(circle)) }
        tasks.setWaitsFor(essay.id, emptySet())
        assertEquals(emptyList<String>(), waiting())
    }
}
