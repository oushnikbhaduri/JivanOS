package com.oushnikbhaduri.jivanos.ui

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.rise
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Keeps a finished task in sight for a moment, so that its tick can be seen before the row folds
 * away. The task itself is stored at once.
 */
class Lasting(private val scope: CoroutineScope, private val on: Boolean) {
    private val held = mutableStateMapOf<String, Task>()
    internal var order = emptyList<String>()

    fun finish(task: Task) {
        if (!on) return
        held[task.id] = task.copy(completedAt = task.completedAt ?: 0)
        scope.launch {
            delay(HOLD)
            held.remove(task.id)
        }
    }

    fun shown(tasks: List<Task>): List<Task> {
        if (held.isEmpty()) return tasks
        val now = tasks.associateBy { it.id }
        val kept = order.mapNotNull { held[it] ?: now[it] }
        val ids = kept.map { it.id }.toSet()
        return kept + tasks.filter { it.id !in ids }
    }

    private companion object {
        const val HOLD = 650L
    }
}

@Composable
fun rememberLasting(tasks: List<Task>): Lasting {
    val scope = rememberCoroutineScope()
    val on = !LocalLessMotion.current
    val lasting = remember(on) { Lasting(scope, on) }
    val shown = lasting.shown(tasks).map { it.id }
    SideEffect { lasting.order = shown }
    return lasting
}

/** Movement of a list row: it rises when the page opens, and moves or fades when the list changes. */
@Composable
fun LazyItemScope.arriving(index: Int): Modifier =
    if (LocalLessMotion.current) Modifier else Modifier.animateItem(fadeInSpec = null).rise(index)
