package com.oushnikbhaduri.jivanos.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
import com.oushnikbhaduri.jivanos.ui.BarSpace
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateDialog
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.JivanCard
import com.oushnikbhaduri.jivanos.ui.NumberInput
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.Ring
import com.oushnikbhaduri.jivanos.ui.RoundCheck
import com.oushnikbhaduri.jivanos.ui.ScreenHeader
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.Segments
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.Waiting
import com.oushnikbhaduri.jivanos.ui.goals.GoalNames
import com.oushnikbhaduri.jivanos.ui.opensPage
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.AreaColors
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.rise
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
    // Large text needs the whole width for one habit.
    val columns = if (LocalDensity.current.fontScale > 1.3f) GridCells.Fixed(1) else GridCells.Adaptive(156.dp)
    val row: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    LazyVerticalGrid(
        columns = columns,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BarSpace),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = row) { ScreenHeader("Habits", "Abhyasa: steady practice") }
        item(span = row) { Segments(listOf(false, true), archived, { if (it) "Archive" else "Current" }) { archived = it } }
        if (!state.loaded) item(span = row) { Waiting() }
        if (state.loaded && shown.isEmpty()) {
            item(span = row) {
                if (archived) {
                    EmptyNote("Archive is empty", "Archived habits keep their history here.")
                } else {
                    EmptyNote("No habits yet", "Start with one small habit you can do on a hard day.")
                }
            }
        }
        due.groupBy { it.routine }.forEach { (routine, habits) ->
            item(key = "routine-$routine", span = row) {
                SectionLabel(routine ?: if (due.any { it.routine != null }) "Other habits" else "Today")
            }
            itemsIndexed(habits, key = { _, habit -> habit.id }) { index, habit ->
                HabitTile(habit, today, { onDone(habit, it) }, Modifier.rise(index)) { onOpen(habit) }
            }
        }
        if (resting.isNotEmpty()) {
            item(span = row) { SectionLabel("Not due today") }
            itemsIndexed(resting, key = { _, habit -> habit.id }) { index, habit ->
                HabitTile(habit, today, { onDone(habit, it) }, Modifier.rise(index)) { onOpen(habit) }
            }
        }
    }
}

@Composable
private fun Habit.colors(): AreaColors = LocalLook.current.area(Area.of(name))

/** How much of the day's minimum is reached. */
private fun Habit.reached(day: LocalDate): Float =
    if (isDoneOn(day)) 1f else (entries[day]?.takeIf { !it.skipped }?.amount ?: 0).toFloat() / minimum

@Composable
private fun HabitTile(habit: Habit, day: LocalDate, onDone: (Boolean) -> Unit, modifier: Modifier, onOpen: () -> Unit) {
    val colors = habit.colors()
    JivanCard(modifier.opensPage("habit-${habit.id}").fillMaxWidth(), onOpen) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Ring(habit.reached(day), colors.ink, colors.soft, size = 84.dp, width = 8.dp) {
                RoundCheck(habit.isDoneOn(day), colors, "${habit.name} done", onChange = onDone)
            }
            Text(habit.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                habit.progressText(day),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                habit.scheduleText(day),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            WeekDots(habit, day, colors)
        }
    }
}

/** The last seven days. A missed day is simply empty, without a warning colour. */
@Composable
private fun WeekDots(habit: Habit, today: LocalDate, colors: AreaColors) {
    val done = (6L downTo 0L).map { habit.isDoneOn(today.minusDays(it)) }
    Row(
        Modifier.padding(top = 4.dp).clearAndSetSemantics { contentDescription = "Done on ${done.count { it }} of the last 7 days" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        done.forEach {
            val shape = Modifier.size(9.dp)
            Box(if (it) shape.background(colors.ink, CircleShape) else shape.border(1.5.dp, colors.ink.copy(alpha = .45f), CircleShape))
        }
    }
}

/** A habit in a list, as on Home. */
@Composable
fun HabitRow(habit: Habit, day: LocalDate, onDone: (Boolean) -> Unit, onOpen: () -> Unit) {
    val colors = habit.colors()
    JivanCard(Modifier.opensPage("habit-${habit.id}").fillMaxWidth(), onOpen) {
        Row(Modifier.padding(start = 10.dp, end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Ring(habit.reached(day), colors.ink, colors.soft, size = 52.dp, width = 5.dp) {
                RoundCheck(habit.isDoneOn(day), colors, "${habit.name} done", onChange = onDone)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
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

    Column(Modifier.opensPage("habit-${habit.id}").fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
            MonthDots(habit, today)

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

/** Four weeks at a glance, oldest first. */
@Composable
private fun MonthDots(habit: Habit, today: LocalDate) {
    val colors = habit.colors()
    val first = today.monday().minusWeeks(3)
    val days = (0L..27L).map(first::plusDays)
    PaperCard(
        Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Done on ${days.count(habit::isDoneOn)} days in the last four weeks"
        },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            days.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    week.forEach { day ->
                        val done = habit.isDoneOn(day)
                        Box(
                            Modifier.size(32.dp).background(if (done) colors.ink else colors.soft.copy(alpha = if (day > today) .35f else 1f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                day.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, maxLines = 1,
                                color = if (done) colors.onInk else colors.ink,
                            )
                        }
                    }
                }
            }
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
