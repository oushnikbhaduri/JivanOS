package com.oushnikbhaduri.jivanos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.focusedMillis
import com.oushnikbhaduri.jivanos.domain.isOnBreak
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FocusRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JivanDatabase::class.java).build()
    private var time = 0L
    private val minute = 60_000L
    private val focus = FocusRepository(database.focusDao()) { time }
    private suspend fun latest() = focus.observeSessions().first().first()

    @After
    fun close() = database.close()

    @Test
    fun `a new repository continues a saved session and ends it at the planned moment`() = runBlocking {
        focus.start(25, 5, "task", null)
        assertEquals(false, focus.start(25, 5, null, null))
        time = 10 * minute
        focus.pause()
        time = 20 * minute
        focus.resume()

        // As after the app was closed or the phone restarted.
        val reopened = FocusRepository(database.focusDao()) { time }
        time = 34 * minute
        assertNull(reopened.settle())
        time = 36 * minute
        val ended = reopened.settle()!!
        assertEquals(35 * minute, ended.endedAt)
        assertEquals(25 * minute, latest().focusedMillis(time))
        assertEquals(true, latest().isOnBreak(time))
        assertEquals(false, latest().isOnBreak(40 * minute))
    }

    @Test
    fun `a session that ended while the phone was off waits for an answer`() = runBlocking {
        focus.start(25, 5, null, null)
        time = 300 * minute
        assertEquals(true, focus.settle()!!.needsReview)
        assertEquals(false, latest().isOnBreak(time))
        focus.review(latest().id, keep = false)
        assertEquals(0L, latest().focusedMillis(time))
        assertEquals(false, latest().needsReview)
    }

    @Test
    fun `finishing early keeps the time and cancelling does not`() = runBlocking {
        focus.start(25, 5, null, null)
        time = 7 * minute
        focus.interrupted("Phone call")
        focus.finish()
        assertEquals(7 * minute, latest().focusedMillis(time))
        assertEquals("Phone call", latest().events.single().note)
        time = 8 * minute
        focus.start(null, 0, null, null)
        time = 20 * minute
        focus.cancel()
        assertEquals(0L, latest().focusedMillis(time))
    }

    @Test
    fun `deleting a project keeps its tasks and everything is backed up`() = runBlocking {
        val tasks = TaskRepository(database.taskDao()) { time++ }
        val projects = ProjectRepository(database.projectDao()) { time++ }
        val backups = BackupRepository(database.backupDao())
        projects.save(Project("p", "Thesis"))
        val task = tasks.capture("Outline", projectId = "p")
        projects.setDeleted("p", true)
        assertEquals(0, projects.observeProjects().first().size)
        assertEquals("p", tasks.find(task.id)!!.projectId)
        projects.setDeleted("p", false)
        assertEquals("Thesis", projects.observeProjects().first().single().name)

        focus.start(25, 5, task.id, "p")
        focus.pause()
        val saved = BackupCodec.decode(BackupCodec.encode(backups.createBackup()))
        focus.cancel()
        backups.restore(saved)
        assertEquals(saved, backups.createBackup().copy(exportedAt = saved.exportedAt))
    }
}
