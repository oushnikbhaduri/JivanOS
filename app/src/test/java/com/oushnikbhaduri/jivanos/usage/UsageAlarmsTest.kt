package com.oushnikbhaduri.jivanos.usage

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.data.BackupCodec
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.data.UsageSource
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.UsageEvent
import com.oushnikbhaduri.jivanos.domain.UsageEventType
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.reminders.Notifier
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class UsageAlarmsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(app, JivanDatabase::class.java).build()
    private val zone = ZoneId.of("Asia/Kolkata")
    private val day = LocalDate.of(2026, 12, 24)
    private val minute = 60_000L
    private var time = day.atTime(12, 0).toMillis(zone)
    private var access = true
    private val events = mutableListOf<UsageEvent>()

    private val source = object : UsageSource {
        override fun hasAccess() = access
        override fun events(from: Long, until: Long): List<UsageEvent> {
            check(access) { "Read without access" }
            return events.filter { it.at in from until until }
        }
        override fun nameOf(app: String) = app.uppercase()
        override fun ignoredApps() = setOf("launcher")
    }
    private val usage = UsageRepository(database.usageDao(), source, { time }) { zone }
    private val alarms = UsageAlarms(app, Notifier(app), usage) { day }
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val nextAlarm get() = shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm

    private fun use(name: String, onDay: LocalDate, hour: Int, minutes: Int) {
        val start = onDay.atTime(hour, 0).toMillis(zone)
        events += UsageEvent(name, UsageEventType.OPENED, start)
        events += UsageEvent(name, UsageEventType.LEFT, start + minutes * minute)
    }

    @Before
    fun allow() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @After
    fun close() = database.close()

    @Test
    fun `days are saved and the first one is marked as partial`() = runBlocking {
        use("chat", day.minusDays(2), 9, 30)
        use("chat", day.minusDays(1), 9, 40)
        use("chat", day, 9, 10)
        use("launcher", day, 10, 50)
        usage.refresh()
        val saved = usage.observeUsage().first().sortedBy { it.day }
        assertEquals(listOf(30 * minute, 40 * minute, 10 * minute), saved.map { it.millis })
        assertEquals(listOf(false, true, false), saved.map { it.complete })
        assertEquals(40 * minute, usage.yesterdayByNow())

        // Once Android has forgotten the details, the finished day stays as it was.
        events.removeAll { it.at < day.atStartOfDay().toMillis(zone) }
        usage.refresh()
        assertEquals(40 * minute, usage.observeUsage().first().single { it.complete }.millis)
    }

    @Test
    fun `each point warns once a day`() = runBlocking {
        usage.setLimit("chat", AppLimit("chat", 60, 45))
        use("chat", day, 9, 50)
        alarms.check()
        alarms.check()
        assertEquals(1, notifications.size())
        assertNotNull(nextAlarm)
        app.getSystemService(NotificationManager::class.java).cancelAll()
        use("chat", day, 11, 20)
        alarms.check()
        alarms.check()
        assertEquals("CHAT", notifications.allNotifications.single().extras.getString("android.title"))
        usage.setLimit("chat", null)
        alarms.check()
        assertNull(nextAlarm)
    }

    @Test
    fun `without access nothing is read and history stays`() = runBlocking {
        use("chat", day, 9, 50)
        usage.setLimit("chat", AppLimit("chat", 30, 20))
        usage.refresh()
        access = false
        alarms.check()
        usage.refresh()
        assertNull(usage.yesterdayByNow())
        assertEquals(0, notifications.size())
        assertEquals(1, usage.observeUsage().first().size)
    }

    @Test
    fun `screen time can be left out of a backup`() = runBlocking {
        use("chat", day, 9, 50)
        usage.refresh()
        usage.setLimit("chat", AppLimit("chat", 30, 20))
        val backups = BackupRepository(database.backupDao()) { time }
        assertEquals(1, BackupCodec.decode(BackupCodec.encode(backups.createBackup())).dailyUsage.size)
        val without = backups.createBackup(withUsage = false)
        assertEquals(0 to 1, without.dailyUsage.size to without.appLimits.size)
    }
}
