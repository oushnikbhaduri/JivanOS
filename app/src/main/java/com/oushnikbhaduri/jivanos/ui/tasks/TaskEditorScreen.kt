package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Subtask
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@Composable
fun TaskEditorScreen(
    state: EditorState,
    today: LocalDate,
    categories: List<String>,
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

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorIcon(R.drawable.ic_back, "Back", leave)
            Text(
                text = "Task",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            val archived = task.archivedAt != null
            EditorIcon(R.drawable.ic_archive, if (archived) "Move out of archive" else "Archive") {
                onArchive(!archived)
            }
            EditorIcon(R.drawable.ic_delete, "Delete", onDelete)
        }
        EditorForm(
            draft = state.draft,
            today = today,
            categories = categories,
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
    onEdit: ((TaskDraft) -> TaskDraft) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draft.title,
            onValueChange = { text -> onEdit { it.copy(title = text) } },
            label = { Text("Title") },
            keyboardOptions = sentences,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = draft.notes,
            onValueChange = { text -> onEdit { it.copy(notes = text) } },
            label = { Text("Notes") },
            keyboardOptions = sentences,
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionLabel("Dates")
        DateField("Start", draft.startDate, today) { date -> onEdit { it.copy(startDate = date) } }
        DateField("Due", draft.dueDate, today) { date -> onEdit { it.copy(dueDate = date) } }

        SectionLabel("Priority")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Priority.entries.forEach { priority ->
                FilterChip(
                    selected = priority == draft.priority,
                    onClick = { onEdit { it.copy(priority = priority) } },
                    label = { Text(priority.label) },
                )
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
                value = draft.newSubtask,
                onValueChange = { text -> onEdit { it.copy(newSubtask = text) } },
                label = { Text("New subtask") },
                singleLine = true,
                keyboardOptions = sentences.copy(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onEdit { it.withNewSubtaskAdded() } }),
                modifier = Modifier.weight(1f),
            )
            EditorIcon(R.drawable.ic_add, "Add subtask") { onEdit { it.withNewSubtaskAdded() } }
        }

        SectionLabel("Details")
        OutlinedTextField(
            value = draft.estimate,
            onValueChange = { text -> onEdit { it.copy(estimate = text.trim()) } },
            label = { Text("Estimate in minutes") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = draft.category,
            onValueChange = { text -> onEdit { it.copy(category = text) } },
            label = { Text("Category") },
            singleLine = true,
            keyboardOptions = sentences,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.filter { it != draft.category.trim() }.take(6).forEach { category ->
                FilterChip(
                    selected = false,
                    onClick = { onEdit { it.copy(category = category) } },
                    label = { Text(category) },
                )
            }
        }
        OutlinedTextField(
            value = draft.tags,
            onValueChange = { text -> onEdit { it.copy(tags = text) } },
            label = { Text("Tags, separated by commas") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SubtaskRow(subtask: Subtask, onChange: (Subtask) -> Unit, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = subtask.isDone,
            onCheckedChange = { onChange(subtask.copy(isDone = it)) },
            modifier = Modifier.semantics { contentDescription = "Subtask ${subtask.title} done" },
        )
        OutlinedTextField(
            value = subtask.title,
            onValueChange = { onChange(subtask.copy(title = it)) },
            keyboardOptions = sentences,
            modifier = Modifier.weight(1f),
        )
        EditorIcon(R.drawable.ic_close, "Remove subtask ${subtask.title}", onRemove)
    }
}

@Composable
private fun DateField(label: String, date: LocalDate?, today: LocalDate, onChange: (LocalDate?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.weight(1f)) {
            Text(if (date == null) "$label: not set" else "$label: ${formatDay(date, today)}")
        }
        if (date != null) {
            EditorIcon(R.drawable.ic_close, "Clear ${label.lowercase()} date") { onChange(null) }
        }
    }
    if (open) {
        // The Material picker describes days as UTC midnights.
        val picker = rememberDatePickerState(
            initialSelectedDateMillis =
                (date ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    enabled = picker.selectedDateMillis != null,
                    onClick = {
                        picker.selectedDateMillis?.let {
                            onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        open = false
                    },
                ) { Text("Set date") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        ) { DatePicker(picker) }
    }
}

@Composable
private fun EditorIcon(icon: Int, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), description, tint = MaterialTheme.colorScheme.primary)
    }
}
