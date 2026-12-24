package com.oushnikbhaduri.jivanos.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitEntry
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitsState(val habits: List<Habit> = emptyList(), val loaded: Boolean = false)

class HabitsViewModel(
    private val repository: HabitRepository,
    private val messenger: Messenger,
) : ViewModel() {
    val state = repository.observeHabits().map { HabitsState(it, loaded = true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsState())

    /** One tap records the minimum. Removing the tick clears the day. */
    fun setDone(habit: Habit, day: LocalDate, done: Boolean) = record(
        habit,
        day,
        if (done) HabitEntry(day, habit.minimum, note = habit.entries[day]?.note.orEmpty()) else null,
    )

    fun record(habit: Habit, day: LocalDate, entry: HabitEntry?) {
        val before = habit.entries[day]
        viewModelScope.launch {
            repository.record(habit.id, day, entry)
            val text = when {
                entry == null -> "Check-in cleared"
                entry.skipped -> "Skipped. Your streak is safe."
                else -> "${habit.name} recorded"
            }
            messenger.show(text) { repository.record(habit.id, day, before) }
        }
    }

    fun moveUp(habit: Habit) {
        viewModelScope.launch { repository.moveUp(habit.id) }
    }

    fun setArchived(habit: Habit, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(habit.id, archived)
            messenger.show(if (archived) "Habit archived" else "Habit is active again") {
                repository.setArchived(habit.id, !archived)
            }
        }
    }

    fun delete(habit: Habit) {
        viewModelScope.launch {
            repository.setDeleted(habit.id, true)
            messenger.show("Habit deleted") { repository.setDeleted(habit.id, false) }
        }
    }
}
