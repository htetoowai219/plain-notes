package com.plainsuite.plainnotes.ui.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.data.local.entity.FolderEntity
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import com.plainsuite.plainnotes.ui.components.PlainBottomSheet
import com.plainsuite.plainnotes.ui.components.PlainFab
import com.plainsuite.plainnotes.ui.components.PlainFilterPill
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainPrimaryButton
import com.plainsuite.plainnotes.ui.components.PlainSecondaryButton
import com.plainsuite.plainnotes.ui.components.PlainTopBar
import com.plainsuite.plainnotes.ui.editor.MarkdownFormatter
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme
import com.plainsuite.plainnotes.util.DateTimeFormatters

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onOpenNote: (Long) -> Unit,
    onNavigateArchive: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreateFolderSheet by rememberSaveable { mutableStateOf(false) }
    var folderToDelete by remember { mutableStateOf<FolderEntity?>(null) }
    var noteActionTarget by remember { mutableStateOf<NoteEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlainTopBar(
                title = "Notes",
                actions = {
                    PlainIconButton(
                        icon = PlainIcons.Search,
                        contentDescription = "Search notes",
                        tint = if (uiState.isSearchExpanded) PlainTheme.colors.primary else PlainTheme.colors.mutedText,
                        onClick = { viewModel.toggleSearch() }
                    )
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

            AnimatedVisibility(
                visible = uiState.isSearchExpanded,
                enter = expandVertically(tween(com.plainsuite.plainnotes.ui.theme.PlainMotion.SURFACE_ENTER_MS)) +
                    fadeIn(tween(com.plainsuite.plainnotes.ui.theme.PlainMotion.TAB_TRANSITION_MS)),
                exit = shrinkVertically(tween(com.plainsuite.plainnotes.ui.theme.PlainMotion.SURFACE_EXIT_MS)) +
                    fadeOut(tween(com.plainsuite.plainnotes.ui.theme.PlainMotion.STATE_CHANGE_MS))
            ) {
                InlineSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::updateSearchQuery,
                    onClose = viewModel::toggleSearch
                )
            }

            FolderFilterBar(
                folders = uiState.folders,
                selectedFolderId = uiState.selectedFolderId,
                onSelectFolder = viewModel::selectFolder,
                onAddFolderClick = { showCreateFolderSheet = true },
                onLongPressFolder = { folderToDelete = it }
            )

            if (uiState.notes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(PlainSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyMsg = if (uiState.searchQuery.isNotBlank()) {
                        "No matching notes."
                    } else {
                        "No notes yet. Tap + to write."
                    }
                    Text(
                        text = emptyMsg,
                        style = PlainTheme.typography.bodyMd,
                        color = PlainTheme.colors.mutedText
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PlainSpacing.lg,
                        end = PlainSpacing.lg,
                        top = PlainSpacing.sm,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md),
                    verticalItemSpacing = PlainSpacing.md
                ) {
                    items(uiState.notes, key = { it.id }) { note ->
                        NoteGridCard(
                            note = note,
                            onClick = { onOpenNote(note.id) },
                            onLongClick = { noteActionTarget = note }
                        )
                    }
                }
            }
        }

        PlainFab(
            onClick = {
                viewModel.createNote { newId -> onOpenNote(newId) }
            },
            contentDescription = "New note",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(PlainSpacing.lg)
        )
    }

    if (showCreateFolderSheet) {
        CreateFolderSheet(
            onDismiss = { showCreateFolderSheet = false },
            onCreate = { name ->
                viewModel.createFolder(name)
                showCreateFolderSheet = false
            }
        )
    }

    folderToDelete?.let { folder ->
        PlainBottomSheet(onDismissRequest = { folderToDelete = null }) {
            Text(
                text = "Delete folder \"${folder.name}\"?",
                style = PlainTheme.typography.titleMd,
                color = PlainTheme.colors.onSurface
            )
            Spacer(modifier = Modifier.height(PlainSpacing.xs))
            Text(
                text = "Notes inside will remain in All.",
                style = PlainTheme.typography.bodySm,
                color = PlainTheme.colors.mutedText
            )
            Spacer(modifier = Modifier.height(PlainSpacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
            ) {
                PlainSecondaryButton(
                    text = "Cancel",
                    onClick = { folderToDelete = null },
                    modifier = Modifier.weight(1f)
                )
                PlainPrimaryButton(
                    text = "Delete",
                    onClick = {
                        viewModel.deleteFolder(folder)
                        folderToDelete = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    noteActionTarget?.let { note ->
        PlainBottomSheet(onDismissRequest = { noteActionTarget = null }) {
            Text(
                text = note.title.ifBlank { "Untitled" },
                style = PlainTheme.typography.titleMd,
                color = PlainTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(PlainSpacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
            ) {
                PlainSecondaryButton(
                    text = "Archive",
                    onClick = {
                        viewModel.archiveNote(note.id)
                        noteActionTarget = null
                    },
                    modifier = Modifier.weight(1f)
                )
                PlainPrimaryButton(
                    text = "Delete",
                    onClick = {
                        viewModel.deleteNote(note.id)
                        noteActionTarget = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InlineSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlainSpacing.lg)
            .padding(bottom = PlainSpacing.sm)
            .clip(PlainShapes.md)
            .background(colors.surface)
            .border(1.dp, colors.border, PlainShapes.md)
            .padding(horizontal = PlainSpacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
    ) {
        Icon(
            imageVector = PlainIcons.Search,
            contentDescription = null,
            tint = colors.mutedText,
            modifier = Modifier.size(16.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search notes",
                    style = typography.bodySm,
                    color = colors.mutedText
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = typography.bodySm.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
        Icon(
            imageVector = PlainIcons.Close,
            contentDescription = "Clear search",
            tint = colors.mutedText,
            modifier = Modifier
                .size(16.dp)
                .clickable(onClick = onClose)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderFilterBar(
    folders: List<FolderEntity>,
    selectedFolderId: Long?,
    onSelectFolder: (Long?) -> Unit,
    onAddFolderClick: () -> Unit,
    onLongPressFolder: (FolderEntity) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = PlainSpacing.lg,
            vertical = PlainSpacing.sm
        ),
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "all_folder") {
            PlainFilterPill(
                label = "All",
                selected = selectedFolderId == null,
                onClick = { onSelectFolder(null) }
            )
        }

        items(folders, key = { it.id }) { folder ->
            val selected = selectedFolderId == folder.id
            Box(
                modifier = Modifier
                    .clip(PlainShapes.full)
                    .background(colors.surface)
                    .border(
                        width = 1.dp,
                        color = if (selected) colors.primary else colors.border,
                        shape = PlainShapes.full
                    )
                    .combinedClickable(
                        onClick = { onSelectFolder(folder.id) },
                        onLongClick = { onLongPressFolder(folder) }
                    )
                    .padding(horizontal = PlainSpacing.lg, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = folder.name,
                    style = typography.labelMd,
                    color = if (selected) colors.onSurface else colors.mutedText,
                    maxLines = 1
                )
            }
        }

        item(key = "add_folder") {
            Box(
                modifier = Modifier
                    .clip(PlainShapes.full)
                    .background(colors.surface)
                    .border(1.dp, colors.border, PlainShapes.full)
                    .clickable(onClick = onAddFolderClick)
                    .padding(horizontal = PlainSpacing.md, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PlainIcons.Plus,
                    contentDescription = "Add folder",
                    tint = colors.mutedText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteGridCard(
    note: NoteEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val preview = remember(note.content) {
        MarkdownFormatter.stripImagesForPreviewSnippet(note.content)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(PlainShapes.lg)
            .background(colors.surface)
            .border(1.dp, colors.border, PlainShapes.lg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(PlainSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = note.title.ifBlank { "Untitled" },
                style = typography.titleMd,
                color = if (note.title.isBlank()) colors.mutedText else colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (note.isPinned) {
                Icon(
                    imageVector = PlainIcons.Pin,
                    contentDescription = "Pinned",
                    tint = colors.primary,
                    modifier = Modifier
                        .padding(start = PlainSpacing.xs)
                        .size(14.dp)
                )
            }
        }

        if (preview.isNotEmpty()) {
            Text(
                text = preview,
                style = typography.bodySm,
                color = colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = DateTimeFormatters.formatTimestamp(note.updatedAt),
            style = typography.monoSm,
            color = colors.mutedText,
            modifier = Modifier.padding(top = PlainSpacing.xs)
        )
    }
}

@Composable
private fun CreateFolderSheet(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var name by rememberSaveable { mutableStateOf("") }

    PlainBottomSheet(onDismissRequest = onDismiss) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        Text(
            text = "New folder",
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
            if (name.isEmpty()) {
                Text(
                    text = "Folder name",
                    style = typography.bodyMd,
                    color = colors.mutedText
                )
            }
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = typography.bodyMd.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (name.isNotBlank()) onCreate(name)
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
            PlainSecondaryButton(text = "Cancel", onClick = onDismiss)
            PlainPrimaryButton(
                text = "Create",
                enabled = name.isNotBlank(),
                onClick = { onCreate(name) }
            )
        }
    }
}
