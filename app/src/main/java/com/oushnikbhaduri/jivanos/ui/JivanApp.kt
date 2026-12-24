package com.oushnikbhaduri.jivanos.ui

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.oushnikbhaduri.jivanos.AppContainer
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.backup.BackupScreen
import com.oushnikbhaduri.jivanos.ui.backup.BackupViewModel
import com.oushnikbhaduri.jivanos.ui.tasks.HomeScreen
import com.oushnikbhaduri.jivanos.ui.tasks.KaryaScreen
import com.oushnikbhaduri.jivanos.ui.tasks.QuickCaptureSheet
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorScreen
import com.oushnikbhaduri.jivanos.ui.tasks.TaskEditorViewModel
import com.oushnikbhaduri.jivanos.ui.tasks.TasksViewModel
import com.oushnikbhaduri.jivanos.ui.theme.Ivory
import com.oushnikbhaduri.jivanos.ui.theme.Maroon
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private enum class Tab(val route: String, val label: String, val icon: Int) {
    HOME("home", "Home", R.drawable.ic_home),
    KARYA("karya", "Karya", R.drawable.ic_karya),
    CALENDAR("calendar", "Calendar", R.drawable.ic_calendar),
    HABITS("habits", "Habits", R.drawable.ic_habits),
    INSIGHTS("insights", "Insights", R.drawable.ic_insights),
}

@Composable
fun JivanApp(container: AppContainer) {
    val navigation = rememberNavController()
    val route = navigation.currentBackStackEntryAsState().value?.destination?.route
    val tasksViewModel = viewModel { TasksViewModel(container.tasks, container.messenger) }
    val tasks by tasksViewModel.state.collectAsStateWithLifecycle()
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

    val openTask = { id: String -> navigation.navigate("task/$id") { launchSingleTop = true } }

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
            if (route == Tab.HOME.route || route == Tab.KARYA.route) {
                ExtendedFloatingActionButton(
                    onClick = { capturing = true },
                    // The button hides its text from screen readers, so the icon carries the name.
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = "New task") },
                    text = { Text("New task") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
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
                    onDoneChange = tasksViewModel::setDone,
                    onOpenTask = { openTask(it.id) },
                    onOpenData = { navigation.navigate("backup") { launchSingleTop = true } },
                )
            }
            composable(Tab.KARYA.route) {
                KaryaScreen(tasks, tasksViewModel::setDone) { openTask(it.id) }
            }
            composable(Tab.CALENDAR.route) {
                PlannedScreen("Calendar", "Events and time blocks", "Arrives in v0.2")
            }
            composable(Tab.HABITS.route) {
                PlannedScreen("Habits", "Abhyasa: habits and routines", "Arrives in v0.3")
            }
            composable(Tab.INSIGHTS.route) {
                PlannedScreen("Insights", "Atmachintan: reflection and summaries", "Arrives in v0.7")
            }
            composable("task/{taskId}") { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val editor = viewModel { TaskEditorViewModel(taskId, container.tasks, container.messenger) }
                val state by editor.state.collectAsStateWithLifecycle()
                val close: () -> Unit = { navigation.popBackStack("task/{taskId}", inclusive = true) }
                TaskEditorScreen(
                    state = state,
                    today = tasks.today,
                    categories = tasks.tasks.mapNotNull { it.category }.distinct().sorted(),
                    onEdit = editor::edit,
                    onSave = { editor.save(close) },
                    onArchive = { editor.setArchived(it, close) },
                    onDelete = { editor.delete(close) },
                    onClose = close,
                )
            }
            composable("backup") {
                val files = LocalContext.current.applicationContext.contentResolver
                val backup = viewModel { BackupViewModel(container.tasks, container.messenger, files) }
                val state by backup.state.collectAsStateWithLifecycle()
                BackupScreen(
                    state = state,
                    today = tasks.today,
                    onExport = backup::export,
                    onOpen = backup::open,
                    onConfirm = backup::confirmRestore,
                    onCancel = backup::cancelRestore,
                    onClose = { navigation.popBackStack("backup", inclusive = true) },
                )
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

/** Five names share one row, so their growth is limited to keep every name whole. */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.15f)),
    ) { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun PlannedScreen(title: String, subtitle: String, version: String) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        ScreenHeader(title, subtitle)
        EmptyNote(version, "This part of JivanOS is planned and not built yet.")
    }
}
