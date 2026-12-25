package com.oushnikbhaduri.jivanos.ui.reflection

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.EVENING
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.JournalEntry
import com.oushnikbhaduri.jivanos.domain.MORNING
import com.oushnikbhaduri.jivanos.domain.Reflection
import com.oushnikbhaduri.jivanos.domain.Summary
import com.oushnikbhaduri.jivanos.domain.SummaryLine
import com.oushnikbhaduri.jivanos.domain.SummarySource
import com.oushnikbhaduri.jivanos.domain.focusedOn
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.domain.monday
import com.oushnikbhaduri.jivanos.domain.parseTags
import com.oushnikbhaduri.jivanos.domain.search
import com.oushnikbhaduri.jivanos.domain.shortName
import com.oushnikbhaduri.jivanos.domain.summarize
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.Capped
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.JivanCard
import com.oushnikbhaduri.jivanos.ui.LinkCard
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.TimeField
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.moving
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val monthName = DateTimeFormatter.ofPattern("MMMM yyyy")
private val shortDay = DateTimeFormatter.ofPattern("d MMM")

@Composable
fun InsightsScreen(
    today: LocalDate,
    now: Long,
    source: SummarySource,
    onOpenDay: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenUsage: () -> Unit,
    onClose: () -> Unit,
    onOpenLine: (SummaryLine) -> Unit,
) {
    var monthly by rememberSaveable { mutableStateOf(false) }
    var back by rememberSaveable { mutableStateOf(0) }
    val from = if (monthly) today.withDayOfMonth(1).minusMonths(back.toLong()) else today.monday().minusWeeks(back.toLong())
    val to = if (monthly) from.plusMonths(1).minusDays(1) else from.plusDays(6)
    // Focus that is still running moves the numbers once a minute, not every second.
    val summary = remember(source, from, to, now / 60_000) { source.summarize(from, to, now, ZoneId.systemDefault()) }

    Column {
        EditorHeader("Insights", onClose)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Atmachintan: look back calmly", color = MaterialTheme.colorScheme.onSurfaceVariant)
            FocusWeek(source.sessions, today, now)
            val written = source.reflections.find { it.day == today }
            LinkCard(
                "Today's reflection",
                when {
                    written == null || (written.intention.isBlank() && !written.hasEvening) -> "Set an intention, or look back on the day"
                    written.hasEvening -> "Written. You can still change it"
                    else -> "Intention set. Look back when you are ready"
                },
                R.drawable.ic_sun, Area.PINK, onOpenDay,
            )
            LinkCard("Journal", "Write freely, and search what you wrote", R.drawable.ic_journal, Area.BLUE, onOpenJournal)
            LinkCard("Screen time", "Sanyam: time in each app, and gentle limits", R.drawable.ic_phone, Area.VIOLET, onOpenUsage)

            SectionLabel("Summary")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Week", !monthly) {
                    monthly = false
                    back = 0
                }
                ChoiceChip("Month", monthly) {
                    monthly = true
                    back = 0
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActionIcon(R.drawable.ic_previous, "Earlier") { back++ }
                Text(
                    if (monthly) from.format(monthName) else "${from.format(shortDay)} to ${to.format(shortDay)}",
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
                ActionIcon(R.drawable.ic_next, "Later") { back = (back - 1).coerceAtLeast(0) }
            }
            if (to >= today) Text("This period is not over yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            SummaryCards(summary, onOpenLine)
        }
    }
}

/** Focused minutes of the last seven days. A tap on a bar shows that day. */
@Composable
private fun FocusWeek(sessions: List<FocusSession>, today: LocalDate, now: Long) {
    val days = (6L downTo 0L).map(today::minusDays)
    val zone = ZoneId.systemDefault()
    val millis = remember(sessions, today, now / 60_000) { days.map { sessions.focusedOn(it, zone, now) } }
    var chosen by rememberSaveable { mutableIntStateOf(6) }
    val most = millis.max().coerceAtLeast(60_000)
    val colors = LocalLook.current.area(Area.ORANGE)
    val minutes by animateIntAsState((millis[chosen] / 60_000).toInt(), moving(tween(Motion.SLOW)), label = "minutes")
    var grown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { grown = true }
    val height by animateFloatAsState(if (grown || LocalLessMotion.current) 1f else 0f, moving(Motion.soft()), label = "bars")
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val name = formatDay(days[chosen], today)
            Column(Modifier.clearAndSetSemantics { contentDescription = "${formatFocus(millis[chosen])} focused, $name" }) {
                Text(formatMinutes(minutes), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                Text("focused, $name", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { index, day ->
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                            .selectable(index == chosen, role = Role.Tab) { chosen = index }
                            .clearAndSetSemantics {
                                contentDescription = "${formatDay(day, today)}, ${formatFocus(millis[index])} focused"
                                role = Role.Tab
                                selected = index == chosen
                                onClick {
                                    chosen = index
                                    true
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val share = millis[index].toFloat() / most
                        Box(Modifier.height(if (millis.max() == 0L) 24.dp else 110.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier.fillMaxWidth(.72f).height(6.dp + 104.dp * (share * height).coerceIn(0f, 1f))
                                    .background(if (index == chosen) colors.ink else colors.soft, MaterialTheme.shapes.extraSmall),
                            )
                        }
                        Capped(1.2f) {
                            Text(
                                day.dayOfWeek.shortName().take(2), style = MaterialTheme.typography.labelSmall, maxLines = 1,
                                color = if (index == chosen) colors.ink else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCards(summary: Summary, onOpenLine: (SummaryLine) -> Unit) {
    Figure("Tasks finished", summary.finished.size.toString(), null, summary.finished, onOpenLine)
    val habits = summary.habitTotal
    Figure(
        "Habit days",
        if (habits.due == 0) "None due" else "${habits.done} of ${habits.due}",
        null, summary.habits, onOpenLine,
    )
    Figure("Focused time", formatFocus(summary.focusMillis), null, summary.focus, onOpenLine)
    Figure(
        "Planned time that has passed",
        formatFocus(summary.plannedMillis),
        "Focused time in the same period: ${formatFocus(summary.focusMillis)}",
        summary.planned, onOpenLine,
    )
    Figure(
        "Screen time a day",
        summary.screenAverage?.let(::formatFocus) ?: "Not known",
        if (summary.screenDaysMissing > 0) "${summary.screenDaysMissing} days have no complete data" else null,
        summary.screen, onOpenLine,
    )
    // Only shown once sleep is tracked at all.
    if (summary.sleepAverage != null) {
        Figure(
            "Sleep a night", formatFocus(summary.sleepAverage),
            if (summary.sleepDaysMissing > 0) "${summary.sleepDaysMissing} days have no record and are left out" else null,
            summary.sleep, onOpenLine,
        )
    }
    Text("Days with a reflection: ${summary.reflectionDays}", color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A number that opens to show the records it was counted from. */
@Composable
private fun Figure(label: String, value: String, note: String?, lines: List<SummaryLine>, onOpenLine: (SummaryLine) -> Unit) {
    var open by rememberSaveable(label) { mutableStateOf(false) }
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (lines.isNotEmpty()) {
                TextButton(onClick = { open = !open }) { Text(if (open) "Hide records" else "Show records") }
            }
            if (open) {
                lines.forEach { line ->
                    val text = "${line.title} · ${line.detail}"
                    if (line.type == null) Text(text) else TextButton(onClick = { onOpenLine(line) }) { Text(text) }
                }
            }
        }
    }
}

@Composable
fun DayScreen(
    draft: Reflection?,
    today: LocalDate,
    reminders: Map<String, LocalTime?>,
    onEdit: ((Reflection) -> Reflection) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onSetReminder: (String, LocalTime?) -> Unit,
    onClose: () -> Unit,
) {
    Column {
        EditorHeader("Reflection", onClose)
        if (draft == null) return@Column
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActionIcon(R.drawable.ic_previous, "Previous day") { onOpenDay(draft.day.minusDays(1)) }
                Text(
                    formatDay(draft.day, today).replaceFirstChar(Char::uppercase),
                    Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                )
                ActionIcon(R.drawable.ic_next, "Next day") { if (draft.day < today) onOpenDay(draft.day.plusDays(1)) }
            }
            Text("Saved as you write. Leave anything blank.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            SectionLabel("Morning")
            TextInput("My intention for the day", draft.intention, singleLine = false) { text -> onEdit { it.copy(intention = text) } }
            SectionLabel("Evening")
            TextInput("What went well?", draft.wentWell, singleLine = false) { text -> onEdit { it.copy(wentWell = text) } }
            TextInput("What was hard?", draft.wasHard, singleLine = false) { text -> onEdit { it.copy(wasHard = text) } }
            TextInput("What comes next?", draft.comesNext, singleLine = false) { text -> onEdit { it.copy(comesNext = text) } }
            SectionLabel("Gentle reminders")
            TimeField("Morning reminder", reminders[MORNING], onClear = { onSetReminder(MORNING, null) }) {
                onSetReminder(MORNING, it)
            }
            TimeField("Evening reminder", reminders[EVENING], onClear = { onSetReminder(EVENING, null) }) {
                onSetReminder(EVENING, it)
            }
        }
    }
}

@Composable
fun JournalScreen(
    entries: List<JournalEntry>,
    today: LocalDate,
    onOpen: (JournalEntry) -> Unit,
    onNew: () -> Unit,
    onClose: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = entries.search(query)
    Column {
        EditorHeader("Journal", onClose) { ActionIcon(R.drawable.ic_add, "New entry", onNew) }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextInput("Search words or tags", query) { query = it }
            if (found.isEmpty()) {
                if (query.isBlank()) EmptyNote("No entries yet", "Write a few lines whenever you like.")
                else EmptyNote("Nothing found", "Try fewer words.")
            }
            found.take(200).forEach { entry ->
                val tags = entry.tags.joinToString("") { " #$it" }
                LinkCard(formatDay(entry.day, today).replaceFirstChar(Char::uppercase) + tags, entry.text.trim().take(140)) { onOpen(entry) }
            }
        }
    }
}

@Composable
fun EntryScreen(
    draft: JournalEntry?,
    today: LocalDate,
    onEdit: ((JournalEntry) -> JournalEntry) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    Column {
        EditorHeader("Entry", onClose) { ActionIcon(R.drawable.ic_delete, "Delete", onDelete) }
        if (draft == null) return@Column
        // Kept as typed, because the stored list drops spaces and repeated tags.
        var tags by rememberSaveable { mutableStateOf(draft.tags.joinToString(", ")) }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DateField("Day", draft.day, today) { day -> onEdit { it.copy(day = day) } }
            TextInput("Write here", draft.text, singleLine = false) { text -> onEdit { it.copy(text = text) } }
            TextInput("Tags, separated by commas", tags) { text ->
                tags = text
                onEdit { it.copy(tags = parseTags(text)) }
            }
            Text("Saved as you write.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Today's intention on Home, or a quiet invitation to write one. */
@Composable
fun IntentionCard(intention: String?, onOpen: () -> Unit) {
    JivanCard(Modifier.fillMaxWidth(), onOpen, LocalLook.current.accentSoft) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                intention?.takeIf { it.isNotBlank() } ?: "Make today intentional.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                if (intention.isNullOrBlank()) "Tap to write today's intention" else "Today's intention",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}
