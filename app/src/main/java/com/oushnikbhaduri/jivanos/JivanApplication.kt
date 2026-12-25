package com.oushnikbhaduri.jivanos

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.Room
import com.oushnikbhaduri.jivanos.backup.AutoBackup
import com.oushnikbhaduri.jivanos.backup.DocumentFolder
import com.oushnikbhaduri.jivanos.backup.KeystoreVault
import com.oushnikbhaduri.jivanos.backup.PasswordVault
import com.oushnikbhaduri.jivanos.data.BackupRepository
import com.oushnikbhaduri.jivanos.data.BlockRepository
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.data.GoalRepository
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.data.JivanDatabase
import com.oushnikbhaduri.jivanos.data.NightRepository
import com.oushnikbhaduri.jivanos.data.PlanningRepository
import com.oushnikbhaduri.jivanos.data.ProfileRepository
import com.oushnikbhaduri.jivanos.data.ProjectRepository
import com.oushnikbhaduri.jivanos.data.ReflectionRepository
import com.oushnikbhaduri.jivanos.data.SleepSettings
import com.oushnikbhaduri.jivanos.data.SleepStore
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.domain.AppVersion
import com.oushnikbhaduri.jivanos.reminders.FocusAlarms
import com.oushnikbhaduri.jivanos.reminders.Notifier
import com.oushnikbhaduri.jivanos.reminders.ReminderScheduler
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.ui.theme.LookSettings
import com.oushnikbhaduri.jivanos.ui.theme.LookStore
import com.oushnikbhaduri.jivanos.updates.ApkInstaller
import com.oushnikbhaduri.jivanos.updates.GitHubReleases
import com.oushnikbhaduri.jivanos.updates.Updater
import com.oushnikbhaduri.jivanos.usage.AndroidUsageSource
import com.oushnikbhaduri.jivanos.usage.AppBlocker
import com.oushnikbhaduri.jivanos.usage.UsageAlarms
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class JivanApplication : Application() {
    val container by lazy { AppContainer(this, KeystoreVault(this)) }

    override fun onCreate() {
        super.onCreate()
        container.keepAlarmsCurrent()
    }
}

/** Builds the few objects shared by the whole app. */
class AppContainer(private val context: Context, val vault: PasswordVault) {
    // No destructive fallback: a missing migration must fail a test, never erase data.
    private val database = Room.databaseBuilder(context, JivanDatabase::class.java, "jivanos.db").build()

    /** For work that must finish even when a screen closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val tasks = TaskRepository(database.taskDao())
    val calendar = CalendarRepository(database.calendarDao())
    val planning = PlanningRepository(database.planningDao())
    val backups = BackupRepository(database.backupDao())
    val habits = HabitRepository(database.habitDao())
    val projects = ProjectRepository(database.projectDao())
    val profile = ProfileRepository(database.profileDao())
    val nights = NightRepository(database.nightDao())
    val sleep = SleepStore(context)
    val look = LookStore(context)
    val goals = GoalRepository(database.goalDao())
    val reflections = ReflectionRepository(database.reflectionDao())
    val focus = FocusRepository(database.focusDao())
    val notifier = Notifier(context)
    val usage = UsageRepository(database.usageDao(), AndroidUsageSource(context))
    val usageAlarms = UsageAlarms(context, notifier, usage)
    val blocks = BlockRepository(database.blockDao())
    val blocker = AppBlocker(context, blocks, usage, focus)
    val reminders = ReminderScheduler(context, notifier, calendar, tasks, habits, reflections, nights::isAsleep)
    val focusAlarms = FocusAlarms(context, notifier, focus)
    val autoBackup = AutoBackup(context, backups, vault, notifier) { DocumentFolder(context.contentResolver, Uri.parse(it)) }
    val messenger = Messenger()

    /** A trial build has another app ID, so no release can replace it. */
    val updater = Updater(
        context, GitHubReleases(), ApkInstaller(context),
        installed = if (BuildConfig.DEBUG) null else AppVersion.parse(BuildConfig.VERSION_NAME), scope = scope,
    )

    /** Removes every record, setting and saved password from this phone. Saved files stay. */
    suspend fun eraseEverything() = withContext(Dispatchers.IO) {
        database.clearAllTables()
        vault.set(null)
        blocker.setEnabled(false)
        autoBackup.setFolder(null)
        updater.setAutomatic(true)
        look.set(LookSettings())
        sleep.set(SleepSettings())
        context.contentResolver.persistedUriPermissions.forEach {
            context.contentResolver.releasePersistableUriPermission(
                it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        listOf("reminders", "focus", "usage", "auto-backup", "blocking", "updates", LookStore.NAME, SleepStore.NAME).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
        notifier.clear()
        reminders.check()
        focusAlarms.check()
        usageAlarms.check()
        autoBackup.runIfDue()
    }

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
            nights.observeNights(),
        )
            .debounce(300)
            .onEach { reminders.check() }
            .launchIn(scope)
        usage.observeLimits().onEach { usageAlarms.check() }.launchIn(scope)
        scope.launch { autoBackup.runIfDue() }
        merge(focus.observeSessions(), blocks.observeBlocks(), usage.observeLimits(), blocker.enabled)
            .debounce(300)
            .onEach { blocker.update() }
            .launchIn(scope)
        focus.observeSessions().onEach { focusAlarms.check() }.launchIn(scope)
    }
}
