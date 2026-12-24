package com.oushnikbhaduri.jivanos

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.data.GoalRepository
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.ProjectRepository
import com.oushnikbhaduri.jivanos.data.ReflectionRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.reminders.FocusAlarms
import com.oushnikbhaduri.jivanos.reminders.Notifier
import com.oushnikbhaduri.jivanos.reminders.ReminderScheduler
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.usage.AndroidUsageSource
import com.oushnikbhaduri.jivanos.usage.UsageAlarms
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach

class JivanApplication : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.keepAlarmsCurrent()
    }
}

/** Builds the few objects shared by the whole app. */
class AppContainer(context: Context) {
    // No destructive fallback: a missing migration must fail a test, never erase data.
    private val database = Room.databaseBuilder(context, JivanDatabase::class.java, "jivanos.db").build()

    /** For work that must finish even when a screen closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val tasks = TaskRepository(database.taskDao())
    val calendar = CalendarRepository(database.calendarDao())
    val backups = BackupRepository(database.backupDao())
    val habits = HabitRepository(database.habitDao())
    val projects = ProjectRepository(database.projectDao())
    val goals = GoalRepository(database.goalDao())
    val reflections = ReflectionRepository(database.reflectionDao())
    val focus = FocusRepository(database.focusDao())
    val notifier = Notifier(context)
    val usage = UsageRepository(database.usageDao(), AndroidUsageSource(context))
    val usageAlarms = UsageAlarms(context, notifier, usage)
    val reminders = ReminderScheduler(context, notifier, calendar, tasks, habits, reflections)
    val focusAlarms = FocusAlarms(context, notifier, focus)
    val messenger = Messenger()

    /** Any change to tasks, events or reminders sets the next alarm again. */
    @OptIn(FlowPreview::class)
    fun keepAlarmsCurrent() {
        merge(
            tasks.observeTasks(),
            calendar.observeEvents(),
            calendar.observeSkips(),
            calendar.observeBlocks(),
            calendar.observeReminders(),
            habits.observeHabits(),
            reflections.observeReflections(),
        )
            .debounce(300)
            .onEach { reminders.check() }
            .launchIn(scope)
        usage.observeLimits().onEach { usageAlarms.check() }.launchIn(scope)
        focus.observeSessions().onEach { focusAlarms.check() }.launchIn(scope)
    }
}
