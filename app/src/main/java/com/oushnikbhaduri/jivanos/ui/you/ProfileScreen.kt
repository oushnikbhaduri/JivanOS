package com.oushnikbhaduri.jivanos.ui.you

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.OccurrenceState
import com.oushnikbhaduri.jivanos.domain.Reflection
import com.oushnikbhaduri.jivanos.domain.focusedMillis
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.isDoneOn
import com.oushnikbhaduri.jivanos.ui.Avatar
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.IconTile
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.softShadow
import com.oushnikbhaduri.jivanos.ui.tasks.TasksState
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.rise

/** Plain counts of what is stored on this phone. */
data class ProfileFigures(val tasks: Int, val habitDays: Int, val focus: String, val reflections: Int) {
    constructor(tasks: TasksState, habits: List<Habit>, sessions: List<FocusSession>, reflections: List<Reflection>, now: Long) : this(
        tasks = tasks.tasks.count { it.isDone && it.recurrence == null } + tasks.occurrences.count { it.state == OccurrenceState.DONE },
        habitDays = habits.sumOf { habit -> habit.entries.keys.count(habit::isDoneOn) },
        focus = formatFocus(sessions.filter { !it.cancelled && !it.needsReview }.sumOf { it.focusedMillis(now) }),
        reflections = reflections.size,
    )
}

@Composable
fun ProfileScreen(name: String, figures: ProfileFigures, onSave: (String) -> Unit, onClose: () -> Unit) {
    val look = LocalLook.current
    val shape = MaterialTheme.shapes.extraLarge
    var typed by rememberSaveable(name) { mutableStateOf(name) }
    Column {
        EditorHeader("Profile", onClose)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().softShadow(shape).clip(shape)
                    .background(Brush.linearGradient(listOf(look.heroStart, look.heroEnd))).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Avatar(name, 88.dp)
                Text(name.ifEmpty { "What should JivanOS call you?" }, style = MaterialTheme.typography.titleLarge, color = look.onHero, textAlign = TextAlign.Center)
            }
            TextInput("Your name", typed) { typed = it.take(40) }
            Button({ onSave(typed) }, enabled = typed.trim() != name) { Text("Save name") }
            Text(
                "Your name stays on this phone and in your encrypted backups. JivanOS has no account.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SectionLabel("So far")
            Figure("Tasks finished", figures.tasks.toString(), R.drawable.ic_karya, Area.PINK, 1)
            Figure("Habit days", figures.habitDays.toString(), R.drawable.ic_habits, Area.VIOLET, 2)
            Figure("Focused time", figures.focus, R.drawable.ic_focus, Area.ORANGE, 3)
            Figure("Days with a reflection", figures.reflections.toString(), R.drawable.ic_sun, Area.BLUE, 4)
        }
    }
}

@Composable
private fun Figure(label: String, value: String, icon: Int, area: Area, index: Int) {
    PaperCard(Modifier.rise(index).fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, LocalLook.current.area(area))
            Text(label, Modifier.weight(1f).padding(horizontal = 14.dp), style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
