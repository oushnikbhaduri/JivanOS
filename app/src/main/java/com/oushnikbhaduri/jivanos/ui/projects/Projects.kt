package com.oushnikbhaduri.jivanos.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.data.ProjectRepository
import com.oushnikbhaduri.jivanos.domain.Project
import com.oushnikbhaduri.jivanos.domain.ProjectStatus
import com.oushnikbhaduri.jivanos.domain.Task
import com.oushnikbhaduri.jivanos.domain.formatDay
import com.oushnikbhaduri.jivanos.domain.progressText
import com.oushnikbhaduri.jivanos.ui.ActionIcon
import com.oushnikbhaduri.jivanos.ui.ChoiceChip
import com.oushnikbhaduri.jivanos.ui.DateField
import com.oushnikbhaduri.jivanos.ui.DiscardDialog
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.EmptyNote
import com.oushnikbhaduri.jivanos.ui.GrowBar
import com.oushnikbhaduri.jivanos.ui.JivanCard
import com.oushnikbhaduri.jivanos.ui.Messenger
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.TaskCard
import com.oushnikbhaduri.jivanos.ui.TextInput
import com.oushnikbhaduri.jivanos.ui.opensPage
import com.oushnikbhaduri.jivanos.ui.theme.Area
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectsViewModel(private val repository: ProjectRepository, private val messenger: Messenger) : ViewModel() {
    val projects = repository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(project: Project, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.save(project)
            messenger.show("Project saved")
            onSaved()
        }
    }

    fun setArchived(project: Project, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(project.id, archived)
            messenger.show(if (archived) "Project archived. Its tasks stay." else "Project is active again") {
                repository.setArchived(project.id, !archived)
            }
        }
    }

    fun delete(project: Project) {
        viewModelScope.launch {
            repository.setDeleted(project.id, true)
            messenger.show("Project deleted. Its tasks stay.") { repository.setDeleted(project.id, false) }
        }
    }
}

private fun Project.subtitle(tasks: List<Task>, today: LocalDate) = listOfNotNull(
    progressText(tasks), status.label, dueDate?.let { "Due ${formatDay(it, today)}" },
).joinToString(" · ")

@Composable
fun ProjectsScreen(
    projects: List<Project>,
    tasks: List<Task>,
    today: LocalDate,
    onOpen: (Project) -> Unit,
    onNew: () -> Unit,
    onClose: () -> Unit,
) {
    var archived by rememberSaveable { mutableStateOf(false) }
    val shown = projects.filter { (it.archivedAt != null) == archived }.sortedBy { it.status }
    Column {
        EditorHeader("Projects", onClose) { ActionIcon(R.drawable.ic_add, "New project", onNew) }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Current", !archived) { archived = false }
                ChoiceChip("Archive", archived) { archived = true }
            }
            if (shown.isEmpty()) {
                if (archived) EmptyNote("Archive is empty", "Archived projects are kept here.")
                else EmptyNote("No projects yet", "Group tasks that lead to one result, such as a semester paper.")
            }
            shown.forEach { project ->
                val colors = LocalLook.current.area(Area.of(project.name))
                val own = tasks.filter { it.projectId == project.id }
                JivanCard(Modifier.opensPage("project-${project.id}").fillMaxWidth(), { onOpen(project) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(project.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            project.subtitle(tasks, today),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (own.isNotEmpty()) GrowBar(own.count { it.isDone }.toFloat() / own.size, colors.ink, colors.soft)
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectScreen(
    project: Project,
    tasks: List<Task>,
    today: LocalDate,
    onEdit: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onAddTask: (String) -> Unit,
    onDone: (Task, Boolean) -> Unit,
    onOpenTask: (Task) -> Unit,
    onClose: () -> Unit,
    details: @Composable () -> Unit = {},
) {
    var title by rememberSaveable { mutableStateOf("") }
    Column(Modifier.opensPage("project-${project.id}").fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EditorHeader(project.name, onClose) {
            val archived = project.archivedAt != null
            ActionIcon(R.drawable.ic_edit, "Edit project", onEdit)
            ActionIcon(R.drawable.ic_archive, if (archived) "Move out of archive" else "Archive") { onArchive(!archived) }
            ActionIcon(R.drawable.ic_delete, "Delete", onDelete)
        }
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(project.subtitle(tasks, today), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (project.description.isNotEmpty()) Text(project.description)
            details()
            SectionLabel("Tasks")
            TextInput("Add a task", title) { title = it }
            OutlinedButton(
                onClick = {
                    onAddTask(title)
                    title = ""
                },
                enabled = title.isNotBlank(),
            ) { Text("Add to project") }
            tasks.filter { it.projectId == project.id && it.archivedAt == null }
                .sortedWith(compareBy<Task> { it.isDone }.thenBy { it.dueDate ?: LocalDate.MAX }.thenBy { it.createdAt })
                .forEach { task -> TaskCard(task, today, { onDone(task, it) }, { onOpenTask(task) }) }
        }
    }
}

@Composable
fun ProjectEditorScreen(project: Project?, today: LocalDate, onSave: (Project) -> Unit, onClose: () -> Unit) {
    val original = remember { project ?: Project(UUID.randomUUID().toString(), "") }
    var name by rememberSaveable { mutableStateOf(original.name) }
    var description by rememberSaveable { mutableStateOf(original.description) }
    var status by rememberSaveable { mutableStateOf(original.status) }
    var start by rememberSaveable { mutableStateOf(original.startDate) }
    var due by rememberSaveable { mutableStateOf(original.dueDate) }
    val edited = original.copy(name = name, description = description, status = status, startDate = start, dueDate = due)
    var askToDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (edited != original) askToDiscard = true else onClose() }
    BackHandler(enabled = edited != original) { askToDiscard = true }
    if (askToDiscard) DiscardDialog(onClose) { askToDiscard = false }
    val badDates = start?.let { from -> due?.let { from > it } } == true

    Column(Modifier.fillMaxSize()) {
        EditorHeader(if (project == null) "New project" else "Edit project", leave)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextInput("Name", name) { name = it }
            TextInput("Description", description, singleLine = false) { description = it }
            SectionLabel("Status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProjectStatus.entries.forEach { ChoiceChip(it.label, it == status) { status = it } }
            }
            SectionLabel("Dates")
            DateField("Start", start, today, onClear = { start = null }) { start = it }
            DateField("Due", due, today, onClear = { due = null }) { due = it }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (badDates) Text("The start date is after the due date.", color = MaterialTheme.colorScheme.error)
            Button(
                onClick = { onSave(edited) },
                enabled = name.isNotBlank() && !badDates,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
        }
    }
}
