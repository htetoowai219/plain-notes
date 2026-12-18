package com.plainsuite.plainnotes.ui.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.ui.components.PlainFilterPill
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainTopBar
import com.plainsuite.plainnotes.ui.notes.NoteGridCard
import com.plainsuite.plainnotes.ui.reminders.ReminderCard
import com.plainsuite.plainnotes.ui.tasks.TaskRowCard
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme

@Composable
fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val showTasks = uiState.filter == ArchiveFilter.ALL || uiState.filter == ArchiveFilter.TASKS
    val showNotes = uiState.filter == ArchiveFilter.ALL || uiState.filter == ArchiveFilter.NOTES
    val showReminders = uiState.filter == ArchiveFilter.ALL || uiState.filter == ArchiveFilter.REMINDERS

    val visibleEmpty = (!showTasks || uiState.tasks.isEmpty()) &&
        (!showNotes || uiState.notes.isEmpty()) &&
        (!showReminders || uiState.reminders.isEmpty())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background)
            .navigationBarsPadding()
    ) {
        PlainTopBar(
            title = "Archive",
            navigationIcon = {
                PlainIconButton(
                    icon = PlainIcons.Back,
                    contentDescription = "Back",
                    onClick = onNavigateBack
                )
            }
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = PlainSpacing.lg,
                vertical = PlainSpacing.sm
            ),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
        ) {
            items(ArchiveFilter.entries, key = { it.name }) { filter ->
                PlainFilterPill(
                    label = filter.label,
                    selected = uiState.filter == filter,
                    onClick = { viewModel.setFilter(filter) }
                )
            }
        }

        if (visibleEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(PlainSpacing.xl),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Archive is empty.",
                    style = PlainTheme.typography.bodyMd,
                    color = PlainTheme.colors.mutedText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = PlainSpacing.lg,
                    vertical = PlainSpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
            ) {
                if (showTasks && uiState.tasks.isNotEmpty()) {
                    item(key = "header_tasks") {
                        Text(
                            text = "Tasks",
                            style = PlainTheme.typography.labelMd,
                            color = PlainTheme.colors.mutedText
                        )
                    }
                    items(uiState.tasks, key = { "arch_task_${it.id}" }) { task ->
                        ArchivedItemWrapper(
                            onRestore = { viewModel.restoreTask(task.id) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        ) {
                            TaskRowCard(
                                task = task,
                                onClick = {},
                                onLongClick = {}
                            )
                        }
                    }
                }

                if (showNotes && uiState.notes.isNotEmpty()) {
                    item(key = "header_notes") {
                        Text(
                            text = "Notes",
                            style = PlainTheme.typography.labelMd,
                            color = PlainTheme.colors.mutedText
                        )
                    }
                    items(uiState.notes, key = { "arch_note_${it.id}" }) { note ->
                        ArchivedItemWrapper(
                            onRestore = { viewModel.restoreNote(note.id) },
                            onDelete = { viewModel.deleteNote(note.id) }
                        ) {
                            NoteGridCard(
                                note = note,
                                onClick = {},
                                onLongClick = {}
                            )
                        }
                    }
                }

                if (showReminders && uiState.reminders.isNotEmpty()) {
                    item(key = "header_reminders") {
                        Text(
                            text = "Reminders",
                            style = PlainTheme.typography.labelMd,
                            color = PlainTheme.colors.mutedText
                        )
                    }
                    items(uiState.reminders, key = { "arch_rem_${it.id}" }) { reminder ->
                        ArchivedItemWrapper(
                            onRestore = { viewModel.restoreReminder(reminder.id) },
                            onDelete = { viewModel.deleteReminder(reminder.id) }
                        ) {
                            ReminderCard(
                                reminder = reminder,
                                onClick = {},
                                onToggleActive = {},
                                onLongClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedItemWrapper(
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
        content()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
        ) {
            Row(
                modifier = Modifier
                    .clip(PlainShapes.md)
                    .background(colors.surface)
                    .border(1.dp, colors.border, PlainShapes.md)
                    .clickable(onClick = onRestore)
                    .padding(horizontal = PlainSpacing.md, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Icon(
                    imageVector = PlainIcons.Restore,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Restore",
                    style = typography.labelMd,
                    color = colors.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .clip(PlainShapes.md)
                    .background(colors.surface)
                    .border(1.dp, colors.border, PlainShapes.md)
                    .clickable(onClick = onDelete)
                    .padding(horizontal = PlainSpacing.md, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Icon(
                    imageVector = PlainIcons.Trash,
                    contentDescription = null,
                    tint = colors.warning,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Delete",
                    style = typography.labelMd,
                    color = colors.warning
                )
            }
        }
    }
}
