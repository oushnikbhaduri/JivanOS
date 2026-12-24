package com.oushnikbhaduri.jivanos.ui.habits

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.CalendarRepository
import com.oushnikbhaduri.jivanos.data.HabitRepository
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitSchedule
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.ReminderTime
import com.oushnikbhaduri.jivanos.domain.ScheduleKind
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DiscardDialog
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.ui.NumberInput
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.TimeField
import com.oushnikbhaduri.jivanos.ui.WeekdayChips
import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HabitDraft(
    val name: String = "",
    val unit: String = "minutes",
    val minimum: String = "10",
    val ideal: String = "",
    val kind: ScheduleKind = ScheduleKind.DAILY,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val times: String = "3",
    val routine: String = "",
    val reminder: LocalTime? = null,
) : Serializable {
    val problem: String?
        get() = when {
            name.isBlank() -> "Give the habit a name."
            unit.isBlank() -> "Say what you count, such as minutes or pages."
            (minimum.toIntOrNull() ?: 0) < 1 -> "The minimum must be 1 or more."
            ideal.isNotEmpty() && ideal.toInt() < minimum.toInt() -> "The ideal is below the minimum."
            kind == ScheduleKind.WEEKDAYS && weekdays.isEmpty() -> "Choose at least one day."
            kind == ScheduleKind.TIMES_PER_WEEK && (times.toIntOrNull() ?: 0) !in 1..7 -> "Choose 1 to 7 times a week."
            else -> null
        }
}

data class HabitEditorState(val draft: HabitDraft = HabitDraft(), val original: HabitDraft = draft, val isNew: Boolean = true)

class HabitEditorViewModel(
    private val habitId: String?,
    private val habits: HabitRepository,
    private val calendar: CalendarRepository,
    private val messenger: Messenger,
    /** Keeps the form when Android closes the app in the background. */
    private val saved: SavedStateHandle,
    private val today: () -> LocalDate = LocalDate::now,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HabitEditorState(saved["draft"] ?: HabitDraft(), HabitDraft()))
    val state = mutableState.asStateFlow()
    private var habit: Habit? = null

    init {
        if (habitId != null) viewModelScope.launch { load(habitId) }
    }

    private suspend fun load(id: String) {
        val stored = habits.find(id) ?: return
        habit = stored
        val schedule = stored.schedules.maxByOrNull { it.from }
        val minute = calendar.reminderTimes(ReminderOwner.HABIT, id).firstOrNull()?.minuteOfDay
        val draft = HabitDraft(
            name = stored.name,
            unit = stored.unit,
            minimum = stored.minimum.toString(),
            ideal = stored.ideal?.toString().orEmpty(),
            kind = schedule?.kind ?: ScheduleKind.DAILY,
            weekdays = schedule?.weekdays.orEmpty(),
            times = (schedule?.timesPerWeek?.takeIf { it > 0 } ?: 3).toString(),
            routine = stored.routine.orEmpty(),
            reminder = minute?.let { LocalTime.ofSecondOfDay(it * 60L) },
        )
        mutableState.value = HabitEditorState(saved["draft"] ?: draft, draft, isNew = false)
    }

    fun edit(change: (HabitDraft) -> HabitDraft) {
        mutableState.update { it.copy(draft = change(it.draft)) }
        saved["draft"] = mutableState.value.draft
    }

    fun save(onSaved: () -> Unit) {
        val draft = mutableState.value.draft
        if (draft.problem != null) return
        viewModelScope.launch {
            val edited = (habit ?: Habit(UUID.randomUUID().toString(), "", "", 1)).copy(
                name = draft.name,
                unit = draft.unit,
                minimum = draft.minimum.toInt(),
                ideal = draft.ideal.toIntOrNull(),
                routine = draft.routine,
            )
            val schedule = HabitSchedule(
                from = today(),
                kind = draft.kind,
                weekdays = draft.weekdays.takeIf { draft.kind == ScheduleKind.WEEKDAYS }.orEmpty(),
                timesPerWeek = if (draft.kind == ScheduleKind.TIMES_PER_WEEK) draft.times.toInt() else 0,
            )
            habits.save(edited, schedule, today())
            val times = setOfNotNull(draft.reminder?.let { ReminderTime(minuteOfDay = it.toSecondOfDay() / 60) })
            calendar.saveReminders(ReminderOwner.HABIT, edited.id, times)
            messenger.show("Habit saved")
            onSaved()
        }
    }
}

@Composable
fun HabitEditorScreen(
    state: HabitEditorState,
    routines: List<String>,
    onEdit: ((HabitDraft) -> HabitDraft) -> Unit,
    onReminderAdded: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
) {
    val draft = state.draft
    val changed = draft != state.original
    var askToDiscard by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = changed) { askToDiscard = true }
    if (askToDiscard) DiscardDialog(onClose) { askToDiscard = false }

    Column(Modifier.fillMaxSize()) {
        EditorHeader(if (state.isNew) "New habit" else "Edit habit", { if (changed) askToDiscard = true else onClose() })
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextInput("Name", draft.name) { text -> onEdit { it.copy(name = text) } }

            SectionLabel("Target")
            TextInput("What you count", draft.unit) { text -> onEdit { it.copy(unit = text) } }
            NumberInput("Minimum, for a hard day", draft.minimum) { text -> onEdit { it.copy(minimum = text) } }
            NumberInput("Ideal, optional", draft.ideal) { text -> onEdit { it.copy(ideal = text) } }

            SectionLabel("When")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleKind.entries.forEach { kind ->
                    ChoiceChip(kind.label, kind == draft.kind) { onEdit { it.copy(kind = kind) } }
                }
            }
            when (draft.kind) {
                ScheduleKind.DAILY -> Unit
                ScheduleKind.WEEKDAYS -> WeekdayChips(draft.weekdays) { days -> onEdit { it.copy(weekdays = days) } }
                ScheduleKind.TIMES_PER_WEEK ->
                    NumberInput("Times each week", draft.times) { text -> onEdit { it.copy(times = text) } }
            }
            if (!state.isNew) {
                Text(
                    "A new schedule starts today. Earlier days keep the old one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionLabel("Routine and reminder")
            TextInput("Routine, such as Morning", draft.routine) { text -> onEdit { it.copy(routine = text) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                routines.filter { !it.equals(draft.routine.trim(), ignoreCase = true) }.forEach { name ->
                    ChoiceChip(name, selected = false) { onEdit { it.copy(routine = name) } }
                }
            }
            TimeField("Reminder", draft.reminder, onClear = { onEdit { it.copy(reminder = null) } }) { time ->
                onEdit { it.copy(reminder = time) }
                onReminderAdded()
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            draft.problem?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onSave, enabled = draft.problem == null, modifier = Modifier.fillMaxWidth()) { Text("Save") }
        }
    }
}
