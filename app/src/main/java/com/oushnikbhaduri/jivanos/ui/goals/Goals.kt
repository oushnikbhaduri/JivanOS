package com.oushnikbhaduri.jivanos.ui.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.data.GoalRepository
import com.oushnikbhaduri.jivanos.domain.FocusSession
import com.oushnikbhaduri.jivanos.domain.Goal
import com.oushnikbhaduri.jivanos.domain.GoalLink
import com.oushnikbhaduri.jivanos.domain.GoalStatus
import com.oushnikbhaduri.jivanos.domain.GoalTerm
import com.oushnikbhaduri.jivanos.domain.Habit
import com.oushnikbhaduri.jivanos.domain.LinkType
import com.oushnikbhaduri.jivanos.domain.Milestone
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.consistency
import com.oushnikbhaduri.jivanos.domain.focusedMillis
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.formatFocus
import com.oushnikbhaduri.jivanos.domain.monday
import com.oushnikbhaduri.jivanos.domain.progress
import com.oushnikbhaduri.jivanos.domain.progressText
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.DiscardDialog
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.LinkCard
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TextInput
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GoalsViewModel(private val repository: GoalRepository, private val messenger: Messenger) : ViewModel() {
    val goals = repository.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(goal: Goal, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.save(goal)
            messenger.show("Goal saved")
            onSaved()
        }
    }

    fun setMilestoneDone(goal: Goal, milestone: Milestone, done: Boolean) {
        val changed = milestone.copy(doneAt = if (done) System.currentTimeMillis() else null)
        viewModelScope.launch {
            repository.save(goal.copy(milestones = goal.milestones.map { if (it.id == changed.id) changed else it }))
        }
    }

    fun setLink(goal: Goal, link: GoalLink, linked: Boolean) {
        viewModelScope.launch { repository.setLink(goal.id, link, linked) }
    }

    fun delete(goal: Goal) {
        viewModelScope.launch {
            repository.setDeleted(goal.id, true)
            messenger.show("Goal deleted. Linked items stay.") { repository.setDeleted(goal.id, false) }
        }
    }
}

/** Everything a goal can be linked to. */
data class GoalSources(
    val tasks: List<Task>,
    val projects: List<Project>,
    val habits: List<Habit>,
    val sessions: List<FocusSession>,
    val now: Long,
)

@Composable
fun GoalsScreen(
    goals: List<Goal>,
    sources: GoalSources,
    today: LocalDate,
    onOpen: (Goal) -> Unit,
    onNew: () -> Unit,
    onClose: () -> Unit,
) {
    Column {
        EditorHeader("Goals", onClose) { ActionIcon(R.drawable.ic_add, "New goal", onNew) }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Sankalpa: what matters to you", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (goals.isEmpty()) EmptyNote("No goals yet", "Write one thing you want to be true by the end of this term.")
            val (active, other) = goals.partition { it.status == GoalStatus.ACTIVE }
            GoalTerm.entries.forEach { term ->
                val shown = active.filter { it.term == term }
                if (shown.isNotEmpty()) SectionLabel(term.label)
                shown.forEach { GoalCard(it, sources.tasks, today) { onOpen(it) } }
            }
            if (other.isNotEmpty()) SectionLabel("Not active")
            other.forEach { GoalCard(it, sources.tasks, today) { onOpen(it) } }
        }
    }
}

@Composable
private fun GoalCard(goal: Goal, tasks: List<Task>, today: LocalDate, onOpen: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(goal.title, style = MaterialTheme.typography.titleMedium)
            Progress(goal, tasks)
            val facts = listOfNotNull(
                goal.status.label.takeIf { goal.status != GoalStatus.ACTIVE },
                goal.targetDate?.let { "By ${formatDay(it, today)}" },
            )
            if (facts.isNotEmpty()) {
                Text(
                    facts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Progress(goal: Goal, tasks: List<Task>) {
    val progress = goal.progress(tasks)
    if (progress.total > 0) {
        LinearProgressIndicator(
            progress = { progress.fraction },
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Text(progress.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun GoalScreen(
    goal: Goal,
    sources: GoalSources,
    today: LocalDate,
    actions: GoalsViewModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenHabit: (String) -> Unit,
    onClose: () -> Unit,
) {
    var linking by rememberSaveable { mutableStateOf(false) }
    Column {
        EditorHeader(goal.title, onClose) {
            ActionIcon(R.drawable.ic_edit, "Edit goal", onEdit)
            ActionIcon(R.drawable.ic_delete, "Delete", onDelete)
        }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                listOfNotNull(goal.term.label, goal.status.label, goal.targetDate?.let { "By ${formatDay(it, today)}" })
                    .joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (goal.description.isNotEmpty()) Text(goal.description)
            Progress(goal, sources.tasks)

            if (goal.milestones.isNotEmpty()) SectionLabel("Milestones")
            goal.milestones.forEach { milestone ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = milestone.doneAt != null,
                        onCheckedChange = { actions.setMilestoneDone(goal, milestone, it) },
                        modifier = Modifier.semantics { contentDescription = "${milestone.title} done" },
                    )
                    Text(milestone.title + milestone.day?.let { " · ${formatDay(it, today)}" }.orEmpty())
                }
            }

            SectionLabel("Linked work")
            fun part(link: GoalLink) = goal.milestones.find { it.id == link.milestoneId }?.let { "For ${it.title} · " }.orEmpty()
            goal.links.forEach { link ->
                when (link.type) {
                    LinkType.TASK -> sources.tasks.find { it.id == link.itemId }?.let { task ->
                        LinkCard(task.title, part(link) + if (task.isDone) "Task, done" else "Task") { onOpenTask(task.id) }
                    }
                    LinkType.PROJECT -> sources.projects.find { it.id == link.itemId }?.let { project ->
                        LinkCard(project.name, part(link) + "Project, ${project.progressText(sources.tasks)}") {
                            onOpenProject(project.id)
                        }
                    }
                    LinkType.HABIT -> sources.habits.find { it.id == link.itemId }?.let { habit ->
                        val week = habit.consistency(today.monday(), today, today)
                        LinkCard(habit.name, part(link) + "Habit, ${week.done} of ${week.due} this week") {
                            onOpenHabit(habit.id)
                        }
                    }
                }
            }
            val focused = goal.focusedMillis(sources.sessions, sources.tasks, sources.now)
            if (focused > 0) Text("Focused time on linked work: ${formatFocus(focused)}")
            OutlinedButton(onClick = { linking = !linking }) { Text(if (linking) "Finish linking" else "Link work") }
            if (linking) LinkPicker(goal, sources, actions)
        }
    }
}

/** Tapping an item links it to the goal or the chosen milestone. Tapping again removes the link. */
@Composable
private fun LinkPicker(goal: Goal, sources: GoalSources, actions: GoalsViewModel) {
    var milestoneId by rememberSaveable { mutableStateOf<String?>(null) }
    if (goal.milestones.isNotEmpty()) {
        Text("Link to")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("The whole goal", milestoneId == null) { milestoneId = null }
            goal.milestones.forEach { ChoiceChip(it.title, it.id == milestoneId) { milestoneId = it.id } }
        }
    }

    @Composable
    fun group(title: String, type: LinkType, items: List<Pair<String, String>>) {
        if (items.isEmpty()) return
        Text(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (id, name) ->
                val link = GoalLink(type, id, milestoneId)
                ChoiceChip(name, link in goal.links) { actions.setLink(goal, link, link !in goal.links) }
            }
        }
    }
    group("Projects", LinkType.PROJECT, sources.projects.filter { it.archivedAt == null }.map { it.id to it.name })
    group("Habits", LinkType.HABIT, sources.habits.filter { it.archivedAt == null }.map { it.id to it.name })
    val linked = goal.links.map { it.itemId }.toSet()
    group(
        "Tasks",
        LinkType.TASK,
        sources.tasks.filter { it.archivedAt == null && (!it.isDone || it.id in linked) }
            .sortedBy { it.dueDate ?: LocalDate.MAX }.take(40).map { it.id to it.title },
    )
}

@Composable
fun GoalEditorScreen(goal: Goal?, today: LocalDate, onSave: (Goal) -> Unit, onClose: () -> Unit) {
    val original = remember { goal ?: Goal(UUID.randomUUID().toString(), "") }
    var draft by rememberSaveable { mutableStateOf(original) }
    var newMilestone by rememberSaveable { mutableStateOf("") }
    var askToDiscard by rememberSaveable { mutableStateOf(false) }
    val changed = draft != original || newMilestone.isNotBlank()
    fun withNewMilestone() = if (newMilestone.isBlank()) {
        draft
    } else {
        draft.copy(milestones = draft.milestones + Milestone(UUID.randomUUID().toString(), newMilestone.trim()))
    }
    BackHandler(enabled = changed) { askToDiscard = true }
    if (askToDiscard) DiscardDialog(onClose) { askToDiscard = false }

    Column(Modifier.fillMaxSize()) {
        EditorHeader(if (goal == null) "New goal" else "Edit goal", { if (changed) askToDiscard = true else onClose() })
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextInput("Goal", draft.title) { draft = draft.copy(title = it) }
            TextInput("Why it matters", draft.description, singleLine = false) { draft = draft.copy(description = it) }
            SectionLabel("Term")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalTerm.entries.forEach { ChoiceChip(it.label, it == draft.term) { draft = draft.copy(term = it) } }
            }
            DateField("Target", draft.targetDate, today, onClear = { draft = draft.copy(targetDate = null) }) {
                draft = draft.copy(targetDate = it)
            }
            SectionLabel("Status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalStatus.entries.forEach { ChoiceChip(it.label, it == draft.status) { draft = draft.copy(status = it) } }
            }
            SectionLabel("Milestones")
            draft.milestones.forEach { milestone ->
                fun change(new: Milestone) {
                    draft = draft.copy(milestones = draft.milestones.map { if (it.id == new.id) new else it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextInput("Milestone", milestone.title, Modifier.weight(1f)) { change(milestone.copy(title = it)) }
                    ActionIcon(R.drawable.ic_close, "Remove ${milestone.title}") {
                        draft = draft.copy(milestones = draft.milestones - milestone)
                    }
                }
                DateField("Day", milestone.day, today, onClear = { change(milestone.copy(day = null)) }) {
                    change(milestone.copy(day = it))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextInput("New milestone", newMilestone, Modifier.weight(1f)) { newMilestone = it }
                ActionIcon(R.drawable.ic_add, "Add milestone") {
                    draft = withNewMilestone()
                    newMilestone = ""
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Button(
                onClick = { onSave(withNewMilestone()) },
                enabled = draft.title.isNotBlank() && draft.milestones.all { it.title.isNotBlank() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }
    }
}

/** Names the goals an item supports. Shows nothing when there are none. */
@Composable
fun GoalNames(goals: List<Goal>) {
    if (goals.isEmpty()) return
    Text(
        "Supports: ${goals.joinToString { it.title }}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.secondary,
    )
}
