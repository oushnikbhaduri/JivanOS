package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.fieldColors
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.moving
import java.time.LocalDate

private enum class CaptureDay(val label: String, val offset: Long?) {
    NONE("No date", null),
    TODAY("Today", 0),
    TOMORROW("Tomorrow", 1),
}

@Composable
fun QuickCaptureSheet(
    today: LocalDate,
    categories: List<String>,
    onAdd: (title: String, dueDate: LocalDate?, category: String?) -> Unit,
    onAddDetails: (title: String, dueDate: LocalDate?, category: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        QuickCaptureForm(today, categories, onAdd, onAddDetails)
    }
}

/** Stays open after each task, so several can be captured in a row. */
@Composable
fun QuickCaptureForm(
    today: LocalDate,
    categories: List<String>,
    onAdd: (title: String, dueDate: LocalDate?, category: String?) -> Unit,
    onAddDetails: (title: String, dueDate: LocalDate?, category: String?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf(CaptureDay.NONE) }
    var lastAdded by rememberSaveable { mutableStateOf<String?>(null) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun dueDate() = day.offset?.let(today::plusDays)
    fun add() {
        if (title.isBlank()) return
        onAdd(title, dueDate(), category)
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
            color = MaterialTheme.colorScheme.onSurface,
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
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CaptureDay.entries.forEach { option ->
                ChoiceChip(option.label, option == day) { day = option }
            }
        }
        if (categories.isNotEmpty()) CategoryChoice(categories, category) { category = it }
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
            TextButton(onClick = { onAddDetails(title, dueDate(), category) }, enabled = title.isNotBlank()) {
                Text("Add details")
            }
            Button(onClick = ::add, enabled = title.isNotBlank()) { Text("Add task") }
        }
    }
}

/** A list that unfolds in place, with the colour of each area beside its name. */
@Composable
private fun CategoryChoice(categories: List<String>, chosen: String?, onChoose: (String?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 270f else 90f, moving(), label = "arrow")
    PaperCard(Modifier.fillMaxWidth().animateContentSize(moving())) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.DropdownList) { open = !open }.heightIn(min = 56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Area: ${chosen ?: "none"}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(
                painterResource(R.drawable.ic_next), if (open) "Close the list" else "Open the list",
                Modifier.size(20.dp).graphicsLayer { rotationZ = turn },
            )
        }
        if (open) {
            (listOf(null) + categories.take(8)).forEach { option ->
                Row(
                    Modifier.fillMaxWidth().selectable(option == chosen, role = Role.RadioButton) {
                        onChoose(option)
                        open = false
                    }.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(14.dp).background(LocalLook.current.area(Area.of(option)).main, CircleShape))
                    Text(option ?: "None", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
