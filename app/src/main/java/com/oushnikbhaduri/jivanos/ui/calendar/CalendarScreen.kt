package com.oushnikbhaduri.jivanos.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.AgendaKind
import com.oushnikbhaduri.jivanos.domain.Slot
import com.oushnikbhaduri.jivanos.domain.dragged
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.domain.inLanes
import com.oushnikbhaduri.jivanos.domain.monday
import com.oushnikbhaduri.jivanos.domain.shortName
import com.oushnikbhaduri.jivanos.domain.timeText
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.AgendaCard
import com.oushnikbhaduri.jivanos.ui.BarSpace
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.ScreenHeader
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.Segments
import com.oushnikbhaduri.jivanos.ui.Waiting
import com.oushnikbhaduri.jivanos.ui.area
import com.oushnikbhaduri.jivanos.ui.softShadow
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.moving
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private enum class CalendarMode(val label: String) { AGENDA("Agenda"), DAY("Day"), WEEK("Week"), MONTH("Month") }

private val monthName = DateTimeFormatter.ofPattern("MMMM yyyy")
private val shortDay = DateTimeFormatter.ofPattern("d MMM")
private val longDay = DateTimeFormatter.ofPattern("EEEE, d MMMM")
private val HourHeight = 64.dp
private const val AGENDA_DAYS = 30

@Composable
fun CalendarScreen(
    state: CalendarState,
    day: LocalDate,
    onDayChange: (LocalDate) -> Unit,
    onOpenItem: (AgendaItem) -> Unit,
    onMoveBlock: (AgendaItem, Slot) -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenReminders: () -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(CalendarMode.AGENDA) }
    val today = state.now.toLocalDate()
    fun move(steps: Long) = onDayChange(
        when (mode) {
            CalendarMode.MONTH -> day.plusMonths(steps)
            CalendarMode.WEEK -> day.plusWeeks(steps)
            else -> day.plusDays(steps)
        },
    )

    Column(Modifier.padding(horizontal = 20.dp)) {
        ScreenHeader("Calendar", "Events and planned time") {
            ActionIcon(R.drawable.ic_clock, "Working hours and templates", onOpenPlanning)
            ActionIcon(R.drawable.ic_bell, "Reminder settings", onOpenReminders)
        }
        Segments(CalendarMode.entries, mode, { it.label }) { mode = it }
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val unit = when (mode) {
                CalendarMode.MONTH -> "month"
                CalendarMode.WEEK -> "week"
                else -> "day"
            }
            ActionIcon(R.drawable.ic_previous, "Previous $unit") { move(-1) }
            Text(
                text = when (mode) {
                    CalendarMode.MONTH -> day.format(monthName)
                    CalendarMode.WEEK -> day.monday().let { "${it.format(shortDay)} to ${it.plusDays(6).format(shortDay)}" }
                    else -> day.format(longDay)
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            ActionIcon(R.drawable.ic_next, "Next $unit") { move(1) }
            TextButton(onClick = { onDayChange(today) }, enabled = day != today) { Text("Today") }
        }
        if (!state.loaded) Waiting()
        if (mode == CalendarMode.AGENDA || mode == CalendarMode.DAY) DayStrip(state, day, today, onDayChange)
        when (mode) {
            CalendarMode.AGENDA -> Agenda(state, day, today, onOpenItem)
            CalendarMode.DAY -> DayTimeline(state, day, onOpenItem, onMoveBlock)
            CalendarMode.WEEK -> Week(state, day, today, onDayChange, onOpenItem)
            CalendarMode.MONTH -> Month(state, day, today, onDayChange, onOpenItem)
        }
    }
}

/** The week of the chosen day as small cards. Large text keeps only the arrows above. */
@Composable
private fun DayStrip(state: CalendarState, day: LocalDate, today: LocalDate, onDayChange: (LocalDate) -> Unit) {
    if (LocalDensity.current.fontScale > 1.3f) return
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (0L..6L).map(day.monday()::plusDays).forEach { date ->
            val on = date == day
            val back by animateColorAsState(if (on) colors.primary else colors.surface, moving(tween(Motion.NORMAL)), label = "day")
            val front = if (on) colors.onPrimary else colors.onSurface
            val count = state.agenda.on(date).size
            val shape = MaterialTheme.shapes.medium
            val spoken = date.format(longDay) + (if (date == today) ", today" else "") + if (count == 0) ", nothing planned" else ", $count planned"
            Column(
                Modifier.weight(1f).softShadow(shape).clip(shape).background(back)
                    .then(if (date == today && !on) Modifier.border(1.5.dp, colors.primary, shape) else Modifier)
                    .selectable(on, role = Role.Tab) { onDayChange(date) }
                    .clearAndSetSemantics {
                        contentDescription = spoken
                        role = Role.Tab
                        selected = on
                        onClick {
                            onDayChange(date)
                            true
                        }
                    }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(date.dayOfWeek.shortName(), style = MaterialTheme.typography.labelSmall, color = front, maxLines = 1)
                Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, color = front, maxLines = 1)
                Box(Modifier.size(5.dp).background(if (count == 0) Color.Transparent else if (on) front else colors.tertiary, CircleShape))
            }
        }
    }
}

@Composable
private fun Agenda(state: CalendarState, from: LocalDate, today: LocalDate, onOpen: (AgendaItem) -> Unit) {
    val days = (0L until AGENDA_DAYS).map(from::plusDays)
        .map { it to state.agenda.on(it) }
        .filter { it.second.isNotEmpty() }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = BarSpace),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.loaded && days.isEmpty()) {
            EmptyNote("The next $AGENDA_DAYS days are open", "Tap +, or plan time from a task.")
        }
        days.forEach { (day, items) ->
            SectionLabel(formatDay(day, today).replaceFirstChar(Char::uppercase))
            items.forEach { AgendaCard(it, day, { onOpen(it) }) }
        }
    }
}

@Composable
private fun DayTimeline(
    state: CalendarState,
    day: LocalDate,
    onOpen: (AgendaItem) -> Unit,
    onMoveBlock: (AgendaItem, Slot) -> Unit,
) {
    val items = state.agenda.on(day)
    val timed = items.filter { !it.allDay }
    val scroll = rememberScrollState()
    val firstHour = (timed.minOfOrNull { if (it.start.toLocalDate() < day) 0 else it.start.hour } ?: 8)
        .minus(1).coerceAtLeast(0)
    val target = with(LocalDensity.current) { (HourHeight * firstHour).roundToPx() }
    LaunchedEffect(day, state.loaded) { scroll.scrollTo(target) }

    Column {
        val allDay = items.filter { it.allDay }
        if (allDay.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                allDay.forEach { ChoiceChip("${it.kind.label}: ${it.title}", selected = false) { onOpen(it) } }
            }
        }
        Column(Modifier.verticalScroll(scroll).padding(bottom = BarSpace)) {
            Box(Modifier.fillMaxWidth().height(HourHeight * 24)) {
                (0..23).forEach { hour ->
                    Row(Modifier.offset(y = HourHeight * hour)) {
                        Text(
                            text = formatTime(LocalTime.of(hour, 0)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(64.dp),
                        )
                        HorizontalDivider(Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                if (day == state.now.toLocalDate()) {
                    val minutes = state.now.hour * 60 + state.now.minute
                    val now = MaterialTheme.colorScheme.error
                    Row(Modifier.zIndex(1f).offset(y = HourHeight * (minutes / 60f) + 2.dp).padding(start = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(now, CircleShape))
                        HorizontalDivider(thickness = 2.dp, color = now)
                    }
                }
                BoxWithConstraints(Modifier.padding(start = 68.dp).fillMaxWidth()) {
                    timed.inLanes().forEach { lane ->
                        key(lane.item.kind, lane.item.id, lane.item.start) {
                            var preview by remember { mutableStateOf<Slot?>(null) }
                            val midnight = day.plusDays(1).atStartOfDay()
                            val start = preview?.start ?: maxOf(lane.item.start, day.atStartOfDay())
                            val end = preview?.end ?: minOf(lane.item.end, midnight)
                            // Only planned time inside this day can be dragged. The editor changes everything else.
                            val movable = lane.item.kind == AgendaKind.BLOCK && !lane.item.isDone &&
                                lane.item.start >= day.atStartOfDay() && lane.item.end <= midnight
                            val drag = if (movable) {
                                Modifier.dragInTime(lane.item, day, { preview = it }) { onMoveBlock(lane.item, it) }
                            } else {
                                Modifier
                            }
                            val from = Duration.between(day.atStartOfDay(), start).toMinutes()
                            val minutes = Duration.between(start, end).toMinutes()
                            val width = maxWidth / lane.columns
                            TimelineItem(
                                lane.item,
                                day,
                                Modifier.offset(x = width * lane.column, y = HourHeight * (from / 60f) + 6.dp)
                                    .width(width - 4.dp)
                                    .height((HourHeight * (minutes / 60f)).coerceAtLeast(28.dp))
                                    .then(drag),
                                preview,
                            ) { onOpen(lane.item) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hold, then drag to move. Starting near the bottom edge changes the end instead. Tapping opens
 * the editor, where the same times can be set without dragging.
 */
@Composable
private fun Modifier.dragInTime(
    item: AgendaItem,
    day: LocalDate,
    onPreview: (Slot?) -> Unit,
    onMove: (Slot) -> Unit,
): Modifier {
    val feedback = LocalHapticFeedback.current
    val move by rememberUpdatedState(onMove)
    return pointerInput(item, day) {
        var resize = false
        var distance = 0f
        fun slot() = Slot(item.start, item.end).dragged((distance / HourHeight.toPx() * 60).toLong(), resize, day)
        detectDragGesturesAfterLongPress(
            onDragStart = { at ->
                resize = at.y > size.height - minOf(24.dp.toPx(), size.height / 3f)
                distance = 0f
                feedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onPreview(slot())
            },
            onDragCancel = { onPreview(null) },
            onDragEnd = {
                val result = slot()
                onPreview(null)
                if (result != Slot(item.start, item.end)) move(result)
            },
        ) { change, amount ->
            change.consume()
            distance += amount.y
            onPreview(slot())
        }
    }
}

@Composable
private fun TimelineItem(item: AgendaItem, day: LocalDate, modifier: Modifier, preview: Slot?, onOpen: () -> Unit) {
    val colors = LocalLook.current.area(item.area)
    Surface(
        onClick = onOpen,
        modifier = modifier.semantics { contentDescription = "${item.kind.label}: ${item.title}, ${item.timeText(day)}" },
        shape = MaterialTheme.shapes.small,
        color = colors.soft,
        contentColor = colors.ink,
        border = BorderStroke(1.5.dp, colors.main.copy(alpha = .5f)),
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp).clearAndSetSemantics {}) {
            Text(
                item.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val label = preview?.let { "${formatTime(it.start.toLocalTime())} to ${formatTime(it.end.toLocalTime())}" }
            Text(label ?: item.kind.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

/** All seven days at once. Tapping a day selects it, for example for a new event. */
@Composable
private fun Week(
    state: CalendarState,
    day: LocalDate,
    today: LocalDate,
    onDayChange: (LocalDate) -> Unit,
    onOpen: (AgendaItem) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = BarSpace),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        (0L..6L).map(day.monday()::plusDays).forEach { date ->
            val items = state.agenda.on(date)
            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    ChoiceChip(date.format(longDay) + if (date == today) ", today" else "", date == day) { onDayChange(date) }
                    if (items.isEmpty()) {
                        Text("Free", Modifier.padding(start = 16.dp, top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onOpen(item) }.heightIn(min = 48.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).background(LocalLook.current.area(item.area).main, CircleShape))
                            val time = item.timeText(date).takeIf { item.kind != AgendaKind.DEADLINE } ?: item.kind.label
                            Text("$time · ${item.title}", Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Month(
    state: CalendarState,
    day: LocalDate,
    today: LocalDate,
    onDayChange: (LocalDate) -> Unit,
    onOpen: (AgendaItem) -> Unit,
) {
    val month = YearMonth.from(day)
    val first = month.atDay(1).let { it.minusDays(it.dayOfWeek.value - 1L) }
    val weeks = generateSequence(first) { it.plusWeeks(1) }.takeWhile { it <= month.atEndOfMonth() }.toList()

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = BarSpace),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Row {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            weeks.forEach { week ->
                Row {
                    (0L..6L).map(week::plusDays).forEach { date ->
                        MonthDay(
                            date = date,
                            count = state.agenda.on(date).size,
                            inMonth = YearMonth.from(date) == month,
                            isToday = date == today,
                            selected = date == day,
                            modifier = Modifier.weight(1f),
                        ) { onDayChange(date) }
                    }
                }
            }
        }
        SectionLabel(formatDay(day, today).replaceFirstChar(Char::uppercase))
        val items = state.agenda.on(day)
        if (state.loaded && items.isEmpty()) EmptyNote("Nothing on this day", "Tap + to add something.")
        items.forEach { AgendaCard(it, day, { onOpen(it) }) }
    }
}

@Composable
private fun MonthDay(
    date: LocalDate,
    count: Int,
    inMonth: Boolean,
    isToday: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val description = buildString {
        append(date.format(longDay))
        if (isToday) append(", today")
        append(if (count == 0) ", nothing planned" else ", $count planned")
    }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(2.dp)
            .clip(shape)
            .background(if (selected) colors.primary else colors.surface)
            .then(if (isToday && !selected) Modifier.border(1.dp, colors.primary, shape) else Modifier)
            .selectable(selected = selected, onClick = onSelect)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val color = when {
            selected -> colors.onPrimary
            inMonth -> colors.onBackground
            else -> colors.onSurfaceVariant
        }
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (inMonth) FontWeight.SemiBold else FontWeight.Light,
            color = color,
        )
        Text(
            if (count == 0) "" else "$count",
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.onPrimary else colors.secondary,
        )
    }
}
