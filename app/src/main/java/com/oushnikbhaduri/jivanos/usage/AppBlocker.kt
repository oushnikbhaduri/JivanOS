package com.oushnikbhaduri.jivanos.usage

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.telecom.TelecomManager
import com.oushnikbhaduri.jivanos.data.BlockRepository
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.domain.BlockReason
import com.oushnikbhaduri.jivanos.domain.isFocusing
import com.oushnikbhaduri.jivanos.domain.reasonNow
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/** Apps that must always open. Checked when choosing apps and again before every block. */
class EssentialApps(private val context: Context) {
    fun ids(): Set<String> {
        val telecom = context.getSystemService(TelecomManager::class.java)
        val packages = context.packageManager
        fun answering(intent: Intent) = packages.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }
        val found = answering(Intent(Settings.ACTION_SETTINGS)) +
            answering(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)) +
            listOfNotNull(telecom?.defaultDialerPackage, telecom?.systemDialerPackage)
        return found.toSet() + ALWAYS + context.packageName
    }

    private companion object {
        /** Calls, emergency functions and permission screens on Android and Samsung phones. */
        val ALWAYS = setOf(
            "android", "com.android.systemui", "com.android.settings", "com.android.phone", "com.android.dialer",
            "com.android.server.telecom", "com.android.incallui", "com.android.emergency", "com.android.stk",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.android.packageinstaller", "com.google.android.packageinstaller",
            "com.google.android.dialer", "com.google.android.apps.safetyhub",
            "com.samsung.android.dialer", "com.samsung.android.incallui", "com.samsung.android.app.telephonyui",
            "com.sec.android.app.safetyassurance", "com.sec.android.emergencylauncher",
        )
    }
}

/** Decides what is blocked now. Off until the user turns it on, and it only ever fails open. */
class AppBlocker(
    private val context: Context,
    private val blocks: BlockRepository,
    private val usage: UsageRepository,
    private val focus: FocusRepository,
    private val essential: () -> Set<String> = EssentialApps(context)::ids,
    private val canShowScreen: () -> Boolean = { Settings.canDrawOverlays(context) },
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val stored = context.getSharedPreferences("blocking", Context.MODE_PRIVATE)
    private val mutableEnabled = MutableStateFlow(stored.getBoolean("enabled", false))
    val enabled = mutableEnabled.asStateFlow()

    /** Kept only in memory, so a restart never leaves an old permission or block behind. */
    private val allowedUntil = ConcurrentHashMap<String, Long>()

    fun hasUsageAccess() = usage.hasAccess()

    fun hasScreenAccess() = canShowScreen()

    fun setEnabled(on: Boolean) {
        stored.edit().putBoolean("enabled", on).apply()
        mutableEnabled.value = on
        if (!on) allowedUntil.clear()
    }

    /** True while some rule could apply, which is the only time the service runs. */
    suspend fun isNeeded(): Boolean {
        if (!enabled.value || !hasUsageAccess() || !hasScreenAccess()) return false
        val rules = blocks.observeBlocks().first()
        if (rules.any { it.duringFocus } && focus.observeSessions().first().isFocusing(now())) return true
        val limited = usage.observeLimits().first().map { it.app }.toSet()
        return rules.any { it.afterLimit && it.app in limited }
    }

    suspend fun reasonToBlock(app: String): BlockReason? {
        if (!enabled.value || !hasUsageAccess() || !hasScreenAccess()) return null
        if ((allowedUntil[app] ?: 0) > now()) return null
        val rule = blocks.observeBlocks().first().find { it.app == app } ?: return null
        if (app in essential()) return null
        val limit = usage.observeLimits().first().find { it.app == app }
        return rule.reasonNow(focus.observeSessions().first().isFocusing(now()), limit) { usage.usedToday(app) }
    }

    /** Opens the app for a few minutes and keeps a neutral record of it. */
    suspend fun allowForNow(app: String, reason: BlockReason) {
        allowedUntil[app] = now() + ALLOWED_MINUTES * 60_000L
        blocks.recordOverride(app, reason)
    }

    /** Starts watching if needed. The service stops itself when it is not. */
    suspend fun update() {
        if (!isNeeded()) return
        try {
            context.startForegroundService(Intent(context, BlockingService::class.java))
        } catch (_: IllegalStateException) {
            // Android sometimes refuses this in the background. The next time JivanOS opens, it works.
        }
    }

    companion object {
        const val ALLOWED_MINUTES = 5
    }
}
