package com.oushnikbhaduri.jivanos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.Frequency
import com.oushnikbhaduri.jivanos.domain.Goal
import com.oushnikbhaduri.jivanos.domain.GoalLink
import com.oushnikbhaduri.jivanos.domain.LinkType
import com.oushnikbhaduri.jivanos.domain.Milestone
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.focusedMillis
import com.oushnikbhaduri.jivanos.domain.linkedTo
import com.oushnikbhaduri.jivanos.domain.progress
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoalRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
    private var time = 1_000L
    private val goals = GoalRepository(database.goalDao()) { time++ }
    private val day = LocalDate.of(2026, 12, 24)
    private fun link(type: LinkType, id: String, milestone: String? = null) = GoalLink(type, id, milestone)
    private suspend fun stored() = goals.observeGoals().first().single()

    @After
    fun close() = database.close()

    @Test
    fun `progress always states what it counts`() {
        val goal = Goal("g", "Pass")
        val tasks = listOf(
            Task("a", "A", completedAt = 1), Task("b", "B", projectId = "p"), Task("c", "C"),
            Task("r", "R", recurrence = Recurrence(day, Frequency.DAILY), occurrenceDay = day),
        )
        assertEquals("Add milestones or link tasks to see progress", goal.progress(tasks).text)
        val linked = goal.copy(
            links = listOf(
                link(LinkType.TASK, "a"), link(LinkType.PROJECT, "p"), link(LinkType.TASK, "b"),
                link(LinkType.TASK, "r"), link(LinkType.TASK, "deleted"), link(LinkType.HABIT, "h"),
            ),
        )
        assertEquals("1 of 2 linked tasks", linked.progress(tasks).text)
        val planned = linked.copy(milestones = listOf(Milestone("1", "One", doneAt = 1), Milestone("2", "Two"), Milestone("3", "Three")))
        assertEquals("1 of 3 milestones", planned.progress(tasks).text)
        val sessions = listOf(
            FocusSession("x", "b", "p", 1, startedAt = 0, endedAt = 60_000),
            FocusSession("y", "c", null, 1, startedAt = 0, endedAt = 60_000),
        )
        assertEquals(60_000L, linked.focusedMillis(sessions, tasks, 60_000))
    }

    @Test
    fun `milestones and links are kept moved and restored`() = runBlocking {
        val goal = Goal("g", "Pass", targetDate = day, milestones = listOf(Milestone("1", "One", day), Milestone("2", "Two")))
        goals.save(goal)
        goals.setLink("g", link(LinkType.TASK, "t"), true)
        goals.setLink("g", link(LinkType.TASK, "t", "1"), true)
        assertEquals(listOf(link(LinkType.TASK, "t", "1")), stored().links)
        goals.save(goal.copy(milestones = goal.milestones.drop(1)))
        assertEquals(listOf("2"), stored().milestones.map { it.id })
        assertEquals(listOf(link(LinkType.TASK, "t")), stored().links)

        goals.setDeleted("g", true)
        assertEquals(emptyList<Goal>(), goals.observeGoals().first())
        goals.setDeleted("g", false)
        assertEquals(1, goals.observeGoals().first().linkedTo(LinkType.TASK, "t").size)

        val backups = BackupRepository(database.backupDao())
        val saved = BackupCodec.decode(BackupCodec.encode(backups.createBackup()))
        goals.setLink("g", link(LinkType.TASK, "t"), false)
        backups.restore(saved)
        assertEquals(saved, backups.createBackup().copy(exportedAt = saved.exportedAt))
    }

    @Test
    fun `deleting a goal leaves its task unchanged`() = runBlocking {
        val tasks = TaskRepository(database.taskDao()) { time++ }
        val task = tasks.capture("Essay")
        goals.save(Goal("g", "Pass"))
        goals.setLink("g", link(LinkType.TASK, task.id), true)
        val before = tasks.find(task.id)
        goals.setDeleted("g", true)
        assertEquals(before, tasks.find(task.id))
    }
}
