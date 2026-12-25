package com.oushnikbhaduri.jivanos.ui.focus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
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
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.moving
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.hypot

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

    val active = state.active
    val onBreak = state.onBreak
    if (active == null && onBreak == null) {
        Column(Modifier.safeDrawingPadding()) {
            EditorHeader("Focus", onClose)
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                Setup(tasks, projects, initialTaskId, actions, onStarted)
                Summary(state, today, ::nameOf)
            }
        }
    } else {
        Immersed(onClose) {
            if (active != null) {
                Running(active, nameOf(active), state.now, actions)
            } else {
                Text("Break", style = MaterialTheme.typography.titleLarge)
                Orb(formatTimer((onBreak?.breakUntil ?: 0) - state.now), null, breathing = true)
                LightButton("End break", actions::endBreak)
            }
        }
    }
}

/** The calm full-screen view while time runs. It opens as a growing circle. */
@Composable
private fun Immersed(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val look = LocalLook.current
    val less = LocalLessMotion.current
    val open = remember { Animatable(if (less) 1f else 0f) }
    LaunchedEffect(Unit) { open.animateTo(1f, tween(520)) }
    Box(
        Modifier.fillMaxSize()
            .drawWithContent {
                if (open.value >= 1f) {
                    drawContent()
                } else {
                    val radius = hypot(size.width, size.height) * open.value
                    val circle = Path().apply { addOval(Rect(Offset(size.width / 2, size.height * .62f), radius)) }
                    clipPath(circle) { this@drawWithContent.drawContent() }
                }
            }
            .background(Brush.verticalGradient(listOf(look.heroStart, look.heroEnd)))
            .safeDrawingPadding(),
    ) {
        CompositionLocalProvider(LocalContentColor provides look.onHero) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                content = content,
            )
            IconButton(onClose, Modifier.padding(16.dp).background(look.onHero.copy(alpha = .16f), MaterialTheme.shapes.small)) {
                Icon(painterResource(R.drawable.ic_back), "Back", tint = look.onHero)
            }
        }
    }
}

/** The time inside slow, breathing circles. */
@Composable
private fun Orb(time: String, progress: Float?, breathing: Boolean) {
    val look = LocalLook.current
    val size = 270.dp
    val breath = if (breathing && !LocalLessMotion.current) {
        rememberInfiniteTransition(label = "breath").animateFloat(
            1f, 1.12f, infiniteRepeatable(tween(4_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }
    val shown by animateFloatAsState(progress ?: 0f, moving(tween(900)), label = "time")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            drawCircle(look.onHero.copy(alpha = .08f), r * .89f * breath.value)
            drawCircle(look.onHero.copy(alpha = .1f), r * .76f * (2f - breath.value).coerceAtMost(1.04f))
            val line = 5.dp.toPx()
            val inner = r * .7f
            drawCircle(look.onHero.copy(alpha = .22f), inner, style = Stroke(line))
            if (shown > 0) {
                drawArc(
                    look.accent, -90f, 360 * shown, false, Offset(center.x - inner, center.y - inner), Size(inner * 2, inner * 2),
                    style = Stroke(line, cap = StrokeCap.Round),
                )
            }
        }
        // The time has one size, because it must fit the circle.
        CompositionLocalProvider(LocalDensity provides LocalDensity.current.run { Density(density, fontScale.coerceAtMost(1.15f)) }) {
            Text(time, style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"), maxLines = 1)
        }
    }
}

@Composable
private fun LightButton(text: String, onClick: () -> Unit) {
    val look = LocalLook.current
    Button(onClick, colors = ButtonDefaults.buttonColors(look.onHero, look.heroStart), modifier = Modifier.widthIn(min = 200.dp).heightIn(min = 52.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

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
    Text(name, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    Orb(
        formatTimer(if (planned == null) focused else planned - focused),
        planned?.let { (focused.toFloat() / it).coerceIn(0f, 1f) },
        breathing = !session.isPaused,
    )
    val interruptions = session.events.count { it.type == FocusEventType.INTERRUPTION }
    Text(
        listOfNotNull(
            if (session.isPaused) "Paused" else "Focusing",
            "$interruptions interruptions".takeIf { interruptions > 0 },
            "The clock changed, so the time may be wrong".takeIf { session.clockChanged },
        ).joinToString(" · "),
        textAlign = TextAlign.Center,
    )
    if (session.isPaused) LightButton("Resume", actions::resume) else LightButton("Pause", actions::pause)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        val quiet = ButtonDefaults.textButtonColors(contentColor = LocalLook.current.onHero)
        TextButton(actions::finish, colors = quiet) { Text("Finish") }
        TextButton({ asking = true }, colors = quiet) { Text("Interrupted") }
        TextButton(actions::cancel, colors = quiet) { Text("Cancel") }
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
