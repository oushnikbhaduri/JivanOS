package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.TaskRepository
import com.oushnikbhaduri.jivanos.domain.OccurrenceState
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Recurrence
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.parseTags
import com.oushnikbhaduri.jivanos.ui.Messenger
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the form shows. Text fields stay as typed until the task is saved. */
data class TaskDraft(
    val title: String = "",
    val notes: String = "",
    val priority: Priority = Priority.NORMAL,
    val category: String = "",
    val tags: String = "",
    val startDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val estimate: String = "",
    val subtasks: List<Subtask> = emptyList(),
    val newSubtask: String = "",
    val reminderTime: LocalTime? = null,
    val recurrence: Recurrence? = null,
    val projectId: String? = null,
    val waitsFor: Set<String> = emptySet(),
    val doing: Boolean = false,
) : Serializable {
    val problem: String?
        get() = when {
            title.isBlank() -> "Give the task a title."
            startDate != null && dueDate != null && startDate > dueDate ->
                "The start date is after the due date."
            recurrence != null && dueDate == null -> "A repeating task needs a due date."
            estimate.isNotBlank() && (estimate.toIntOrNull() ?: 0) <= 0 ->
                "Enter the estimate as whole minutes, such as 45."
            subtasks.any { it.title.isBlank() } -> "Give every subtask a title, or remove it."
            else -> null
        }

    /** Moves the text waiting in the "new subtask" field into the list. */
    fun withNewSubtaskAdded(): TaskDraft = if (newSubtask.isBlank()) {
        copy(newSubtask = "")
    } else {
        copy(
            subtasks = subtasks + Subtask(UUID.randomUUID().toString(), newSubtask.trim()),
            newSubtask = "",
        )
    }

    fun applyTo(task: Task): Task {
        val edited = applyFieldsTo(task)
        val due = dueDate
        return when {
            recurrence == null || due == null -> edited.copy(recurrence = null, occurrenceDay = null)
            // With the same rule, a new date moves only this occurrence.
            recurrence == task.recurrence -> edited
            else -> {
                val rule = recurrence.copy(start = due)
                val first = rule.days().firstOrNull() ?: due
                edited.copy(recurrence = rule, dueDate = first, occurrenceDay = first)
            }
        }
    }

    private fun applyFieldsTo(task: Task): Task = task.copy(
        title = title.trim(),
        notes = notes.trim(),
        priority = priority,
        category = category.trim().ifEmpty { null },
        tags = parseTags(tags),
        startDate = startDate,
        dueDate = dueDate,
        estimateMinutes = estimate.toIntOrNull(),
        subtasks = subtasks.map { it.copy(title = it.title.trim()) },
        projectId = projectId,
        doingAt = if (doing) task.doingAt ?: System.currentTimeMillis() else null,
    )
}

fun Task.toDraft(reminderTime: LocalTime? = null) = TaskDraft(
    title = title,
    notes = notes,
    priority = priority,
    category = category.orEmpty(),
    tags = tags.joinToString(", "),
    startDate = startDate,
    dueDate = dueDate,
    estimate = estimateMinutes?.toString().orEmpty(),
    subtasks = subtasks,
    reminderTime = reminderTime,
    recurrence = recurrence,
    projectId = projectId,
    waitsFor = waitsFor,
    doing = doingAt != null,
)

data class EditorState(
    val task: Task? = null,
    val draft: TaskDraft = TaskDraft(),
    /** The form as it was opened, to notice unsaved changes. */
    val original: TaskDraft = draft,
    val missing: Boolean = false,
    val saving: Boolean = false,
) {
    val hasChanges: Boolean get() = draft != original
}

class TaskEditorViewModel(
    private val taskId: String,
    private val repository: TaskRepository,
    private val calendar: CalendarRepository,
    private val messenger: Messenger,
    /** Keeps the form when Android closes the app in the background. */
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(EditorState())
    val state = mutableState.asStateFlow()

    val dateChanges = repository.observeDateChanges(taskId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val task = repository.find(taskId)
            mutableState.value =
                if (task == null) {
                    EditorState(missing = true)
                } else {
                    val minute = calendar.reminderTimes(ReminderOwner.TASK, taskId).firstOrNull()?.minuteOfDay
                    val original = task.toDraft(minute?.let { LocalTime.ofSecondOfDay(it * 60L) })
                    EditorState(task, saved["draft"] ?: original, original)
                }
        }
    }

    fun edit(change: (TaskDraft) -> TaskDraft) {
        mutableState.update { it.copy(draft = change(it.draft)) }
        saved["draft"] = mutableState.value.draft
    }

    fun save(onSaved: () -> Unit) {
        val current = mutableState.value
        val task = current.task ?: return
        val draft = current.draft.withNewSubtaskAdded()
        if (draft.problem != null || current.saving) return
        mutableState.value = current.copy(draft = draft, saving = true)
        viewModelScope.launch {
            repository.save(draft.applyTo(task))
            val reminder = draft.reminderTime?.takeIf { draft.dueDate != null }
            calendar.saveTaskReminder(taskId, reminder?.let { it.toSecondOfDay() / 60 })
            val linked = repository.setWaitsFor(taskId, draft.waitsFor)
            messenger.show(if (linked) "Task saved" else "Task saved. A circular link was left out.")
            onSaved()
        }
    }

    val occurrences = repository.observeOccurrences()
        .map { all -> all.filter { it.taskId == taskId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun skipOccurrence(onFinished: () -> Unit) {
        val task = mutableState.value.task ?: return
        viewModelScope.launch {
            messenger.show("Skipped this one", repository.finishOccurrence(task, OccurrenceState.SKIPPED))
            onFinished()
        }
    }

    fun separateOccurrence(onFinished: () -> Unit) {
        val task = mutableState.value.task ?: return
        viewModelScope.launch {
            repository.separateOccurrence(task)
            messenger.show("This one is now a task of its own")
            onFinished()
        }
    }

    fun setArchived(archived: Boolean, onFinished: () -> Unit) {
        viewModelScope.launch {
            repository.setArchived(taskId, archived)
            messenger.show(if (archived) "Task archived" else "Task moved out of the archive") {
                repository.setArchived(taskId, !archived)
            }
            onFinished()
        }
    }

    fun delete(onFinished: () -> Unit) {
        viewModelScope.launch {
            repository.setDeleted(taskId, true)
            messenger.show("Task deleted") { repository.setDeleted(taskId, false) }
            onFinished()
        }
    }
}
