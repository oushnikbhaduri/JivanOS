package com.oushnikbhaduri.jivanos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.Agenda
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.Frequency
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitEntry
import com.oushnikbhaduri.jivanos.domain.HabitSchedule
import com.oushnikbhaduri.jivanos.domain.OccurrenceState
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.ScheduleKind
import com.oushnikbhaduri.jivanos.domain.isDueOn
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SeriesRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
    private var time = 1_000L
    private val tasks = TaskRepository(database.taskDao()) { time++ }
    private val calendar = CalendarRepository(database.calendarDao()) { time++ }
    private val habits = HabitRepository(database.habitDao()) { time++ }
    private val backups = BackupRepository(database.backupDao()) { time++ }
    private val start = LocalDate.of(2026, 12, 21)

    @After
    fun close() = database.close()

    private suspend fun dailyTask() = tasks.capture("Read", start).let {
        tasks.save(it.copy(recurrence = Recurrence(start, Frequency.DAILY), occurrenceDay = start))
        tasks.find(it.id)!!
    }
    private suspend fun states() = tasks.observeOccurrences().first().sortedBy { it.day }.map { it.state }

    @Test
    fun `finishing one occurrence keeps the task open and can be undone`() = runBlocking {
        val task = dailyTask()
        val undo = tasks.finishOccurrence(task, OccurrenceState.DONE)
        assertEquals(start.plusDays(1), tasks.find(task.id)!!.dueDate)
        assertEquals(listOf(OccurrenceState.DONE), states())
        undo()
        assertEquals(start, tasks.find(task.id)!!.dueDate)
        assertEquals(emptyList<OccurrenceState>(), states())
    }

    @Test
    fun `passed days are remembered and only the latest is open`() = runBlocking {
        val task = dailyTask()
        tasks.rollForward(start.plusDays(2))
        tasks.rollForward(start.plusDays(2))
        assertEquals(start.plusDays(2), tasks.find(task.id)!!.dueDate)
        assertEquals(List(2) { OccurrenceState.MISSED }, states())
    }

    @Test
    fun `one occurrence can become a task of its own`() = runBlocking {
        val task = dailyTask()
        val copy = tasks.separateOccurrence(task)
        assertEquals(start to null, tasks.find(copy.id)!!.let { it.dueDate to it.recurrence })
        assertEquals(start.plusDays(1), tasks.find(task.id)!!.dueDate)
    }

    private val series = CalendarEvent(
        "e", "Class", true, start, start, zone = "UTC", recurrence = Recurrence(start, Frequency.DAILY),
    )
    private suspend fun titles(days: Long) = Agenda(
        calendar.observeEvents().first(), skips = calendar.observeSkips().first(), zone = ZoneId.of("UTC"),
    ).let { agenda -> (0L until days).map { day -> agenda.on(start.plusDays(day)).joinToString { it.title } } }

    @Test
    fun `changing one day leaves the others`() = runBlocking {
        calendar.saveEvent(series, emptySet())
        val day = start.plusDays(1)
        calendar.saveOnlyThis("e", day, series.copy(title = "Trip", startDate = day, endDate = day), emptySet())
        assertEquals(listOf("Class", "Trip", "Class"), titles(3))
    }

    @Test
    fun `changing this and later keeps the days before`() = runBlocking {
        calendar.saveEvent(series, emptySet())
        val day = start.plusDays(2)
        val edited = series.copy(title = "Lab", startDate = day, endDate = day, recurrence = Recurrence(day, Frequency.DAILY))
        calendar.saveThisAndLater(series, day, edited, emptySet())
        assertEquals(listOf("Class", "Class", "Lab", "Lab"), titles(4))
    }

    @Test
    fun `habits keep routines schedules and corrected days`() = runBlocking {
        val daily = HabitSchedule(start, ScheduleKind.DAILY)
        val walk = Habit("walk", "Walk", "minutes", 10, routine = "Evening")
        habits.save(walk, daily, start)
        habits.save(Habit("read", "Read", "pages", 5, routine = "Morning"), daily, start)
        habits.save(Habit("pray", "Sit quietly", "minutes", 5, routine = "morning "), daily, start)
        habits.moveUp("pray")
        assertEquals(listOf("walk", "pray", "read"), habits.observeHabits().first().map { it.id })
        assertEquals(listOf("Evening", "Morning", "Morning"), habits.observeHabits().first().map { it.routine })

        habits.record("walk", start, HabitEntry(start, 5))
        habits.record("walk", start, HabitEntry(start, 12, note = "Rain"))
        assertEquals(HabitEntry(start, 12, note = "Rain"), habits.find("walk")!!.entries.values.single())
        val later = start.plusDays(3)
        habits.save(walk, HabitSchedule(later, ScheduleKind.TIMES_PER_WEEK, timesPerWeek = 1), later)
        assertEquals(2, habits.find("walk")!!.schedules.size)
        assertEquals(true, habits.find("walk")!!.isDueOn(start.plusDays(1)))

        dailyTask()
        val saved = BackupCodec.decode(BackupCodec.encode(backups.createBackup()))
        habits.setDeleted("walk", true)
        backups.restore(saved)
        assertEquals(saved, backups.createBackup().copy(exportedAt = saved.exportedAt))
    }
}
