package com.oushnikbhaduri.jivanos.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.oushnikbhaduri.jivanos.MainActivity
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.ReminderAlert
import com.oushnikbhaduri.jivanos.domain.ReminderSource
import com.oushnikbhaduri.jivanos.domain.buildAlerts
import com.oushnikbhaduri.jivanos.domain.dueBetween
import com.oushnikbhaduri.jivanos.domain.nextAfter
import com.oushnikbhaduri.jivanos.domain.toLocal
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shows reminders that are due and sets one alarm for the next. Working from the stored data each
 * time means that a restart, an edit or a restored backup can never leave a stale alarm behind.
 */
class ReminderScheduler(
    private val context: Context,
    private val calendar: CalendarRepository,
    private val tasks: TaskRepository,
    private val habits: HabitRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val state = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    init {
        val channel = NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "Reminders you add to tasks and events"
        notifications.createNotificationChannel(channel)
    }

    fun notificationsAllowed(): Boolean = notifications.areNotificationsEnabled() &&
        (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            )

    suspend fun check() = mutex.withLock {
        val time = now()
        // A clock moved backwards must not hold back every later reminder.
        val lastCheck = state.getLong(LAST_CHECK, time).coerceAtMost(time)
        val zone = ZoneId.systemDefault()
        // Looking back to the last check also finds reminders missed while the phone was off.
        val alerts = currentAlerts(lastCheck.toLocal(zone).toLocalDate(), zone)
        alerts.dueBetween(lastCheck, time).forEach(::show)

        val testAt = state.getLong(TEST_AT, 0)
        if (testAt in 1..time) {
            showTest()
            state.edit().remove(TEST_AT).apply()
        }
        state.edit().putLong(LAST_CHECK, time).apply()

        // After showing what was due, repeating tasks move on, which can change the next alarm.
        val today = time.toLocal(zone).toLocalDate()
        tasks.rollForward(today)
        val next = currentAlerts(today, zone).nextAfter(time)
        setAlarm(listOfNotNull(next, testAt.takeIf { it > time }).minOrNull())
    }

    private suspend fun currentAlerts(day: LocalDate, zone: ZoneId): List<ReminderAlert> = buildAlerts(
        calendar.observeReminders().first(),
        ReminderSource(
            events = calendar.observeEvents().first(),
            skips = calendar.observeSkips().first(),
            blocks = calendar.observeBlocks().first(),
            tasks = tasks.observeTasks().first(),
            habits = habits.observeHabits().first(),
        ),
        day,
        zone,
    )

    /** Proves the whole path on this phone: alarm, wake-up and notification. */
    suspend fun testInOneMinute() {
        state.edit().putLong(TEST_AT, now() + 60_000).apply()
        check()
    }

    @SuppressLint("MissingPermission") // Without permission for exact alarms, an ordinary alarm is used.
    private fun setAlarm(at: Long?) {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_CHECK)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        when {
            at == null -> alarms.cancel(pending)
            alarms.canScheduleExactAlarms() ->
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun show(alert: ReminderAlert) {
        val open = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OWNER, alert.owner.name)
            .putExtra(MainActivity.EXTRA_OWNER_ID, alert.ownerId)
        post("${alert.reminderId}/${alert.triggerAt}", alert.title, "Reminder", open)
    }

    private fun showTest() =
        post("test", "Reminders are working", "JivanOS test", Intent(context, MainActivity::class.java))

    private fun post(key: String, title: String, text: String, open: Intent) {
        if (!notificationsAllowed()) return
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(
            context, key.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        fun builder() = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_karya)
            .setColor(context.getColor(R.color.maroon))
        // The phone's own lock-screen setting decides whether the title or this version is shown.
        val hidden = builder().setContentTitle("JivanOS reminder").build()
        val notification = builder()
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden)
            .setAutoCancel(true)
            .build()
        notifications.notify(key, 1, notification)
    }

    private companion object {
        const val CHANNEL = "reminders"
        const val LAST_CHECK = "lastCheck"
        const val TEST_AT = "testAt"
    }
}
