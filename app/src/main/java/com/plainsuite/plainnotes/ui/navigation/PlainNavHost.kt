package com.plainsuite.plainnotes.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.plainsuite.plainnotes.AppContainer
import com.plainsuite.plainnotes.ui.archive.ArchiveScreen
import com.plainsuite.plainnotes.ui.archive.ArchiveViewModel
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.editor.NoteEditorScreen
import com.plainsuite.plainnotes.ui.editor.NoteEditorViewModel
import com.plainsuite.plainnotes.ui.notes.NotesScreen
import com.plainsuite.plainnotes.ui.notes.NotesViewModel
import com.plainsuite.plainnotes.ui.reminders.RemindersScreen
import com.plainsuite.plainnotes.ui.reminders.RemindersViewModel
import com.plainsuite.plainnotes.ui.settings.SettingsScreen
import com.plainsuite.plainnotes.ui.settings.SettingsViewModel
import com.plainsuite.plainnotes.ui.tasks.TasksScreen
import com.plainsuite.plainnotes.ui.tasks.TasksViewModel
import com.plainsuite.plainnotes.ui.theme.PlainMotion
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme

object PlainRoutes {
    const val TASKS = "tasks"
    const val NOTES = "notes"
    const val REMINDERS = "reminders"
    const val NOTE_EDITOR = "note_editor/{noteId}"
    const val ARCHIVE = "archive"
    const val SETTINGS = "settings"

    fun noteEditor(noteId: Long): String = "note_editor/$noteId"
}

private enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    TASKS(PlainRoutes.TASKS, "Tasks", PlainIcons.Tasks),
    NOTES(PlainRoutes.NOTES, "Notes", PlainIcons.Notes),
    REMINDERS(PlainRoutes.REMINDERS, "Reminders", PlainIcons.Reminders)
}

@Composable
fun PlainNavHost(
    container: AppContainer,
    requestedTab: String?,
    onConsumeRequestedTab: () -> Unit,
    quickAddSignal: Int,
    onConsumeQuickAddSignal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            navController.navigate(requestedTab) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeRequestedTab()
        }
    }

    val showBottomBar = currentRoute in setOf(
        PlainRoutes.TASKS,
        PlainRoutes.NOTES,
        PlainRoutes.REMINDERS
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background)
    ) {
        val topLevelRoutes = setOf(
            PlainRoutes.TASKS,
            PlainRoutes.NOTES,
            PlainRoutes.REMINDERS
        )

        Box(modifier = Modifier.weight(1f)) {
            NavHost(
                navController = navController,
                startDestination = PlainRoutes.TASKS,
                enterTransition = {
                    val isTabSwitch = initialState.destination.route in topLevelRoutes &&
                        targetState.destination.route in topLevelRoutes
                    if (isTabSwitch) {
                        fadeIn(tween(PlainMotion.TAB_TRANSITION_MS))
                    } else {
                        slideInHorizontally(
                            animationSpec = tween(
                                durationMillis = PlainMotion.SURFACE_ENTER_MS,
                                easing = FastOutSlowInEasing
                            )
                        ) { it / 10 } + fadeIn(tween(PlainMotion.TAB_TRANSITION_MS))
                    }
                },
                exitTransition = {
                    val isTabSwitch = initialState.destination.route in topLevelRoutes &&
                        targetState.destination.route in topLevelRoutes
                    if (isTabSwitch) {
                        fadeOut(tween(PlainMotion.TAB_TRANSITION_MS))
                    } else {
                        fadeOut(tween(PlainMotion.SURFACE_EXIT_MS))
                    }
                },
                popEnterTransition = {
                    fadeIn(tween(PlainMotion.TAB_TRANSITION_MS))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = PlainMotion.SURFACE_EXIT_MS,
                            easing = FastOutSlowInEasing
                        )
                    ) { it / 10 } + fadeOut(tween(PlainMotion.SURFACE_EXIT_MS))
                }
            ) {
                composable(PlainRoutes.TASKS) {
                    val vm: TasksViewModel = viewModel(
                        factory = TasksViewModel.Factory(
                            taskRepository = container.taskRepository,
                            preferencesRepository = container.preferencesRepository
                        )
                    )
                    TasksScreen(
                        viewModel = vm,
                        openQuickAddSignal = quickAddSignal,
                        onConsumeQuickAddSignal = onConsumeQuickAddSignal,
                        onNavigateArchive = { navController.navigate(PlainRoutes.ARCHIVE) },
                        onNavigateSettings = { navController.navigate(PlainRoutes.SETTINGS) }
                    )
                }

                composable(PlainRoutes.NOTES) {
                    val vm: NotesViewModel = viewModel(
                        factory = NotesViewModel.Factory(container.noteRepository)
                    )
                    NotesScreen(
                        viewModel = vm,
                        onOpenNote = { noteId ->
                            navController.navigate(PlainRoutes.noteEditor(noteId))
                        },
                        onNavigateArchive = { navController.navigate(PlainRoutes.ARCHIVE) },
                        onNavigateSettings = { navController.navigate(PlainRoutes.SETTINGS) }
                    )
                }

                composable(PlainRoutes.REMINDERS) {
                    val vm: RemindersViewModel = viewModel(
                        factory = RemindersViewModel.Factory(container.reminderRepository)
                    )
                    RemindersScreen(
                        viewModel = vm,
                        onNavigateArchive = { navController.navigate(PlainRoutes.ARCHIVE) },
                        onNavigateSettings = { navController.navigate(PlainRoutes.SETTINGS) }
                    )
                }

                composable(
                    route = PlainRoutes.NOTE_EDITOR,
                    arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                ) { entry ->
                    val noteId = entry.arguments?.getLong("noteId") ?: return@composable
                    val vm: NoteEditorViewModel = viewModel(
                        key = "note_editor_$noteId",
                        factory = NoteEditorViewModel.Factory(
                            noteId = noteId,
                            noteRepository = container.noteRepository,
                            imageManager = container.noteImageManager,
                            documentExporter = container.noteDocumentExporter
                        )
                    )
                    NoteEditorScreen(
                        viewModel = vm,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(PlainRoutes.ARCHIVE) {
                    val vm: ArchiveViewModel = viewModel(
                        factory = ArchiveViewModel.Factory(
                            taskRepository = container.taskRepository,
                            noteRepository = container.noteRepository,
                            reminderRepository = container.reminderRepository
                        )
                    )
                    ArchiveScreen(
                        viewModel = vm,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(PlainRoutes.SETTINGS) {
                    val vm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.Factory(
                            preferencesRepository = container.preferencesRepository,
                            noteRepository = container.noteRepository,
                            taskRepository = container.taskRepository
                        )
                    )
                    SettingsScreen(
                        viewModel = vm,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }

        if (showBottomBar) {
            PlainBottomNavBar(
                currentRoute = currentRoute,
                onSelectTab = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
private fun PlainBottomNavBar(
    currentRoute: String?,
    onSelectTab: (BottomTab) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.navSurface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.sm),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) colors.primary else colors.mutedText

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = PlainSpacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.label,
                        style = typography.labelMd,
                        color = tint
                    )
                }
            }
        }
    }
}
