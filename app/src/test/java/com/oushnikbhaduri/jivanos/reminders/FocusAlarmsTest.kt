package com.oushnikbhaduri.jivanos.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class FocusAlarmsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(app, JivanDatabase::class.java).build()
    private val minute = 60_000L
    private var time = 1_000 * minute
    private var boot = 0L
    private val focus = FocusRepository(database.focusDao()) { time }
    private val alarms = FocusAlarms(app, Notifier(app), focus, { time }, { boot })
    private val nextAlarm get() = shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm
    private val lastTitle
        get() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.lastOrNull()
            ?.extras?.getString("android.title")

    @After
    fun close() = database.close()

    @Test
    fun `focus and break both end with a notification`() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        focus.start(25, 5, null, null)
        alarms.check()
        assertEquals(1_025 * minute, nextAlarm!!.triggerAtMs)
        time = 1_025 * minute
        alarms.check()
        assertEquals("Focus session finished", lastTitle)
        assertEquals(1_030 * minute, nextAlarm!!.triggerAtMs)
        time = 1_030 * minute
        alarms.check()
        assertEquals("Break finished", lastTitle)
        assertNull(nextAlarm)
    }

    @Test
    fun `only a real clock change marks the session`() = runBlocking {
        focus.start(25, 5, null, null)
        alarms.check()
        time += 2_000
        alarms.clockWasSet()
        assertEquals(false, focus.observeSessions().first().single().clockChanged)
        time += 10 * minute
        boot += minute
        alarms.clockWasSet()
        assertEquals(true, focus.observeSessions().first().single().clockChanged)
    }
}
