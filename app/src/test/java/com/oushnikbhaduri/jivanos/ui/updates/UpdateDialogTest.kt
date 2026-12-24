package com.oushnikbhaduri.jivanos.ui.updates

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.AppVersion
import com.oushnikbhaduri.jivanos.domain.Release
import com.oushnikbhaduri.jivanos.ui.theme.JivanTheme
import com.oushnikbhaduri.jivanos.updates.UpdateState
import com.oushnikbhaduri.jivanos.updates.UpdateStep
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class UpdateDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val notes = listOf("New in this version", "• Updates from inside the app", "• Clearer reminders")
    private val ready = UpdateState(true, true, available = Release(AppVersion(1, 4, 0), notes, "", 1, ""))

    @Test
    fun `the pop-up offers both choices and follows the update`() {
        var state by mutableStateOf(ready)
        val taps = mutableListOf<String>()
        compose.setContent {
            JivanTheme {
                UpdateDialog(state, { taps += "update" }, { taps += "later" }, { taps += "cancel" }, { taps += "allow" })
            }
        }
        compose.onNodeWithText("JivanOS 1.4.0 is ready").assertIsDisplayed()
        save("32-update")
        compose.onNodeWithText("Later").performClick()
        compose.onNodeWithText("Update now").performClick()
        state = ready.copy(needsPermission = true)
        compose.onNodeWithText("Open Android settings").performClick()
        save("33-update-permission")
        state = ready.copy(step = UpdateStep.DOWNLOADING, percent = 45)
        compose.onNodeWithText("Downloading, 45%").assertIsDisplayed()
        save("34-update-download")
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Later").assertDoesNotExist()
        assertEquals(listOf("later", "update", "allow", "cancel"), taps)
    }

    private fun save(name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use {
            compose.onNode(isDialog()).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
