package com.plainsuite.plainnotes.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.ui.components.PlainBottomSheet
import com.plainsuite.plainnotes.ui.components.PlainCheckbox
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainPrimaryButton
import com.plainsuite.plainnotes.ui.components.PlainSecondaryButton
import com.plainsuite.plainnotes.ui.theme.JetBrainsMonoFontFamily
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme
import com.plainsuite.plainnotes.util.DateTimeFormatters

@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var showMoreMenu by remember { mutableStateOf(false) }
    var showMoveFolderSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val handleBack: () -> Unit = {
        viewModel.flushSaveAndDeleteIfBlank(onNavigateBack)
    }

    BackHandler(onBack = handleBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
    ) {
        // Contextual Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PlainIconButton(
                icon = PlainIcons.Back,
                contentDescription = "Back to notes",
                onClick = handleBack
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(PlainShapes.md)
                        .clickable { viewModel.togglePreviewMode() }
                        .padding(horizontal = PlainSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                ) {
                    Icon(
                        imageVector = if (uiState.isPreviewMode) PlainIcons.Edit else PlainIcons.Eye,
                        contentDescription = null,
                        tint = if (uiState.isPreviewMode) colors.primary else colors.mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (uiState.isPreviewMode) "Edit" else "Preview",
                        style = typography.labelMd,
                        color = if (uiState.isPreviewMode) colors.primary else colors.mutedText
                    )
                }

                PlainIconButton(
                    icon = PlainIcons.Archive,
                    contentDescription = "Archive note",
                    onClick = { viewModel.archiveNote(onNavigateBack) }
                )

                Box {
                    PlainIconButton(
                        icon = PlainIcons.MoreVertical,
                        contentDescription = "More options",
                        onClick = { showMoreMenu = true }
                    )

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = colors.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.border(1.dp, colors.border, PlainShapes.md)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (uiState.isPinned) "Unpin" else "Pin",
                                    style = typography.bodySm,
                                    color = colors.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = PlainIcons.Pin,
                                    contentDescription = null,
                                    tint = if (uiState.isPinned) colors.primary else colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                viewModel.togglePin()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Move to folder",
                                    style = typography.bodySm,
                                    color = colors.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = PlainIcons.Folder,
                                    contentDescription = null,
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showMoveFolderSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete",
                                    style = typography.bodySm,
                                    color = colors.warning
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = PlainIcons.Trash,
                                    contentDescription = null,
                                    tint = colors.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }
        }

        // Distraction-Free Full-Bleed Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.sm)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (uiState.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = typography.headlineLg,
                        color = colors.mutedText
                    )
                }
                BasicTextField(
                    value = uiState.title,
                    onValueChange = viewModel::updateTitle,
                    readOnly = uiState.isPreviewMode,
                    textStyle = typography.headlineLg.copy(color = colors.onBackground),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(PlainSpacing.xs))

            val metaPrefix = uiState.folderName ?: "All"
            val metaText = "$metaPrefix · ${DateTimeFormatters.formatEditedTimestamp(uiState.updatedAt)}"
            Text(
                text = metaText,
                style = typography.monoSm,
                color = colors.mutedText
            )

            Spacer(modifier = Modifier.height(PlainSpacing.lg))

            if (uiState.isPreviewMode) {
                MarkdownPreviewCanvas(
                    content = uiState.content.text,
                    onToggleChecklistLine = viewModel::toggleChecklistLine
                )
            } else {
                val visualTransformation = remember(colors.primary, colors.mutedText) {
                    MarkdownSourceVisualTransformation(
                        primaryColor = colors.primary,
                        mutedColor = colors.mutedText
                    )
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (uiState.content.text.isEmpty()) {
                        Text(
                            text = "Start writing in Markdown...",
                            style = typography.monoMd,
                            color = colors.mutedText
                        )
                    }
                    BasicTextField(
                        value = uiState.content,
                        onValueChange = { viewModel.updateContent(it) },
                        textStyle = typography.monoMd.copy(color = colors.onBackground),
                        cursorBrush = SolidColor(colors.primary),
                        visualTransformation = visualTransformation,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = PlainSpacing.xxl)
                    )
                }
            }
        }

        // Above-Keyboard Formatting Toolbar
        if (!uiState.isPreviewMode) {
            MarkdownFormattingBar(
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                onHeading = { viewModel.applyFormatting(MarkdownFormatter::toggleHeading) },
                onBold = { viewModel.applyFormatting { MarkdownFormatter.wrapSelection(it, "**") } },
                onItalic = { viewModel.applyFormatting { MarkdownFormatter.wrapSelection(it, "*") } },
                onChecklist = { viewModel.applyFormatting(MarkdownFormatter::toggleChecklist) },
                onCode = { viewModel.applyFormatting { MarkdownFormatter.wrapSelection(it, "`") } },
                onUndo = viewModel::undo,
                onRedo = viewModel::redo
            )
        }
    }

    if (showMoveFolderSheet) {
        PlainBottomSheet(onDismissRequest = { showMoveFolderSheet = false }) {
            Text(
                text = "Move to folder",
                style = typography.titleMd,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(PlainSpacing.md))

            FolderPickRow(
                label = "None (All)",
                selected = uiState.folderId == null,
                onClick = {
                    viewModel.moveToFolder(null)
                    showMoveFolderSheet = false
                }
            )
            uiState.folders.forEach { folder ->
                Spacer(modifier = Modifier.height(PlainSpacing.sm))
                FolderPickRow(
                    label = folder.name,
                    selected = uiState.folderId == folder.id,
                    onClick = {
                        viewModel.moveToFolder(folder.id)
                        showMoveFolderSheet = false
                    }
                )
            }
        }
    }

    if (showDeleteConfirm) {
        PlainBottomSheet(onDismissRequest = { showDeleteConfirm = false }) {
            Text(
                text = "Delete this note permanently?",
                style = typography.titleMd,
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(PlainSpacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
            ) {
                PlainSecondaryButton(
                    text = "Cancel",
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                PlainPrimaryButton(
                    text = "Delete",
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteNote(onNavigateBack)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MarkdownFormattingBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onHeading: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onChecklist: () -> Unit,
    onCode: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                ToolbarTextButton(label = "H", onClick = onHeading)
                ToolbarTextButton(label = "B", onClick = onBold)
                ToolbarTextButton(label = "I", onClick = onItalic)
                ToolbarTextButton(
                    label = "- [ ]",
                    textColor = colors.primary,
                    compactPadding = true,
                    onClick = onChecklist
                )
                ToolbarTextButton(
                    label = "</>",
                    compactPadding = true,
                    onClick = onCode
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(colors.border)
                )
                Spacer(modifier = Modifier.width(PlainSpacing.xs))
                PlainIconButton(
                    icon = PlainIcons.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) colors.onSurface else colors.mutedText.copy(alpha = 0.45f),
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = { if (canUndo) onUndo() }
                )
                PlainIconButton(
                    icon = PlainIcons.Redo,
                    contentDescription = "Redo",
                    tint = if (canRedo) colors.onSurface else colors.mutedText.copy(alpha = 0.45f),
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = { if (canRedo) onRedo() }
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.border)
        )
    }
}

@Composable
private fun ToolbarTextButton(
    label: String,
    onClick: () -> Unit,
    textColor: androidx.compose.ui.graphics.Color = PlainTheme.colors.onSurface,
    compactPadding: Boolean = false
) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(PlainShapes.sm)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compactPadding) PlainSpacing.sm else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (compactPadding) PlainTheme.typography.monoSm else PlainTheme.typography.monoMd,
            color = textColor
        )
    }
}

@Composable
private fun MarkdownPreviewCanvas(
    content: String,
    onToggleChecklistLine: (Int) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    if (content.isBlank()) {
        Text(
            text = "Nothing to preview.",
            style = typography.bodyMd,
            color = colors.mutedText
        )
        return
    }

    val lines = remember(content) { content.split('\n') }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = PlainSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
    ) {
        var inCodeBlock = false
        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                trimmed.startsWith("```") -> {
                    inCodeBlock = !inCodeBlock
                }
                inCodeBlock -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PlainShapes.sm)
                            .background(colors.surface)
                            .border(1.dp, colors.border, PlainShapes.sm)
                            .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.xs)
                    ) {
                        Text(
                            text = rawLine,
                            style = typography.monoSm,
                            color = colors.onSurface
                        )
                    }
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### "),
                        style = typography.titleMd,
                        color = colors.onBackground
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## "),
                        style = typography.headlineMd,
                        color = colors.onBackground
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = trimmed.removePrefix("# "),
                        style = typography.headlineLg,
                        color = colors.onBackground
                    )
                }
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
                    val checked = trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ")
                    val body = trimmed.drop(6)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleChecklistLine(index) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                    ) {
                        PlainCheckbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklistLine(index) },
                            size = 18.dp
                        )
                        Text(
                            text = MarkdownFormatter.buildInlineSpan(
                                raw = body,
                                primaryColor = colors.primary,
                                mutedColor = colors.mutedText,
                                monoFamily = JetBrainsMonoFontFamily
                            ),
                            style = typography.bodyMd.copy(
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (checked) colors.mutedText else colors.onBackground
                        )
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                    ) {
                        Text(
                            text = "•",
                            style = typography.bodyMd,
                            color = colors.primary
                        )
                        Text(
                            text = MarkdownFormatter.buildInlineSpan(
                                raw = trimmed.drop(2),
                                primaryColor = colors.primary,
                                mutedColor = colors.mutedText,
                                monoFamily = JetBrainsMonoFontFamily
                            ),
                            style = typography.bodyMd,
                            color = colors.onBackground
                        )
                    }
                }
                trimmed.isEmpty() -> {
                    Spacer(modifier = Modifier.height(PlainSpacing.xs))
                }
                else -> {
                    Text(
                        text = MarkdownFormatter.buildInlineSpan(
                            raw = rawLine,
                            primaryColor = colors.primary,
                            mutedColor = colors.mutedText,
                            monoFamily = JetBrainsMonoFontFamily
                        ),
                        style = typography.bodyMd,
                        color = colors.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderPickRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PlainShapes.md)
            .background(colors.background)
            .border(
                width = 1.dp,
                color = if (selected) colors.primary else colors.border,
                shape = PlainShapes.md
            )
            .clickable(onClick = onClick)
            .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = PlainTheme.typography.bodyMd,
            color = if (selected) colors.primary else colors.onSurface
        )
        if (selected) {
            Icon(
                imageVector = PlainIcons.Check,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
