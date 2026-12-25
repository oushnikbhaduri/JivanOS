package com.oushnikbhaduri.jivanos.ui

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.JivanApplication
import com.oushnikbhaduri.jivanos.MainActivity
import com.oushnikbhaduri.jivanos.backup.AutoBackup
import com.oushnikbhaduri.jivanos.backup.MemoryVault
import com.oushnikbhaduri.jivanos.data.DailyUsageEntity
import com.oushnikbhaduri.jivanos.data.NightEntity
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.Feeling
import com.oushnikbhaduri.jivanos.domain.Frequency
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitEntry
import com.oushnikbhaduri.jivanos.domain.HabitSchedule
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.ScheduleKind
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.backup.BackupViewModel
import com.oushnikbhaduri.jivanos.ui.theme.ColorMode
import com.oushnikbhaduri.jivanos.ui.theme.LookSettings
import com.oushnikbhaduri.jivanos.ui.theme.Palettes
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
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

    private fun scrollHomeTo(text: String) {
        waitFor { compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().size == 1 }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
    }

    /** Opens a page from the left menu. */
    private fun menu(item: String) {
        compose.onNodeWithContentDescription("Menu").performClick()
        val entry = hasText(item) and hasClickAction() and hasAnyAncestor(hasTestTag("menu"))
        waitFor { compose.onAllNodes(entry).fetchSemanticsNodes().isNotEmpty() }
        // Settings always stays in view below the list.
        if (item != "Settings") compose.onNode(entry).performScrollTo()
        compose.onNode(entry).performClick()
        waitFor { compose.onAllNodes(hasTestTag("menu")).fetchSemanticsNodes().isEmpty() }
    }

    private fun look(change: (LookSettings) -> LookSettings) =
        compose.runOnUiThread { container.look.set(change(container.look.settings.value)) }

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
        assertEquals("Call home", runBlocking { container.backups.createBackup() }.tasks.single().title)
        compose.onNodeWithContentDescription("Back").performClick()

        compose.onNodeWithText("Karya").performClick()
        compose.onNodeWithText("Inbox 1").performClick()
        compose.onNodeWithContentDescription("Call home done").performClick()
        waitForText("Task completed")
        waitForText("Inbox is clear")
        compose.onNodeWithText("Undo").performClick()
        waitForText("Call home")
        assertNull(runBlocking { container.backups.createBackup() }.tasks.single().completedAt)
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
    fun `an encrypted backup is saved checked and restored`() {
        runBlocking { container.tasks.capture("Precious", today) }
        val vault = MemoryVault()
        fun screen() = BackupViewModel(
            container.backups, container.messenger, compose.activity.contentResolver, vault,
            AutoBackup(compose.activity, container.backups, vault, container.notifier) { error("No folder") }, {},
        )
        val first = screen()
        val file = File(compose.activity.cacheDir, "backup.json").apply { writeText("old text ".repeat(1_000)) }
        val uri = Uri.fromFile(file)

        compose.runOnUiThread { first.export(uri) }
        waitFor { first.state.value.message == "Set a backup password first." }
        compose.runOnUiThread { first.setPassword("correct horse") }
        waitFor { first.state.value.hasPassword && !first.state.value.busy }
        compose.runOnUiThread { first.export(uri) }
        waitFor { first.state.value.message?.startsWith("Backup saved and checked: 1 task") == true }
        assertEquals(false, "Precious" in file.readText())

        // As on another phone, where the password is not known yet.
        vault.set(null)
        val second = screen()
        runBlocking { container.backups.createBackup().tasks.forEach { container.tasks.setDeleted(it.id, true) } }
        compose.runOnUiThread { second.open(uri) }
        waitFor { second.state.value.needsPassword }
        compose.runOnUiThread { second.unlock("wrong password") }
        waitFor { second.state.value.message?.contains("password is wrong") == true }
        compose.runOnUiThread { second.unlock("correct horse") }
        waitFor { second.state.value.pending != null }
        compose.runOnUiThread { second.confirmRestore() }
        waitForText("Precious")

        file.writeText("not a backup")
        compose.runOnUiThread { second.open(uri) }
        waitFor { second.state.value.message?.contains("not a readable") == true }
        assertNotNull(runBlocking { container.backups.createBackup() }.tasks.single { it.title == "Precious" })
    }

    @Test
    fun `deleting everything needs the typed word and leaves nothing`() {
        addSampleTasks()
        addSampleHabits()
        menu("Backup and data")
        waitForText("Backup password")
        screenshot("4-backup")
        compose.onNodeWithText("Set password").performClick()
        compose.onNodeWithText("New password").performTextInput("correct horse")
        compose.onNodeWithText("New password again").performTextInput("correct house")
        waitForText("The two passwords differ.")
        compose.onNodeWithText("Save password").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete everything").performScrollTo().performClick()
        compose.onNodeWithText("Delete everything now").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Type DELETE to continue").performTextInput("DELETE")
        compose.onNodeWithText("Delete everything now").performScrollTo().performClick()
        waitForText("Everything was deleted")
        val left = runBlocking { container.backups.createBackup() }
        assertEquals(left.copy(tasks = emptyList(), subtasks = emptyList(), habits = emptyList(), profile = emptyList()), left)
        assertEquals(0, left.habitEntries.size + left.habitSchedules.size + left.routines.size)
    }

    private fun checkSpokenNames(screen: String) {
        compose.waitForIdle()
        compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { node ->
            val named = listOf(SemanticsProperties.Text, SemanticsProperties.ContentDescription, SemanticsProperties.EditableText)
                .any { it in node.config }
            assertTrue("$screen has a control without a name: ${node.config}", named)
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `every screen works at the smallest size with the largest text`() {
        addSampleTasks()
        addSampleEvents()
        addSampleHabits()
        waitForText("Make today intentional")
        checkSpokenNames("Home")
        screenshot("5-small-large-text")
        compose.onNodeWithText("Karya").performClick()
        checkSpokenNames("Karya")
        compose.onNodeWithText("Calendar").performClick()
        for (mode in listOf("Day", "Week", "Month", "Agenda")) {
            compose.onNodeWithText(mode).performClick()
            checkSpokenNames(mode)
        }
        compose.onNodeWithText("Habits").performClick()
        checkSpokenNames("Habits")
        compose.onNodeWithText("Home").performClick()
        compose.onNodeWithContentDescription("Insights").performClick()
        checkSpokenNames("Insights")
        screenshot("24-insights-large")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Menu").performClick()
        waitForText("Look after yourself")
        checkSpokenNames("the menu")
        compose.onNodeWithText("App blocking").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        for (page in MenuItem.entries.map { it.label } + "Settings") {
            menu(page)
            waitFor { compose.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().isNotEmpty() }
            checkSpokenNames(page)
            compose.onNodeWithContentDescription("Back").performClick()
        }
        compose.onNodeWithText("Karya").performClick()
        compose.onNodeWithText("Board").performClick()
        checkSpokenNames("Board")
    }

    @Test
    fun `a task moves through the board and back`() {
        val id = runBlocking { container.tasks.capture("Essay", today) }.id
        fun task() = runBlocking { container.tasks.find(id)!! }
        compose.onNodeWithText("Karya").performClick()
        compose.onNodeWithText("Board").performClick()
        compose.onNodeWithContentDescription("Start Essay").performScrollTo().performClick()
        waitFor { task().isDoing }
        compose.onNodeWithContentDescription("Finish Essay").performScrollTo().performClick()
        waitFor { task().isDone }
        compose.onNodeWithText("Undo").performClick()
        waitFor { task().isDoing }
        compose.onNodeWithContentDescription("Put Essay back").performScrollTo().performClick()
        waitFor { !task().isDoing }
    }

    @Test
    fun `a night is recorded with two taps`() {
        menu("Sleep")
        waitForText("No nights yet")
        compose.onNodeWithText("I'm going to bed").performClick()
        waitForText("In bed since")
        compose.onNodeWithText("I'm awake").performClick()
        waitForText("Last night")
        compose.onNodeWithText("Rested").performScrollTo().performClick()
        waitFor { runBlocking { container.backups.createBackup() }.nights.single().feeling == Feeling.RESTED }
    }

    @Test
    fun `a forgotten night asks for the right times`() {
        val bed = System.currentTimeMillis() - 20 * 3_600_000L
        val rows = listOf(NightEntity("n", bed, null, null, 1, 1, null))
        runBlocking { container.backups.restore(container.backups.createBackup().copy(nights = rows)) }
        menu("Sleep")
        waitForText("In bed since")
        compose.onNodeWithText("I'm awake").performClick()
        waitForText("Please check the times")
        assertNull(runBlocking { container.backups.createBackup() }.nights.single().upAt)
        screenshot("45-night")
        compose.onNodeWithContentDescription("Delete").performClick()
        waitForText("Night deleted")
    }

    @Test
    fun `the sleep page for review`() {
        val zone = ZoneId.systemDefault()
        val rows = listOf(0L to 7, 1L to 6, 2L to 8, 4L to 7, 5L to 7).map { (back, hours) ->
            val up = today.minusDays(back).atTime(0, 1).toMillis(zone) - if (back == 0L) 0 else -6 * 3_600_000L
            NightEntity("n$back", up - hours * 3_600_000L, up, Feeling.OKAY.takeIf { back == 1L }, 1, 1, null)
        }
        runBlocking { container.backups.restore(container.backups.createBackup().copy(nights = rows)) }
        menu("Sleep")
        waitForText("average of 5 recorded days")
        checkSpokenNames("Sleep")
        screenshot("46-sleep")
        compose.onNodeWithText("Nights").performScrollTo()
        screenshot("47-sleep-end")
    }

    @Test
    fun `a chosen theme colours the app`() {
        menu("Appearance")
        waitForText("Calm and grounded")
        screenshot("36-appearance")
        compose.onNodeWithText("Forest").performScrollTo().performClick()
        waitFor { container.look.settings.value.theme == "Forest" }
        compose.onNodeWithText("Dark").performScrollTo().performClick()
        waitFor { container.look.settings.value.mode == ColorMode.DARK }
        screenshot("37-appearance-dark")
        compose.onNodeWithText("Auto").performScrollTo().performClick()
        waitFor { container.look.settings.value.theme == Palettes.AUTO }
    }

    @Test
    fun `a name is kept and greets on Home`() {
        menu("Updates")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Menu").performClick()
        waitForText("View your profile")
        compose.onNodeWithText("View your profile").performClick()
        waitForText("So far")
        compose.onNodeWithText("Your name").performTextInput("Asha Roy")
        compose.onNodeWithText("Save name").performClick()
        waitFor { runBlocking { container.backups.createBackup() }.profile.any { it.name == "Asha Roy" } }
        screenshot("38-profile")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Asha Roy")
        compose.onNodeWithContentDescription("Menu").performClick()
        waitForText("View your profile")
        screenshot("39-menu")
    }

    @Test
    fun `everything still works with less animation`() {
        addSampleTasks()
        look { it.copy(lessMotion = true) }
        menu("Settings")
        waitForText("Daily rhythm")
        screenshot("40-settings")
        compose.onNodeWithText("Less animation").assertIsOn()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Return library books done").performClick()
        waitForText("Task completed")
        waitForNoText("Return library books")
        compose.onNodeWithText("Finish statistics problem set").performClick()
        waitForText("Estimate in minutes")
    }

    @Test
    fun `screens in other themes for review`() {
        addSampleTasks()
        addSampleHabits()
        runBlocking {
            container.profile.setName("Asha Roy")
            container.projects.save(Project("p", "Semester project"))
            container.tasks.save(container.tasks.find("Review lecture notes")!!.copy(projectId = "p", doingAt = 5))
        }
        look { it.copy(mode = ColorMode.DARK) }
        waitForText("Asha Roy")
        screenshot("41-home-dark")
        compose.onNodeWithText("Karya").performClick()
        compose.onNodeWithText("Board").performClick()
        look { it.copy(theme = "Indigo", mode = ColorMode.LIGHT) }
        screenshot("42-board-indigo")
        compose.onNodeWithText("Habits").performClick()
        look { it.copy(theme = "Mint") }
        waitForText("Evening walk")
        screenshot("43-habits-mint")
        compose.onNodeWithText("Home").performClick()
        look { it.copy(theme = "Plum") }
        scrollHomeTo("Areas")
        screenshot("44-home-end-plum")
    }

    @Test
    fun `week view for review`() {
        addSampleTasks()
        addSampleEvents()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithText("Week").performClick()
        waitForText("Statistics lab")
        screenshot("25-week")
    }

    @Test
    fun `planned time is moved by dragging and undone`() {
        addSampleTasks()
        addSampleEvents()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithText("Day").performClick()
        val block = hasContentDescription("Planned task: Finish statistics", substring = true)
        waitFor { compose.onAllNodes(block).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(block).performScrollTo()
        fun start() = runBlocking { container.calendar.findBlock("b")!!.startAt }
        val before = start()
        compose.onNode(block).performTouchInput {
            down(center)
            advanceEventTime(1_000)
            moveBy(Offset(0f, 64.dp.toPx() / 2))
            moveBy(Offset(0f, 64.dp.toPx() / 2))
            up()
        }
        waitForText("Planned for 1:00 PM to 2:00 PM")
        assertEquals(60 * 60_000L, start() - before)
        compose.onNodeWithText("Undo").performClick()
        waitFor { start() == before }
    }

    @Test
    fun `a suggestion is used only after a tap`() {
        addSampleTasks()
        val task = "Finish statistics problem set"
        val due = today.plusDays(9)
        runBlocking { container.tasks.save(container.tasks.find(task)!!.copy(dueDate = due, startDate = today.plusDays(1))) }
        compose.onNodeWithText("Karya").performClick()
        waitForText("Upcoming ")
        compose.onNodeWithText("Upcoming ", substring = true).performClick()
        waitForText(task)
        compose.onNodeWithText(task).performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithText("Plan time").performScrollTo().performClick()
        waitForText("Suggestions")
        assertEquals(0, runBlocking { container.calendar.observeBlocks().first() }.size)
        screenshot("26-suggestions")
        val slot = compose.onAllNodes(hasText("9:00 AM to 10:00 AM", substring = true) and hasClickAction())
        slot[1].performClick()
        compose.onNodeWithText("Save").performClick()
        waitFor { runBlocking { container.calendar.observeBlocks().first() }.size == 1 }
    }

    @Test
    fun `a day becomes a template that shows conflicts`() {
        addSampleTasks()
        addSampleEvents()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithContentDescription("Working hours and templates").performClick()
        compose.onNodeWithText("New template from the calendar").performClick()
        compose.onNodeWithText("Template name").performTextInput("College day")
        compose.onNodeWithText("Save template").performScrollTo().performClick()
        waitForText("Day · 4 items")
        compose.onNodeWithText("Use template").performClick()
        waitForText("Overlaps Mathematics class")
        screenshot("27-template")
        compose.onNodeWithText("Add all 4").performScrollTo().performClick()
        waitForText("4 events added")
        compose.onNodeWithText("Undo").performClick()
        waitFor { runBlocking { container.calendar.observeEvents().first() }.size == 4 }
        compose.onNodeWithText("Working hours").performScrollTo()
        screenshot("28-hours")
    }

    @Test
    fun `a task waits for another one`() {
        addSampleTasks()
        waitForText("Review lecture notes")
        compose.onNodeWithText("Review lecture notes").performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithText("Choose a task to finish first").performScrollTo().performClick()
        compose.onNodeWithText("Find a task").performTextInput("library")
        compose.onNodeWithText("Return library books").performScrollTo().performClick()
        screenshot("29-waits")
        compose.onNodeWithText("Save").performClick()
        waitForText("Waiting for Return library books")
    }

    @Test
    fun `app blocking stays off without access`() {
        compose.onNodeWithContentDescription("Insights").performClick()
        compose.onNodeWithText("Screen time").performClick()
        compose.onNodeWithText("App blocking").performScrollTo().performClick()
        waitForText("Usage access: not allowed")
        compose.onNode(hasText("Block chosen apps") and hasClickAction()).assertIsNotEnabled()
        screenshot("31-blocking")
        assertEquals(false, container.blocker.enabled.value)
    }

    @Test
    fun `a trial build explains why it cannot update`() {
        menu("Updates")
        compose.onNodeWithText("This is a trial build", substring = true).performScrollTo().assertExists()
        screenshot("35-updates")
    }

    @Test
    fun `the app asks only for approved permissions`() {
        val context = compose.activity
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        val expected = listOf("POST_NOTIFICATIONS", "RECEIVE_BOOT_COMPLETED", "USE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "PACKAGE_USAGE_STATS") +
            listOf("SYSTEM_ALERT_WINDOW", "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_SPECIAL_USE") +
            listOf("INTERNET", "REQUEST_INSTALL_PACKAGES", "UPDATE_PACKAGES_WITHOUT_USER_ACTION")
        val android = requested.filter { it.startsWith("android.permission.") }.map { it.substringAfterLast('.') }
        assertTrue(android.toString(), expected.containsAll(android))
    }

    private fun addSampleEvents() = runBlocking {
        val zone = ZoneId.systemDefault()
        fun at(hour: Int, minute: Int = 0) = today.atTime(hour, minute).toMillis(zone)
        fun event(title: String, from: Long, to: Long) =
            CalendarEvent(title, title, false, startAt = from, endAt = to, zone = zone.id, category = "College")
        container.calendar.saveEvent(event("Mathematics class", at(9), at(10)), emptySet())
        container.calendar.saveEvent(event("Statistics lab", at(11), at(13)), emptySet())
        container.calendar.saveEvent(event("Library visit", at(23), at(23, 59)), emptySet())
        val festival = CalendarEvent("f", "Winter festival", true, today, today.plusDays(1), zone = zone.id)
        container.calendar.saveEvent(festival, emptySet())
        val task = "Finish statistics problem set"
        container.calendar.saveBlock(TimeBlock("b", task, at(12), at(13), zone.id), emptySet())
    }

    @Test
    fun `an overlapping event is saved only after a warning`() {
        val zone = ZoneId.systemDefault()
        val day = today.plusDays(1)
        val busy = CalendarEvent(
            "busy", "Mathematics class", false,
            startAt = day.atTime(9, 30).toMillis(zone), endAt = day.atTime(10, 30).toMillis(zone), zone = zone.id,
        )
        runBlocking { container.calendar.saveEvent(busy, emptySet()) }
        compose.onNodeWithText("Calendar").performClick()
        waitForText("Mathematics class")
        compose.onNodeWithContentDescription("Next day").performClick()
        compose.onNodeWithContentDescription("New event").performClick()
        waitForText("Give the event a title.")
        compose.onNodeWithText("Title").performTextInput("Study group")
        compose.onNodeWithText("Save").performClick()
        waitForText("This time is already used")
        assertEquals(1, runBlocking { container.backups.createBackup() }.events.size)
        compose.onNodeWithText("Save anyway").performClick()
        waitFor { runBlocking { container.backups.createBackup() }.events.size == 2 }
        waitForText("Study group")
    }

    @Test
    fun `a task can be moved to tomorrow and back`() {
        val task = runBlocking { container.tasks.capture("Essay", today) }
        waitForText("Essay")
        compose.onNodeWithContentDescription("Move Essay to another day").performClick()
        compose.onNodeWithText("Tomorrow").performClick()
        waitForText("Moved to tomorrow")
        assertEquals(today.plusDays(1), runBlocking { container.tasks.find(task.id)!!.dueDate })
        compose.onNodeWithText("Undo").performClick()
        waitForText("Essay")
        assertEquals(today, runBlocking { container.tasks.find(task.id)!!.dueDate })
    }

    @Test
    fun `time can be planned from a task`() {
        runBlocking { container.tasks.capture("Essay", today) }
        waitForText("Essay")
        compose.onNodeWithText("Essay").performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithText("Plan time").performScrollTo().performClick()
        waitForText("The deadline stays the same")
        compose.onNodeWithText("Save").performClick()
        waitFor { runBlocking { container.backups.createBackup() }.timeBlocks.size == 1 }
        waitForText("Estimate in minutes")
        val task = runBlocking { container.backups.createBackup() }.tasks.single()
        assertEquals(today.toString(), task.dueDate)
    }

    @Test
    fun `calendar screens for review`() {
        addSampleTasks()
        addSampleEvents()
        scrollHomeTo("Winter festival")
        screenshot("6-home-agenda")
        compose.onNodeWithText("Calendar").performClick()
        waitForText("Mathematics class")
        screenshot("7-agenda")
        compose.onNodeWithText("Day").performClick()
        screenshot("8-day")
        compose.onNodeWithText("Month").performClick()
        screenshot("9-month")
        compose.onNodeWithContentDescription("New event").performClick()
        waitForText("Reminders")
        screenshot("10-event")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Reminder settings").performClick()
        waitForText("Test on this phone")
        screenshot("11-reminders")
    }

    private fun addSampleHabits() = runBlocking {
        val daily = HabitSchedule(today, ScheduleKind.DAILY)
        suspend fun add(name: String, unit: String, minimum: Int, ideal: Int?, routine: String, schedule: HabitSchedule = daily) {
            container.habits.save(Habit(name, name, unit, minimum, ideal, routine), schedule, today.minusDays(20))
            (1L..6L).filter { it != 4L }.map(today::minusDays).forEach { container.habits.record(name, it, HabitEntry(it, minimum)) }
        }
        add("Read", "pages", 10, 30, "Morning")
        add("Stretch", "minutes", 5, null, "Morning")
        add("Evening walk", "minutes", 15, 40, "Evening", HabitSchedule(today, ScheduleKind.TIMES_PER_WEEK, timesPerWeek = 7))
        container.habits.record("Stretch", today, HabitEntry(today, 5))
    }

    @Test
    fun `a habit can be made checked and cleared`() {
        compose.onNodeWithText("Habits").performClick()
        waitForText("No habits yet")
        compose.onNodeWithContentDescription("New habit").performClick()
        waitForText("Give the habit a name.")
        compose.onNodeWithText("Name").performTextInput("Read")
        compose.onNodeWithText("Save").performClick()
        waitForText("0 of 10 minutes")
        compose.onNodeWithContentDescription("Read done").performClick()
        waitForText("10 of 10 minutes")
        compose.onNodeWithText("Undo").performClick()
        waitForText("0 of 10 minutes")
    }

    @Test
    fun `finishing a repeating task shows the next day`() {
        val rule = Recurrence(today, Frequency.DAILY)
        runBlocking { container.tasks.capture("Essay", today).let { container.tasks.save(it.copy(recurrence = rule, occurrenceDay = today)) } }
        waitForText("Every day")
        compose.onNodeWithContentDescription("Essay done").performClick()
        waitForText("Done. Next tomorrow")
        waitForText("Nothing planned for today")
        compose.onNodeWithText("Undo").performClick()
        waitForText("Essay")
    }

    @Test
    fun `deleting one day of a repeating event keeps the rest`() {
        val event = CalendarEvent("r", "Class", true, today, today, zone = "UTC", recurrence = Recurrence(today, Frequency.DAILY, count = 2))
        runBlocking { container.calendar.saveEvent(event, emptySet()) }
        compose.onNodeWithText("Calendar").performClick()
        waitForText("Class")
        compose.onAllNodes(hasText("Class"))[0].performClick()
        waitForText("Last day")
        compose.onNodeWithContentDescription("Delete").performClick()
        waitForText("Earlier days stay as they are.")
        compose.onNodeWithText("Only this one").performClick()
        waitForText("This day was removed")
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Class")).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun `habit screens for review`() {
        addSampleHabits()
        compose.onNodeWithText("Habits").performClick()
        waitForText("Evening walk")
        screenshot("12-habits")
        compose.onNodeWithText("Read").performClick()
        waitForText("Current streak")
        screenshot("13-habit")
        compose.onNodeWithText("Edit habit").performScrollTo().performClick()
        waitForText("Minimum, for a hard day")
        screenshot("14-habit-editor")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithContentDescription("New event").performClick()
        waitForText("Give the event a title.")
        compose.onNodeWithText("Weekly").performScrollTo().performClick()
        screenshot("15-repeat")
    }

    @Test
    fun `focus can be started paused and finished`() {
        runBlocking { container.tasks.capture("Essay", today) }
        waitForText("Essay")
        compose.onNodeWithText("Essay").performClick()
        waitForText("Estimate in minutes")
        compose.onNodeWithText("Focus on this").performScrollTo().performClick()
        compose.onNodeWithText("Start focus").performScrollTo().performClick()
        waitForText("Focusing")
        compose.onNodeWithText("Pause").performClick()
        waitForText("Paused")
        screenshot("16-focus")
        compose.onNodeWithText("Finish").performClick()
        waitForText("Session saved")
        val session = runBlocking { container.backups.createBackup() }.focusSessions.single()
        assertNotNull(session.taskId)
        assertNotNull(session.endedAt)
    }

    @Test
    fun `a project can be made and filled`() {
        compose.onNodeWithText("Karya").performClick()
        compose.onNodeWithContentDescription("Projects").performClick()
        waitForText("No projects yet")
        compose.onNodeWithContentDescription("New project").performClick()
        compose.onNodeWithText("Name").performTextInput("Thesis")
        compose.onNodeWithText("Save").performClick()
        waitForText("No tasks yet")
        compose.onNodeWithText("Thesis").performClick()
        waitForText("Add a task")
        compose.onNodeWithText("Add a task").performTextInput("Outline")
        compose.onNodeWithText("Add to project").performClick()
        waitForText("0 of 1 tasks done")
        compose.onNodeWithContentDescription("Outline done").performClick()
        waitForText("1 of 1 tasks done")
        screenshot("17-project")
    }

    @Test
    fun `screen time explains access and shows saved days`() {
        compose.onNodeWithContentDescription("Insights").performClick()
        compose.onNodeWithText("Screen time").performClick()
        waitForText("See where your screen time goes")
        screenshot("18-usage-access")
        val rows = listOf("com.example.chat" to 95, "com.example.video" to 48, "com.example.maps" to 12).map { (app, minutes) ->
            DailyUsageEntity(app, today.toString(), app, minutes * 60_000L, false, 1, 1, null)
        }
        runBlocking {
            container.backups.restore(container.backups.createBackup().copy(dailyUsage = rows))
            container.usage.setLimit("com.example.chat", AppLimit("com.example.chat", 90, 60))
        }
        waitForText("2 h 35 min")
        waitForText("Limit reached of 1 h 30 min")
        screenshot("19-usage")
    }

    @Test
    fun `a goal can be made linked and advanced`() {
        runBlocking { container.tasks.capture("Essay", today) }
        menu("Goals")
        waitForText("No goals yet")
        compose.onNodeWithContentDescription("New goal").performClick()
        compose.onNodeWithText("Goal").performTextInput("Finish semester 5 well")
        compose.onNodeWithText("New milestone").performScrollTo().performTextInput("Internal exams")
        compose.onNodeWithText("Save").performClick()
        waitForText("0 of 1 milestones")
        compose.onNodeWithText("Finish semester 5 well").performClick()
        waitForText("Link work")
        compose.onNodeWithContentDescription("Internal exams done").performClick()
        waitForText("1 of 1 milestones")
        compose.onNodeWithText("Link work").performScrollTo().performClick()
        compose.onNodeWithText("Essay").performScrollTo().performClick()
        waitFor { runBlocking { container.backups.createBackup() }.goalLinks.size == 1 }
        screenshot("20-goal")
        compose.onNodeWithContentDescription("Back").performClick()
        screenshot("21-goals")
    }

    @Test
    fun `an intention saves itself and shows on Home`() {
        waitForText("Tap to write")
        compose.onNodeWithText("Make today intentional.").performClick()
        waitForText("Saved as you write")
        compose.onNodeWithText("My intention for the day").performTextInput("Listen more")
        waitFor { runBlocking { container.backups.createBackup() }.reflections.any { it.intention == "Listen more" } }
        screenshot("22-reflection")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Today's intention")
        compose.onNodeWithText("Listen more").assertIsDisplayed()
    }

    @Test
    fun `the last words of an entry are saved when it closes`() {
        compose.onNodeWithContentDescription("Insights").performClick()
        compose.onNodeWithText("Journal").performClick()
        waitForText("No entries yet")
        compose.onNodeWithContentDescription("New entry").performClick()
        waitForText("Write here")
        compose.onNodeWithText("Write here").performTextInput("A quiet evening")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("A quiet evening")
        assertEquals(1, runBlocking { container.backups.createBackup() }.journalEntries.size)
    }

    @Test
    fun `a summary opens its records`() {
        addSampleTasks()
        addSampleHabits()
        compose.onNodeWithContentDescription("Insights").performClick()
        waitForText("Tasks finished")
        screenshot("23-insights")
        compose.onAllNodes(hasText("Show records"))[0].performScrollTo().performClick()
        waitForText("Water the plants")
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
    }
}
