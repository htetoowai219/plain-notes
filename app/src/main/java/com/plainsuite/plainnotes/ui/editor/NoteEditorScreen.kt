package com.plainsuite.plainnotes.ui.editor

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.ui.components.PlainBottomSheet
import com.plainsuite.plainnotes.ui.components.PlainCheckbox
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainPrimaryButton
import com.plainsuite.plainnotes.ui.components.PlainSecondaryButton
import com.plainsuite.plainnotes.ui.theme.JetBrainsMonoFontFamily
import com.plainsuite.plainnotes.ui.theme.PlainMotion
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
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var showMoreMenu by remember { mutableStateOf(false) }
    var showMoveFolderSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var viewingImagePath by remember { mutableStateOf<String?>(null) }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImage(context.contentResolver, uri)
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportToPdf(context.contentResolver, uri)
        }
    }

    val exportImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            viewModel.exportAsImage(context.contentResolver, uri, colors.isDark)
        }
    }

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
                                    text = "Export to PDF",
                                    style = typography.bodySm,
                                    color = colors.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = PlainIcons.FileText,
                                    contentDescription = null,
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                exportPdfLauncher.launch("${viewModel.suggestedExportBaseName()}.pdf")
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Export as Image",
                                    style = typography.bodySm,
                                    color = colors.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = PlainIcons.Image,
                                    contentDescription = null,
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                exportImageLauncher.launch("${viewModel.suggestedExportBaseName()}.png")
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

        AnimatedVisibility(
            visible = uiState.statusMessage != null,
            enter = fadeIn(tween(PlainMotion.STATE_CHANGE_MS)),
            exit = fadeOut(tween(PlainMotion.STATE_CHANGE_MS))
        ) {
            uiState.statusMessage?.let { message ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlainSpacing.lg)
                        .padding(bottom = PlainSpacing.sm)
                        .clip(PlainShapes.md)
                        .background(colors.surface)
                        .border(1.dp, colors.primary, PlainShapes.md)
                        .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.xs)
                ) {
                    Text(
                        text = message,
                        style = typography.monoSm,
                        color = colors.primary
                    )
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

            if (!uiState.isPreviewMode && uiState.attachedImages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(PlainSpacing.md))
                AttachedImagesStrip(
                    imagePaths = uiState.attachedImages,
                    loadBitmap = { path -> viewModel.loadBitmapForDisplay(path, maxDimension = 360) },
                    onOpenImage = { viewingImagePath = it },
                    onRemoveImage = viewModel::removeAttachedImage
                )
            }

            Spacer(modifier = Modifier.height(PlainSpacing.lg))

            if (uiState.isPreviewMode) {
                MarkdownPreviewCanvas(
                    content = uiState.content.text,
                    onToggleChecklistLine = viewModel::toggleChecklistLine,
                    loadBitmap = { path -> viewModel.loadBitmapForDisplay(path, maxDimension = 1400) },
                    onOpenImage = { viewingImagePath = it }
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
                onInsertImage = {
                    pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onUndo = viewModel::undo,
                onRedo = viewModel::redo
            )
        }
    }

    viewingImagePath?.let { path ->
        FullscreenImageDialog(
            relativePath = path,
            loadBitmap = { viewModel.loadBitmapForDisplay(path, maxDimension = 2048) },
            onDismiss = { viewingImagePath = null }
        )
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
private fun AttachedImagesStrip(
    imagePaths: List<String>,
    loadBitmap: suspend (String) -> Bitmap?,
    onOpenImage: (String) -> Unit,
    onRemoveImage: (String) -> Unit
) {
    val colors = PlainTheme.colors
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
    ) {
        items(imagePaths, key = { it }) { path ->
            var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
            LaunchedEffect(path) {
                bitmap = loadBitmap(path)
            }
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(PlainShapes.md)
                    .background(colors.surface)
                    .border(1.dp, colors.border, PlainShapes.md)
                    .clickable { onOpenImage(path) }
            ) {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Attached image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(PlainShapes.full)
                        .background(colors.background.copy(alpha = 0.88f))
                        .border(1.dp, colors.border, PlainShapes.full)
                        .clickable { onRemoveImage(path) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PlainIcons.Close,
                        contentDescription = "Remove image",
                        tint = colors.onSurface,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenImageDialog(
    relativePath: String,
    loadBitmap: suspend () -> Bitmap?,
    onDismiss: () -> Unit
) {
    val colors = PlainTheme.colors
    var bitmap by remember(relativePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(relativePath) {
        bitmap = loadBitmap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(PlainSpacing.lg)
        ) {
            PlainIconButton(
                icon = PlainIcons.Close,
                contentDescription = "Close image preview",
                tint = Color.White,
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(PlainShapes.full)
                    .background(colors.surface.copy(alpha = 0.85f))
            )

            bitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Full image preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 48.dp)
                        .align(Alignment.Center)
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
    onInsertImage: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    val colors = PlainTheme.colors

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
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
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
                PlainIconButton(
                    icon = PlainIcons.Image,
                    contentDescription = "Insert image",
                    tint = colors.onSurface,
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onInsertImage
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
    textColor: Color = PlainTheme.colors.onSurface,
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
    onToggleChecklistLine: (Int) -> Unit,
    loadBitmap: suspend (String) -> Bitmap?,
    onOpenImage: (String) -> Unit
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
            val imageLine = MarkdownFormatter.parseImageLine(trimmed)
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
                imageLine != null -> {
                    val (alt, path) = imageLine
                    NotePreviewImageBlock(
                        alt = alt,
                        path = path,
                        loadBitmap = { loadBitmap(path) },
                        onClick = { onOpenImage(path) }
                    )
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
private fun NotePreviewImageBlock(
    alt: String,
    path: String,
    loadBitmap: suspend () -> Bitmap?,
    onClick: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = loadBitmap()
    }

    val bmp = bitmap
    if (bmp != null && bmp.width > 0 && bmp.height > 0) {
        val ratio = bmp.width.toFloat() / bmp.height.toFloat()
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = alt.ifBlank { "Note image" },
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .aspectRatio(ratio, matchHeightConstraintsFirst = false)
                .clip(PlainShapes.md)
                .border(1.dp, colors.border, PlainShapes.md)
                .clickable(onClick = onClick)
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PlainShapes.md)
                .background(colors.surface)
                .border(1.dp, colors.border, PlainShapes.md)
                .padding(PlainSpacing.md)
        ) {
            Text(
                text = alt.ifBlank { "Image unavailable" },
                style = typography.monoSm,
                color = colors.mutedText
            )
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
