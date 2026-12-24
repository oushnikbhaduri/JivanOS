package com.oushnikbhaduri.jivanos.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import com.oushnikbhaduri.jivanos.data.UsageSource
import com.oushnikbhaduri.jivanos.domain.UsageEvent
import com.oushnikbhaduri.jivanos.domain.UsageEventType

/** Reads which app was on screen and when. It never sees what an app showed. */
class AndroidUsageSource(private val context: Context) : UsageSource {
    private val packages = context.packageManager

    override fun hasAccess(): Boolean =
        context.getSystemService(AppOpsManager::class.java)
            .unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
            AppOpsManager.MODE_ALLOWED

    override fun events(from: Long, until: Long): List<UsageEvent> {
        val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, until) ?: return emptyList()
        val result = mutableListOf<UsageEvent>()
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            val type = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventType.OPENED
                // A stop is ignored. It comes late, when another screen of the same app is already open.
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEventType.LEFT
                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEventType.SCREEN_OFF
                else -> continue
            }
            result += UsageEvent(event.packageName.orEmpty(), type, event.timeStamp)
        }
        return result
    }

    override fun nameOf(app: String): String = try {
        packages.getApplicationLabel(packages.getApplicationInfo(app, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        app // Removed apps keep their ID as a name.
    }

    override fun ignoredApps(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = packages.queryIntentActivities(home, 0).map { it.activityInfo.packageName }
        // Android's own settings can also answer as a home screen, but its use is real.
        return (launchers - "com.android.settings").toSet() + context.packageName + "com.android.systemui"
    }
}
