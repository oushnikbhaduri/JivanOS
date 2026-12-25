package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.oushnikbhaduri.jivanos.domain.Stage
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.isOverdueOn
import com.oushnikbhaduri.jivanos.domain.onBoard
import com.oushnikbhaduri.jivanos.domain.stage
import com.oushnikbhaduri.jivanos.domain.summary
import com.oushnikbhaduri.jivanos.ui.BarSpace
import com.oushnikbhaduri.jivanos.ui.JivanCard
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.colors
import com.oushnikbhaduri.jivanos.ui.opensPage
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.rememberTick
import com.oushnikbhaduri.jivanos.ui.theme.rise
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val WEEK = 7 * 86_400_000L
private const val COLUMN_LIMIT = 40

/** Three columns side by side. A card flies to the column its button names. */
@Composable
fun Board(state: TasksState, onOpen: (Task) -> Unit, onMove: (Task, Stage) -> Unit) {
    val places = remember { mutableMapOf<String, Offset>() }
    val since = remember(state.today) { System.currentTimeMillis() - WEEK }
    // One page scrolls both ways, so a flying card is never cut off at the edge of a column.
    Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = BarSpace)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Stage.entries.forEach { stage ->
                val tasks = state.tasks.onBoard(stage, since)
                Column(Modifier.width(264.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("${stage.label} ${tasks.size}")
                    if (tasks.isEmpty()) {
                        Text(stage.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    tasks.take(COLUMN_LIMIT).forEachIndexed { index, task ->
                        key(task.id) { BoardCard(task, state.today, Modifier.fly(task.id, places).rise(index), onOpen, onMove) }
                    }
                    if (tasks.size > COLUMN_LIMIT) Text("${tasks.size - COLUMN_LIMIT} more in the list")
                }
            }
        }
    }
}

private val Stage.hint: String
    get() = when (this) {
        Stage.TODO -> "New tasks wait here."
        Stage.DOING -> "Start one task and it moves here."
        Stage.DONE -> "Tasks finished in the last 7 days."
    }

@Composable
private fun BoardCard(task: Task, today: LocalDate, modifier: Modifier, onOpen: (Task) -> Unit, onMove: (Task, Stage) -> Unit) {
    val colors = task.colors()
    val tick = rememberTick()
    fun move(stage: Stage) {
        tick()
        onMove(task, stage)
    }
    JivanCard(modifier.fillMaxWidth().opensPage("task-${task.id}"), { onOpen(task) }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(44.dp).height(5.dp).background(colors.main, CircleShape))
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            val summary = task.summary(today)
            if (summary.isNotEmpty()) {
                Text(
                    summary, style = MaterialTheme.typography.bodySmall,
                    color = if (task.isOverdueOn(today)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val (next, text) = when (task.stage) {
                    Stage.TODO -> Stage.DOING to "Start"
                    Stage.DOING -> Stage.DONE to "Finish"
                    Stage.DONE -> Stage.TODO to "Reopen"
                }
                Button(
                    { move(next) },
                    Modifier.semantics { contentDescription = "$text ${task.title}" },
                    colors = ButtonDefaults.buttonColors(colors.soft, colors.ink),
                ) { Text(text) }
                if (task.stage == Stage.DOING) {
                    TextButton({ move(Stage.TODO) }, Modifier.semantics { contentDescription = "Put ${task.title} back" }) { Text("Put back") }
                }
            }
        }
    }
}

/** Starts a card where it was last seen and lets it glide to its new place. */
@Composable
private fun Modifier.fly(id: String, places: MutableMap<String, Offset>): Modifier {
    if (LocalLessMotion.current) return this
    val scope = rememberCoroutineScope()
    val shift = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val last = remember { arrayOfNulls<Offset>(1) }
    val flying by remember { derivedStateOf { shift.value != Offset.Zero } }
    return zIndex(if (flying) 1f else 0f)
        .onPlaced { here ->
            val now = here.inBoard()
            val before = if (last[0] == null) places[id] else last[0]
            if (before != null && before != now) {
                val start = before - now + shift.value
                scope.launch {
                    shift.snapTo(start)
                    shift.animateTo(Offset.Zero, Motion.soft())
                }
            }
            last[0] = now
            places[id] = now
        }
        .graphicsLayer {
            translationX = shift.value.x
            translationY = shift.value.y
        }
}

/** The place inside the scrolled content, so that scrolling is not mistaken for a move. */
private fun LayoutCoordinates.inBoard(): Offset {
    val column = parentLayoutCoordinates ?: return Offset.Zero
    val row = column.parentLayoutCoordinates ?: return Offset.Zero
    return row.localPositionOf(this, Offset.Zero)
}
