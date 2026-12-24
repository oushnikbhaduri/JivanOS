package com.oushnikbhaduri.jivanos.reminders

import android.content.Context
import android.os.SystemClock
import com.oushnikbhaduri.jivanos.data.FocusRepository
import com.oushnikbhaduri.jivanos.domain.isActive
import com.oushnikbhaduri.jivanos.domain.targetEnd
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Ends focus sessions and breaks on time, even when the app is closed. */
class FocusAlarms(
    context: Context,
    private val notifier: Notifier,
    private val focus: FocusRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val sinceBoot: () -> Long = SystemClock::elapsedRealtime,
) {
    private val state = context.getSharedPreferences("focus", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    suspend fun check() = mutex.withLock {
        val time = now()
        focus.settle()?.let { ended ->
            val text = when {
                ended.needsReview -> "It ended while your phone was off. Open JivanOS to keep or remove it."
                ended.breakUntil != null -> "Time for a ${ended.breakMinutes} minute break."
                else -> "Well done."
            }
            notifier.post(KEY, "Focus session finished", text, TARGET)
        }
        val sessions = focus.observeSessions().first()
        val breakEnd = sessions.mapNotNull { it.breakUntil }.maxOrNull()
        val announced = state.getLong(BREAK_ANNOUNCED, 0)
        if (breakEnd != null && breakEnd in (announced + 1)..time) {
            // A break ended early by the user, or long ago, needs no notification.
            val planned = sessions.first { it.breakUntil == breakEnd }.let { it.endedAt!! + it.breakMinutes * 60_000L }
            if (breakEnd == planned && time - breakEnd < 10 * 60_000L) {
                notifier.post(KEY, "Break finished", "Ready for the next session?", TARGET)
            }
            state.edit().putLong(BREAK_ANNOUNCED, breakEnd).apply()
        }
        val active = sessions.firstOrNull { it.isActive }
        if (active != null && state.getString(CLOCK_SESSION, null) != active.id) {
            state.edit().putString(CLOCK_SESSION, active.id).putLong(CLOCK_OFFSET, time - sinceBoot()).apply()
        }
        notifier.setAlarm(ReminderReceiver.ACTION_FOCUS, active?.targetEnd() ?: breakEnd?.takeIf { it > time })
    }

    /** Small corrections from the network are ignored. A real change is marked on the session. */
    suspend fun clockWasSet() {
        if (abs(now() - sinceBoot() - state.getLong(CLOCK_OFFSET, now() - sinceBoot())) > 60_000) {
            focus.markClockChanged()
        }
        check()
    }

    companion object {
        const val TARGET = "FOCUS"
        private const val KEY = "focus"
        private const val BREAK_ANNOUNCED = "breakAnnounced"
        private const val CLOCK_SESSION = "clockSession"
        private const val CLOCK_OFFSET = "clockOffset"
    }
}
