package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.Goal
import com.oushnikbhaduri.jivanos.domain.OccurrenceState
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TaskDateChange
import com.oushnikbhaduri.jivanos.domain.TaskOccurrence
import com.oushnikbhaduri.jivanos.domain.describe
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.domain.possibleBlockers
import com.oushnikbhaduri.jivanos.domain.timeText
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.PlainIcon
import com.oushnikbhaduri.jivanos.ui.RepeatFields
import com.oushnikbhaduri.jivanos.ui.RoundCheck
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.Segments
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.TimeField
import com.oushnikbhaduri.jivanos.ui.fieldColors
import com.oushnikbhaduri.jivanos.ui.goals.GoalNames
import com.oushnikbhaduri.jivanos.ui.opensPage
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import java.time.LocalDate

private val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@Composable
fun TaskEditorScreen(
    state: EditorState,
    today: LocalDate,
    categories: List<String>,
    dateChanges: List<TaskDateChange>,
    plannedTime: List<AgendaItem>,
    onPlanTime: () -> Unit,
    onOpenBlock: (String) -> Unit,
    onReminderAdded: () -> Unit,
    occurrences: List<TaskOccurrence>,
    projects: List<Project>,
    /** Every task, to choose what this one waits for. */
    tasks: List<Task>,
    goals: List<Goal>,
    focusedMillis: Long,
    onFocus: () -> Unit,
    onSkip: () -> Unit,
    onSeparate: () -> Unit,
    onEdit: ((TaskDraft) -> TaskDraft) -> Unit,
    onSave: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var askToDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (state.hasChanges) askToDiscard = true else onClose() }
    BackHandler(enabled = state.hasChanges) { askToDiscard = true }
    LaunchedEffect(state.missing) { if (state.missing) onClose() }
    val task = state.task ?: return

    if (askToDiscard) {
        AlertDialog(
            onDismissRequest = { askToDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("Your changes to this task have not been saved.") },
            confirmButton = { TextButton(onClick = onClose) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { askToDiscard = false }) { Text("Keep editing") } },
        )
    }

    val colors = LocalLook.current.area(Area.of(state.draft.category))
    Column(Modifier.opensPage("task-${task.id}").fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
        Column(Modifier.fillMaxWidth().background(colors.soft, shape)) {
            EditorHeader("Task", leave) {
                val archived = task.archivedAt != null
                ActionIcon(R.drawable.ic_archive, if (archived) "Move out of archive" else "Archive") {
                    onArchive(!archived)
                }
                ActionIcon(R.drawable.ic_delete, "Delete", onDelete)
            }
            if (!task.isDone) {
                Segments(listOf(false, true), state.draft.doing, { if (it) "Doing" else "To do" }, Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) { doing ->
                    onEdit { it.copy(doing = doing) }
                }
            }
        }
        EditorForm(
            draft = state.draft,
            today = today,
            categories = categories,
            dateChanges = dateChanges,
            plannedTime = plannedTime,
            onPlanTime = onPlanTime,
            onOpenBlock = onOpenBlock,
            onReminderAdded = onReminderAdded,
            projects = projects,
            goals = {
                GoalNames(goals)
                WaitsFor(task.id, tasks, state.draft.waitsFor) { ids -> onEdit { it.copy(waitsFor = ids) } }
            },
            focus = { FocusPart(task.estimateMinutes, focusedMillis, onFocus) },
            seriesActions = {
                if (task.recurrence != null && !state.hasChanges) SeriesActions(occurrences, onSkip, onSeparate)
            },
            onEdit = onEdit,
            modifier = Modifier.weight(1f),
        )
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            state.draft.problem?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onSave,
                enabled = state.draft.problem == null && !state.saving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }
    }
}

@Composable
private fun EditorForm(
    draft: TaskDraft,
    today: LocalDate,
    categories: List<String>,
    dateChanges: List<TaskDateChange>,
    plannedTime: List<AgendaItem>,
    onPlanTime: () -> Unit,
    onOpenBlock: (String) -> Unit,
    onReminderAdded: () -> Unit,
    projects: List<Project>,
    goals: @Composable () -> Unit,
    focus: @Composable () -> Unit,
    seriesActions: @Composable () -> Unit,
    onEdit: ((TaskDraft) -> TaskDraft) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = draft.title,
            onValueChange = { text -> onEdit { it.copy(title = text) } },
            label = { Text("Title") },
            keyboardOptions = sentences,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = draft.notes,
            onValueChange = { text -> onEdit { it.copy(notes = text) } },
            label = { Text("Notes") },
            keyboardOptions = sentences,
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionLabel("Dates")
        DateField("Start", draft.startDate, today, onClear = { onEdit { it.copy(startDate = null) } }) { date ->
            onEdit { it.copy(startDate = date) }
        }
        DateField("Due", draft.dueDate, today, onClear = { onEdit { it.copy(dueDate = null) } }) { date ->
            onEdit { it.copy(dueDate = date) }
        }
        if (draft.dueDate != null) {
            TimeField(
                "Reminder on due day",
                draft.reminderTime,
                onClear = { onEdit { it.copy(reminderTime = null) } },
            ) { time ->
                onEdit { it.copy(reminderTime = time) }
                onReminderAdded()
            }
        }
        dateChanges.take(5).forEach {
            Text(
                it.describe(today),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        RepeatFields(draft.recurrence, draft.dueDate ?: today, today) { rule ->
            onEdit { it.copy(recurrence = rule, dueDate = if (rule == null) it.dueDate else it.dueDate ?: today) }
        }
        seriesActions()

        SectionLabel("Planned time")
        plannedTime.forEach { block ->
            val day = block.start.toLocalDate()
            TextButton(onClick = { onOpenBlock(block.id) }) {
                Text("${formatDay(day, today).replaceFirstChar(Char::uppercase)}, ${block.timeText(day)}")
            }
        }
        OutlinedButton(onClick = onPlanTime) { Text("Plan time") }
        focus()
        goals()
        val choices = projects.filter { it.archivedAt == null || it.id == draft.projectId }
        if (choices.isNotEmpty()) {
            SectionLabel("Project")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("None", draft.projectId == null) { onEdit { it.copy(projectId = null) } }
                choices.forEach { project ->
                    ChoiceChip(project.name, project.id == draft.projectId) { onEdit { it.copy(projectId = project.id) } }
                }
            }
        }

        SectionLabel("Priority")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Priority.entries.forEach { priority ->
                ChoiceChip(priority.label, priority == draft.priority) {
                    onEdit { it.copy(priority = priority) }
                }
            }
        }

        SectionLabel("Subtasks")
        draft.subtasks.forEach { subtask ->
            SubtaskRow(
                subtask = subtask,
                onChange = { changed ->
                    onEdit { d -> d.copy(subtasks = d.subtasks.map { if (it.id == changed.id) changed else it }) }
                },
                onRemove = {
                    onEdit { d -> d.copy(subtasks = d.subtasks.filterNot { it.id == subtask.id }) }
                },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                colors = fieldColors(),
                shape = MaterialTheme.shapes.medium,
                value = draft.newSubtask,
                onValueChange = { text -> onEdit { it.copy(newSubtask = text) } },
                label = { Text("New subtask") },
                singleLine = true,
                keyboardOptions = sentences.copy(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onEdit { it.withNewSubtaskAdded() } }),
                modifier = Modifier.weight(1f),
            )
            ActionIcon(R.drawable.ic_add, "Add subtask") { onEdit { it.withNewSubtaskAdded() } }
        }

        SectionLabel("Details")
        OutlinedTextField(
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = draft.estimate,
            onValueChange = { text -> onEdit { it.copy(estimate = text.trim()) } },
            label = { Text("Estimate in minutes") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = draft.category,
            onValueChange = { text -> onEdit { it.copy(category = text) } },
            label = { Text("Category") },
            singleLine = true,
            keyboardOptions = sentences,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.filter { it != draft.category.trim() }.take(6).forEach { category ->
                ChoiceChip(category, selected = false) { onEdit { it.copy(category = category) } }
            }
        }
        OutlinedTextField(
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = draft.tags,
            onValueChange = { text -> onEdit { it.copy(tags = text) } },
            label = { Text("Tags, separated by commas") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FocusPart(estimateMinutes: Int?, focusedMillis: Long, onFocus: () -> Unit) {
    if (focusedMillis > 0) {
        val estimate = estimateMinutes?.let { ". Estimate ${formatMinutes(it)}" }.orEmpty()
        Text(
            "Focused for ${formatFocus(focusedMillis)}$estimate",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    OutlinedButton(onClick = onFocus) { Text("Focus on this") }
}

@Composable
private fun SeriesActions(occurrences: List<TaskOccurrence>, onSkip: () -> Unit, onSeparate: () -> Unit) {
    fun count(state: OccurrenceState) = occurrences.count { it.state == state }
    if (occurrences.isNotEmpty()) {
        Text(
            "So far: ${count(OccurrenceState.DONE)} done, ${count(OccurrenceState.SKIPPED)} skipped, " +
                "${count(OccurrenceState.MISSED)} passed",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSkip) { Text("Skip this one") }
        OutlinedButton(onClick = onSeparate) { Text("Make this one separate") }
    }
}

@Composable
private fun SubtaskRow(subtask: Subtask, onChange: (Subtask) -> Unit, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundCheck(subtask.isDone, LocalLook.current.area(Area.BLUE), "Subtask ${subtask.title} done") { onChange(subtask.copy(isDone = it)) }
        OutlinedTextField(
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            value = subtask.title,
            onValueChange = { onChange(subtask.copy(title = it)) },
            keyboardOptions = sentences,
            modifier = Modifier.weight(1f),
        )
        PlainIcon(R.drawable.ic_close, "Remove subtask ${subtask.title}", onRemove)
    }
}

/** What must be done first. The task can still be completed at any time. */
@Composable
private fun WaitsFor(taskId: String, tasks: List<Task>, chosen: Set<String>, onChange: (Set<String>) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val possible = tasks.possibleBlockers(taskId)
    val current = tasks.filter { it.id in chosen }
    if (possible.isEmpty() && current.isEmpty()) return
    SectionLabel("Waits for")
    current.forEach { other ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(other.title + if (other.isDone) " (done)" else "", Modifier.weight(1f))
            PlainIcon(R.drawable.ic_close, "Stop waiting for ${other.title}") { onChange(chosen - other.id) }
        }
    }
    if (!choosing) {
        OutlinedButton(onClick = { choosing = true }) { Text("Choose a task to finish first") }
        return
    }
    TextInput("Find a task", search) { search = it }
    val found = possible.filter { it.id !in chosen && it.title.contains(search.trim(), ignoreCase = true) }
    if (found.isEmpty()) Text("No matching open task")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        found.take(8).forEach { other ->
            ChoiceChip(other.title, selected = false) {
                onChange(chosen + other.id)
                choosing = false
                search = ""
            }
        }
    }
}
