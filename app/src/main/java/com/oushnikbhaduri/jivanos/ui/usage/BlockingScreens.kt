package com.oushnikbhaduri.jivanos.ui.usage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.data.BlockRepository
import com.oushnikbhaduri.jivanos.data.UsageRepository
import com.oushnikbhaduri.jivanos.domain.AppBlock
import com.oushnikbhaduri.jivanos.domain.AppLimit
import com.oushnikbhaduri.jivanos.domain.BlockReason
import com.oushnikbhaduri.jivanos.domain.formatMinutes
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.PaperCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.usage.AppBlocker
import com.oushnikbhaduri.jivanos.usage.EssentialApps
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val WAIT_SECONDS = 20
private const val WEEK_MILLIS = 7 * 24 * 60 * 60_000L

/** What only Android knows, read again whenever the screen is shown. */
data class PhoneState(
    val usageAccess: Boolean = false,
    val screenAccess: Boolean = false,
    /** App IDs and names that can be chosen. Essential apps are never in it. */
    val apps: Map<String, String> = emptyMap(),
)

data class BlockingState(
    val enabled: Boolean = false,
    val phone: PhoneState = PhoneState(),
    val blocks: Map<String, AppBlock> = emptyMap(),
    val limits: Map<String, AppLimit> = emptyMap(),
    /** Blocked apps opened anyway in the last seven days. */
    val overrides: Int = 0,
) {
    val ready: Boolean get() = phone.usageAccess && phone.screenAccess
}

class BlockingViewModel(
    context: Context,
    private val blocker: AppBlocker,
    private val repository: BlockRepository,
    usage: UsageRepository,
) : ViewModel() {
    private val packages = context.packageManager
    private val essential = EssentialApps(context)
    private val phone = MutableStateFlow(PhoneState())

    val state = combine(
        blocker.enabled, phone, repository.observeBlocks(), usage.observeLimits(), repository.observeOverrides(),
    ) { enabled, phone, blocks, limits, overrides ->
        val weekAgo = System.currentTimeMillis() - WEEK_MILLIS
        BlockingState(
            enabled, phone, blocks.associateBy { it.app }, limits.associateBy { it.app },
            overrides.count { it.at >= weekAgo },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BlockingState())

    fun refresh() {
        viewModelScope.launch(Dispatchers.Default) {
            val fixed = essential.ids()
            val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = packages.queryIntentActivities(launchable, 0).map { it.activityInfo.applicationInfo }
                .filter { it.packageName !in fixed }
                .associate { it.packageName to packages.getApplicationLabel(it).toString() }
            phone.value = PhoneState(blocker.hasUsageAccess(), blocker.hasScreenAccess(), apps)
            blocker.update()
        }
    }

    fun setEnabled(on: Boolean) {
        blocker.setEnabled(on)
        viewModelScope.launch { blocker.update() }
    }

    fun save(block: AppBlock) {
        viewModelScope.launch {
            repository.save(block)
            blocker.update()
        }
    }
}

@Composable
fun BlockingScreen(state: BlockingState, actions: BlockingViewModel, onOpenUsage: () -> Unit, onClose: () -> Unit) {
    LifecycleResumeEffect(Unit) {
        actions.refresh()
        onPauseOrDispose {}
    }
    val context = LocalContext.current
    Column {
        EditorHeader("App blocking", onClose)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Experimental. A calm screen appears over apps you choose. The app can show for a moment first.")
            Row(
                modifier = Modifier.fillMaxWidth()
                    .toggleable(state.enabled, state.ready || state.enabled, Role.Switch, onValueChange = actions::setEnabled)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Block chosen apps", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(state.enabled, onCheckedChange = null, enabled = state.ready || state.enabled)
            }
            if (!state.ready) Text("Allow both accesses below first. Without them, nothing is blocked.")
            Access(
                "Usage access", state.phone.usageAccess,
                "Tells JivanOS which app is open. It cannot see anything inside the app.",
            ) { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            Access(
                "Display over other apps", state.phone.screenAccess,
                "Lets JivanOS show its calm screen while another app is open. It is used for nothing else.",
            ) {
                val page = Uri.parse("package:${context.packageName}")
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, page))
            }
            Text(
                "While a rule can apply, a notification stays visible. You can turn blocking off there, here, or on the calm screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ChosenApps(state, actions::save, onOpenUsage)
            AddApp(state, actions::save)
            if (state.overrides > 0) {
                SectionLabel("Last 7 days")
                val times = if (state.overrides == 1) "once" else "${state.overrides} times"
                Text("A blocked app was opened anyway $times. That is a choice you can always make.")
            }
        }
    }
}

@Composable
private fun Access(title: String, allowed: Boolean, why: String, onOpen: () -> Unit) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$title: ${if (allowed) "allowed" else "not allowed"}", style = MaterialTheme.typography.titleSmall)
            if (!allowed) {
                Text(why)
                OutlinedButton(onClick = onOpen) { Text("Open Android settings") }
            }
        }
    }
}

@Composable
private fun ChosenApps(state: BlockingState, onSave: (AppBlock) -> Unit, onOpenUsage: () -> Unit) {
    SectionLabel("Chosen apps")
    if (state.blocks.isEmpty()) Text("None yet.")
    state.blocks.values.sortedBy { state.phone.apps[it.app] ?: it.app }.forEach { block ->
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(state.phone.apps[block.app] ?: block.app, style = MaterialTheme.typography.titleSmall)
                val limit = state.limits[block.app]
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("During focus", block.duringFocus) { onSave(block.copy(duringFocus = !block.duringFocus)) }
                    val after = limit?.let { "After ${formatMinutes(it.minutes)} a day" } ?: "After a daily limit"
                    ChoiceChip(after, block.afterLimit) { onSave(block.copy(afterLimit = !block.afterLimit)) }
                }
                if (block.afterLimit && limit == null) {
                    Text("This app has no daily limit yet, so this rule does nothing.")
                    TextButton(onClick = onOpenUsage) { Text("Set a limit in Screen time") }
                }
            }
        }
    }
}

@Composable
private fun AddApp(state: BlockingState, onSave: (AppBlock) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    SectionLabel("Add an app")
    Text("Phone, emergency, settings and home screen apps are not listed, because they must always open.")
    TextInput("Find an app", search) { search = it }
    val found = state.phone.apps.filter { (id, name) ->
        id !in state.blocks && search.isNotBlank() && name.contains(search.trim(), ignoreCase = true)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        found.entries.sortedBy { it.value.lowercase() }.take(12).forEach { (id, name) ->
            ChoiceChip(name, selected = false) {
                onSave(AppBlock(id, duringFocus = true, afterLimit = false))
                search = ""
            }
        }
    }
}

/** Shown over a blocked app. The wait gives a moment to decide, and never becomes a lock. */
@Composable
fun BlockScreen(name: String, reason: BlockReason, onLeave: () -> Unit, onOpenAnyway: () -> Unit, onTurnOff: () -> Unit) {
    var left by remember(name) { mutableIntStateOf(WAIT_SECONDS) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(name) {
        // Counts only while the screen is really being looked at.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            left = WAIT_SECONDS
            while (left > 0) {
                delay(1_000)
                left--
            }
        }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Take a breath",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                when (reason) {
                    BlockReason.FOCUS -> "You are focusing, and you chose to keep $name closed."
                    BlockReason.LIMIT -> "You have used $name for the time you chose for today."
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onLeave, modifier = Modifier.fillMaxWidth()) { Text("Leave $name") }
            OutlinedButton(onClick = onOpenAnyway, enabled = left == 0, modifier = Modifier.fillMaxWidth()) {
                Text(if (left > 0) "Open anyway in $left s" else "Open for ${AppBlocker.ALLOWED_MINUTES} minutes")
            }
            TextButton(onClick = onTurnOff) { Text("Turn off app blocking") }
        }
    }
}
