package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.AgendaKind
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.ProjectStatus
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TaskList
import com.oushnikbhaduri.jivanos.domain.completedOn
import com.oushnikbhaduri.jivanos.domain.focusedMillis
import com.oushnikbhaduri.jivanos.domain.focusedOn
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.formatTimer
import com.oushnikbhaduri.jivanos.domain.inList
import com.oushnikbhaduri.jivanos.domain.isDueOn
import com.oushnikbhaduri.jivanos.domain.isOverdueOn
import com.oushnikbhaduri.jivanos.domain.isPaused
import com.oushnikbhaduri.jivanos.domain.nextActivity
import com.oushnikbhaduri.jivanos.domain.progressText
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.AgendaCard
import com.oushnikbhaduri.jivanos.ui.BarSpace
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.GrowBar
import com.oushnikbhaduri.jivanos.ui.IconTile
import com.oushnikbhaduri.jivanos.ui.JivanCard
import com.oushnikbhaduri.jivanos.ui.LinkCard
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.Ring
import com.oushnikbhaduri.jivanos.ui.ScreenHeader
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TaskCard
import com.oushnikbhaduri.jivanos.ui.Waiting
import com.oushnikbhaduri.jivanos.ui.arriving
import com.oushnikbhaduri.jivanos.ui.calendar.CalendarState
import com.oushnikbhaduri.jivanos.ui.focus.FocusScreenState
import com.oushnikbhaduri.jivanos.ui.habits.HabitRow
import com.oushnikbhaduri.jivanos.ui.opensPage
import com.oushnikbhaduri.jivanos.ui.reflection.IntentionCard
import com.oushnikbhaduri.jivanos.ui.rememberLasting
import com.oushnikbhaduri.jivanos.ui.sleep.SleepState
import com.oushnikbhaduri.jivanos.ui.sleep.homeText
import com.oushnikbhaduri.jivanos.ui.softShadow
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.moving
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM")

private const val DAY = 86_400_000L

@Composable
fun HomeScreen(
    state: TasksState,
    calendar: CalendarState,
    name: String,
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
    projects: List<Project>,
    onOpenProject: (Project) -> Unit,
    sleep: SleepState,
    onOpenSleep: () -> Unit,
    onOpenInsights: () -> Unit,
) {
    val open = state.tasks.inList(TaskList.TODAY, state.today)
    val lasting = rememberLasting(open)
    val finished = state.tasks.completedOn(state.today, ZoneId.systemDefault(), state.occurrences)
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = BarSpace),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "head") {
            val greeting = when (calendar.now.hour) {
                in 4..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                else -> "Good evening"
            }
            if (name.isEmpty()) {
                ScreenHeader(greeting, state.today.format(longDay)) { ActionIcon(R.drawable.ic_insights, "Insights", onOpenInsights) }
            } else {
                ScreenHeader(name, greeting) { ActionIcon(R.drawable.ic_insights, "Insights", onOpenInsights) }
            }
        }
        item(key = "hero") {
            Hero(finished, open.size, open.count { it.isOverdueOn(state.today) }, focus, state, onOpenFocus, arriving(1))
        }
        sleep.homeText(state.today, calendar.now.hour)?.let { (title, text) ->
            item(key = "sleep") { LinkCard(title, text, R.drawable.ic_moon, Area.VIOLET, onOpenSleep) }
        }
        item(key = "intention") { IntentionCard(intention, onOpenReflection) }
        if (!state.loaded) item(key = "waiting") { Waiting() }
        val next = calendar.agenda.on(state.today).nextActivity(calendar.now)
        if (next != null) {
            item(key = "next") {
                val label = if (next.start <= calendar.now) "Now" else "Next"
                AgendaCard(next, state.today, { onOpenItem(next) }, label)
            }
        }
        item(key = "tasks") { SectionLabel("Today's tasks") }
        val tasks = lasting.shown(open)
        if (state.loaded && tasks.isEmpty()) {
            item(key = "none") { EmptyNote("Nothing planned for today", "Tap + to add something, or enjoy the space.") }
        }
        itemsIndexed(tasks, key = { _, task -> task.id }) { index, task ->
            TaskCard(
                task,
                state.today,
                {
                    if (it) lasting.finish(task)
                    onDoneChange(task, it)
                },
                { onOpenTask(task) },
                arriving(index + 2),
                onDefer = { onDefer(task, it) },
            )
        }
        // Deadlines are left out, because those tasks are listed above.
        val agenda = calendar.agenda.on(state.today)
            .filter { it.kind != AgendaKind.DEADLINE && it != next && it.end > calendar.now }
        if (agenda.isNotEmpty()) {
            item(key = "later") { SectionLabel("Later today") }
            items(agenda, key = { "${it.kind}-${it.id}-${it.start}" }) { AgendaCard(it, state.today, { onOpenItem(it) }) }
        }
        val dueHabits = habits.filter { it.archivedAt == null && it.isDueOn(state.today) }
        if (dueHabits.isNotEmpty()) {
            item(key = "habits") { SectionLabel("Today's habits") }
            items(dueHabits, key = { "habit-${it.id}" }) { habit ->
                HabitRow(habit, state.today, { onHabitDone(habit, it) }) { onOpenHabit(habit) }
            }
        }
        val active = projects.filter { it.archivedAt == null && it.status == ProjectStatus.ACTIVE }
        if (active.isNotEmpty()) {
            item(key = "projects") {
                SectionLabel("In progress")
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) { active.take(8).forEach { ProjectTile(it, state.tasks) { onOpenProject(it) } } }
            }
        }
        val areas = state.tasks.filter { it.archivedAt == null && it.category != null }
            .filter { !it.isDone || it.completedAt!! >= System.currentTimeMillis() - 30 * DAY }
            .groupBy { it.category!! }.entries.sortedByDescending { it.value.size }.take(4)
        if (areas.isNotEmpty()) {
            item(key = "areas") {
                SectionLabel("Areas")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    areas.forEach { (category, all) -> AreaCard(category, all.count { it.isDone }, all.size) }
                }
            }
        }
    }
}

private val longDay = DateTimeFormatter.ofPattern("EEEE, d MMMM")

/** The day at a glance: what is done, and the way into focus. */
@Composable
private fun Hero(
    finished: Int,
    open: Int,
    overdue: Int,
    focus: FocusScreenState,
    state: TasksState,
    onOpenFocus: () -> Unit,
    modifier: Modifier,
) {
    val look = LocalLook.current
    val shape = MaterialTheme.shapes.extraLarge
    val total = finished + open
    // Large text needs the whole width, and the ring only repeats the words.
    val roomy = LocalDensity.current.fontScale <= 1.3f
    Row(
        modifier.fillMaxWidth().softShadow(shape).clip(shape)
            .background(Brush.linearGradient(listOf(look.heroStart, look.heroEnd)))
            .drawBehind {
                drawCircle(look.onHero.copy(alpha = .06f), size.width * .32f, Offset(size.width * .95f, size.height * .05f))
                drawCircle(look.onHero.copy(alpha = .05f), size.width * .22f, Offset(size.width * .1f, size.height * 1.05f))
            }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (total == 0) "A free day so far" else "$finished of $total tasks done today",
                style = MaterialTheme.typography.titleLarge, color = look.onHero,
            )
            if (overdue > 0) Text("$overdue overdue", style = MaterialTheme.typography.bodyMedium, color = look.onHero)
            Text(focus.line(state), style = MaterialTheme.typography.bodyMedium, color = look.onHero)
            Button(
                onClick = onOpenFocus,
                colors = ButtonDefaults.buttonColors(look.accent, look.onAccent),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Icon(painterResource(R.drawable.ic_focus), contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
                Text(focus.action())
            }
        }
        if (roomy) SunRing(if (total == 0) 0f else finished.toFloat() / total, Modifier.padding(start = 12.dp))
    }
}

private fun FocusScreenState.action(): String = when {
    toReview != null -> "Answer about focus"
    active != null || onBreak != null -> "Open focus"
    else -> "Start focus"
}

private fun FocusScreenState.line(state: TasksState): String {
    val today = "${formatFocus(sessions.focusedOn(state.today, ZoneId.systemDefault(), now))} focused today"
    val session = active ?: return if (onBreak != null) "On a break · $today" else today
    val name = state.tasks.find { it.id == session.taskId }?.title ?: "Focusing"
    val left = session.plannedMinutes?.let { "${formatTimer(it * 60_000L - session.focusedMillis(now))} left" }
    return listOfNotNull(name, if (session.isPaused) "paused" else left).joinToString(" · ")
}

/** Progress as a path, with a small sun at the place reached. */
@Composable
private fun SunRing(progress: Float, modifier: Modifier) {
    val look = LocalLook.current
    val shown by animateFloatAsState(progress, moving(tween(900)), label = "sun")
    Box(modifier.size(96.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val line = 8.dp.toPx()
            drawCircle(look.onHero.copy(alpha = .22f), style = Stroke(line))
            drawArc(look.accent, -90f, 360 * shown, false, style = Stroke(line, cap = StrokeCap.Round))
            val angle = (shown * 360 - 90) * PI.toFloat() / 180
            val at = Offset(center.x + cos(angle) * size.width / 2, center.y + sin(angle) * size.height / 2)
            drawCircle(look.accent.copy(alpha = .35f), 12.dp.toPx(), at)
            drawCircle(look.onHero, 7.dp.toPx(), at)
        }
        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = look.onHero)
    }
}

@Composable
private fun ProjectTile(project: Project, tasks: List<Task>, onOpen: () -> Unit) {
    val colors = LocalLook.current.area(Area.of(project.name))
    val own = tasks.filter { it.projectId == project.id }
    JivanCard(Modifier.width(220.dp).fillMaxHeight().opensPage("project-${project.id}"), onOpen, colors.soft) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Project", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
            }
            Text(project.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            GrowBar(if (own.isEmpty()) 0f else own.count { it.isDone }.toFloat() / own.size, colors.ink, MaterialTheme.colorScheme.surface)
            Text(project.progressText(tasks), style = MaterialTheme.typography.bodySmall, color = colors.ink)
        }
    }
}

@Composable
private fun AreaCard(category: String, done: Int, total: Int) {
    val colors = LocalLook.current.area(Area.of(category))
    PaperCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(R.drawable.ic_karya, colors)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(category, style = MaterialTheme.typography.titleMedium)
                Text(
                    "$done of $total done in 30 days", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Ring(done.toFloat() / total, colors.ink, colors.soft, size = 48.dp, width = 5.dp) {
                Text("${done * 100 / total}%", style = MaterialTheme.typography.labelSmall, color = colors.ink, modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}
