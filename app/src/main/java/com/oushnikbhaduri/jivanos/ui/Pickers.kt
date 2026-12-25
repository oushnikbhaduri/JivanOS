package com.oushnikbhaduri.jivanos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatTime
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** An icon button on its own small card, for page heads. */
@Composable
fun ActionIcon(icon: Int, description: String, onClick: () -> Unit) {
    val look = LocalLook.current
    Box(
        Modifier.size(48.dp).padding(2.dp).softShadow(MaterialTheme.shapes.small).clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surface)
            .then(if (look.dark) Modifier.border(1.dp, look.line, MaterialTheme.shapes.small) else Modifier),
    ) { PlainIcon(icon, description, onClick) }
}

/** An icon button without a card, for use inside one. */
@Composable
fun PlainIcon(icon: Int, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), description, tint = MaterialTheme.colorScheme.primary)
    }
}

/** A button that shows a day and opens the date picker. [onClear] adds a clear button. */
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    onChange: (LocalDate) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Text(if (date == null) "$label: not set" else "$label: ${formatDay(date, today)}")
        }
        if (date != null && onClear != null) {
            PlainIcon(R.drawable.ic_close, "Clear ${label.lowercase()} date", onClear)
        }
    }
    if (open) DateDialog(date ?: today, { open = false }, onChange)
}

@Composable
fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onChange: (LocalDate) -> Unit) {
    // The Material picker describes days as UTC midnights.
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = picker.selectedDateMillis != null,
                onClick = {
                    picker.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    onDismiss()
                },
            ) { Text("Set date") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DatePicker(picker) }
}

@Composable
fun TimeField(
    label: String,
    time: LocalTime?,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    onChange: (LocalTime) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Text(if (time == null) "$label: not set" else "$label: ${formatTime(time)}")
        }
        if (time != null && onClear != null) {
            PlainIcon(R.drawable.ic_close, "Clear ${label.lowercase()}", onClear)
        }
    }
    if (open) {
        val initial = time ?: LocalTime.of(9, 0)
        val picker = rememberTimePickerState(initial.hour, initial.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = { TimeInput(picker) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onChange(LocalTime.of(picker.hour, picker.minute))
                        open = false
                    },
                ) { Text("Set time") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        )
    }
}
