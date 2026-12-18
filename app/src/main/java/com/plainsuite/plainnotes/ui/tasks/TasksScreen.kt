package com.plainsuite.plainnotes.ui.tasks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.data.local.entity.TaskEntity
import com.plainsuite.plainnotes.ui.components.PlainBottomSheet
import com.plainsuite.plainnotes.ui.components.PlainCheckbox
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainPrimaryButton
import com.plainsuite.plainnotes.ui.components.PlainSecondaryButton
import com.plainsuite.plainnotes.ui.components.PlainTopBar
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    openQuickAddSignal: Int,
    onConsumeQuickAddSignal: () -> Unit,
    onNavigateArchive: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var actionTargetTask by remember { mutableStateOf<TaskEntity?>(null) }

    LaunchedEffect(openQuickAddSignal) {
        if (openQuickAddSignal > 0) {
            showAddSheet = true
            onConsumeQuickAddSignal()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlainTopBar(
                title = "Tasks",
                actions = {
                    PlainIconButton(
                        icon = PlainIcons.Archive,
                        contentDescription = "Archive",
                        onClick = onNavigateArchive
                    )
                    PlainIconButton(
                        icon = PlainIcons.Settings,
                        contentDescription = "Settings",
                        onClick = onNavigateSettings
                    )
                }
            )

            if (uiState.activeTasks.isEmpty() && uiState.completedTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(PlainSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks yet. Tap + to add one.",
                        style = PlainTheme.typography.bodyMd,
                        color = PlainTheme.colors.mutedText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PlainSpacing.lg,
                        end = PlainSpacing.lg,
                        top = PlainSpacing.sm,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                ) {
                    items(uiState.activeTasks, key = { it.id }) { task ->
                        SwipeableTaskRow(
                            task = task,
                            onToggle = { viewModel.toggleTask(task.id) },
                            onLongPress = { actionTargetTask = task },
                            onArchive = { viewModel.archiveTask(task.id) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        )
                    }

                    if (uiState.completedTasks.isNotEmpty()) {
                        item(key = "crossed_header") {
                            Spacer(modifier = Modifier.height(PlainSpacing.md))
                            val headerLabel = if (uiState.autoClearEnabled) {
                                "Crossed · Clears in 24h"
                            } else {
                                "Crossed"
                            }
                            Text(
                                text = headerLabel,
                                style = PlainTheme.typography.labelMd,
                                color = PlainTheme.colors.mutedText,
                                modifier = Modifier.padding(bottom = PlainSpacing.xs)
                            )
                        }

                        items(uiState.completedTasks, key = { "done_${it.id}" }) { task ->
                            SwipeableTaskRow(
                                task = task,
                                onToggle = { viewModel.toggleTask(task.id) },
                                onLongPress = { actionTargetTask = task },
                                onArchive = { viewModel.archiveTask(task.id) },
                                onDelete = { viewModel.deleteTask(task.id) }
                            )
                        }
                    }
                }
            }
        }

        com.plainsuite.plainnotes.ui.components.PlainFab(
            onClick = { showAddSheet = true },
            contentDescription = "Add task",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(PlainSpacing.lg)
        )
    }

    if (showAddSheet) {
        QuickAddTaskSheet(
            onDismiss = { showAddSheet = false },
            onAddTask = { title ->
                viewModel.addTask(title)
                showAddSheet = false
            }
        )
    }

    actionTargetTask?.let { task ->
        TaskActionSheet(
            task = task,
            onDismiss = { actionTargetTask = null },
            onArchive = {
                viewModel.archiveTask(task.id)
                actionTargetTask = null
            },
            onDelete = {
                viewModel.deleteTask(task.id)
                actionTargetTask = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRow(
    task: TaskEntity,
    onToggle: () -> Unit,
    onLongPress: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PlainTheme.colors
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onArchive()
                    true
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isArchive = direction == SwipeToDismissBoxValue.StartToEnd
            val bgColor = if (isArchive) colors.navSurface else colors.surface
            val tint = if (isArchive) colors.primary else colors.warning
            val alignment = if (isArchive) Alignment.CenterStart else Alignment.CenterEnd

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(PlainShapes.md)
                    .background(bgColor)
                    .border(1.dp, colors.border, PlainShapes.md)
                    .padding(horizontal = PlainSpacing.lg),
                contentAlignment = alignment
            ) {
                Icon(
                    imageVector = if (isArchive) PlainIcons.Archive else PlainIcons.Trash,
                    contentDescription = if (isArchive) "Archive" else "Delete",
                    tint = tint
                )
            }
        }
    ) {
        TaskRowCard(
            task = task,
            onClick = onToggle,
            onLongClick = onLongPress
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskRowCard(
    task: TaskEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PlainShapes.md)
            .background(colors.surface)
            .border(1.dp, colors.border, PlainShapes.md)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md)
    ) {
        PlainCheckbox(
            checked = task.isCompleted,
            onCheckedChange = onClick
        )
        Text(
            text = task.title,
            style = typography.bodyMd.copy(
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (task.isCompleted) colors.mutedText else colors.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickAddTaskSheet(
    onDismiss: () -> Unit,
    onAddTask: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var title by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    PlainBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "New task",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PlainShapes.md)
                .background(colors.background)
                .border(1.dp, colors.border, PlainShapes.md)
                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md)
        ) {
            if (title.isEmpty()) {
                Text(
                    text = "What needs to be done",
                    style = typography.bodyMd,
                    color = colors.mutedText
                )
            }
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                textStyle = typography.bodyMd.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (title.isNotBlank()) onAddTask(title)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
        ) {
            PlainSecondaryButton(
                text = "Cancel",
                onClick = onDismiss
            )
            PlainPrimaryButton(
                text = "Add task",
                enabled = title.isNotBlank(),
                onClick = { onAddTask(title) }
            )
        }
    }
}

@Composable
private fun TaskActionSheet(
    task: TaskEntity,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = task.title,
            style = typography.titleMd,
            color = colors.onSurface,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
        ) {
            PlainSecondaryButton(
                text = "Archive",
                onClick = onArchive,
                modifier = Modifier.weight(1f)
            )
            PlainPrimaryButton(
                text = "Delete",
                onClick = onDelete,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
