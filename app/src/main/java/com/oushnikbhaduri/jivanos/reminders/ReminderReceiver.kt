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
                container.reminders.check()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK = "com.oushnikbhaduri.jivanos.CHECK_REMINDERS"
        private val ACTIONS = setOf(
            ACTION_CHECK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
