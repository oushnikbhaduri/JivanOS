package com.oushnikbhaduri.jivanos.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.ReflectionRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Uses a plain Application, so the app's own scheduler does not take part. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ReminderSchedulerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(app, JivanDatabase::class.java).build()
    private var time = 1_000_000L
    private val calendar = CalendarRepository(database.calendarDao()) { time }
    private val scheduler =
        ReminderScheduler(app, Notifier(app), calendar, TaskRepository(database.taskDao()) { time }, HabitRepository(database.habitDao()), ReflectionRepository(database.reflectionDao())) { time }
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val nextAlarm get() = shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm
    private val start = 10_000_000L

    @Before
    fun allow() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @After
    fun close() = database.close()

    private fun saveEvent(at: Long = start) = runBlocking {
        val event = CalendarEvent("e", "Class", false, startAt = at, endAt = at + 1, zone = "UTC")
        calendar.saveEvent(event, setOf(ReminderTime(minutesBefore = 0)))
        scheduler.check()
    }

    @Test
    fun `an alarm is set shown once and then cleared`() = runBlocking {
        saveEvent()
        assertEquals(start, nextAlarm!!.triggerAtMs)
        assertEquals(0, notifications.size())
        time = start
        scheduler.check()
        assertEquals(1, notifications.size())
        assertNull(nextAlarm)
        app.getSystemService(NotificationManager::class.java).cancelAll()
        scheduler.check()
        assertEquals(0, notifications.size())
    }

    @Test
    fun `moving or deleting the event moves or removes the alarm`() = runBlocking {
        saveEvent()
        saveEvent(at = start * 2)
        assertEquals(start * 2, nextAlarm!!.triggerAtMs)
        calendar.setEventDeleted("e", true)
        scheduler.check()
        assertNull(nextAlarm)
    }

    @Test
    fun `without permission nothing is shown and nothing fails`() = runBlocking {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        saveEvent()
        time = start
        scheduler.check()
        assertEquals(0, notifications.size())
    }

    @Test
    fun `the title is hidden in the lock screen version`() = runBlocking {
        saveEvent()
        time = start
        scheduler.check()
        val hidden = notifications.allNotifications.single().publicVersion
        assertEquals("JivanOS reminder", hidden.extras.getString("android.title"))
    }
}
