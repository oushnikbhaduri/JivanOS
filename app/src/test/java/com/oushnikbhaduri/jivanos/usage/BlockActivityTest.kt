package com.oushnikbhaduri.jivanos.usage

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.JivanApplication
import com.oushnikbhaduri.jivanos.domain.BlockReason
import com.oushnikbhaduri.jivanos.ui.usage.WAIT_SECONDS
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class BlockActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<JivanApplication>()

    @Test
    fun `the screen closes when focus ends`() {
        app.container.blocker.setEnabled(true)
        runBlocking { app.container.focus.start(25, 5, null, null) }
        ActivityScenario.launch<BlockActivity>(BlockActivity.intent(app, "chat", BlockReason.FOCUS)).use { scenario ->
            lateinit var activity: BlockActivity
            scenario.onActivity { activity = it }
            ShadowLooper.idleMainLooper()
            assertEquals(false, activity.isFinishing)
            runBlocking { app.container.focus.cancel() }
            compose.waitUntil(10_000) {
                ShadowLooper.idleMainLooper()
                activity.isFinishing
            }
        }
    }

    @Test
    fun `the wait comes before opening anyway and the choice is recorded`() {
        app.container.blocker.setEnabled(true)
        runBlocking { app.container.focus.start(25, 5, null, null) }
        ActivityScenario.launch<BlockActivity>(BlockActivity.intent(app, "chat", BlockReason.FOCUS)).use { scenario ->
            lateinit var activity: BlockActivity
            scenario.onActivity { activity = it }
            compose.mainClock.autoAdvance = false
            compose.onNodeWithText("Open anyway in $WAIT_SECONDS s").assertIsNotEnabled()
            save("30-block")
            compose.mainClock.advanceTimeBy(WAIT_SECONDS * 1_000L + 500)
            compose.onNodeWithText("Open for 5 minutes").performClick()
            compose.mainClock.autoAdvance = true
            compose.waitUntil(10_000) {
                runBlocking { app.container.blocks.observeOverrides().first() }.isNotEmpty()
            }
            compose.waitUntil(10_000) {
                ShadowLooper.idleMainLooper()
                activity.isFinishing
            }
        }
    }

    @Test
    fun `blocking can be turned off at once`() {
        app.container.blocker.setEnabled(true)
        ActivityScenario.launch<BlockActivity>(BlockActivity.intent(app, "chat", BlockReason.LIMIT)).use {
            compose.mainClock.autoAdvance = false
            compose.onNodeWithText("Turn off app blocking").performClick()
            assertEquals(false, app.container.blocker.enabled.value)
        }
    }

    private fun save(name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
