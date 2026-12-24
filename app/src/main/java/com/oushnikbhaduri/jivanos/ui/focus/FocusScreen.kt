package com.oushnikbhaduri.jivanos.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.FocusEventType
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.focusedMillis
import com.oushnikbhaduri.jivanos.domain.focusedOn
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.domain.formatTimer
import com.oushnikbhaduri.jivanos.domain.isPaused
import com.oushnikbhaduri.jivanos.domain.monday
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.NumberInput
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import java.time.LocalDate
import java.time.ZoneId

private enum class Preset(val label: String, val minutes: Int?, val breakMinutes: Int) {
    SHORT("25 min, 5 min break", 25, 5),
    LONG("50 min, 10 min break", 50, 10),
    CUSTOM("Custom", 45, 10),
    OPEN("No end time", null, 0),
}

/** What a session is about: a task, a project or nothing in particular. */
data class FocusSubject(val taskId: String? = null, val projectId: String? = null)

@Composable
fun FocusScreen(
    state: FocusScreenState,
    today: LocalDate,
    tasks: List<Task>,
    projects: List<Project>,
    initialTaskId: String?,
    actions: FocusViewModel,
    onStarted: () -> Unit,
    onClose: () -> Unit,
) {
    fun nameOf(session: FocusSession): String = tasks.find { it.id == session.taskId }?.title
        ?: projects.find { it.id == session.projectId }?.name ?: "Focus"

    Column {
        EditorHeader("Focus", onClose)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.toReview?.let { session ->
                PanelCard {
                    Text("${nameOf(session)} ended while your phone was off", style = MaterialTheme.typography.titleMedium)
                    Text("Did you focus for the full ${formatFocus(session.focusedMillis(state.now))}?")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { actions.review(session.id, true) }) { Text("Yes, keep it") }
                        OutlinedButton(onClick = { actions.review(session.id, false) }) { Text("No, remove it") }
                    }
                }
            }
            val active = state.active
            val onBreak = state.onBreak
            when {
                active != null -> Running(active, nameOf(active), state.now, actions)
                onBreak != null -> PanelCard {
                    Text("Break", style = MaterialTheme.typography.titleMedium)
                    BigTimer(formatTimer((onBreak.breakUntil ?: 0) - state.now))
                    Button(onClick = actions::endBreak) { Text("End break") }
                }
                else -> Setup(tasks, projects, initialTaskId, actions, onStarted)
            }
            Summary(state, today, ::nameOf)
        }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun BigTimer(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.displayLarge,
    fontWeight = FontWeight.Light,
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun Running(session: FocusSession, name: String, now: Long, actions: FocusViewModel) {
    var asking by rememberSaveable { mutableStateOf(false) }
    if (asking) {
        InterruptionDialog({ asking = false }) {
            actions.interrupted(it)
            asking = false
        }
    }
    val focused = session.focusedMillis(now)
    val planned = session.plannedMinutes?.let { it * 60_000L }
    PanelCard {
        Text(name, style = MaterialTheme.typography.titleLarge)
        BigTimer(formatTimer(if (planned == null) focused else planned - focused))
        if (planned != null) {
            LinearProgressIndicator(
                progress = { (focused.toFloat() / planned).coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val interruptions = session.events.count { it.type == FocusEventType.INTERRUPTION }
        Text(
            listOfNotNull(
                if (session.isPaused) "Paused" else "Focusing",
                "$interruptions interruptions".takeIf { interruptions > 0 },
                "The clock changed, so the time may be wrong".takeIf { session.clockChanged },
            ).joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (session.isPaused) {
                Button(onClick = actions::resume) { Text("Resume") }
            } else {
                Button(onClick = actions::pause) { Text("Pause") }
            }
            OutlinedButton(onClick = actions::finish) { Text("Finish") }
            OutlinedButton(onClick = { asking = true }) { Text("Interrupted") }
            TextButton(onClick = actions::cancel) { Text("Cancel") }
        }
    }
}

@Composable
private fun InterruptionDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var note by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What came up?") },
        text = { TextInput("Reason, optional", note) { note = it } },
        confirmButton = { TextButton(onClick = { onSave(note) }) { Text("Note it") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun Setup(
    tasks: List<Task>,
    projects: List<Project>,
    initialTaskId: String?,
    actions: FocusViewModel,
    onStarted: () -> Unit,
) {
    var preset by rememberSaveable { mutableStateOf(Preset.SHORT) }
    var minutes by rememberSaveable { mutableStateOf("45") }
    var rest by rememberSaveable { mutableStateOf("10") }
    var taskId by rememberSaveable { mutableStateOf(initialTaskId) }
    var projectId by rememberSaveable { mutableStateOf<String?>(null) }

    SectionLabel("Length")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Preset.entries.forEach { ChoiceChip(it.label, it == preset) { preset = it } }
    }
    if (preset == Preset.CUSTOM) {
        NumberInput("Focus minutes", minutes) { minutes = it }
        NumberInput("Break minutes", rest) { rest = it }
    }
    SectionLabel("Working on")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Nothing specific", taskId == null && projectId == null) {
            taskId = null
            projectId = null
        }
        projects.filter { it.archivedAt == null }.forEach { project ->
            ChoiceChip("Project: ${project.name}", project.id == projectId) {
                projectId = project.id
                taskId = null
            }
        }
        val open = tasks.filter { !it.isDone && it.archivedAt == null }
            .sortedWith(compareByDescending<Task> { it.id == initialTaskId }.thenBy { it.dueDate ?: LocalDate.MAX })
        open.take(12).forEach { task ->
            ChoiceChip(task.title, task.id == taskId) {
                taskId = task.id
                projectId = null
            }
        }
    }
    val length = if (preset == Preset.CUSTOM) minutes.toIntOrNull() ?: 0 else preset.minutes
    Button(
        onClick = {
            val pause = if (preset == Preset.CUSTOM) rest.toIntOrNull() ?: 0 else preset.breakMinutes
            val project = projectId ?: tasks.find { it.id == taskId }?.projectId
            actions.start(length, pause, taskId, project)
            onStarted()
        },
        enabled = length == null || length > 0,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Start focus") }
}

@Composable
private fun Summary(state: FocusScreenState, today: LocalDate, nameOf: (FocusSession) -> String) {
    val zone = ZoneId.systemDefault()
    val week = (0L..6L).map(today.monday()::plusDays)
    val counted = state.sessions.filter { !it.cancelled && !it.needsReview }
    SectionLabel("Focused time")
    PanelCard {
        Line("Today", formatFocus(state.sessions.focusedOn(today, zone, state.now)))
        Line("This week", formatFocus(week.sumOf { state.sessions.focusedOn(it, zone, state.now) }))
        counted.filter { it.startedAt.toLocal(zone).toLocalDate() >= week.first() }
            .groupBy(nameOf).mapValues { (_, sessions) -> sessions.sumOf { it.focusedMillis(state.now) } }
            .entries.sortedByDescending { it.value }.take(5)
            .forEach { (name, millis) -> Line("Week: $name", formatFocus(millis)) }
    }
    val finished = counted.filter { it.endedAt != null }.take(10)
    if (finished.isEmpty()) {
        EmptyNote("No sessions yet", "Finished sessions appear here.")
        return
    }
    SectionLabel("Recent sessions")
    finished.forEach { session ->
        val start = session.startedAt.toLocal(zone)
        val reasons = session.events.filter { it.type == FocusEventType.INTERRUPTION }.map { it.note.ifEmpty { "interruption" } }
        Line(
            "${nameOf(session)}, ${formatDay(start.toLocalDate(), today)} ${formatTime(start.toLocalTime())}" +
                if (reasons.isEmpty()) "" else " (${reasons.joinToString()})",
            formatFocus(session.focusedMillis(state.now)),
        )
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

/** The way into focus from Home. Shows the running session, if any. */
@Composable
fun FocusCard(state: FocusScreenState, today: LocalDate, tasks: List<Task>, onOpen: () -> Unit) {
    val active = state.active
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (active == null) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
            contentColor = if (active == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_focus), contentDescription = null)
            Column(Modifier.padding(start = 14.dp)) {
                val focusedToday = formatFocus(state.sessions.focusedOn(today, ZoneId.systemDefault(), state.now))
                Text(
                    when {
                        state.toReview != null -> "A focus session needs your answer"
                        active != null -> tasks.find { it.id == active.taskId }?.title ?: "Focusing"
                        state.onBreak != null -> "On a break"
                        else -> "Start focus"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    when {
                        active?.isPaused == true -> "Paused · $focusedToday today"
                        active?.plannedMinutes != null -> {
                            val left = active.plannedMinutes * 60_000L - active.focusedMillis(state.now)
                            "${formatTimer(left)} left · $focusedToday today"
                        }
                        else -> "$focusedToday today"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
