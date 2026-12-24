package com.oushnikbhaduri.jivanos.ui.reflection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.ReflectionRepository
import com.oushnikbhaduri.jivanos.domain.EVENING
import com.oushnikbhaduri.jivanos.domain.JournalEntry
import com.oushnikbhaduri.jivanos.domain.MORNING
import com.oushnikbhaduri.jivanos.domain.Reflection
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReflectionState(val reflections: List<Reflection> = emptyList(), val entries: List<JournalEntry> = emptyList())

class ReflectionViewModel(
    private val repository: ReflectionRepository,
    private val calendar: CalendarRepository,
    private val messenger: Messenger,
) : ViewModel() {
    val state = combine(repository.observeReflections(), repository.observeEntries(), ::ReflectionState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReflectionState())

    val reminders = MutableStateFlow(mapOf<String, LocalTime?>())

    init {
        viewModelScope.launch {
            reminders.value = listOf(MORNING, EVENING).associateWith { which ->
                calendar.reminderTimes(ReminderOwner.REFLECTION, which).firstNotNullOfOrNull { it.minuteOfDay }
                    ?.let { LocalTime.ofSecondOfDay(it * 60L) }
            }
        }
    }

    fun setReminder(which: String, time: LocalTime?) {
        reminders.value += which to time
        viewModelScope.launch {
            val times = setOfNotNull(time?.let { ReminderTime(minuteOfDay = it.toSecondOfDay() / 60) })
            calendar.saveReminders(ReminderOwner.REFLECTION, which, times)
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            repository.setEntryDeleted(id, true)
            messenger.show("Entry deleted") { repository.setEntryDeleted(id, false) }
        }
    }
}

/**
 * Holds one piece of writing and saves it shortly after each change, so there is no Save button
 * to forget. [scope] outlives the screen, so the last words are saved when it closes.
 */
abstract class WritingViewModel<T : Any>(private val scope: CoroutineScope) : ViewModel() {
    private val mutableDraft = MutableStateFlow<T?>(null)
    val draft = mutableDraft.asStateFlow()
    private var saving: Job? = null

    protected abstract suspend fun load(): T
    protected abstract suspend fun store(value: T)

    protected fun begin() {
        viewModelScope.launch { mutableDraft.value = load() }
    }

    fun edit(change: (T) -> T) {
        val next = change(mutableDraft.value ?: return)
        mutableDraft.value = next
        saving?.cancel()
        saving = scope.launch {
            delay(300)
            store(next)
        }
    }

    override fun onCleared() {
        val last = mutableDraft.value ?: return
        if (saving?.isActive != true) return
        saving?.cancel()
        scope.launch { store(last) }
    }
}

class DayViewModel(private val day: LocalDate, private val repository: ReflectionRepository, scope: CoroutineScope) :
    WritingViewModel<Reflection>(scope) {
    init { begin() }
    override suspend fun load() = repository.observeReflections().first().find { it.day == day } ?: Reflection(day)
    override suspend fun store(value: Reflection) = repository.save(value)
}

class EntryViewModel(
    private val id: String,
    private val today: LocalDate,
    private val repository: ReflectionRepository,
    scope: CoroutineScope,
) : WritingViewModel<JournalEntry>(scope) {
    init { begin() }
    override suspend fun load() = repository.observeEntries().first().find { it.id == id } ?: JournalEntry(id, today, "")
    override suspend fun store(value: JournalEntry) = repository.save(value)
}
