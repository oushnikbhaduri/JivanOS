package com.oushnikbhaduri.jivanos.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.oushnikbhaduri.jivanos.AppContainer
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
import com.oushnikbhaduri.jivanos.ui.sleep.NightScreen
import com.oushnikbhaduri.jivanos.ui.sleep.SleepScreen
import com.oushnikbhaduri.jivanos.ui.sleep.SleepViewModel
import com.oushnikbhaduri.jivanos.ui.tasks.HomeScreen
import com.oushnikbhaduri.jivanos.ui.tasks.KaryaScreen
import com.oushnikbhaduri.jivanos.ui.tasks.QuickCaptureSheet
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorScreen
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorViewModel
import com.oushnikbhaduri.jivanos.ui.tasks.TasksViewModel
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.updates.UpdateDialog
import com.oushnikbhaduri.jivanos.ui.updates.UpdatePanel
import com.oushnikbhaduri.jivanos.ui.updates.openInstallSettings
import com.oushnikbhaduri.jivanos.ui.usage.BlockingScreen
import com.oushnikbhaduri.jivanos.ui.usage.BlockingViewModel
import com.oushnikbhaduri.jivanos.ui.usage.UsageScreen
import com.oushnikbhaduri.jivanos.ui.usage.UsageViewModel
import com.oushnikbhaduri.jivanos.ui.you.AppearanceScreen
import com.oushnikbhaduri.jivanos.ui.you.ProfileFigures
import com.oushnikbhaduri.jivanos.ui.you.ProfileScreen
import com.oushnikbhaduri.jivanos.ui.you.SettingsScreen
import com.oushnikbhaduri.jivanos.usage.BlockingService
import com.oushnikbhaduri.jivanos.usage.UsageAlarms
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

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
    val sleepViewModel = viewModel {
        SleepViewModel(container.nights, container.usage, container.sleep, container.calendar, container.messenger)
    }
    val sleep by sleepViewModel.state.collectAsStateWithLifecycle()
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
    if (update.shows && (route == Tab.HOME.route || route == "updates")) {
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
            ReminderOwner.SLEEP.name -> open(MenuItem.SLEEP.route)
            FocusAlarms.TARGET -> openFocus()
            UsageAlarms.TARGET -> open("usage")
            AutoBackup.TARGET -> open("backup")
            BlockingService.TARGET -> open("blocking")
        }
    }

    val density = LocalDensity.current.density
    val name by remember { container.profile.name }.collectAsStateWithLifecycle("")
    val menu = rememberDrawerState(DrawerValue.Closed)
    val less = LocalLessMotion.current
    val tab = Tab.entries.find { it.route == route }
    fun openMenu() {
        scope.launch { if (less) menu.snapTo(DrawerValue.Open) else menu.open() }
    }

    BackHandler(menu.isOpen) { scope.launch { menu.close() } }
    val focusing = route == "focus/{taskId}" && (focus.active != null || focus.onBreak != null)
    BarIcons(light = LocalLook.current.dark || menu.targetValue == DrawerValue.Open || focusing)

    ModalNavigationDrawer(
        drawerState = menu,
        gesturesEnabled = tab != null || menu.isOpen,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerShape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
                windowInsets = WindowInsets(0),
                modifier = Modifier.width(320.dp).padding(end = 24.dp),
            ) {
                // Left out while closed, so a screen reader never finds a hidden menu.
                val shown by remember { derivedStateOf { menu.isOpen || menu.isAnimationRunning || menu.currentOffset > -290 * density } }
                if (shown) {
                    SideMenu(name) { target ->
                        scope.launch { if (less) menu.snapTo(DrawerValue.Closed) else menu.close() }
                        open(if (target == MenuItem.REFLECTION.route) "day/${tasks.today}" else target)
                    }
                }
            }
        },
    ) {
        Backdrop {
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalSharing provides this, LocalOpenMenu provides ::openMenu) {
                    NavHost(
                        navController = navigation,
                        startDestination = Tab.HOME.route,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = { if (less) EnterTransition.None else pageEnter() },
                        exitTransition = { if (less) ExitTransition.None else fadeOut(tween(Motion.QUICK)) },
                        popEnterTransition = { if (less) EnterTransition.None else fadeIn(tween(Motion.NORMAL)) },
                        popExitTransition = { if (less) ExitTransition.None else pageLeave() },
                    ) {
            page(Tab.HOME.route) {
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
                    name = name,
                    projects = projects,
                    onOpenProject = { open("project/${it.id}") },
                    sleep = sleep,
                    onOpenSleep = { open(MenuItem.SLEEP.route) },
                    onOpenInsights = { open(MenuItem.INSIGHTS.route) },
                )
            }
            page(Tab.KARYA.route) {
                KaryaScreen(
                    tasks, tasksViewModel::setDone, { openTask(it.id) }, tasksViewModel::defer, tasksViewModel::move,
                    onOpenProjects = { open("projects") },
                )
            }
            page("focus/{taskId}", wide = true) { entry ->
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
            page("goals") {
                GoalsScreen(
                    goals, sources, tasks.today,
                    onOpen = { open("goal/${it.id}") },
                    onNew = { open("goal-editor/new") },
                    onClose = { navigation.popBackStack("goals", inclusive = true) },
                )
            }
            page("goal/{goalId}") { entry ->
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
            page("goal-editor/{goalId}") { entry ->
                val goal = goals.find { it.id == entry.arguments?.getString("goalId") }
                val close: () -> Unit = { navigation.popBackStack("goal-editor/{goalId}", inclusive = true) }
                GoalEditorScreen(goal, tasks.today, { goalsViewModel.save(it, close) }, close)
            }
            page("projects") {
                ProjectsScreen(
                    projects, tasks.tasks, tasks.today,
                    onOpen = { open("project/${it.id}") },
                    onNew = { open("project-editor/new") },
                    onClose = { navigation.popBackStack("projects", inclusive = true) },
                )
            }
            page("project/{projectId}") { entry ->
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
            page("project-editor/{projectId}") { entry ->
                val project = projects.find { it.id == entry.arguments?.getString("projectId") }
                val close: () -> Unit = { navigation.popBackStack("project-editor/{projectId}", inclusive = true) }
                ProjectEditorScreen(project, tasks.today, { projectsViewModel.save(it, close) }, close)
            }
            page(Tab.CALENDAR.route) {
                CalendarScreen(
                    calendar, calendarDay, { calendarDay = it }, openItem, calendarViewModel::moveBlock,
                    onOpenPlanning = { open("planning") },
                    onOpenReminders = { open("reminders") },
                )
            }
            page("planning") {
                val planning = viewModel {
                    PlanningViewModel(container.planning, container.calendar, container.messenger)
                }
                val state by planning.state.collectAsStateWithLifecycle()
                PlanningScreen(state, calendar.agenda, calendarDay, tasks.today, planning) {
                    navigation.popBackStack("planning", inclusive = true)
                }
            }
            page("reminders") {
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
            page("plan/{kind}/{id}/{day}") { entry ->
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
            page(Tab.HABITS.route) {
                HabitsScreen(
                    state = habits,
                    today = tasks.today,
                    onDone = { habit, done -> habitsViewModel.setDone(habit, tasks.today, done) },
                    onOpen = { openHabit(it.id) },
                )
            }
            page("habit/{habitId}") { entry ->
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
            page("habit-editor/{habitId}") { entry ->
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
            page(MenuItem.INSIGHTS.route) {
                val blocks by remember { container.calendar.observeBlocks() }.collectAsStateWithLifecycle(emptyList())
                val used by remember { container.usage.observeUsage() }.collectAsStateWithLifecycle(emptyList())
                InsightsScreen(
                    today = tasks.today,
                    now = focus.now,
                    source = remember(tasks, habits, focus.sessions, blocks, used, reflection, sleep.nights) {
                        SummarySource(
                            tasks.tasks, tasks.occurrences, habits.habits, focus.sessions, blocks, used,
                            reflection.reflections, sleep.nights,
                        )
                    },
                    onOpenDay = { open("day/${tasks.today}") },
                    onOpenJournal = { open("journal") },
                    onOpenUsage = { open("usage") },
                    onClose = { navigation.popBackStack(MenuItem.INSIGHTS.route, inclusive = true) },
                    onOpenLine = { if (it.type == LinkType.HABIT) openHabit(it.itemId) else openTask(it.itemId) },
                )
            }
            page("day/{day}") { entry ->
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
            page("journal") {
                JournalScreen(
                    reflection.entries, tasks.today,
                    onOpen = { open("entry/${it.id}") },
                    onNew = { open("entry/${UUID.randomUUID()}") },
                    onClose = { navigation.popBackStack("journal", inclusive = true) },
                )
            }
            page("entry/{entryId}") { entry ->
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
            page("blocking") {
                val context = LocalContext.current.applicationContext
                val blocking = viewModel {
                    BlockingViewModel(context, container.blocker, container.blocks, container.usage)
                }
                val state by blocking.state.collectAsStateWithLifecycle()
                BlockingScreen(state, blocking, onOpenUsage = { open("usage") }) {
                    navigation.popBackStack("blocking", inclusive = true)
                }
            }
            page("usage") {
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
            page("task/{taskId}") { entry ->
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
            page(MenuItem.SLEEP.route) {
                val bedtime by sleepViewModel.reminder.collectAsStateWithLifecycle()
                SleepScreen(
                    sleep, bedtime, tasks.today, sleepViewModel,
                    onEdit = { open("night/${it.id ?: "new"}/${it.bedAt ?: 0}/${it.upAt ?: 0}") },
                    onReminder = {
                        sleepViewModel.setReminder(it)
                        if (it != null) askForNotifications()
                    },
                    onClose = { navigation.popBackStack(MenuItem.SLEEP.route, inclusive = true) },
                )
            }
            page("night/{id}/{bed}/{up}") { entry ->
                val values = entry.arguments
                val night = sleep.nights.find { it.id == values?.getString("id") }
                val bed = values?.getString("bed")?.toLongOrNull() ?: 0
                val up = values?.getString("up")?.toLongOrNull() ?: 0
                val close: () -> Unit = { navigation.popBackStack("night/{id}/{bed}/{up}", inclusive = true) }
                // Waits for the record, so a saved night is never opened as a new one.
                if (night != null || values?.getString("id") == "new") {
                    NightScreen(
                        night, if (bed > 0 && up > bed) bed..up else null, sleep.nights, tasks.today,
                        onSave = { sleepViewModel.save(it, close) },
                        onDelete = {
                            night?.let { sleepViewModel.delete(it) }
                            close()
                        },
                        onClose = close,
                    )
                }
            }
            page("updates") {
                Column {
                    EditorHeader("Updates", { navigation.popBackStack("updates", inclusive = true) })
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                        UpdatePanel(update, container.updater::setAutomatic) { container.updater.check() }
                    }
                }
            }
            page("appearance") {
                AppearanceScreen(container.look::set) { navigation.popBackStack("appearance", inclusive = true) }
            }
            page("profile") {
                ProfileScreen(
                    name, ProfileFigures(tasks, habits.habits, focus.sessions, reflection.reflections, focus.now),
                    onSave = { container.scope.launch { container.profile.setName(it) } },
                ) { navigation.popBackStack("profile", inclusive = true) }
            }
            page("settings") {
                val reminders by reflectionViewModel.reminders.collectAsStateWithLifecycle()
                SettingsScreen(
                    reminders, update.automatic,
                    onLook = container.look::set,
                    onReminder = { which, time ->
                        reflectionViewModel.setReminder(which, time)
                        if (time != null) askForNotifications()
                    },
                    onAutomaticUpdates = container.updater::setAutomatic,
                    onOpen = ::open,
                    onClose = { navigation.popBackStack("settings", inclusive = true) },
                )
            }
            page("backup") {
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
                ) { navigation.popBackStack("backup", inclusive = true) }
            }
                    }
                }
            }
            // Remembers the last main page while the bar slides away.
            val last = remember { arrayOf(Tab.HOME) }
            if (tab != null) last[0] = tab
            AnimatedVisibility(
                visible = tab != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = if (less) EnterTransition.None else slideInVertically(tween(Motion.NORMAL)) { it } + fadeIn(),
                exit = if (less) ExitTransition.None else slideOutVertically(tween(Motion.NORMAL)) { it } + fadeOut(),
            ) {
                BottomBar(
                    current = last[0],
                    onSelect = { chosen ->
                        navigation.navigate(chosen.route) {
                            popUpTo(navigation.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAdd = {
                        when (tab) {
                            Tab.CALENDAR -> openPlan("new-event", calendarDay.toString())
                            Tab.HABITS -> open("habit-editor/new")
                            else -> capturing = true
                        }
                    },
                )
            }
            SnackbarHost(
                snackbar,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = if (tab != null) 104.dp else 8.dp),
            ) { Snackbar(it, shape = MaterialTheme.shapes.medium, actionColor = MaterialTheme.colorScheme.inversePrimary) }
        }
    }

    if (capturing) {
        QuickCaptureSheet(
            today = tasks.today,
            categories = tasks.tasks.mapNotNull { it.category }.distinct().sorted(),
            onAdd = { title, due, category -> tasksViewModel.capture(title, due, category = category) {} },
            onAddDetails = { title, due, category ->
                tasksViewModel.capture(title, due, category = category) { task ->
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

/** Dark or light clock and battery signs, to match what is behind them. */
@Composable
private fun BarIcons(light: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !light
    }
}

/** One page. A [wide] page draws behind the system bars and keeps its own distance from them. */
private fun NavGraphBuilder.page(route: String, wide: Boolean = false, content: @Composable (NavBackStackEntry) -> Unit) =
    composable(route) { entry ->
        CompositionLocalProvider(LocalPageScope provides this) {
            Box(if (wide) Modifier.fillMaxSize() else Modifier.fillMaxSize().safeDrawingPadding()) { content(entry) }
        }
    }

private typealias PageChange = AnimatedContentTransitionScope<NavBackStackEntry>

/** Main pages slide the way they lie in the bar. A page that grows out of its card only fades. */
private fun PageChange.pageEnter(): EnterTransition {
    val from = Tab.entries.find { it.route == initialState.destination.route }
    val to = Tab.entries.find { it.route == targetState.destination.route }
    val side = if (from != null && to != null && to.slot < from.slot) -1 else 1
    val fade = fadeIn(tween(Motion.NORMAL, delayMillis = 40))
    return if (targetState.destination.route in growing) fade else fade + slideInHorizontally(tween(Motion.NORMAL)) { side * it / 7 }
}

private fun PageChange.pageLeave(): ExitTransition {
    val fade = fadeOut(tween(Motion.QUICK))
    return if (initialState.destination.route in growing) fade else fade + slideOutHorizontally(tween(Motion.NORMAL)) { it / 7 }
}

private val growing = setOf("task/{taskId}", "project/{projectId}", "goal/{goalId}", "habit/{habitId}")
