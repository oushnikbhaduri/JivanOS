package com.oushnikbhaduri.jivanos.ui.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.PlanningRepository
import com.oushnikbhaduri.jivanos.domain.Agenda
import com.oushnikbhaduri.jivanos.domain.PlanTemplate
import com.oushnikbhaduri.jivanos.domain.Placement
import com.oushnikbhaduri.jivanos.domain.WorkDay
import com.oushnikbhaduri.jivanos.domain.firstDay
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.domain.placedOn
import com.oushnikbhaduri.jivanos.domain.templateItems
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.TimeField
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlanningState(
    val workDays: Map<DayOfWeek, WorkDay> = emptyMap(),
    val templates: List<PlanTemplate> = emptyList(),
)

class PlanningViewModel(
    private val planning: PlanningRepository,
    private val calendar: CalendarRepository,
    private val messenger: Messenger,
) : ViewModel() {
    val state = combine(planning.observeWorkDays(), planning.observeTemplates(), ::PlanningState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanningState())

    fun setWorkDay(day: WorkDay) {
        if (day.end <= day.start) {
            messenger.show("The end must be after the start.")
            return
        }
        viewModelScope.launch { planning.saveWorkDay(day) }
    }

    fun createTemplate(name: String, agenda: Agenda, first: LocalDate, days: Int) {
        val items = agenda.templateItems(first, days)
        if (items.isEmpty()) {
            messenger.show("There is nothing with a time to save.")
            return
        }
        viewModelScope.launch {
            planning.createTemplate(name, days, items)
            messenger.show("Template saved")
        }
    }

    fun deleteTemplate(template: PlanTemplate) {
        viewModelScope.launch {
            planning.setTemplateDeleted(template.id, true)
            messenger.show("Template deleted") { planning.setTemplateDeleted(template.id, false) }
        }
    }

    fun apply(placements: List<Placement>) {
        viewModelScope.launch {
            val undo = calendar.addPlacements(placements, ZoneId.systemDefault())
            messenger.show(if (placements.size == 1) "1 event added" else "${placements.size} events added", undo)
        }
    }
}

private fun Int.asTime(): LocalTime = LocalTime.ofSecondOfDay(coerceAtMost(1439) * 60L)

@Composable
fun PlanningScreen(
    state: PlanningState,
    agenda: Agenda,
    day: LocalDate,
    today: LocalDate,
    actions: PlanningViewModel,
    onClose: () -> Unit,
) {
    var using by rememberSaveable { mutableStateOf<String?>(null) }
    Column {
        EditorHeader("Working hours and templates", onClose)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("Templates")
            Text("A template keeps the times of a day or week, so you can plan the same shape again.")
            state.templates.forEach { template ->
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(template.name, style = MaterialTheme.typography.titleMedium)
                        val count = template.items.size
                        Text("${if (template.days == 7) "Week" else "Day"} · $count ${if (count == 1) "item" else "items"}")
                        if (using == template.id) {
                            UseTemplate(template, agenda, day, today, { using = null }) {
                                actions.apply(it)
                                using = null
                            }
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { using = template.id }) { Text("Use template") }
                                TextButton(onClick = { actions.deleteTemplate(template) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            NewTemplate(day, today) { name, days ->
                val first = if (days == 7) day.minusDays(day.dayOfWeek.value - 1L) else day
                actions.createTemplate(name, agenda, first, days)
            }

            SectionLabel("Working hours")
            Text("Free times are suggested only inside these hours.")
            state.workDays.values.forEach { WorkDayRow(it, actions::setWorkDay) }
        }
    }
}

@Composable
private fun NewTemplate(day: LocalDate, today: LocalDate, onCreate: (name: String, days: Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableStateOf(1) }
    if (!open) {
        OutlinedButton(onClick = { open = true }) { Text("New template from the calendar") }
        return
    }
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextInput("Template name", name) { name = it }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Only ${formatDay(day, today)}", days == 1) { days = 1 }
                ChoiceChip("The whole week", days == 7) { days = 7 }
            }
            Text("Planned tasks become events. All-day items and reminders are left out.")
            Row {
                Button(
                    onClick = {
                        onCreate(name, days)
                        open = false
                        name = ""
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Save template") }
                TextButton(onClick = { open = false }) { Text("Cancel") }
            }
        }
    }
}

/** Shows every line and what it overlaps before anything is added. */
@Composable
private fun UseTemplate(
    template: PlanTemplate,
    agenda: Agenda,
    initial: LocalDate,
    today: LocalDate,
    onCancel: () -> Unit,
    onApply: (List<Placement>) -> Unit,
) {
    var day by rememberSaveable { mutableStateOf(initial) }
    val placements = template.placedOn(day, agenda)
    DateField(if (template.days == 7) "Week of" else "Day", template.firstDay(day), today) { day = it }
    placements.forEach { placement ->
        val slot = placement.slot
        val weekday = slot.start.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        Column {
            Text("${if (template.days == 7) "$weekday, " else ""}${formatTime(slot.start.toLocalTime())} · ${placement.item.title}")
            if (placement.conflicts.isNotEmpty()) {
                Text(
                    "Overlaps ${placement.conflicts.joinToString { it.title }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
    val free = placements.filter { it.conflicts.isEmpty() }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onApply(placements) }) { Text("Add all ${placements.size}") }
        if (free.isNotEmpty() && free.size < placements.size) {
            OutlinedButton(onClick = { onApply(free) }) { Text("Add only the ${free.size} free") }
        }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun WorkDayRow(day: WorkDay, onChange: (WorkDay) -> Unit) {
    val name = day.day.getDisplayName(TextStyle.FULL, Locale.getDefault())
    Column {
        Row(
            modifier = Modifier.fillMaxWidth()
                .toggleable(day.isOn, role = Role.Switch) { onChange(day.copy(isOn = it)) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, Modifier.weight(1f))
            Switch(checked = day.isOn, onCheckedChange = null)
        }
        if (day.isOn) {
            TimeField("From", day.start.asTime()) { onChange(day.copy(start = it.toSecondOfDay() / 60)) }
            TimeField("To", day.end.asTime()) { onChange(day.copy(end = it.toSecondOfDay() / 60)) }
        }
    }
}
