package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private enum class CaptureDay(val label: String, val offset: Long?) {
    NONE("No date", null),
    TODAY("Today", 0),
    TOMORROW("Tomorrow", 1),
}

@Composable
fun QuickCaptureSheet(
    today: LocalDate,
    onAdd: (title: String, dueDate: LocalDate?) -> Unit,
    onAddDetails: (title: String, dueDate: LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        QuickCaptureForm(today, onAdd, onAddDetails)
    }
}

/** Stays open after each task, so several can be captured in a row. */
@Composable
fun QuickCaptureForm(
    today: LocalDate,
    onAdd: (title: String, dueDate: LocalDate?) -> Unit,
    onAddDetails: (title: String, dueDate: LocalDate?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf(CaptureDay.NONE) }
    var lastAdded by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun dueDate() = day.offset?.let(today::plusDays)
    fun add() {
        if (title.isBlank()) return
        onAdd(title, dueDate())
        lastAdded = title.trim()
        title = ""
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "New task",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("What needs doing?") },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { add() }),
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CaptureDay.entries.forEach { option ->
                FilterChip(
                    selected = option == day,
                    onClick = { day = option },
                    label = { Text(option.label) },
                )
            }
        }
        lastAdded?.let {
            Text(
                text = "Added: $it",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { onAddDetails(title, dueDate()) }, enabled = title.isNotBlank()) {
                Text("Add details")
            }
            Button(onClick = ::add, enabled = title.isNotBlank()) { Text("Add task") }
        }
    }
}
