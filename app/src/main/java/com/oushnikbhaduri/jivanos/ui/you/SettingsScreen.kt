package com.oushnikbhaduri.jivanos.ui.you

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.EVENING
import com.oushnikbhaduri.jivanos.domain.MORNING
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.LinkCard
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TimeField
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLookSettings
import com.oushnikbhaduri.jivanos.ui.theme.LookSettings
import com.oushnikbhaduri.jivanos.ui.theme.rememberTick
import java.time.LocalTime

/** The choices that belong to no single feature, and the way to those that do. */
@Composable
fun SettingsScreen(
    reminders: Map<String, LocalTime?>,
    automaticUpdates: Boolean,
    onLook: (LookSettings) -> Unit,
    onReminder: (String, LocalTime?) -> Unit,
    onAutomaticUpdates: (Boolean) -> Unit,
    onOpen: (route: String) -> Unit,
    onClose: () -> Unit,
) {
    val look = LocalLookSettings.current
    Column {
        EditorHeader("Settings", onClose)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("Look and feel")
            LinkCard("Appearance", if (look.theme == "Auto") "Colours follow the time of day" else "${look.theme}, ${look.mode.label.lowercase()}", R.drawable.ic_palette, Area.PINK) { onOpen("appearance") }
            PaperCard(Modifier.fillMaxWidth()) {
                Toggle("Less animation", "Pages and cards change at once", look.lessMotion) { onLook(look.copy(lessMotion = it)) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Toggle("Vibrate on taps", "A light tick when you finish something", look.vibrate) { onLook(look.copy(vibrate = it)) }
            }
            SectionLabel("Daily rhythm")
            TimeField("Morning reminder", reminders[MORNING], onClear = { onReminder(MORNING, null) }) { onReminder(MORNING, it) }
            TimeField("Evening reminder", reminders[EVENING], onClear = { onReminder(EVENING, null) }) { onReminder(EVENING, it) }
            LinkCard("Reminders", "Permission and a test on this phone", R.drawable.ic_bell, Area.VIOLET) { onOpen("reminders") }
            SectionLabel("Data and updates")
            LinkCard("Backup and data", "Password, automatic copies and restore", R.drawable.ic_data, Area.BLUE) { onOpen("backup") }
            PaperCard(Modifier.fillMaxWidth()) {
                Toggle("Look for updates", "Asks GitHub when the app opens", automaticUpdates, onAutomaticUpdates)
            }
            LinkCard("Updates", "Your version, and a check right now", R.drawable.ic_update, Area.ORANGE) { onOpen("updates") }
        }
    }
}

@Composable
private fun Toggle(label: String, hint: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val tick = rememberTick()
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) {
            tick()
            onChange(it)
        }.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(on, onCheckedChange = null, colors = SwitchDefaults.colors(uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant))
    }
}
