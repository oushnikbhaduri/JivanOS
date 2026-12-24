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
import android.os.SystemClock
import com.oushnikbhaduri.jivanos.MainActivity
import com.oushnikbhaduri.jivanos.R

/** The app's alarms and notifications. */
class Notifier(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    init {
        val channel = NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "Reminders you add, and the end of focus sessions"
        notifications.createNotificationChannel(channel)
    }

    fun allowed(): Boolean = notifications.areNotificationsEnabled() &&
        (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            )

    /** Sets the one alarm for [action], replacing its earlier one. Null removes it. */
    @SuppressLint("MissingPermission") // Without permission for exact alarms, an ordinary alarm is used.
    fun setAlarm(action: String, at: Long?) {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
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

    /** Apps are used only while the phone is awake, so checks run only then. */
    fun setUsageChecks(active: Boolean) =
        setRepeating(ReminderReceiver.ACTION_USAGE, active, AlarmManager.INTERVAL_FIFTEEN_MINUTES)

    fun setBackupChecks(active: Boolean) =
        setRepeating(ReminderReceiver.ACTION_BACKUP, active, AlarmManager.INTERVAL_HOUR)

    private fun setRepeating(action: String, active: Boolean, interval: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
        // Setting it again would push the next check back each time, so an existing one is kept.
        val existing =
            PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (active && existing == null) {
            val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            alarms.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + interval, interval, pending,
            )
        } else if (!active && existing != null) {
            alarms.cancel(existing)
            existing.cancel()
        }
    }

    fun clear() = notifications.cancelAll()

    /** [target] and [targetId] say what opens when the notification is tapped. */
    fun post(key: String, title: String, text: String, target: String? = null, targetId: String = "") {
        if (!allowed()) return
        val open = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TARGET, target)
            .putExtra(MainActivity.EXTRA_TARGET_ID, targetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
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
    }
}
