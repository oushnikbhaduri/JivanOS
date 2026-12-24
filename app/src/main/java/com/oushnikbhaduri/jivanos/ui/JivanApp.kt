package com.oushnikbhaduri.jivanos.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.oushnikbhaduri.jivanos.AppContainer
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.backup.AutoBackup
import com.oushnikbhaduri.jivanos.domain.AgendaItem
import com.oushnikbhaduri.jivanos.domain.AgendaKind
import com.oushnikbhaduri.jivanos.domain.LinkType
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.domain.SummarySource
import com.oushnikbhaduri.jivanos.domain.focusedOnTask
import com.oushnikbhaduri.jivanos.domain.linkedTo
import com.oushnikbhaduri.jivanos.reminders.FocusAlarms
import com.oushnikbhaduri.jivanos.ui.backup.BackupScreen
import com.oushnikbhaduri.jivanos.ui.backup.BackupViewModel
import com.oushnikbhaduri.jivanos.ui.calendar.CalendarScreen
import com.oushnikbhaduri.jivanos.ui.calendar.CalendarViewModel
import com.oushnikbhaduri.jivanos.ui.calendar.PlanEditorScreen
import com.oushnikbhaduri.jivanos.ui.calendar.PlanEditorViewModel
import com.oushnikbhaduri.jivanos.ui.calendar.PlanTarget
import com.oushnikbhaduri.jivanos.ui.calendar.ReminderSettingsScreen
import com.oushnikbhaduri.jivanos.ui.focus.FocusScreen
import com.oushnikbhaduri.jivanos.ui.focus.FocusViewModel
import com.oushnikbhaduri.jivanos.ui.goals.GoalEditorScreen
import com.oushnikbhaduri.jivanos.ui.goals.GoalNames
import com.oushnikbhaduri.jivanos.ui.goals.GoalScreen
import com.oushnikbhaduri.jivanos.ui.goals.GoalSources
import com.oushnikbhaduri.jivanos.ui.goals.GoalsScreen
import com.oushnikbhaduri.jivanos.ui.goals.GoalsViewModel
import com.oushnikbhaduri.jivanos.ui.habits.HabitDetailScreen
import com.oushnikbhaduri.jivanos.ui.habits.HabitEditorScreen
import com.oushnikbhaduri.jivanos.ui.habits.HabitEditorViewModel
import com.oushnikbhaduri.jivanos.ui.habits.HabitsScreen
import com.oushnikbhaduri.jivanos.ui.habits.HabitsViewModel
import com.oushnikbhaduri.jivanos.ui.planning.PlanningScreen
import com.oushnikbhaduri.jivanos.ui.planning.PlanningViewModel
import com.oushnikbhaduri.jivanos.ui.projects.ProjectEditorScreen
import com.oushnikbhaduri.jivanos.ui.projects.ProjectScreen
import com.oushnikbhaduri.jivanos.ui.projects.ProjectsScreen
import com.oushnikbhaduri.jivanos.ui.projects.ProjectsViewModel
import com.oushnikbhaduri.jivanos.ui.reflection.DayScreen
import com.oushnikbhaduri.jivanos.ui.reflection.DayViewModel
import com.oushnikbhaduri.jivanos.ui.reflection.EntryScreen
import com.oushnikbhaduri.jivanos.ui.reflection.EntryViewModel
import com.oushnikbhaduri.jivanos.ui.reflection.InsightsScreen
import com.oushnikbhaduri.jivanos.ui.reflection.JournalScreen
import com.oushnikbhaduri.jivanos.ui.reflection.ReflectionViewModel
import com.oushnikbhaduri.jivanos.ui.tasks.HomeScreen
import com.oushnikbhaduri.jivanos.ui.tasks.KaryaScreen
import com.oushnikbhaduri.jivanos.ui.tasks.QuickCaptureSheet
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorScreen
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorViewModel
import com.oushnikbhaduri.jivanos.ui.tasks.TasksViewModel
import com.oushnikbhaduri.jivanos.ui.theme.Ivory
import com.oushnikbhaduri.jivanos.ui.theme.Maroon
import com.oushnikbhaduri.jivanos.ui.updates.UpdateDialog
import com.oushnikbhaduri.jivanos.ui.updates.UpdatePanel
import com.oushnikbhaduri.jivanos.ui.updates.openInstallSettings
import com.oushnikbhaduri.jivanos.ui.usage.BlockingScreen
import com.oushnikbhaduri.jivanos.ui.usage.BlockingViewModel
import com.oushnikbhaduri.jivanos.ui.usage.UsageScreen
import com.oushnikbhaduri.jivanos.ui.usage.UsageViewModel
import com.oushnikbhaduri.jivanos.usage.BlockingService
import com.oushnikbhaduri.jivanos.usage.UsageAlarms
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private enum class Tab(val route: String, val label: String, val icon: Int) {
    HOME("home", "Home", R.drawable.ic_home),
    KARYA("karya", "Karya", R.drawable.ic_karya),
    CALENDAR("calendar", "Calendar", R.drawable.ic_calendar),
    HABITS("habits", "Habits", R.drawable.ic_habits),
    INSIGHTS("insights", "Insights", R.drawable.ic_insights),
}

/** Asks the app to open what a tapped notification is about. [target] can be any text. */
data class OpenRequest(val target: String, val id: String)

@Composable
fun JivanApp(container: AppContainer, openRequest: MutableStateFlow<OpenRequest?>) {
    val navigation = rememberNavController()
    val route = navigation.currentBackStackEntryAsState().value?.destination?.route
    val tasksViewModel = viewModel { TasksViewModel(container.tasks, container.messenger) }
    val tasks by tasksViewModel.state.collectAsStateWithLifecycle()
    val calendarViewModel = viewModel { CalendarViewModel(container.calendar, container.tasks, container.messenger) }
    val calendar by calendarViewModel.state.collectAsStateWithLifecycle()
    val habitsViewModel = viewModel { HabitsViewModel(container.habits, container.messenger) }
    val habits by habitsViewModel.state.collectAsStateWithLifecycle()
    val focusViewModel = viewModel { FocusViewModel(container.focus, container.messenger) }
    val focus by focusViewModel.state.collectAsStateWithLifecycle()
    val reflectionViewModel = viewModel {
        ReflectionViewModel(container.reflections, container.calendar, container.messenger)
    }
    val reflection by reflectionViewModel.state.collectAsStateWithLifecycle()
    val goalsViewModel = viewModel { GoalsViewModel(container.goals, container.messenger) }
    val goals by goalsViewModel.goals.collectAsStateWithLifecycle()
    val projectsViewModel = viewModel { ProjectsViewModel(container.projects, container.messenger) }
    val projects by projectsViewModel.projects.collectAsStateWithLifecycle()
    var calendarDay by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var capturing by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(container.messenger) {
        container.messenger.messages.collectLatest { message ->
            val result = snackbar.showSnackbar(
                message = message.text,
                actionLabel = message.undo?.let { "Undo" },
                duration = if (message.undo == null) SnackbarDuration.Short else SnackbarDuration.Long,
            )
            // Launched separately, so a newer message cannot cancel an undo in progress.
            if (result == SnackbarResult.ActionPerformed) scope.launch { message.undo?.invoke() }
        }
    }

    val update by container.updater.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(container.updater) {
        container.updater.checkQuietly()
        onPauseOrDispose {}
    }
    // Only here, so an update never interrupts writing.
    if (update.shows && (route == Tab.HOME.route || route == "backup")) {
        val context = LocalContext.current
        UpdateDialog(
            update, container.updater::update, container.updater::postpone, container.updater::cancel,
            onAllow = { openInstallSettings(context) },
        )
    }

    val openTask = { id: String -> navigation.navigate("task/$id") { launchSingleTop = true } }

    fun openPlan(kind: String, id: String, day: LocalDate? = null) =
        navigation.navigate("plan/$kind/$id/${day ?: "none"}") { launchSingleTop = true }
    fun openHabit(id: String) = navigation.navigate("habit/$id") { launchSingleTop = true }
    fun openFocus(taskId: String = "none") = navigation.navigate("focus/$taskId") { launchSingleTop = true }
    fun open(route: String) = navigation.navigate(route) { launchSingleTop = true }
    val openItem = { item: AgendaItem ->
        when (item.kind) {
            AgendaKind.EVENT -> openPlan("event", item.id, item.occurrenceDay)
            AgendaKind.BLOCK -> openPlan("block", item.id)
            AgendaKind.DEADLINE -> openTask(item.id)
        }
    }
    val sources = GoalSources(tasks.tasks, projects, habits.habits, focus.sessions, focus.now)
    val askForNotifications = rememberNotificationRequest(container)

    val request by openRequest.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        val target = request ?: return@LaunchedEffect
        openRequest.value = null
        when (target.target) {
            ReminderOwner.EVENT.name -> openPlan("event", target.id)
            ReminderOwner.BLOCK.name -> openPlan("block", target.id)
            ReminderOwner.TASK.name -> openTask(target.id)
            ReminderOwner.HABIT.name -> openHabit(target.id)
            ReminderOwner.REFLECTION.name -> open("day/${LocalDate.now()}")
            FocusAlarms.TARGET -> openFocus()
            UsageAlarms.TARGET -> open("usage")
            AutoBackup.TARGET -> open("backup")
            BlockingService.TARGET -> open("blocking")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (Tab.entries.any { it.route == route }) {
                TabBar(route) { tab ->
                    navigation.navigate(tab.route) {
                        popUpTo(navigation.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
        floatingActionButton = {
            when (route) {
                Tab.HOME.route, Tab.KARYA.route -> AddButton("New task") { capturing = true }
                Tab.CALENDAR.route -> AddButton("New event") { openPlan("new-event", calendarDay.toString()) }
                Tab.HABITS.route -> AddButton("New habit") {
                    navigation.navigate("habit-editor/new") { launchSingleTop = true }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navigation,
            startDestination = Tab.HOME.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding).imePadding(),
        ) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    state = tasks,
                    calendar = calendar,
                    intention = reflection.reflections.find { it.day == tasks.today }?.intention,
                    onOpenReflection = { open("day/${tasks.today}") },
                    focus = focus,
                    onOpenFocus = { openFocus() },
                    habits = habits.habits,
                    onHabitDone = { habit, done -> habitsViewModel.setDone(habit, tasks.today, done) },
                    onOpenHabit = { openHabit(it.id) },
                    onOpenItem = openItem,
                    onDefer = tasksViewModel::defer,
                    onDoneChange = tasksViewModel::setDone,
                    onOpenTask = { openTask(it.id) },
                    onOpenGoals = { open("goals") },
                    onOpenData = { navigation.navigate("backup") { launchSingleTop = true } },
                )
            }
            composable(Tab.KARYA.route) {
                KaryaScreen(tasks, tasksViewModel::setDone, { openTask(it.id) }, tasksViewModel::defer) { open("projects") }
            }
            composable("focus/{taskId}") { entry ->
                FocusScreen(
                    state = focus,
                    today = tasks.today,
                    tasks = tasks.tasks,
                    projects = projects,
                    initialTaskId = entry.arguments?.getString("taskId")?.takeIf { it != "none" },
                    actions = focusViewModel,
                    onStarted = askForNotifications,
                    onClose = { navigation.popBackStack("focus/{taskId}", inclusive = true) },
                )
            }
            composable("goals") {
                GoalsScreen(
                    goals, sources, tasks.today,
                    onOpen = { open("goal/${it.id}") },
                    onNew = { open("goal-editor/new") },
                    onClose = { navigation.popBackStack("goals", inclusive = true) },
                )
            }
            composable("goal/{goalId}") { entry ->
                val goal = goals.find { it.id == entry.arguments?.getString("goalId") }
                val close: () -> Unit = { navigation.popBackStack("goal/{goalId}", inclusive = true) }
                if (goal != null) {
                    GoalScreen(
                        goal, sources, tasks.today, goalsViewModel,
                        onEdit = { open("goal-editor/${goal.id}") },
                        onDelete = {
                            goalsViewModel.delete(goal)
                            close()
                        },
                        onOpenTask = openTask,
                        onOpenProject = { open("project/$it") },
                        onOpenHabit = ::openHabit,
                        onClose = close,
                    )
                }
            }
            composable("goal-editor/{goalId}") { entry ->
                val goal = goals.find { it.id == entry.arguments?.getString("goalId") }
                val close: () -> Unit = { navigation.popBackStack("goal-editor/{goalId}", inclusive = true) }
                GoalEditorScreen(goal, tasks.today, { goalsViewModel.save(it, close) }, close)
            }
            composable("projects") {
                ProjectsScreen(
                    projects, tasks.tasks, tasks.today,
                    onOpen = { open("project/${it.id}") },
                    onNew = { open("project-editor/new") },
                    onClose = { navigation.popBackStack("projects", inclusive = true) },
                )
            }
            composable("project/{projectId}") { entry ->
                val project = projects.find { it.id == entry.arguments?.getString("projectId") }
                val close: () -> Unit = { navigation.popBackStack("project/{projectId}", inclusive = true) }
                if (project != null) {
                    ProjectScreen(
                        project, tasks.tasks, tasks.today,
                        onEdit = { open("project-editor/${project.id}") },
                        onArchive = { projectsViewModel.setArchived(project, it) },
                        onDelete = {
                            projectsViewModel.delete(project)
                            close()
                        },
                        onAddTask = { title -> tasksViewModel.capture(title, null, project.id) {} },
                        onDone = tasksViewModel::setDone,
                        onOpenTask = { openTask(it.id) },
                        onClose = close,
                        details = { GoalNames(goals.linkedTo(LinkType.PROJECT, project.id)) },
                    )
                }
            }
            composable("project-editor/{projectId}") { entry ->
                val project = projects.find { it.id == entry.arguments?.getString("projectId") }
                val close: () -> Unit = { navigation.popBackStack("project-editor/{projectId}", inclusive = true) }
                ProjectEditorScreen(project, tasks.today, { projectsViewModel.save(it, close) }, close)
            }
            composable(Tab.CALENDAR.route) {
                CalendarScreen(
                    calendar, calendarDay, { calendarDay = it }, openItem, calendarViewModel::moveBlock,
                    onOpenPlanning = { open("planning") },
                    onOpenReminders = { open("reminders") },
                )
            }
            composable("planning") {
                val planning = viewModel {
                    PlanningViewModel(container.planning, container.calendar, container.messenger)
                }
                val state by planning.state.collectAsStateWithLifecycle()
                PlanningScreen(state, calendar.agenda, calendarDay, tasks.today, planning) {
                    navigation.popBackStack("planning", inclusive = true)
                }
            }
            composable("reminders") {
                var allowed by remember { mutableStateOf(container.notifier.allowed()) }
                LifecycleResumeEffect(Unit) {
                    allowed = container.notifier.allowed()
                    onPauseOrDispose {}
                }
                ReminderSettingsScreen(
                    allowed = allowed,
                    onTest = {
                        container.scope.launch { container.reminders.testInOneMinute() }
                        container.messenger.show("Test set. Lock your phone and wait a minute.")
                    },
                    onClose = { navigation.popBackStack("reminders", inclusive = true) },
                )
            }
            composable("plan/{kind}/{id}/{day}") { entry ->
                val arguments = entry.arguments
                val target = planTarget(
                    arguments?.getString("kind"),
                    arguments?.getString("id").orEmpty(),
                    arguments?.getString("day"),
                )
                val editor = viewModel {
                    PlanEditorViewModel(
                        target, container.calendar, container.tasks, container.planning, container.messenger,
                        createSavedStateHandle(),
                    )
                }
                val state by editor.state.collectAsStateWithLifecycle()
                val close: () -> Unit = { navigation.popBackStack("plan/{kind}/{id}/{day}", inclusive = true) }
                PlanEditorScreen(
                    state = state,
                    today = tasks.today,
                    onEdit = editor::edit,
                    onReminderAdded = askForNotifications,
                    onSave = { anyway -> editor.save(anyway, close) },
                    onDismissConflicts = editor::dismissConflicts,
                    onAnswer = { editor.answer(it, close) },
                    onDismissQuestion = editor::dismissQuestion,
                    onDelete = { editor.delete(close) },
                    onClose = close,
                )
            }
            composable(Tab.HABITS.route) {
                HabitsScreen(
                    state = habits,
                    today = tasks.today,
                    onDone = { habit, done -> habitsViewModel.setDone(habit, tasks.today, done) },
                    onOpen = { openHabit(it.id) },
                )
            }
            composable("habit/{habitId}") { entry ->
                val habitId = entry.arguments?.getString("habitId")
                val close: () -> Unit = { navigation.popBackStack("habit/{habitId}", inclusive = true) }
                val habit = habits.habits.find { it.id == habitId }
                LaunchedEffect(habit == null && habits.loaded) { if (habit == null && habits.loaded) close() }
                if (habit != null) {
                    HabitDetailScreen(
                        habit = habit,
                        today = tasks.today,
                        onRecord = { day, record -> habitsViewModel.record(habit, day, record) },
                        onEdit = { navigation.navigate("habit-editor/${habit.id}") { launchSingleTop = true } },
                        onMoveUp = { habitsViewModel.moveUp(habit) },
                        onArchive = { habitsViewModel.setArchived(habit, it) },
                        onDelete = { habitsViewModel.delete(habit) },
                        onClose = close,
                        goals = goals.linkedTo(LinkType.HABIT, habit.id),
                    )
                }
            }
            composable("habit-editor/{habitId}") { entry ->
                val habitId = entry.arguments?.getString("habitId")?.takeIf { it != "new" }
                val editor = viewModel {
                    HabitEditorViewModel(
                        habitId, container.habits, container.calendar, container.messenger, createSavedStateHandle(),
                    )
                }
                val state by editor.state.collectAsStateWithLifecycle()
                val close: () -> Unit = { navigation.popBackStack("habit-editor/{habitId}", inclusive = true) }
                HabitEditorScreen(
                    state = state,
                    routines = habits.habits.mapNotNull { it.routine }.distinct(),
                    onEdit = editor::edit,
                    onReminderAdded = askForNotifications,
                    onSave = { editor.save(close) },
                    onClose = close,
                )
            }
            composable(Tab.INSIGHTS.route) {
                val blocks by remember { container.calendar.observeBlocks() }.collectAsStateWithLifecycle(emptyList())
                val used by remember { container.usage.observeUsage() }.collectAsStateWithLifecycle(emptyList())
                InsightsScreen(
                    today = tasks.today,
                    now = focus.now,
                    source = remember(tasks, habits, focus.sessions, blocks, used, reflection) {
                        SummarySource(
                            tasks.tasks, tasks.occurrences, habits.habits, focus.sessions, blocks, used,
                            reflection.reflections,
                        )
                    },
                    onOpenDay = { open("day/${tasks.today}") },
                    onOpenJournal = { open("journal") },
                    onOpenUsage = { open("usage") },
                    onOpenLine = { if (it.type == LinkType.HABIT) openHabit(it.itemId) else openTask(it.itemId) },
                )
            }
            composable("day/{day}") { entry ->
                val day = LocalDate.parse(entry.arguments?.getString("day") ?: tasks.today.toString())
                val editor = viewModel { DayViewModel(day, container.reflections, container.scope) }
                val draft by editor.draft.collectAsStateWithLifecycle()
                val reminders by reflectionViewModel.reminders.collectAsStateWithLifecycle()
                val close: () -> Unit = { navigation.popBackStack("day/{day}", inclusive = true) }
                DayScreen(
                    draft, tasks.today, reminders, editor::edit,
                    onOpenDay = {
                        close()
                        open("day/$it")
                    },
                    onSetReminder = { which, time ->
                        reflectionViewModel.setReminder(which, time)
                        if (time != null) askForNotifications()
                    },
                    onClose = close,
                )
            }
            composable("journal") {
                JournalScreen(
                    reflection.entries, tasks.today,
                    onOpen = { open("entry/${it.id}") },
                    onNew = { open("entry/${UUID.randomUUID()}") },
                    onClose = { navigation.popBackStack("journal", inclusive = true) },
                )
            }
            composable("entry/{entryId}") { entry ->
                val entryId = entry.arguments?.getString("entryId").orEmpty()
                val editor = viewModel { EntryViewModel(entryId, tasks.today, container.reflections, container.scope) }
                val draft by editor.draft.collectAsStateWithLifecycle()
                val close: () -> Unit = { navigation.popBackStack("entry/{entryId}", inclusive = true) }
                EntryScreen(
                    draft, tasks.today, editor::edit,
                    onDelete = {
                        reflectionViewModel.deleteEntry(entryId)
                        close()
                    },
                    onClose = close,
                )
            }
            composable("blocking") {
                val context = LocalContext.current.applicationContext
                val blocking = viewModel {
                    BlockingViewModel(context, container.blocker, container.blocks, container.usage)
                }
                val state by blocking.state.collectAsStateWithLifecycle()
                BlockingScreen(state, blocking, onOpenUsage = { open("usage") }) {
                    navigation.popBackStack("blocking", inclusive = true)
                }
            }
            composable("usage") {
                val usageViewModel = viewModel { UsageViewModel(container.usage, container.messenger) }
                val usage by usageViewModel.state.collectAsStateWithLifecycle()
                UsageScreen(
                    state = usage,
                    today = tasks.today,
                    onRefresh = usageViewModel::refresh,
                    onSetLimit = usageViewModel::setLimit,
                    onLimitSaved = askForNotifications,
                    onOpenBlocking = { open("blocking") },
                    onClose = { navigation.popBackStack("usage", inclusive = true) },
                )
            }
            composable("task/{taskId}") { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val editor = viewModel {
                    TaskEditorViewModel(
                        taskId, container.tasks, container.calendar, container.messenger, createSavedStateHandle(),
                    )
                }
                val occurrences by editor.occurrences.collectAsStateWithLifecycle()
                val dateChanges by editor.dateChanges.collectAsStateWithLifecycle()
                val state by editor.state.collectAsStateWithLifecycle()
                val close: () -> Unit = { navigation.popBackStack("task/{taskId}", inclusive = true) }
                TaskEditorScreen(
                    state = state,
                    today = tasks.today,
                    categories = tasks.tasks.mapNotNull { it.category }.distinct().sorted(),
                    dateChanges = dateChanges,
                    occurrences = occurrences,
                    projects = projects,
                    tasks = tasks.tasks,
                    goals = goals.linkedTo(LinkType.TASK, taskId),
                    focusedMillis = focus.sessions.focusedOnTask(taskId, focus.now),
                    onFocus = { openFocus(taskId) },
                    onSkip = { editor.skipOccurrence(close) },
                    onSeparate = { editor.separateOccurrence(close) },
                    plannedTime = calendar.agenda.plannedTime.filter { it.taskId == taskId },
                    onPlanTime = { openPlan("new-block", taskId) },
                    onOpenBlock = { openPlan("block", it) },
                    onReminderAdded = askForNotifications,
                    onEdit = editor::edit,
                    onSave = { editor.save(close) },
                    onArchive = { editor.setArchived(it, close) },
                    onDelete = { editor.delete(close) },
                    onClose = close,
                )
            }
            composable("backup") {
                val files = LocalContext.current.applicationContext.contentResolver
                val backup = viewModel {
                    BackupViewModel(
                        container.backups, container.messenger, files, container.vault, container.autoBackup,
                        container::eraseEverything,
                    )
                }
                val state by backup.state.collectAsStateWithLifecycle()
                val auto by backup.autoState.collectAsStateWithLifecycle()
                BackupScreen(
                    state, auto, tasks.today, backup,
                    updates = { UpdatePanel(update, container.updater::setAutomatic) { container.updater.check() } },
                ) { navigation.popBackStack("backup", inclusive = true) }
            }
        }
    }

    if (capturing) {
        QuickCaptureSheet(
            today = tasks.today,
            onAdd = { title, due -> tasksViewModel.capture(title, due) {} },
            onAddDetails = { title, due ->
                tasksViewModel.capture(title, due) { task ->
                    capturing = false
                    openTask(task.id)
                }
            },
            onDismiss = { capturing = false },
        )
    }
}

private fun planTarget(kind: String?, id: String, day: String?): PlanTarget = when (kind) {
    "new-event" -> PlanTarget.NewEvent(LocalDate.parse(id))
    "new-block" -> PlanTarget.NewBlock(id)
    "block" -> PlanTarget.Block(id)
    else -> PlanTarget.Event(id, day?.takeIf { it != "none" }?.let(LocalDate::parse))
}

/** Asks for permission only when the first reminder is added, and explains why if it is refused. */
@Composable
private fun rememberNotificationRequest(container: AppContainer): () -> Unit {
    fun explain() = container.messenger.show("The reminder is saved, but notifications are off. See Calendar, then the bell.")
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) explain()
    }
    return {
        if (!container.notifier.allowed()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                explain()
            }
        }
    }
}

@Composable
private fun AddButton(text: String, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        // The button hides its text from screen readers, so the icon carries the name.
        icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = text) },
        text = { Text(text) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}

@Composable
private fun TabBar(route: String?, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = Maroon) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab.route == route,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { TabLabel(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Maroon,
                    indicatorColor = Ivory,
                    selectedTextColor = Ivory,
                    unselectedIconColor = Ivory,
                    unselectedTextColor = Ivory,
                ),
            )
        }
    }
}

/** Five names share one row, so they keep one size and every name stays whole. */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1f)),
    ) { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}
