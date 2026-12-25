package com.oushnikbhaduri.jivanos.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.AgendaKind
import com.oushnikbhaduri.jivanos.domain.Priority
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.isOverdueOn
import com.oushnikbhaduri.jivanos.domain.summary
import com.oushnikbhaduri.jivanos.domain.timeText
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.AreaColors
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.moving
import com.oushnikbhaduri.jivanos.ui.theme.rememberTick
import java.time.LocalDate

/** The head of a main page. The menu opens from here. */
@Composable
fun ScreenHeader(title: String, subtitle: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionIcon(R.drawable.ic_menu, "Menu", LocalOpenMenu.current)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        actions()
    }
}

/** Opens the left menu from any main page. */
val LocalOpenMenu = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(top = 14.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** The chosen option is filled in, so it stands out clearly. */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tick = rememberTick()
    val back by animateColorAsState(if (selected) colors.primary else colors.surface, moving(tween(Motion.QUICK)), label = "chip")
    val front by animateColorAsState(if (selected) colors.onPrimary else colors.onSurface, moving(tween(Motion.QUICK)), label = "chip text")
    Surface(
        selected = selected,
        onClick = {
            if (!selected) tick()
            onClick()
        },
        shape = CircleShape,
        color = back,
        contentColor = front,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
    ) {
        Text(label, Modifier.padding(horizontal = 16.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PaperCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = JivanCard(modifier, content = content)

/** A card that opens another screen. */
@Composable
fun LinkCard(title: String, subtitle: String, icon: Int? = null, area: Area = Area.PINK, onOpen: () -> Unit) {
    JivanCard(Modifier.fillMaxWidth(), onOpen) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) IconTile(icon, LocalLook.current.area(area), Modifier.padding(end = 14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painterResource(R.drawable.ic_next), contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).size(20.dp),
            )
        }
    }
}

@Composable
fun EmptyNote(title: String, hint: String) {
    PaperCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_sun), contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(end = 16.dp).size(32.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The colour of a task follows its category. */
@Composable
fun Task.colors(): AreaColors = LocalLook.current.area(Area.of(category))

@Composable
fun TaskCard(
    task: Task,
    today: LocalDate,
    onDoneChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onDefer: ((LocalDate) -> Unit)? = null,
) {
    val colors = task.colors()
    val fade by animateColorAsState(
        if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        moving(tween(Motion.NORMAL)), label = "done",
    )
    JivanCard(modifier.opensPage("task-${task.id}").fillMaxWidth(), onOpen) {
        Row(Modifier.padding(start = 6.dp, end = if (onDefer == null) 16.dp else 4.dp, top = 8.dp, bottom = 12.dp)) {
            RoundCheck(task.isDone, colors, "${task.title} done", onChange = onDoneChange)
            Column(
                modifier = Modifier.weight(1f).padding(start = 4.dp, top = 11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                    color = fade,
                )
                val summary = task.summary(today)
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isOverdueOn(today)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (task.tags.isNotEmpty()) {
                    Text(
                        text = task.tags.joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink,
                    )
                }
                if (task.priority != Priority.NORMAL || task.isDoing) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (task.isDoing) Pill("Doing", LocalLook.current.area(Area.BLUE))
                        if (task.priority != Priority.NORMAL) PriorityLabel(task.priority)
                    }
                }
            }
            if (onDefer != null && !task.isDone) DeferButton(task.title, today, onDefer)
        }
    }
}

@Composable
fun Pill(text: String, colors: AreaColors) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = colors.ink,
        modifier = Modifier.background(colors.soft, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
private fun DeferButton(title: String, today: LocalDate, onDefer: (LocalDate) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    Box {
        PlainIcon(R.drawable.ic_defer, "Move $title to another day") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun choose(day: LocalDate) {
                open = false
                onDefer(day)
            }
            DropdownMenuItem(text = { Text("Tomorrow") }, onClick = { choose(today.plusDays(1)) })
            DropdownMenuItem(text = { Text("In one week") }, onClick = { choose(today.plusWeeks(1)) })
            DropdownMenuItem(
                text = { Text("Choose a day") },
                onClick = {
                    open = false
                    choosing = true
                },
            )
        }
    }
    if (choosing) DateDialog(today.plusDays(1), { choosing = false }, onDefer)
}

/** One event, planned task or deadline. The kind is written as well as drawn. */
@Composable
fun AgendaCard(item: AgendaItem, day: LocalDate, onOpen: () -> Unit, label: String? = null) {
    JivanCard(Modifier.fillMaxWidth(), onOpen) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(item.kind.icon, LocalLook.current.area(item.area))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                if (label != null) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalLook.current.area(item.area).ink,
                    )
                }
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                )
                Text(
                    listOfNotNull(
                        item.timeText(day).takeIf { item.kind != AgendaKind.DEADLINE },
                        item.kind.label,
                        item.category,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

val AgendaItem.area: Area
    get() = when {
        kind == AgendaKind.DEADLINE -> Area.ORANGE
        category != null -> Area.of(category)
        kind == AgendaKind.BLOCK -> Area.VIOLET
        else -> Area.BLUE
    }

val AgendaKind.icon: Int
    get() = when (this) {
        AgendaKind.EVENT -> R.drawable.ic_calendar
        AgendaKind.BLOCK -> R.drawable.ic_clock
        AgendaKind.DEADLINE -> R.drawable.ic_flag
    }

@Composable
private fun PriorityLabel(priority: Priority) {
    val look = LocalLook.current
    when (priority) {
        Priority.URGENT -> Pill(priority.label, AreaColors(look.heroStart, look.heroStart, look.onHero, look.heroStart))
        Priority.HIGH -> Pill(priority.label, look.area(Area.ORANGE))
        else -> Pill(priority.label, AreaColors(look.accent, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, look.accent))
    }
}
