package com.oushnikbhaduri.jivanos.reminders

import android.content.Context
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.data.ReflectionRepository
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
    context: Context,
    private val notifier: Notifier,
    private val calendar: CalendarRepository,
    private val tasks: TaskRepository,
    private val habits: HabitRepository,
    private val reflections: ReflectionRepository,
    private val asleep: suspend () -> Boolean = { false },
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val state = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val mutex = Mutex()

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
            reflections = reflections.observeReflections().first(),
            asleep = asleep(),
        ),
        day,
        zone,
    )

    /** Proves the whole path on this phone: alarm, wake-up and notification. */
    suspend fun testInOneMinute() {
        state.edit().putLong(TEST_AT, now() + 60_000).apply()
        check()
    }

    private fun setAlarm(at: Long?) = notifier.setAlarm(ReminderReceiver.ACTION_CHECK, at)

    private fun show(alert: ReminderAlert) =
        notifier.post("${alert.reminderId}/${alert.triggerAt}", alert.title, "Reminder", alert.owner.name, alert.ownerId)

    private fun showTest() = notifier.post("test", "Reminders are working", "JivanOS test")

    private companion object {
        const val LAST_CHECK = "lastCheck"
        const val TEST_AT = "testAt"
    }
}
