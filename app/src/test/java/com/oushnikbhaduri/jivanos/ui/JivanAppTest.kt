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
import com.oushnikbhaduri.jivanos.data.DailyUsageEntity
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.CalendarEvent
import com.oushnikbhaduri.jivanos.domain.Frequency
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitEntry
import com.oushnikbhaduri.jivanos.domain.HabitSchedule
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.ScheduleKind
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TimeBlock
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.backup.BackupViewModel
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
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
    fun `a backup file is saved, checked and restored`() {
        runBlocking { container.tasks.capture("Precious", today) }
        val files = compose.activity.contentResolver
        val viewModel = BackupViewModel(container.backups, container.messenger, files)
        val file = File(compose.activity.cacheDir, "backup.json").apply { writeText("old text ".repeat(1_000)) }
        val uri = Uri.fromFile(file)

        compose.runOnUiThread { viewModel.export(uri, true) }
        waitFor { viewModel.state.value.message != null }
        assertEquals("Backup saved and checked: 1 task, 0 events and 0 habits.", viewModel.state.value.message)
        assertEquals("Precious", BackupCodec.decode(file.readText()).tasks.single().title)

        runBlocking { container.backups.createBackup().tasks.forEach { container.tasks.setDeleted(it.id, true) } }
        compose.runOnUiThread { viewModel.open(uri) }
        waitFor { viewModel.state.value.pending != null }
        compose.runOnUiThread { viewModel.confirmRestore() }
        waitFor { viewModel.state.value.message != null }
        waitForText("Precious")

        file.writeText("not a backup")
        compose.runOnUiThread { viewModel.open(uri) }
        waitFor { viewModel.state.value.message?.contains("not a readable") == true }
        assertNotNull(runBlocking { container.backups.createBackup() }.tasks.single { it.title == "Precious" })
    }

    @Test
    fun `the app has no internet permission`() {
        val context = compose.activity
        assertEquals(PackageManager.PERMISSION_DENIED, context.checkSelfPermission(Manifest.permission.INTERNET))
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        val expected = listOf("POST_NOTIFICATIONS", "RECEIVE_BOOT_COMPLETED", "USE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "PACKAGE_USAGE_STATS")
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
        waitForText("Winter festival")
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
        compose.onNodeWithText("Insights").performClick()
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
        compose.onNodeWithContentDescription("Goals").performClick()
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
        compose.onNodeWithText("Insights").performClick()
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
        compose.onNodeWithText("Insights").performClick()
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
