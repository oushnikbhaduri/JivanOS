package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.deferredTo
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksState(
    val today: LocalDate,
    val tasks: List<Task> = emptyList(),
    val loaded: Boolean = false,
)

/** Shared by Home, Karya and quick capture. */
class TasksViewModel(
    private val repository: TaskRepository,
    private val messenger: Messenger,
    currentDay: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    // Checked while a screen is visible, so lists move on when midnight passes.
    private val days = flow {
        while (true) {
            emit(currentDay())
            delay(DAY_CHECK_MILLIS)
        }
    }.distinctUntilChanged()

    val state = combine(repository.observeTasks(), days) { tasks, today ->
        TasksState(today, tasks, loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksState(currentDay()))

    fun capture(title: String, dueDate: LocalDate?, onCreated: (Task) -> Unit) {
        if (title.isBlank()) return
        viewModelScope.launch { onCreated(repository.capture(title, dueDate)) }
    }

    fun setDone(task: Task, done: Boolean) {
        viewModelScope.launch {
            repository.setDone(task.id, done)
            messenger.show(if (done) "Task completed" else "Task reopened") {
                // Keeps the first completion time when a reopened task is undone.
                repository.setCompletedAt(task.id, task.completedAt)
            }
        }
    }

    /** Moves a task forward in one step. The change is kept in its date history. */
    fun defer(task: Task, target: LocalDate) {
        viewModelScope.launch {
            repository.save(task.deferredTo(target))
            messenger.show("Moved to ${formatDay(target, state.value.today)}") { repository.save(task) }
        }
    }

    private companion object {
        const val DAY_CHECK_MILLIS = 30_000L
    }
}
