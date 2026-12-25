package com.oushnikbhaduri.jivanos.ui.sleep

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.Feeling
import com.oushnikbhaduri.jivanos.domain.Night
import com.oushnikbhaduri.jivanos.domain.byDay
import com.oushnikbhaduri.jivanos.domain.day
import com.oushnikbhaduri.jivanos.domain.figures
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.domain.length
import com.oushnikbhaduri.jivanos.domain.shortName
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.Capped
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.LinkCard
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TimeField
import com.oushnikbhaduri.jivanos.ui.softShadow
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.moving
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private fun Long.clock(zone: ZoneId) = formatTime(toLocal(zone).toLocalTime())

/** Such as "11:20 PM to 6:45 AM". */
private fun LongRange.times(zone: ZoneId) = "${first.clock(zone)} to ${last.clock(zone)}"

private fun Night.times(zone: ZoneId) = (bedAt..(upAt ?: bedAt)).times(zone)

/** Asks the editor for a new night with these times, or for a change of a saved one. */
data class NightRequest(val id: String?, val bedAt: Long? = null, val upAt: Long? = null)

@Composable
fun SleepScreen(
    state: SleepState,
    reminder: LocalTime?,
    today: LocalDate,
    actions: SleepViewModel,
    onEdit: (NightRequest) -> Unit,
    onReminder: (LocalTime?) -> Unit,
    onClose: () -> Unit,
) {
    LifecycleResumeEffect(Unit) {
        actions.refresh()
        onPauseOrDispose {}
    }
    val zone = ZoneId.systemDefault()
    Column {
        EditorHeader("Sleep", onClose)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NightSky(state, today, zone, actions, onEdit)
            state.suggestion?.let { quiet ->
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Does this look right?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Your phone was quiet from ${quiet.times(zone)}. That is only a guess, and it is not saved yet.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ actions.accept(quiet) }) { Text("Yes, save it") }
                            OutlinedButton({ onEdit(NightRequest(null, quiet.first, quiet.last)) }) { Text("Change times") }
                            TextButton(actions::decline) { Text("No") }
                        }
                    }
                }
            }
            state.latest?.takeIf { it.day(zone) == today }?.let { night ->
                SectionLabel("How do you feel?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Feeling.entries.forEach { feeling ->
                        ChoiceChip(feeling.label, night.feeling == feeling) { actions.feel(night, feeling.takeIf { it != night.feeling }) }
                    }
                }
            }
            val days = (6L downTo 0L).map(today::minusDays)
            SectionLabel("This week")
            WeekChart(state.nights, days, zone)
            val figures = state.nights.figures(days, zone)
            if (figures.average != null) {
                Fact(formatFocus(figures.average), "average of ${figures.recorded} recorded ${if (figures.recorded == 1) "day" else "days"}")
            }
            figures.bedtimeSpread?.let { Fact(formatMinutes(it), "between your earliest and latest bedtime") }

            SectionLabel("Nights")
            OutlinedButton({ onEdit(NightRequest(null)) }) { Text("Add a night") }
            val finished = state.nights.filter { it.upAt != null }
            if (state.loaded && finished.isEmpty()) {
                EmptyNote("No nights yet", "Tap I'm going to bed tonight, or add last night by hand.")
            }
            finished.take(14).forEach { night ->
                val feeling = night.feeling?.let { " · ${it.label}" }.orEmpty()
                LinkCard(
                    "${formatDay(night.day(zone)!!, today).replaceFirstChar(Char::uppercase)}, ${formatFocus(night.length)}",
                    night.times(zone) + feeling, R.drawable.ic_moon, Area.VIOLET,
                ) { onEdit(NightRequest(night.id)) }
            }
            Choices(state, reminder, actions, onReminder)
            Text(
                "JivanOS only describes your sleep. It cannot judge your health, so ask a doctor if sleep troubles you.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NightSky(state: SleepState, today: LocalDate, zone: ZoneId, actions: SleepViewModel, onEdit: (NightRequest) -> Unit) {
    val look = LocalLook.current
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        Modifier.fillMaxWidth().softShadow(shape).clip(shape)
            .background(Brush.verticalGradient(listOf(look.heroEnd, look.heroStart)))
            .drawBehind {
                val stars = listOf(.12f to .2f, .3f to .1f, .46f to .3f, .58f to .12f, .93f to .5f, .07f to .55f, .7f to .42f)
                stars.forEachIndexed { index, (x, y) ->
                    drawCircle(look.onHero.copy(alpha = .55f), (1.2f + index % 3 * .5f).dp.toPx(), Offset(size.width * x, size.height * y))
                }
                val r = 26.dp.toPx()
                val at = Offset(size.width - 58.dp.toPx(), 56.dp.toPx())
                drawCircle(look.onHero.copy(alpha = .08f), r * 1.6f, at)
                val moon = Path().apply { addOval(Rect(at, r)) }
                val bite = Path().apply { addOval(Rect(Offset(at.x + r * .5f, at.y - r * .3f), r * .85f)) }
                drawPath(Path.combine(PathOperation.Difference, moon, bite), look.accent)
            }
            .padding(24.dp).heightIn(min = 180.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
    ) {
        val inBed = state.inBed
        val last = state.latest
        val (big, small) = when {
            inBed != null -> "Sleep well" to "In bed since ${inBed.bedAt.clock(zone)}"
            last == null -> "Good night" to "Your nights will appear here"
            else -> {
                val day = last.day(zone)!!
                val woke = if (day == today) "Last night" else "Up on ${formatDay(day, today)}"
                formatFocus(last.length) to "$woke, ${last.times(zone)}. Goal ${formatMinutes(state.settings.goalMinutes)}"
            }
        }
        Text(big, Modifier.padding(end = 88.dp), style = MaterialTheme.typography.displaySmall, color = look.onHero)
        Text(small, style = MaterialTheme.typography.bodyMedium, color = look.onHero)
        val button = ButtonDefaults.buttonColors(look.accent, look.onAccent)
        if (inBed == null) {
            Button(actions::goToBed, colors = button) { Text("I'm going to bed") }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ actions.wakeUp(inBed) { onEdit(NightRequest(inBed.id)) } }, colors = button) { Text("I'm awake") }
                TextButton({ actions.cancel(inBed) }, colors = ButtonDefaults.textButtonColors(contentColor = look.onHero)) { Text("Do not record") }
            }
        }
    }
}

@Composable
private fun Fact(value: String, meaning: String) {
    PaperCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** When each night began and ended. A day without a record says so instead of showing zero. */
@Composable
private fun WeekChart(nights: List<Night>, days: List<LocalDate>, zone: ZoneId) {
    val byDay = nights.byDay(zone)
    val colors = LocalLook.current.area(Area.VIOLET)
    // Hours after 6 PM of the evening before each day.
    fun place(day: LocalDate, at: Long) = (at - day.minusDays(1).atTime(18, 0).toMillis(zone)) / 3_600_000f
    val shown = days.flatMap { day -> byDay[day].orEmpty().map { place(day, it.bedAt) to place(day, it.upAt!!) } }
    val top = minOf(4f, shown.minOfOrNull { it.first } ?: 4f).toInt().coerceAtLeast(0)
    val bottom = maxOf(14f, (shown.maxOfOrNull { it.second } ?: 14f) + .5f).toInt().coerceAtMost(30)
    var grown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { grown = true }
    val part by animateFloatAsState(if (grown || LocalLessMotion.current) 1f else 0f, moving(tween(700)), label = "nights")
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(200.dp)) {
                val hour = maxHeight / (bottom - top)
                val step = if (bottom - top > 14) 6 else 4
                (top..bottom step step).forEach { line ->
                    Row(Modifier.offset(y = hour * (line - top)).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
                        Capped {
                            Text(
                                formatTime(LocalTime.of((18 + line) % 24, 0)).replace(":00", ""), Modifier.width(48.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Row(Modifier.padding(start = 48.dp).fillMaxWidth().fillMaxHeight()) {
                    days.forEach { day ->
                        val own = byDay[day].orEmpty()
                        val name = formatDay(day, days.last())
                        val spoken = if (own.isEmpty()) "$name: no record" else "$name: ${formatFocus(own.sumOf { it.length })}, ${own.joinToString { it.times(zone) }}"
                        Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = spoken }, contentAlignment = Alignment.TopCenter) {
                            own.forEach { night ->
                                val from = place(day, night.bedAt).coerceAtLeast(top.toFloat())
                                val to = place(day, night.upAt!!)
                                Box(
                                    Modifier.offset(y = hour * (from - top)).width(18.dp).height((hour * (to - from) * part).coerceAtLeast(4.dp))
                                        .background(if (day == days.last()) colors.ink else colors.main.copy(alpha = .6f), CircleShape),
                                )
                            }
                        }
                    }
                }
            }
            Row(Modifier.padding(start = 48.dp).fillMaxWidth().clearAndSetSemantics {}) {
                days.forEach { day ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Capped(1.2f) {
                            Text(day.dayOfWeek.shortName().take(2), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Text(if (day in byDay) "" else "none", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Choices(state: SleepState, reminder: LocalTime?, actions: SleepViewModel, onReminder: (LocalTime?) -> Unit) {
    SectionLabel("Sleep goal")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(360, 420, 450, 480, 510, 540, 600).forEach { minutes ->
            ChoiceChip(formatMinutes(minutes), state.settings.goalMinutes == minutes) { actions.change { it.copy(goalMinutes = minutes) } }
        }
    }
    SectionLabel("Help")
    TimeField("Bedtime reminder", reminder, onClear = { onReminder(null) }) { onReminder(it) }
    PaperCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().toggleable(state.settings.suggest, role = Role.Switch) { on -> actions.change { it.copy(suggest = on) } }
                .heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Suggest my sleep each morning", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Uses the quiet time of your phone. It needs the access under Screen time.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(state.settings.suggest, onCheckedChange = null)
        }
    }
}

/** Sleep on Home. It stays away until there is something to show or do. */
@Composable
fun SleepCard(state: SleepState, today: LocalDate, hour: Int, onOpen: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val inBed = state.inBed
    val quiet = state.suggestion
    val last = state.latest?.takeIf { it.day(zone) == today }
    val (title, text) = when {
        inBed != null -> "In bed since ${inBed.bedAt.clock(zone)}" to "Tap when you are awake"
        quiet != null -> "Did you sleep ${formatFocus(quiet.last - quiet.first)}?" to "${quiet.times(zone)}. Tap to answer"
        hour >= 21 || hour < 4 -> "Going to bed?" to "Tap to record your sleep"
        last != null -> "Slept ${formatFocus(last.length)}" to last.times(zone)
        else -> return
    }
    LinkCard(title, text, R.drawable.ic_moon, Area.VIOLET, onOpen)
}
