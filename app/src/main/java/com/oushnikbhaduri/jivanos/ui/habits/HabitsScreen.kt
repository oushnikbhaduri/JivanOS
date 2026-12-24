package com.oushnikbhaduri.jivanos.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.Consistency
import com.oushnikbhaduri.jivanos.domain.Goal
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.HabitEntry
import com.oushnikbhaduri.jivanos.domain.ScheduleKind
import com.oushnikbhaduri.jivanos.domain.consistency
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.isDoneOn
import com.oushnikbhaduri.jivanos.domain.isDueOn
import com.oushnikbhaduri.jivanos.domain.monday
import com.oushnikbhaduri.jivanos.domain.progressText
import com.oushnikbhaduri.jivanos.domain.resultOn
import com.oushnikbhaduri.jivanos.domain.scheduleOn
import com.oushnikbhaduri.jivanos.domain.scheduleText
import com.oushnikbhaduri.jivanos.domain.streak
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateDialog
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.NumberInput
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.ScreenHeader
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.goals.GoalNames
import java.time.LocalDate

@Composable
fun HabitsScreen(
    state: HabitsState,
    today: LocalDate,
    onDone: (Habit, Boolean) -> Unit,
    onOpen: (Habit) -> Unit,
) {
    var archived by rememberSaveable { mutableStateOf(false) }
    val shown = state.habits.filter { (it.archivedAt != null) == archived }
    val (due, resting) = shown.partition { archived || it.isDueOn(today) }
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScreenHeader("Habits", "Abhyasa: steady practice") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Current", !archived) { archived = false }
                ChoiceChip("Archive", archived) { archived = true }
            }
        }
        if (state.loaded && shown.isEmpty()) {
            item {
                if (archived) {
                    EmptyNote("Archive is empty", "Archived habits keep their history here.")
                } else {
                    EmptyNote("No habits yet", "Start with one small habit you can do on a hard day.")
                }
            }
        }
        due.groupBy { it.routine }.forEach { (routine, habits) ->
            item(key = "routine-$routine") {
                SectionLabel(routine ?: if (due.any { it.routine != null }) "Other habits" else "Today")
            }
            items(habits, key = { it.id }) { habit ->
                HabitCard(habit, today, { onDone(habit, it) }, { onOpen(habit) })
            }
        }
        if (resting.isNotEmpty()) {
            item { SectionLabel("Not due today") }
            items(resting, key = { it.id }) { habit ->
                HabitCard(habit, today, { onDone(habit, it) }, { onOpen(habit) })
            }
        }
    }
}

@Composable
fun HabitCard(habit: Habit, day: LocalDate, onDone: (Boolean) -> Unit, onOpen: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = habit.isDoneOn(day),
                onCheckedChange = onDone,
                modifier = Modifier.semantics { contentDescription = "${habit.name} done" },
            )
            Column(Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${habit.progressText(day)} · ${habit.scheduleText(day)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun HabitDetailScreen(
    habit: Habit,
    today: LocalDate,
    onRecord: (LocalDate, HabitEntry?) -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    goals: List<Goal> = emptyList(),
) {
    var day by rememberSaveable { mutableStateOf(today) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) DateDialog(day, { choosing = false }) { day = minOf(it, today) }

    Column {
        EditorHeader(habit.name, onClose) {
            val archived = habit.archivedAt != null
            ActionIcon(R.drawable.ic_archive, if (archived) "Move out of archive" else "Archive") { onArchive(!archived) }
            ActionIcon(R.drawable.ic_delete, "Delete", onDelete)
        }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                listOfNotNull(habit.scheduleText(today), habit.routine).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GoalNames(goals)
            Statistics(habit, today)

            SectionLabel("Check in")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0L..2L).map(today::minusDays).forEach { option ->
                    ChoiceChip(formatDay(option, today).replaceFirstChar(Char::uppercase), option == day) { day = option }
                }
                val other = day < today.minusDays(2)
                ChoiceChip(if (other) formatDay(day, today) else "Another day", other) { choosing = true }
            }
            CheckIn(habit, day, onRecord)

            val history = habit.entries.values.sortedByDescending { it.day }.take(30)
            if (history.isNotEmpty()) SectionLabel("History")
            history.forEach { entry ->
                TextButton(onClick = { day = entry.day }) {
                    Text(
                        listOf(
                            formatDay(entry.day, today).replaceFirstChar(Char::uppercase),
                            habit.resultOn(entry.day).label + if (entry.skipped) "" else ", ${entry.amount} ${habit.unit}",
                            entry.note,
                        ).filter { it.isNotEmpty() }.joinToString(" · "),
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) { Text("Edit habit") }
                OutlinedButton(onClick = onMoveUp) { Text("Move earlier in list") }
            }
        }
    }
}

@Composable
private fun CheckIn(habit: Habit, day: LocalDate, onRecord: (LocalDate, HabitEntry?) -> Unit) {
    val entry = habit.entries[day]
    var amount by remember(day, entry) { mutableStateOf(entry?.takeIf { !it.skipped }?.amount?.toString().orEmpty()) }
    var note by remember(day, entry) { mutableStateOf(entry?.note.orEmpty()) }
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(habit.progressText(day), style = MaterialTheme.typography.titleSmall)
            NumberInput("Amount in ${habit.unit}", amount) { amount = it }
            TextInput("Note, optional", note) { note = it }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val number = amount.toIntOrNull()
                Button(onClick = { onRecord(day, HabitEntry(day, number ?: 0, note = note.trim())) }, enabled = number != null) {
                    Text("Save")
                }
                OutlinedButton(onClick = { onRecord(day, HabitEntry(day, 0, skipped = true, note = note.trim())) }) {
                    Text("Skip this day")
                }
                if (entry != null) TextButton(onClick = { onRecord(day, null) }) { Text("Clear") }
            }
        }
    }
}

@Composable
private fun Statistics(habit: Habit, today: LocalDate) {
    val weekly = habit.scheduleOn(today)?.kind == ScheduleKind.TIMES_PER_WEEK
    val streak = habit.streak(today)
    fun Consistency.text() = if (due == 0) "Nothing due yet" else "$done of $due"
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Fact("Current streak", "$streak ${if (weekly) "week" else "day"}${if (streak == 1) "" else "s"}")
            Fact("This week", habit.consistency(today.monday(), today, today).text())
            Fact("This month", habit.consistency(today.withDayOfMonth(1), today, today).text())
            Fact("Days done in total", habit.entries.keys.count(habit::isDoneOn).toString())
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
