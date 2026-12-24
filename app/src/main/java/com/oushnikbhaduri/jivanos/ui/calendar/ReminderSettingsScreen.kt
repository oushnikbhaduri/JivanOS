package com.oushnikbhaduri.jivanos.ui.calendar

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.PaperCard

@Composable
fun ReminderSettingsScreen(allowed: Boolean, onTest: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ActionIcon(R.drawable.ic_back, "Back", onClose)
            Text(
                "Reminders",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        val card = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        val inside = Modifier.padding(20.dp)
        PaperCard(card) {
            Column(inside, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (allowed) "Notifications are on" else "Notifications are off",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (allowed) {
                        "JivanOS can show the reminders you add."
                    } else {
                        "Reminders are saved, but Android will not show them. Everything else still works."
                    },
                )
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    },
                ) { Text("Notification settings") }
            }
        }
        PaperCard(card) {
            Column(inside, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Test on this phone", style = MaterialTheme.typography.titleMedium)
                Text("Tap the button and lock your phone. A notification should arrive in about one minute.")
                Button(onClick = onTest, enabled = allowed) { Text("Send a test") }
            }
        }
        PaperCard(card) {
            Column(inside, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("If reminders are late on Samsung", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Samsung can put apps to sleep to save battery. In the phone's settings, search for " +
                        "\"Never auto sleeping apps\" and add JivanOS. Force-stopping the app also stops " +
                        "reminders until you open it again.",
                )
            }
        }
    }
}
