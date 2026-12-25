package com.oushnikbhaduri.jivanos.ui.sleep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.LONG_SLEEP
import com.oushnikbhaduri.jivanos.domain.Night
import com.oushnikbhaduri.jivanos.domain.bedOn
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.sleepProblem
import com.oushnikbhaduri.jivanos.domain.toLocal
import com.oushnikbhaduri.jivanos.domain.toMillis
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.TimeField
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

/** Adds or corrects one night. The day is the day of waking up. */
@Composable
fun NightScreen(
    saved: Night?,
    /** Times to begin with, for example from a suggestion. */
    start: LongRange?,
    nights: List<Night>,
    today: LocalDate,
    onSave: (Night) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val firstBed = (saved?.bedAt ?: start?.first)?.toLocal(zone)
    // A night that still runs has probably ended this morning, but only the owner knows when.
    val firstUp = (saved?.upAt ?: start?.last)?.toLocal(zone)
    var day by rememberSaveable { mutableStateOf(firstUp?.toLocalDate() ?: firstBed?.toLocalDate()?.plusDays(1)?.coerceAtMost(today) ?: today) }
    var bed by rememberSaveable { mutableStateOf(firstBed?.toLocalTime() ?: LocalTime.of(23, 0)) }
    var up by rememberSaveable { mutableStateOf(firstUp?.toLocalTime() ?: LocalTime.of(7, 0)) }
    var sure by rememberSaveable { mutableStateOf(false) }

    // Unchanged times keep their exact moment.
    val upAt = if (firstUp != null && up == firstUp.toLocalTime() && day == firstUp.toLocalDate()) (saved?.upAt ?: start!!.last) else day.atTime(up).toMillis(zone)
    val bedAt = bedOn(day, bed, up, zone)
    val length = upAt - bedAt
    val problem = sleepProblem(saved?.id.orEmpty(), bedAt, upAt, nights, now)
    val long = length > LONG_SLEEP

    Column {
        EditorHeader(if (saved == null) "Add a night" else "Night", onClose) {
            if (saved != null) ActionIcon(R.drawable.ic_delete, "Delete", onDelete)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (saved != null && saved.upAt == null) Text("When did you wake up? Please check the times.")
            DateField("Woke up on", day, today) { day = it }
            TimeField("Went to bed", bed) {
                bed = it
                sure = false
            }
            TimeField("Woke up", up) {
                up = it
                sure = false
            }
            PaperCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(formatFocus(length.coerceAtLeast(0)), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text("in bed", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (problem == null && long && !sure) Text("That is more than 16 hours. Tap Save again if it is right.")
            Button(
                onClick = {
                    if (long && !sure) sure = true
                    else onSave(Night(saved?.id ?: UUID.randomUUID().toString(), bedAt, upAt, saved?.feeling))
                },
                enabled = problem == null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (long && sure) "Save ${formatFocus(length)}" else "Save") }
        }
    }
}
