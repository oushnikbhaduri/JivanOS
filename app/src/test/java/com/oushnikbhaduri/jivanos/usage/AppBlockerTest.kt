package com.oushnikbhaduri.jivanos.usage

import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.data.BlockRepository
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.data.UsageSource
import com.oushnikbhaduri.jivanos.domain.AppBlock
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.BlockReason
import com.oushnikbhaduri.jivanos.domain.UsageEvent
import com.oushnikbhaduri.jivanos.domain.UsageEventType
import com.oushnikbhaduri.jivanos.domain.timePerApp
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class AppBlockerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val database = Room.inMemoryDatabaseBuilder(app, JivanDatabase::class.java).build()
    private val minute = 60_000L
    private val midnight = 20_000L * 24 * 60 * minute
    private var time = midnight + 600 * minute
    private var access = true
    private var overlay = true
    private var events = listOf<UsageEvent>()

    private val source = object : UsageSource {
        override fun hasAccess() = access
        override fun events(from: Long, until: Long) = events.filter { it.at in from until until }
        override fun nameOf(app: String) = app
        override fun ignoredApps() = emptySet<String>()
    }
    private val blocks = BlockRepository(database.blockDao()) { time }
    private val focus = FocusRepository(database.focusDao()) { time }
    private val usage = UsageRepository(database.usageDao(), source, { time }) { ZoneOffset.UTC }
    private fun blocker() = AppBlocker(app, blocks, usage, focus, { setOf("phone") }, { overlay }) { time }

    @After
    fun close() = database.close()

    @Test
    fun `nothing happens until it is turned on and removing an access stops it`() = runBlocking {
        val blocker = blocker()
        blocks.save(AppBlock("chat", duringFocus = true, afterLimit = false))
        focus.start(25, 5, null, null)
        assertEquals(false, blocker.enabled.value)
        assertEquals(false to null, blocker.isNeeded() to blocker.reasonToBlock("chat"))
        blocker.setEnabled(true)
        assertEquals(true to BlockReason.FOCUS, blocker.isNeeded() to blocker.reasonToBlock("chat"))
        assertEquals(null, blocker.reasonToBlock("other"))
        overlay = false
        assertEquals(false to null, blocker.isNeeded() to blocker.reasonToBlock("chat"))
        overlay = true
        access = false
        assertEquals(false to null, blocker.isNeeded() to blocker.reasonToBlock("chat"))
    }

    @Test
    fun `focus blocking ends with the session even after a restart`() = runBlocking {
        blocks.save(AppBlock("chat", duringFocus = true, afterLimit = false))
        blocker().setEnabled(true)
        focus.start(25, 5, null, null)
        assertEquals(true, blocker().isNeeded())
        time += 25 * minute
        // Nothing closed the session, as if the phone had been off.
        assertEquals(false to null, blocker().isNeeded() to blocker().reasonToBlock("chat"))
    }

    @Test
    fun `an essential app always opens`() = runBlocking {
        val blocker = blocker()
        blocker.setEnabled(true)
        blocks.save(AppBlock("phone", duringFocus = true, afterLimit = false))
        focus.start(25, 5, null, null)
        assertEquals(null, blocker.reasonToBlock("phone"))
        val real = EssentialApps(app).ids()
        assertTrue(real.containsAll(listOf(app.packageName, "com.android.settings", "com.samsung.android.dialer")))
    }

    @Test
    fun `a limit blocks after the chosen time and opening anyway lasts five minutes`() = runBlocking {
        val blocker = blocker()
        blocker.setEnabled(true)
        blocks.save(AppBlock("chat", duringFocus = false, afterLimit = true))
        assertEquals(false, blocker.isNeeded())
        usage.setLimit("chat", AppLimit("chat", 30, 20))
        assertEquals(true, blocker.isNeeded())
        events = listOf(UsageEvent("chat", UsageEventType.OPENED, time - 29 * minute))
        assertEquals(null, blocker.reasonToBlock("chat"))
        time += minute
        assertEquals(BlockReason.LIMIT, blocker.reasonToBlock("chat"))

        blocker.allowForNow("chat", BlockReason.LIMIT)
        assertEquals(null, blocker.reasonToBlock("chat"))
        assertEquals(listOf("chat"), blocks.observeOverrides().first().map { it.app })
        time += 5 * minute
        assertEquals(BlockReason.LIMIT, blocker.reasonToBlock("chat"))
    }

    @Test
    fun `a rule that never applies is removed`() = runBlocking {
        blocks.save(AppBlock("chat", duringFocus = true, afterLimit = false))
        blocks.save(AppBlock("chat", duringFocus = false, afterLimit = false))
        assertEquals(emptyList<AppBlock>(), blocks.observeBlocks().first())
    }

    /** Android pauses the first screen, resumes the second, and only then stops the first. */
    @Test
    fun `moving between screens of one app keeps counting`() {
        val manager = shadowOf(app.getSystemService(UsageStatsManager::class.java))
        manager.addEvent("chat", 1_000, UsageEvents.Event.ACTIVITY_RESUMED)
        manager.addEvent("chat", 5_000, UsageEvents.Event.ACTIVITY_PAUSED)
        manager.addEvent("chat", 5_001, UsageEvents.Event.ACTIVITY_RESUMED)
        manager.addEvent("chat", 5_500, UsageEvents.Event.ACTIVITY_STOPPED)
        val used = AndroidUsageSource(app).events(0, 10_000).timePerApp(0, 10_000).getValue("chat")
        assertEquals(8_999L, used)
    }
}
