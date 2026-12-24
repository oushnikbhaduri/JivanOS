package com.oushnikbhaduri.jivanos.ui.usage

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.AppUsage
import com.oushnikbhaduri.jivanos.domain.LimitPoint
import com.oushnikbhaduri.jivanos.domain.compareUsage
import com.oushnikbhaduri.jivanos.domain.dailyAverage
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.domain.monday
import com.oushnikbhaduri.jivanos.domain.pointReached
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.LinkCard
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.ui.NumberInput
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UsageState(
    val hasAccess: Boolean = false,
    val usage: List<AppUsage> = emptyList(),
    val limits: Map<String, AppLimit> = emptyMap(),
    /** Yesterday up to this time, if known. */
    val yesterdayByNow: Long? = null,
    val names: Map<String, String> = emptyMap(),
)

class UsageViewModel(private val repository: UsageRepository, private val messenger: Messenger) : ViewModel() {
    private val live = MutableStateFlow(false to null as Long?)

    val state = combine(repository.observeUsage(), repository.observeLimits(), live) { usage, limits, (access, yesterday) ->
        UsageState(
            access, usage, limits.associateBy { it.app }, yesterday,
            usage.map { it.app }.distinct().associateWith(repository::nameOf),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageState())

    /** Called whenever the screen is shown, because access can change in Android settings. */
    fun refresh() {
        viewModelScope.launch(Dispatchers.Default) {
            repository.refresh()
            live.value = repository.hasAccess() to repository.yesterdayByNow()
        }
    }

    fun setLimit(app: String, limit: AppLimit?) {
        viewModelScope.launch {
            repository.setLimit(app, limit)
            messenger.show(if (limit == null) "Limit removed" else "Limit saved")
        }
    }
}

@Composable
fun UsageScreen(
    state: UsageState,
    today: LocalDate,
    onRefresh: () -> Unit,
    onSetLimit: (String, AppLimit?) -> Unit,
    onLimitSaved: () -> Unit,
    onOpenBlocking: () -> Unit,
    onClose: () -> Unit,
) {
    LifecycleResumeEffect(Unit) {
        onRefresh()
        onPauseOrDispose {}
    }
    var day by rememberSaveable { mutableStateOf(today) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    editing?.let { app ->
        LimitDialog(state.names[app] ?: app, app, state.limits[app], { editing = null }) { limit ->
            onSetLimit(app, limit)
            if (limit != null) onLimitSaved()
            editing = null
        }
    }

    Column {
        EditorHeader("Screen time", onClose)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!state.hasAccess) AccessCard(hasHistory = state.usage.isNotEmpty())
            if (state.hasAccess || state.usage.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ActionIcon(R.drawable.ic_previous, "Previous day") { day = day.minusDays(1) }
                    Text(
                        formatDay(day, today).replaceFirstChar(Char::uppercase),
                        Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    ActionIcon(R.drawable.ic_next, "Next day") { day = minOf(day.plusDays(1), today) }
                }
                DayUsage(state, day, today) { editing = it }
            }
            LinkCard("App blocking", "Experimental: a calm screen over apps you choose", onOpenBlocking)
        }
    }
}

@Composable
private fun AccessCard(hasHistory: Boolean) {
    val context = LocalContext.current
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                if (hasHistory) "Usage access is off" else "See where your screen time goes",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "Android can tell JivanOS which app is open and for how long. JivanOS cannot see messages, " +
                    "pages or anything else inside those apps.",
            )
            Text("The times stay on this phone. You can turn access off at any time, and everything else keeps working.")
            if (hasHistory) Text("Earlier days are still shown below.")
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                Text("Open usage access")
            }
            Text(
                "Find JivanOS in the list and allow it. If Android says the setting is restricted, open JivanOS " +
                    "in the phone's app settings, tap the three dots and allow restricted settings first.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayUsage(state: UsageState, day: LocalDate, today: LocalDate, onLimit: (String) -> Unit) {
    val apps = state.usage.filter { it.day == day }.sortedByDescending { it.millis }
    val total = apps.sumOf { it.millis }
    if (apps.isEmpty()) {
        EmptyNote("Nothing recorded", "There is no screen time saved for this day.")
        return
    }
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                formatFocus(total),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            val notes = buildList {
                if (day == today) state.yesterdayByNow?.let { add(compareUsage(total, it, "yesterday by this time")) }
                val week = state.usage.dailyAverage(today.monday(), today)
                val lastWeek = state.usage.dailyAverage(today.monday().minusWeeks(1), today.monday().minusDays(1))
                if (week != null) add("This week: ${formatFocus(week)} a day on average")
                if (week != null && lastWeek != null) add(compareUsage(week, lastWeek, "last week's average"))
                if (day < today && apps.any { !it.complete }) add("Part of this day is missing, so the real time is higher.")
            }
            notes.forEach { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    SectionLabel("Apps")
    Text(
        "Tap an app to set a daily limit. Warnings can come 15 minutes late or more.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    apps.filter { it.millis >= 60_000 || it.app in state.limits }.take(25).forEach { usage ->
        AppRow(state.names[usage.app] ?: usage.app, usage, total, state.limits[usage.app]) { onLimit(usage.app) }
    }
}

@Composable
private fun AppRow(name: String, usage: AppUsage, total: Long, limit: AppLimit?, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(formatFocus(usage.millis), style = MaterialTheme.typography.titleSmall)
            }
            val share = if (limit == null) usage.millis.toFloat() / total else usage.millis / (limit.minutes * 60_000f)
            LinearProgressIndicator(
                progress = { share.coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            if (limit != null) {
                val status = when (limit.pointReached(usage.millis)) {
                    LimitPoint.LIMIT -> "Limit reached"
                    LimitPoint.WARNING -> "Close to the limit"
                    null -> "Within the limit"
                }
                Text(
                    "$status of ${formatMinutes(limit.minutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LimitDialog(name: String, app: String, limit: AppLimit?, onDismiss: () -> Unit, onSave: (AppLimit?) -> Unit) {
    var minutes by remember { mutableStateOf((limit?.minutes ?: 60).toString()) }
    var warn by remember { mutableStateOf((limit?.warnMinutes ?: 45).toString()) }
    val total = minutes.toIntOrNull() ?: 0
    val early = warn.toIntOrNull() ?: 0
    val problem = when {
        total !in 1..1440 -> "Choose 1 to 1440 minutes."
        early > total -> "The warning is after the limit."
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("JivanOS will warn you. It blocks the app only if you also choose it in App blocking.")
                NumberInput("Minutes a day", minutes) { minutes = it }
                NumberInput("Warn earlier, at minutes", warn) { warn = it }
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(AppLimit(app, total, early)) }, enabled = problem == null) { Text("Save") }
        },
        dismissButton = {
            if (limit == null) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            } else {
                TextButton(onClick = { onSave(null) }) { Text("Remove limit") }
            }
        },
    )
}
