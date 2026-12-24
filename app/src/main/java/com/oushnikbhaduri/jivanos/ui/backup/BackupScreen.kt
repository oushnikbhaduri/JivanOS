package com.oushnikbhaduri.jivanos.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.BuildConfig
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.PaperCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val savedAt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")

@Composable
fun BackupScreen(
    state: BackupState,
    today: LocalDate,
    onExport: (android.net.Uri, Boolean) -> Unit,
    onOpen: (android.net.Uri) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onClose: () -> Unit,
) {
    var withUsage by rememberSaveable { mutableStateOf(true) }
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let { onExport(it, withUsage) } }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onOpen)
    }

    state.pending?.let { backup ->
        val date = Instant.ofEpochMilli(backup.exportedAt).atZone(ZoneId.systemDefault()).format(savedAt)
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text("Replace all data?") },
            text = {
                Text(
                    "This backup has ${backup.contents}, saved on $date. " +
                        "It replaces everything now in JivanOS.",
                )
            },
            confirmButton = { TextButton(onClick = onConfirm) { Text("Replace all") } },
            dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_back), "Back", tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                "Backup and restore",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        val card = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        PaperCard(card) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Save a backup", style = MaterialTheme.typography.titleMedium)
                Text("Your data lives only on this phone. Keep a copy somewhere else too.")
                Text(
                    "The file is not encrypted. Anyone who has it can read your data, " +
                        "including items you deleted.",
                )
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .toggleable(withUsage, role = Role.Switch) { withUsage = it }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Include screen time history", Modifier.weight(1f))
                    Switch(checked = withUsage, onCheckedChange = null)
                }
                Button(
                    onClick = { exporter.launch("jivanos-backup-$today.json") },
                    enabled = !state.busy,
                ) { Text("Save backup") }
            }
        }
        PaperCard(card) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Restore a backup", style = MaterialTheme.typography.titleMedium)
                Text("Restoring replaces all current data. The file is checked first, and you confirm.")
                OutlinedButton(
                    onClick = { opener.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                    enabled = !state.busy,
                ) { Text("Choose a file") }
            }
        }
        state.message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 24.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Text(
            text = "JivanOS ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}
