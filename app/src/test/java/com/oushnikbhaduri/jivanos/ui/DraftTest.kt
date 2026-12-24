package com.oushnikbhaduri.jivanos.ui

import android.app.Application
import android.os.Parcel
import androidx.core.os.bundleOf
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.Frequency
import com.oushnikbhaduri.jivanos.domain.Goal
import com.oushnikbhaduri.jivanos.domain.GoalLink
import com.oushnikbhaduri.jivanos.domain.LinkType
import com.oushnikbhaduri.jivanos.domain.Milestone
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.ui.calendar.PlanDraft
import com.oushnikbhaduri.jivanos.ui.habits.HabitDraft
import com.oushnikbhaduri.jivanos.ui.tasks.TaskDraft
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorViewModel
import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DraftTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    /** What Android does with saved state when it closes an app in the background. */
    private fun Serializable.throughParcel(): Any? {
        val parcel = Parcel.obtain()
        try {
            parcel.writeBundle(bundleOf("draft" to this))
            parcel.setDataPosition(0)
            @Suppress("DEPRECATION")
            return parcel.readBundle(javaClass.classLoader)!!.getSerializable("draft")
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun `every draft can be saved by Android`() {
        val day = LocalDate.of(2026, 12, 24)
        val rule = Recurrence(day, Frequency.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY))
        listOf(
            TaskDraft("Essay", dueDate = day, subtasks = listOf(Subtask("s", "Step")), reminderTime = LocalTime.NOON, recurrence = rule),
            PlanDraft("Class", start = day.atTime(9, 0), end = day.atTime(10, 0), minutesBefore = setOf(5), recurrence = rule),
            HabitDraft("Read", weekdays = setOf(DayOfWeek.FRIDAY)),
            Goal("g", "Pass", milestones = listOf(Milestone("m", "One", day)), links = listOf(GoalLink(LinkType.TASK, "t"))),
        ).forEach { assertEquals(it, it.throughParcel()) }
    }

    @Test
    fun `an editor opened again shows the unsaved words`() {
        val database = Room.inMemoryDatabaseBuilder(app, JivanDatabase::class.java).build()
        val tasks = TaskRepository(database.taskDao())
        val task = runBlocking { tasks.capture("Essay") }
        val saved = SavedStateHandle()
        fun open(): TaskEditorViewModel {
            val editor = TaskEditorViewModel(task.id, tasks, CalendarRepository(database.calendarDao()), Messenger(), saved)
            val end = System.currentTimeMillis() + 10_000
            while (editor.state.value.task == null && System.currentTimeMillis() < end) {
                shadowOf(app.mainLooper).idle()
                Thread.sleep(10)
            }
            return editor
        }
        open().edit { it.copy(notes = "Half a sentence") }
        val again = open().state.value
        assertEquals("Half a sentence", again.draft.notes)
        assertEquals(true, again.hasChanges)
        database.close()
    }
}
