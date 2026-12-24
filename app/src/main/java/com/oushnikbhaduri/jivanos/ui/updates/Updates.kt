package com.oushnikbhaduri.jivanos.ui.updates

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.BuildConfig
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.updates.UpdateState
import com.oushnikbhaduri.jivanos.updates.UpdateStep

/** Opens the Android page where the user lets JivanOS install its updates. */
fun openInstallSettings(context: Context) = try {
    context.startActivity(
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
    )
} catch (_: ActivityNotFoundException) {
    context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
}

/** The pop-up about a new version. Later is always possible. */
@Composable
fun UpdateDialog(
    state: UpdateState,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onCancel: () -> Unit,
    onAllow: () -> Unit,
) {
    val release = state.available ?: return
    AlertDialog(
        onDismissRequest = { if (!state.isUpdating) onLater() },
        title = { Text("JivanOS ${release.version} is ready") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (state.step) {
                    UpdateStep.DOWNLOADING -> {
                        Text("Downloading, ${state.percent}%")
                        LinearProgressIndicator({ state.percent / 100f }, Modifier.fillMaxWidth())
                    }
                    UpdateStep.INSTALLING ->
                        Text("Installing. If Android asks, tap Update. JivanOS closes when it is done, so open it again.")
                    else -> {
                        state.message?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        if (state.needsPermission) {
                            Text("Android needs your permission once. Allow JivanOS to install apps, come back and tap Update now.")
                            OutlinedButton(onClick = onAllow) { Text("Open Android settings") }
                        }
                        Text("Your tasks and settings stay as they are.")
                        release.notes.forEach { Text(it) }
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isUpdating) {
                TextButton(onClick = onUpdate) { Text("Update now") }
            } else if (state.step == UpdateStep.DOWNLOADING) {
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        },
        dismissButton = { if (!state.isUpdating) TextButton(onClick = onLater) { Text("Later") } },
    )
}

@Composable
fun UpdatePanel(state: UpdateState, onAutomatic: (Boolean) -> Unit, onCheck: () -> Unit) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Updates", style = MaterialTheme.typography.titleMedium)
            Text("You have JivanOS ${BuildConfig.VERSION_NAME}.")
            if (!state.supported) {
                Text("This is a trial build. It cannot update itself, so install the released app for updates.")
                return@Column
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .toggleable(state.automatic, role = Role.Switch, onValueChange = onAutomatic)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Look for updates when the app opens", Modifier.weight(1f))
                Switch(checked = state.automatic, onCheckedChange = null)
            }
            Text("This is the only thing JivanOS uses the internet for. It asks GitHub for new versions and sends none of your data.")
            OutlinedButton(onClick = onCheck, enabled = state.step == UpdateStep.IDLE) {
                Text(if (state.step == UpdateStep.CHECKING) "Checking" else "Check now")
            }
            if (!state.shows) {
                state.message?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            }
        }
    }
}
