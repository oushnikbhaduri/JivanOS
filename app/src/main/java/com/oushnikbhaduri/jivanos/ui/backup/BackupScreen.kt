package com.oushnikbhaduri.jivanos.ui.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.BuildConfig
import com.oushnikbhaduri.jivanos.backup.AutoBackup
import com.oushnikbhaduri.jivanos.backup.AutoBackupState
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.PaperCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val savedAt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")
private fun Long.asText() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(savedAt)

private enum class Dialog { PASSWORD, ERASE }

@Composable
fun BackupScreen(
    state: BackupState,
    auto: AutoBackupState,
    today: LocalDate,
    actions: BackupViewModel,
    onClose: () -> Unit,
) {
    var dialog by rememberSaveable { mutableStateOf<Dialog?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(actions::export)
    }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(actions::open) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        uri?.let(actions::setAutoFolder)
    }

    when (dialog) {
        Dialog.PASSWORD -> NewPasswordDialog({ dialog = null }) {
            actions.setPassword(it)
            dialog = null
        }
        Dialog.ERASE -> EraseDialog({ dialog = null }) {
            actions.eraseEverything()
            dialog = null
        }
        null -> Unit
    }
    if (state.needsPassword) UnlockDialog(actions::cancelRestore, actions::unlock)
    state.pending?.let { backup ->
        AlertDialog(
            onDismissRequest = actions::cancelRestore,
            title = { Text("Replace all data?") },
            text = {
                Text(
                    "This backup has ${backup.contents}, saved on ${backup.exportedAt.asText()}. " +
                        "It replaces everything now in JivanOS.",
                )
            },
            confirmButton = { TextButton(onClick = actions::confirmRestore) { Text("Replace all") } },
            dismissButton = { TextButton(onClick = actions::cancelRestore) { Text("Cancel") } },
        )
    }

    Column {
        EditorHeader("Backup and data", onClose)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.message?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (state.busy) Text("Working. This can take a few seconds.")

            Panel("Backup password") {
                Text(if (state.hasPassword) "A password is set. New backups are encrypted with it." else "Backups are encrypted with a password you choose.")
                Text("If you forget it, nobody can open the backup, not even the maker of this app. Write it down somewhere safe.")
                OutlinedButton(onClick = { dialog = Dialog.PASSWORD }, enabled = !state.busy) {
                    Text(if (state.hasPassword) "Change password" else "Set password")
                }
                if (state.hasPassword) Text("Older backups keep the password they were made with.")
            }
            Panel("Automatic backup") {
                Text("Saves about once a day to a folder you choose, and keeps the last ${AutoBackup.COPIES_KEPT} copies.")
                if (auto.folder != null) {
                    Text(
                        when {
                            auto.failed -> "The last try failed. Your data is safe on the phone, and older copies remain."
                            auto.lastSuccess == null -> "No backup yet"
                            else -> "Last backup: ${auto.lastSuccess.asText()}"
                        },
                        color = if (auto.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { folder.launch(null) }, enabled = state.hasPassword && !state.busy) {
                        Text(if (auto.folder == null) "Choose folder" else "Change folder")
                    }
                    if (auto.folder != null) {
                        OutlinedButton(onClick = { actions.setAutoFolder(null) }) { Text("Turn off") }
                    }
                }
                Text("Keep a copy off this phone too, in case it is lost.")
            }
            Panel("Save a backup now") {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .toggleable(auto.withUsage, role = Role.Switch, onValueChange = actions::setWithUsage)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Include screen time history", Modifier.weight(1f))
                    Switch(checked = auto.withUsage, onCheckedChange = null)
                }
                Button(
                    onClick = { exporter.launch("jivanos-backup-$today.json") },
                    enabled = state.hasPassword && !state.busy,
                ) { Text("Save backup") }
                if (!state.hasPassword) Text("Set a password first.")
            }
            Panel("Restore a backup") {
                Text("Restoring replaces all current data. The file is checked first, and you confirm.")
                OutlinedButton(
                    onClick = { opener.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                    enabled = !state.busy,
                ) { Text("Choose a file") }
            }
            Panel("Delete all data") {
                Text("Removes everything from this phone, including items you deleted earlier. Save a backup first if you may want it back.")
                OutlinedButton(onClick = { dialog = Dialog.ERASE }, enabled = !state.busy) { Text("Delete all data") }
            }
            Text(
                "JivanOS ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun PasswordInput(label: String, value: String, onChange: (String) -> Unit) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(label) },
    singleLine = true,
    visualTransformation = PasswordVisualTransformation(),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
)

// Passwords use plain remember, so Android never writes them to its saved screen state.
@Composable
private fun NewPasswordDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val problem = when {
        password.isEmpty() -> null
        password.length < 8 -> "Use at least 8 characters."
        again.isNotEmpty() && again != password -> "The two passwords differ."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Backup password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A forgotten password cannot be recovered.")
                PasswordInput("Password", password) { password = it }
                PasswordInput("Password again", again) { again = it }
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(password) }, enabled = password.length >= 8 && again == password) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun UnlockDialog(onDismiss: () -> Unit, onUnlock: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Password for this backup") },
        text = { PasswordInput("Password", password) { password = it } },
        confirmButton = { TextButton(onClick = { onUnlock(password) }, enabled = password.isNotEmpty()) { Text("Open") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EraseDialog(onDismiss: () -> Unit, onErase: () -> Unit) {
    var typed by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete all data?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("This cannot be undone. Backup files you saved elsewhere are not deleted.")
                Text("Type DELETE to continue.")
                OutlinedTextField(value = typed, onValueChange = { typed = it }, label = { Text("Type DELETE") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = onErase, enabled = typed.trim() == "DELETE") { Text("Delete everything") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep my data") } },
    )
}
