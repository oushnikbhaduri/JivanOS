package com.oushnikbhaduri.jivanos.ui.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.NightRepository
import com.oushnikbhaduri.jivanos.data.SleepSettings
import com.oushnikbhaduri.jivanos.data.SleepStore
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.domain.BEDTIME
import com.oushnikbhaduri.jivanos.domain.Feeling
import com.oushnikbhaduri.jivanos.domain.LONG_SLEEP
import com.oushnikbhaduri.jivanos.domain.Night
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.day
import com.oushnikbhaduri.jivanos.domain.sleepProblem
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SleepState(
    val nights: List<Night> = emptyList(),
    val settings: SleepSettings = SleepSettings(),
    /** A guess from the phone's quiet time. It is not a record until the owner says yes. */
    val suggestion: LongRange? = null,
    val loaded: Boolean = false,
) {
    val inBed: Night? get() = nights.find { it.upAt == null }
    val latest: Night? get() = nights.find { it.upAt != null }
}

class SleepViewModel(
    private val nights: NightRepository,
    private val usage: UsageRepository,
    private val store: SleepStore,
    private val calendar: CalendarRepository,
    private val messenger: Messenger,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {
    private val quiet = MutableStateFlow<LongRange?>(null)

    val state = combine(nights.observeNights(), store.settings, quiet) { saved, settings, found ->
        val today = now().toLocal(zone()).toLocalDate()
        // Offered only while today has no sleep, and never on top of a saved one.
        val offer = found?.takeIf {
            settings.suggest && settings.declined != today && saved.none { night -> night.upAt == null || night.day(zone()) == today } &&
                sleepProblem("", it.first, it.last, saved, now()) == null
        }
        SleepState(saved, settings, offer, loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SleepState())

    private val mutableReminder = MutableStateFlow<LocalTime?>(null)
    val reminder = mutableReminder.asStateFlow()

    init {
        viewModelScope.launch {
            mutableReminder.value = calendar.reminderTimes(ReminderOwner.SLEEP, BEDTIME)
                .firstNotNullOfOrNull { it.minuteOfDay }?.let { LocalTime.ofSecondOfDay(it * 60L) }
        }
    }

    /** Looks for last night between 6 PM and noon. */
    fun refresh() {
        viewModelScope.launch {
            val time = now()
            val today = time.toLocal(zone()).toLocalDate()
            val from = today.minusDays(1).atTime(18, 0).toMillis(zone())
            val until = minOf(time, today.atTime(12, 0).toMillis(zone()))
            quiet.value = withContext(Dispatchers.IO) { usage.longestQuiet(from, until) }
        }
    }

    fun goToBed() {
        viewModelScope.launch {
            val night = nights.goToBed() ?: return@launch
            messenger.show("Good night") { nights.setDeleted(night.id, true) }
        }
    }

    /** Ends the night. After an unlikely length, [onCheck] asks for the right times instead. */
    fun wakeUp(night: Night, onCheck: () -> Unit) {
        val time = now()
        if (time - night.bedAt > LONG_SLEEP) return onCheck()
        viewModelScope.launch {
            val problem = nights.save(night.copy(upAt = maxOf(time, night.bedAt + 1).coerceAtMost(now())))
            if (problem == null) messenger.show("Good morning") { nights.putBack(night) } else onCheck()
        }
    }

    fun cancel(night: Night) = delete(night, "Night not recorded")

    fun delete(night: Night, text: String = "Night deleted") {
        viewModelScope.launch {
            nights.setDeleted(night.id, true)
            messenger.show(text) { nights.setDeleted(night.id, false) }
        }
    }

    fun accept(range: LongRange) = save(Night(UUID.randomUUID().toString(), range.first, range.last)) {}

    fun decline() = change { it.copy(declined = now().toLocal(zone()).toLocalDate()) }

    fun feel(night: Night, feeling: Feeling?) {
        viewModelScope.launch { nights.putBack(night.copy(feeling = feeling)) }
    }

    fun save(night: Night, onSaved: () -> Unit) {
        viewModelScope.launch {
            val problem = nights.save(night)
            messenger.show(problem ?: "Sleep saved")
            if (problem == null) onSaved()
        }
    }

    fun change(edit: (SleepSettings) -> SleepSettings) = store.set(edit(store.settings.value))

    fun setReminder(time: LocalTime?) {
        mutableReminder.value = time
        viewModelScope.launch {
            val times = setOfNotNull(time?.let { ReminderTime(minuteOfDay = it.toSecondOfDay() / 60) })
            calendar.saveReminders(ReminderOwner.SLEEP, BEDTIME, times)
        }
    }
}
