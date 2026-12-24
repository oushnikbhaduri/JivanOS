package com.oushnikbhaduri.jivanos.usage

import android.content.Context
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.domain.LimitPoint
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.domain.pointReached
import com.oushnikbhaduri.jivanos.reminders.Notifier
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Looks at limits about every 15 minutes while the phone is awake, and warns gently. */
class UsageAlarms(
    context: Context,
    private val notifier: Notifier,
    private val usage: UsageRepository,
    private val today: () -> LocalDate = LocalDate::now,
) {
    private val state = context.getSharedPreferences("usage", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    suspend fun check() = mutex.withLock {
        val limits = usage.observeLimits().first()
        val active = limits.isNotEmpty() && usage.hasAccess()
        notifier.setUsageChecks(active)
        if (!active) return@withLock
        usage.refresh()
        val day = today()
        val used = usage.observeUsage().first().filter { it.day == day }.associate { it.app to it.millis }
        // Only today's warnings are remembered, so the list never grows.
        val before = state.getStringSet(WARNED, emptySet()).orEmpty().filter { it.startsWith("$day/") }.toSet()
        val warned = before.toMutableSet()
        for (limit in limits) {
            val point = limit.pointReached(used[limit.app] ?: 0) ?: continue
            if ("$day/${limit.app}/$point" in warned) continue
            // Reaching the limit makes the earlier warning pointless.
            LimitPoint.entries.filter { it <= point }.forEach { warned += "$day/${limit.app}/$it" }
            val name = usage.nameOf(limit.app)
            val text = when (point) {
                LimitPoint.WARNING -> "You chose ${formatMinutes(limit.minutes)} a day. You are getting close."
                LimitPoint.LIMIT -> "You have reached the ${formatMinutes(limit.minutes)} you chose for today."
            }
            notifier.post("usage/${limit.app}", name, text, TARGET)
        }
        if (warned != before) state.edit().putStringSet(WARNED, warned).apply()
    }

    companion object {
        const val TARGET = "USAGE"
        private const val WARNED = "warned"
    }
}
