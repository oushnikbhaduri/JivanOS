package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.AgendaKind
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TaskList
import com.oushnikbhaduri.jivanos.domain.completedOn
import com.oushnikbhaduri.jivanos.domain.inList
import com.oushnikbhaduri.jivanos.domain.isDueOn
import com.oushnikbhaduri.jivanos.domain.nextActivity
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.AgendaCard
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.ScreenHeader
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TaskCard
import com.oushnikbhaduri.jivanos.ui.calendar.CalendarState
import com.oushnikbhaduri.jivanos.ui.focus.FocusCard
import com.oushnikbhaduri.jivanos.ui.focus.FocusScreenState
import com.oushnikbhaduri.jivanos.ui.habits.HabitCard
import com.oushnikbhaduri.jivanos.ui.reflection.IntentionCard
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM")

@Composable
fun HomeScreen(
    state: TasksState,
    calendar: CalendarState,
    intention: String?,
    onOpenReflection: () -> Unit,
    focus: FocusScreenState,
    onOpenFocus: () -> Unit,
    habits: List<Habit>,
    onHabitDone: (Habit, Boolean) -> Unit,
    onOpenHabit: (Habit) -> Unit,
    onOpenItem: (AgendaItem) -> Unit,
    onDefer: (Task, LocalDate) -> Unit,
    onDoneChange: (Task, Boolean) -> Unit,
    onOpenTask: (Task) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenData: () -> Unit,
) {
    val todayTasks = state.tasks.inList(TaskList.TODAY, state.today)
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader("Home", state.today.format(fullDate)) {
                ActionIcon(R.drawable.ic_goal, "Goals", onOpenGoals)
                IconButton(onClick = onOpenData) {
                    Icon(
                        painterResource(R.drawable.ic_data),
                        contentDescription = "Backup and data",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item { IntentionCard(intention, onOpenReflection) }
        item {
            val done = state.tasks.completedOn(state.today, ZoneId.systemDefault(), state.occurrences)
            val inbox = state.tasks.inList(TaskList.INBOX, state.today).size
            val counts = listOf("Today" to todayTasks.size, "Done today" to done, "Inbox" to inbox)
            // With large text, three in a row would cut words apart.
            if (LocalDensity.current.fontScale > 1.3f) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    counts.forEach { (label, count) -> Count(label, count, Modifier.fillMaxWidth()) }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) { counts.forEach { (label, count) -> Count(label, count, Modifier.weight(1f)) } }
            }
        }
        item { FocusCard(focus, state.today, state.tasks, onOpenFocus) }
        val next = calendar.agenda.on(state.today).nextActivity(calendar.now)
        if (next != null) {
            item {
                val label = if (next.start <= calendar.now) "Now" else "Next"
                AgendaCard(next, state.today, { onOpenItem(next) }, label)
            }
        }
        // Deadlines are left out, because those tasks are listed below.
        val agenda = calendar.agenda.on(state.today)
            .filter { it.kind != AgendaKind.DEADLINE && it != next && it.end > calendar.now }
        if (agenda.isNotEmpty()) {
            item { SectionLabel("Later today") }
            items(agenda, key = { "${it.kind}-${it.id}-${it.start}" }) { AgendaCard(it, state.today, { onOpenItem(it) }) }
        }
        item { SectionLabel("Today's tasks") }
        if (state.loaded && todayTasks.isEmpty()) {
            item { EmptyNote("Nothing planned for today", "Tap New task to add something, or enjoy the space.") }
        }
        items(todayTasks, key = { it.id }) { task ->
            TaskCard(
                task,
                state.today,
                { onDoneChange(task, it) },
                { onOpenTask(task) },
                onDefer = { onDefer(task, it) },
            )
        }
        val dueHabits = habits.filter { it.archivedAt == null && it.isDueOn(state.today) }
        if (dueHabits.isNotEmpty()) {
            item { SectionLabel("Today's habits") }
            items(dueHabits, key = { "habit-${it.id}" }) { habit ->
                HabitCard(habit, state.today, { onHabitDone(habit, it) }, { onOpenHabit(habit) })
            }
        }
    }
}

@Composable
private fun Count(label: String, value: Int, modifier: Modifier) {
    PaperCard(modifier.fillMaxHeight().semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(14.dp)) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
