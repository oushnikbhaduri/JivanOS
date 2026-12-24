package com.oushnikbhaduri.jivanos.usage

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import com.oushnikbhaduri.jivanos.JivanApplication
import com.oushnikbhaduri.jivanos.MainActivity
import com.oushnikbhaduri.jivanos.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Looks at which app is open, about once a second, and shows a calm screen over a blocked one.
 * It always has a visible notification, and stops itself as soon as no rule can apply.
 */
class BlockingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watching: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification())
        val blocker = (application as JivanApplication).container.blocker
        if (intent?.action == ACTION_OFF) {
            blocker.setEnabled(false)
            stop()
            return START_NOT_STICKY
        }
        if (watching?.isActive != true) watching = scope.launch { watch(blocker) }
        return START_STICKY
    }

    private suspend fun watch(blocker: AppBlocker) {
        val usage = (application as JivanApplication).container.usage
        val power = getSystemService(PowerManager::class.java)
        var open: String? = null
        var shownAt = 0L
        var since = System.currentTimeMillis() - FIRST_LOOK
        while (blocker.isNeeded()) {
            val time = System.currentTimeMillis()
            if (power.isInteractive) {
                open = usage.openApp(open, since)
                since = time - OVERLAP
                val app = open
                val reason = app?.let { blocker.reasonToBlock(it) }
                // Waits a little before showing it again, in case Android is still switching apps.
                if (app != null && reason != null && time - shownAt !in 0 until REPEAT) {
                    shownAt = time
                    startActivity(BlockActivity.intent(this, app, reason))
                }
            }
            delay(if (power.isInteractive) 1_000 else 3_000)
        }
        stop()
    }

    private fun stop() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notification(): Notification {
        val channel = NotificationChannel(CHANNEL, "App blocking", NotificationManager.IMPORTANCE_LOW)
        channel.description = "Shown while JivanOS watches for apps you chose to block"
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_TARGET, TARGET)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val off = Intent(this, BlockingService::class.java).setAction(ACTION_OFF)
        val turnOff = Notification.Action.Builder(
            null, "Turn off", PendingIntent.getForegroundService(this, 0, off, PendingIntent.FLAG_IMMUTABLE),
        ).build()
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_focus)
            .setColor(getColor(R.color.maroon))
            .setContentTitle("App blocking is on")
            .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
            .addAction(turnOff)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_OFF = "com.oushnikbhaduri.jivanos.BLOCKING_OFF"
        const val TARGET = "BLOCKING"
        private const val CHANNEL = "blocking"
        private const val NOTIFICATION_ID = 2
        private const val FIRST_LOOK = 2 * 60 * 60_000L

        /** Android can report an app switch a moment late, so a little time is read twice. */
        private const val OVERLAP = 5_000L
        private const val REPEAT = 3_000L
    }
}
