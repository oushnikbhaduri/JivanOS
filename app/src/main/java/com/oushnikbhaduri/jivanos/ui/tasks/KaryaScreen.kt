package com.oushnikbhaduri.jivanos.ui.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.TaskList
import com.oushnikbhaduri.jivanos.domain.inList
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.ScreenHeader
import com.oushnikbhaduri.jivanos.ui.TaskCard
import java.time.LocalDate

@Composable
fun KaryaScreen(
    state: TasksState,
    onDoneChange: (Task, Boolean) -> Unit,
    onOpenTask: (Task) -> Unit,
    onDefer: (Task, LocalDate) -> Unit,
    onOpenProjects: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(TaskList.TODAY) }
    val tasks = state.tasks.inList(selected, state.today)
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScreenHeader("Karya", "Your tasks") { ActionIcon(R.drawable.ic_folder, "Projects", onOpenProjects) } }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskList.entries.forEach { list ->
                    val count = state.tasks.inList(list, state.today).size
                    ChoiceChip(if (count == 0) list.label else "${list.label} $count", list == selected) {
                        selected = list
                    }
                }
            }
        }
        if (state.loaded && tasks.isEmpty()) {
            item { EmptyList(selected) }
        }
        items(tasks, key = { it.id }) { task ->
            TaskCard(
                task,
                state.today,
                { onDoneChange(task, it) },
                { onOpenTask(task) },
                onDefer = { day: LocalDate -> onDefer(task, day) }.takeIf { selected == TaskList.TODAY },
            )
        }
    }
}

@Composable
private fun EmptyList(list: TaskList) = when (list) {
    TaskList.INBOX -> EmptyNote("Inbox is clear", "Tasks without a date wait here until you plan them.")
    TaskList.TODAY -> EmptyNote("Nothing planned for today", "Tap New task, or give an inbox task a date.")
    TaskList.UPCOMING -> EmptyNote("Nothing coming up", "Tasks with a future date appear here.")
    TaskList.DONE -> EmptyNote("No completed tasks yet", "Finished tasks are kept here.")
    TaskList.ARCHIVE -> EmptyNote("Archive is empty", "Archive a task to keep it out of the way.")
}
