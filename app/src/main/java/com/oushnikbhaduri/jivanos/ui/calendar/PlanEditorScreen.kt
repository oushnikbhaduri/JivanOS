package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.domain.timeText
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.RepeatFields
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TimeField
import com.oushnikbhaduri.jivanos.ui.fieldColors
import java.time.LocalDate

private val reminderChoices = listOf(
    0 to "At the start", 5 to "5 min before", 15 to "15 min before",
    30 to "30 min before", 60 to "1 h before", 1440 to "1 day before",
)

@Composable
fun PlanEditorScreen(
    state: PlanState,
    today: LocalDate,
    onEdit: ((PlanDraft) -> PlanDraft) -> Unit,
    onReminderAdded: () -> Unit,
    onSave: (saveAnyway: Boolean) -> Unit,
    onDismissConflicts: () -> Unit,
    onAnswer: (SeriesScope) -> Unit,
    onDismissQuestion: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var askToDiscard by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = state.hasChanges) { askToDiscard = true }
    LaunchedEffect(state.missing) { if (state.missing) onClose() }
    val draft = state.draft ?: return

    if (askToDiscard) {
        AlertDialog(
            onDismissRequest = { askToDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("Your changes have not been saved.") },
            confirmButton = { TextButton(onClick = onClose) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { askToDiscard = false }) { Text("Keep editing") } },
        )
    }
    if (state.question != null) {
        val deleting = state.question == SeriesQuestion.DELETE
        AlertDialog(
            onDismissRequest = onDismissQuestion,
            title = { Text(if (deleting) "Delete repeating event" else "Change repeating event") },
            text = { Text("Earlier days stay as they are.") },
            confirmButton = {
                TextButton(onClick = { onAnswer(SeriesScope.THIS_AND_LATER) }) { Text("This and later") }
            },
            dismissButton = { TextButton(onClick = { onAnswer(SeriesScope.ONLY_THIS) }) { Text("Only this one") } },
        )
    }
    if (state.conflicts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onDismissConflicts,
            title = { Text("This time is already used") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.conflicts.take(4).forEach { Text("${it.title}, ${it.timeText(it.start.toLocalDate())}") }
                    if (state.conflicts.size > 4) Text("and ${state.conflicts.size - 4} more")
                }
            },
            confirmButton = { TextButton(onClick = { onSave(true) }) { Text("Save anyway") } },
            dismissButton = { TextButton(onClick = onDismissConflicts) { Text("Change time") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIcon(R.drawable.ic_back, "Back") { if (state.hasChanges) askToDiscard = true else onClose() }
            Text(
                text = if (state.isBlock) "Planned time" else "Event",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            if (!state.isNew) ActionIcon(R.drawable.ic_delete, "Delete", onDelete)
        }
        PlanForm(draft, state.isBlock, { FreeTimes(state, draft, today, onEdit) }, today, onEdit, onReminderAdded, Modifier.weight(1f))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            draft.problem?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = { onSave(false) },
                enabled = draft.problem == null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }
    }
}

@Composable
private fun PlanForm(
    draft: PlanDraft,
    isBlock: Boolean,
    freeTimes: @Composable () -> Unit,
    today: LocalDate,
    onEdit: ((PlanDraft) -> PlanDraft) -> Unit,
    onReminderAdded: () -> Unit,
    modifier: Modifier,
) {
    val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isBlock) {
            Text(draft.title, style = MaterialTheme.typography.titleLarge)
            Text(
                "Time set aside to work on this. The deadline stays the same.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            freeTimes()
        } else {
            OutlinedTextField(
                colors = fieldColors(),
                shape = MaterialTheme.shapes.medium,
                value = draft.title,
                onValueChange = { text -> onEdit { it.copy(title = text) } },
                label = { Text("Title") },
                keyboardOptions = sentences,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().toggleable(draft.allDay, role = Role.Switch) { allDay ->
                    onEdit { it.copy(allDay = allDay) }
                }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("All day", Modifier.weight(1f))
                Switch(checked = draft.allDay, onCheckedChange = null)
            }
        }

        SectionLabel(if (draft.allDay) "Days" else "Start")
        DateField(if (draft.allDay) "First day" else "Day", draft.start.toLocalDate(), today) { day ->
            onEdit { it.startingAt(day.atTime(it.start.toLocalTime())) }
        }
        if (!draft.allDay) {
            TimeField("Start time", draft.start.toLocalTime()) { time ->
                onEdit { it.startingAt(it.start.toLocalDate().atTime(time)) }
            }
            SectionLabel("End")
        }
        DateField(if (draft.allDay) "Last day" else "End day", draft.end.toLocalDate(), today) { day ->
            onEdit { it.copy(end = day.atTime(it.end.toLocalTime())) }
        }
        if (!draft.allDay) {
            TimeField("End time", draft.end.toLocalTime()) { time ->
                onEdit { it.copy(end = it.end.toLocalDate().atTime(time)) }
            }
        }

        if (!isBlock) {
            RepeatFields(draft.recurrence, draft.start.toLocalDate(), today) { rule ->
                onEdit { it.copy(recurrence = rule) }
            }
        }

        SectionLabel("Reminders")
        if (draft.allDay) {
            TimeField(
                "On the first day",
                draft.reminderTime,
                onClear = { onEdit { it.copy(reminderTime = null) } },
            ) { time ->
                onEdit { it.copy(reminderTime = time) }
                onReminderAdded()
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                reminderChoices.forEach { (minutes, label) ->
                    val chosen = minutes in draft.minutesBefore
                    ChoiceChip(label, chosen) {
                        onEdit {
                            it.copy(minutesBefore = if (chosen) it.minutesBefore - minutes else it.minutesBefore + minutes)
                        }
                        if (!chosen) onReminderAdded()
                    }
                }
            }
        }

        if (!isBlock) {
            SectionLabel("Details")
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
        }
    }
}

@Composable
private fun FreeTimes(
    state: PlanState,
    draft: PlanDraft,
    today: LocalDate,
    onEdit: ((PlanDraft) -> PlanDraft) -> Unit,
) {
    val note = state.slotNote ?: return
    SectionLabel("Suggestions")
    Text(note, style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.slots.forEach { slot ->
            val day = formatDay(slot.start.toLocalDate(), today).replaceFirstChar(Char::uppercase)
            val times = "${formatTime(slot.start.toLocalTime())} to ${formatTime(slot.end.toLocalTime())}"
            ChoiceChip("$day, $times", draft.start == slot.start && draft.end == slot.end) {
                onEdit { it.copy(start = slot.start, end = slot.end) }
            }
        }
    }
}
