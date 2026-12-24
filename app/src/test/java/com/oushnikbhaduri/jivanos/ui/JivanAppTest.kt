package com.oushnikbhaduri.jivanos.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.JivanApplication
import com.oushnikbhaduri.jivanos.MainActivity
import com.oushnikbhaduri.jivanos.data.BackupCodec
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.ui.backup.BackupViewModel
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Drives the real app and database. Also saves the screens as pictures for review. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class JivanAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val container get() = (compose.activity.application as JivanApplication).container
    private val today = LocalDate.now()

    private fun waitForText(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForNoText(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty()
    }

    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(10_000) {
        compose.waitForIdle() // Lets work queued on the main thread run.
        condition()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val file = File("build/screenshots/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun addSampleTasks() = runBlocking {
        val now = System.currentTimeMillis()
        fun task(title: String, priority: Priority = Priority.NORMAL, due: LocalDate? = null) =
            Task(title, title, priority = priority, dueDate = due, createdAt = now)
        listOf(
            task("Finish statistics problem set", Priority.URGENT, today).copy(
                estimateMinutes = 60, category = "College", tags = listOf("exam"),
                subtasks = listOf(Subtask("1", "Revise formulas", true), Subtask("2", "Solve questions 1 to 10")),
            ),
            task("Return library books", due = today.minusDays(1)),
            task("Review lecture notes", Priority.HIGH, today).copy(estimateMinutes = 30),
            task("Prepare project outline", due = today.plusDays(1)),
            task("Read one new article"),
            task("Water the plants", Priority.LOW, today).copy(completedAt = now),
        ).forEach { container.tasks.save(it) }
    }

    @Test
    fun `quick capture then complete then undo`() {
        waitForText("Nothing planned for today")
        compose.onNodeWithContentDescription("New task").performClick()
        waitForText("What needs doing?")
        compose.onNodeWithText("Add task").assertIsNotEnabled()
        compose.onNodeWithText("What needs doing?").performTextInput("Call home")
        compose.onNodeWithText("Tomorrow").assertIsDisplayed()
        compose.onNodeWithText("No date").assertIsDisplayed()
        compose.onNodeWithText("Add details").performClick()
        waitForText("Estimate in minutes")
        assertEquals("Call home", runBlocking { container.tasks.createBackup() }.tasks.single().title)
        compose.onNodeWithContentDescription("Back").performClick()

        compose.onNodeWithText("Karya").performClick()
        compose.onNodeWithText("Inbox 1").performClick()
        compose.onNodeWithContentDescription("Call home done").performClick()
        waitForText("Task completed")
        waitForText("Inbox is clear")
        compose.onNodeWithText("Undo").performClick()
        waitForText("Call home")
        assertNull(runBlocking { container.tasks.createBackup() }.tasks.single().completedAt)
    }

    @Test
    fun `editing checks dates and saves a waiting subtask`() {
        val task = runBlocking { container.tasks.capture("Essay", today) }
        waitForText("Essay")
        compose.onNodeWithText("Essay").performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithText("Essay").performTextClearance()
        waitForText("Give the task a title.")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Title").performTextInput("History essay")
        compose.onNodeWithText("New subtask").performScrollTo().performTextInput("Find sources")
        compose.onNodeWithText("Save").performClick()
        waitForText("Today's tasks")
        val saved = runBlocking { container.tasks.find(task.id)!! }
        assertEquals("History essay", saved.title)
        assertEquals(listOf("Find sources"), saved.subtasks.map { it.title })
    }

    @Test
    fun `leaving with changes asks first`() {
        runBlocking { container.tasks.capture("Essay", today) }
        waitForText("Essay")
        compose.onNodeWithText("Essay").performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithText("Notes").performTextInput("Draft")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Discard changes?").assertIsDisplayed()
        compose.onNodeWithText("Keep editing").performClick()
        compose.onNodeWithText("Draft").assertIsDisplayed()
    }

    @Test
    fun `deleting from the editor can be undone`() {
        runBlocking { container.tasks.capture("Essay", today) }
        waitForText("Essay")
        compose.onNodeWithText("Essay").performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithContentDescription("Delete").performClick()
        waitForText("Task deleted")
        waitForNoText("Essay")
        compose.onNodeWithText("Undo").performClick()
        waitForText("Essay")
    }

    @Test
    fun `a backup file is saved, checked and restored`() {
        runBlocking { container.tasks.capture("Precious", today) }
        val files = compose.activity.contentResolver
        val viewModel = BackupViewModel(container.tasks, container.messenger, files)
        val file = File(compose.activity.cacheDir, "backup.json").apply { writeText("old text ".repeat(1_000)) }
        val uri = Uri.fromFile(file)

        compose.runOnUiThread { viewModel.export(uri) }
        waitFor { viewModel.state.value.message != null }
        assertEquals("Backup saved and checked: 1 tasks.", viewModel.state.value.message)
        assertEquals("Precious", BackupCodec.decode(file.readText()).tasks.single().title)

        runBlocking { container.tasks.createBackup().tasks.forEach { container.tasks.setDeleted(it.id, true) } }
        compose.runOnUiThread { viewModel.open(uri) }
        waitFor { viewModel.state.value.pending != null }
        compose.runOnUiThread { viewModel.confirmRestore() }
        waitFor { viewModel.state.value.message != null }
        waitForText("Precious")

        file.writeText("not a backup")
        compose.runOnUiThread { viewModel.open(uri) }
        waitFor { viewModel.state.value.message?.contains("not a readable") == true }
        assertNotNull(runBlocking { container.tasks.createBackup() }.tasks.single { it.title == "Precious" })
    }

    @Test
    fun `the app has no internet permission`() {
        val context = compose.activity
        assertEquals(PackageManager.PERMISSION_DENIED, context.checkSelfPermission(Manifest.permission.INTERNET))
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertTrue(requested.toList().toString(), requested.none { it.startsWith("android.permission.") })
    }

    @Test
    fun `screens for review`() {
        addSampleTasks()
        waitForText("Finish statistics problem set")
        screenshot("1-home")
        compose.onNodeWithText("Karya").performClick()
        waitForText("Your tasks")
        screenshot("2-karya")
        compose.onNodeWithText("Finish statistics problem set").performClick()
        waitForText("Estimate in minutes")
        screenshot("3-task")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Home").performClick()
        compose.onNodeWithContentDescription("Backup and restore").performClick()
        waitForText("Save a backup")
        screenshot("4-backup")
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.5f)
    fun `small screen with large text`() {
        addSampleTasks()
        waitForText("Return library books")
        screenshot("5-small-large-text")
    }
}
