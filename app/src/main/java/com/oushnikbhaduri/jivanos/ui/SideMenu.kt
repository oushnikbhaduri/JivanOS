package com.oushnikbhaduri.jivanos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.rise

/** One line of the menu. New features are added here, in the group they belong to. */
enum class MenuItem(val label: String, val route: String, val icon: Int, val area: Area) {
    GOALS("Goals", "goals", R.drawable.ic_goal, Area.PINK),
    PROJECTS("Projects", "projects", R.drawable.ic_folder, Area.ORANGE),
    HOURS("Working hours and templates", "planning", R.drawable.ic_clock, Area.BLUE),
    REMINDERS("Reminders", "reminders", R.drawable.ic_bell, Area.VIOLET),
    SLEEP("Sleep", "sleep", R.drawable.ic_moon, Area.VIOLET),
    FOCUS("Focus", "focus/none", R.drawable.ic_focus, Area.ORANGE),
    REFLECTION("Reflection", "day/today", R.drawable.ic_sun, Area.PINK),
    JOURNAL("Journal", "journal", R.drawable.ic_journal, Area.BLUE),
    USAGE("Screen time", "usage", R.drawable.ic_phone, Area.VIOLET),
    BLOCKING("App blocking", "blocking", R.drawable.ic_shield, Area.ORANGE),
    INSIGHTS("Insights", "insights", R.drawable.ic_insights, Area.BLUE),
    APPEARANCE("Appearance", "appearance", R.drawable.ic_palette, Area.PINK),
    BACKUP("Backup and data", "backup", R.drawable.ic_data, Area.VIOLET),
    UPDATES("Updates", "updates", R.drawable.ic_update, Area.ORANGE),
}

private val groups = listOf(
    "Plan" to listOf(MenuItem.GOALS, MenuItem.PROJECTS, MenuItem.HOURS, MenuItem.REMINDERS),
    "Look after yourself" to listOf(MenuItem.SLEEP, MenuItem.FOCUS, MenuItem.REFLECTION, MenuItem.JOURNAL, MenuItem.USAGE, MenuItem.BLOCKING),
    "App" to listOf(MenuItem.INSIGHTS, MenuItem.APPEARANCE, MenuItem.BACKUP, MenuItem.UPDATES),
)

@Composable
fun SideMenu(name: String, onOpen: (route: String) -> Unit) {
    val look = LocalLook.current
    Column(Modifier.fillMaxHeight().testTag("menu")) {
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(look.heroStart, look.heroEnd)))
                .clickable(role = Role.Button) { onOpen("profile") }
                .statusBarsPadding().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name, 56.dp)
            Column(Modifier.padding(start = 14.dp)) {
                Text(
                    name.ifEmpty { "Welcome" }, style = MaterialTheme.typography.titleLarge, color = look.onHero,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text("View your profile", style = MaterialTheme.typography.bodyMedium, color = look.onHero)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            var index = 0
            groups.forEach { (title, items) ->
                Text(
                    title,
                    Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp).semantics { heading() },
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                items.forEach { MenuRow(it.label, it.icon, it.area, Modifier.rise(index++)) { onOpen(it.route) } }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).navigationBarsPadding()) {
            MenuRow("Settings", R.drawable.ic_settings, Area.BLUE) { onOpen("settings") }
        }
    }
}

@Composable
private fun MenuRow(label: String, icon: Int, area: Area, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(icon, LocalLook.current.area(area), size = 38.dp)
        Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** The first letters of the name, or a small figure until there is one. */
@Composable
fun Avatar(name: String, size: Dp) {
    val look = LocalLook.current
    val letters = name.split(' ').filter { it.isNotBlank() }.let { listOfNotNull(it.firstOrNull(), it.drop(1).lastOrNull()) }
        .joinToString("") { it.take(1).uppercase() }
    Box(Modifier.size(size).background(look.accent, CircleShape).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        if (letters.isEmpty()) {
            Icon(painterResource(R.drawable.ic_person), contentDescription = null, tint = look.onAccent, modifier = Modifier.size(size / 2))
        } else {
            Text(letters, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = look.onAccent)
        }
    }
}
