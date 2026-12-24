package com.oushnikbhaduri.jivanos.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.oushnikbhaduri.jivanos.JivanApplication
import kotlinx.coroutines.launch

/** Runs at the time of a reminder, and after anything that makes Android forget alarms. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val container = (context.applicationContext as JivanApplication).container
        val pending = goAsync()
        container.scope.launch {
            try {
                if (intent.action == ACTION_BACKUP) {
                    container.autoBackup.runIfDue()
                    return@launch
                }
                container.blocker.update()
                container.usageAlarms.check()
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) container.autoBackup.runIfDue()
                if (intent.action == ACTION_USAGE) return@launch
                if (intent.action == Intent.ACTION_TIME_CHANGED) container.focusAlarms.clockWasSet()
                container.focusAlarms.check()
                if (intent.action != ACTION_FOCUS) container.reminders.check()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK = "com.oushnikbhaduri.jivanos.CHECK_REMINDERS"
        const val ACTION_BACKUP = "com.oushnikbhaduri.jivanos.CHECK_BACKUP"
        const val ACTION_USAGE = "com.oushnikbhaduri.jivanos.CHECK_USAGE"
        const val ACTION_FOCUS = "com.oushnikbhaduri.jivanos.CHECK_FOCUS"
        private val ACTIONS = setOf(
            ACTION_CHECK,
            ACTION_FOCUS,
            ACTION_USAGE,
            ACTION_BACKUP,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
