package com.plainsuite.plainnotes.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.BuildConfig
import com.plainsuite.plainnotes.R
import com.plainsuite.plainnotes.data.preferences.ThemeMode
import com.plainsuite.plainnotes.data.repository.ImportConflictStrategy
import com.plainsuite.plainnotes.data.repository.ImportPreview
import com.plainsuite.plainnotes.ui.components.PlainBottomSheet
import com.plainsuite.plainnotes.ui.components.PlainCard
import com.plainsuite.plainnotes.ui.components.PlainFilterPill
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainPrimaryButton
import com.plainsuite.plainnotes.ui.components.PlainSecondaryButton
import com.plainsuite.plainnotes.ui.components.PlainSwitch
import com.plainsuite.plainnotes.ui.components.PlainTopBar
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportNotes(context.contentResolver, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectImportUri(context.contentResolver, uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    ) {
        PlainTopBar(
            title = "Settings",
            navigationIcon = {
                PlainIconButton(
                    icon = PlainIcons.Back,
                    contentDescription = "Back",
                    onClick = onNavigateBack
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
        ) {
            // About Card
            PlainCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
                ) {
                    Image(
                        painter = painterResource(
                            id = if (colors.isDark) R.drawable.ic_app_icon_dark else R.drawable.ic_app_icon_light
                        ),
                        contentDescription = "Plain Notes app icon",
                        modifier = Modifier.size(44.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                        Text(
                            text = "Plain Notes",
                            style = typography.titleMd,
                            color = colors.onSurface
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · Plain Suite · Offline",
                            style = typography.monoSm,
                            color = colors.mutedText
                        )
                    }
                }
            }

            // Appearance Section
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                Text(
                    text = "Appearance",
                    style = typography.bodySm,
                    color = colors.mutedText
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainShapes.lg)
                        .background(colors.surface)
                        .border(1.dp, colors.border, PlainShapes.lg)
                        .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Theme",
                        style = typography.bodyMd,
                        color = colors.onSurface
                    )

                    Row(
                        modifier = Modifier
                            .clip(PlainShapes.full)
                            .background(colors.background)
                            .border(1.dp, colors.border, PlainShapes.full)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            ThemePolarityPill(
                                label = mode.label,
                                selected = uiState.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) }
                            )
                        }
                    }
                }
            }

            // Tasks Section
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                Text(
                    text = "Tasks",
                    style = typography.bodySm,
                    color = colors.mutedText
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainShapes.lg)
                        .background(colors.surface)
                        .border(1.dp, colors.border, PlainShapes.lg)
                        .clickable { viewModel.setAutoClear(!uiState.autoClearCompletedTasks) }
                        .padding(horizontal = PlainSpacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Finished To-Do Auto-Clear",
                        style = typography.bodyMd,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    PlainSwitch(
                        checked = uiState.autoClearCompletedTasks,
                        onCheckedChange = viewModel::setAutoClear
                    )
                }
            }

            // Local Backup Section
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                Text(
                    text = "Local Backup",
                    style = typography.bodySm,
                    color = colors.mutedText
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainShapes.lg)
                        .background(colors.surface)
                        .border(1.dp, colors.border, PlainShapes.lg)
                        .clickable { exportLauncher.launch("plain-notes-export.zip") }
                        .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                    ) {
                        Text(
                            text = "Export Notes (.zip)",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        uiState.exportStatus?.let { status ->
                            Text(
                                text = status,
                                style = typography.monoSm,
                                color = colors.primary
                            )
                        }
                    }
                    Icon(
                        imageVector = PlainIcons.Export,
                        contentDescription = "Export notes",
                        tint = colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PlainShapes.lg)
                        .background(colors.surface)
                        .border(1.dp, colors.border, PlainShapes.lg)
                        .clickable {
                            importLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "text/markdown",
                                    "text/plain",
                                    "application/octet-stream"
                                )
                            )
                        }
                        .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                    ) {
                        Text(
                            text = "Import Notes (.zip / .md)",
                            style = typography.bodyMd,
                            color = colors.onSurface
                        )
                        uiState.importStatus?.let { status ->
                            Text(
                                text = status,
                                style = typography.monoSm,
                                color = colors.primary
                            )
                        }
                    }
                    Icon(
                        imageVector = PlainIcons.Import,
                        contentDescription = "Import notes",
                        tint = colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = "Plain Notes stores everything locally. Export regularly to keep your backup safe.",
                style = typography.bodySm,
                color = colors.mutedText
            )

            Spacer(modifier = Modifier.height(PlainSpacing.lg))
        }
    }

    uiState.pendingImport?.let { preview ->
        ImportConfirmSheet(
            preview = preview,
            onDismiss = viewModel::dismissImportPreview,
            onConfirm = viewModel::confirmImport
        )
    }
}

@Composable
private fun ImportConfirmSheet(
    preview: ImportPreview,
    onDismiss: () -> Unit,
    onConfirm: (ImportConflictStrategy) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var strategy by rememberSaveable { mutableStateOf(ImportConflictStrategy.KEEP_BOTH) }

    val noteLabel = if (preview.notes.size == 1) "1 note" else "${preview.notes.size} notes"
    val folderLabel = if (preview.folderCount == 1) "1 folder" else "${preview.folderCount} folders"
    val summary = if (preview.folderCount > 0) "$noteLabel · $folderLabel" else noteLabel

    PlainBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Import notes",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.xs))
        Text(
            text = summary,
            style = typography.monoSm,
            color = colors.primary
        )

        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        Text(
            text = "If matching title exists",
            style = typography.labelMd,
            color = colors.mutedText
        )
        Spacer(modifier = Modifier.height(PlainSpacing.sm))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
            val options = listOf(
                ImportConflictStrategy.KEEP_BOTH to "Keep both",
                ImportConflictStrategy.SKIP_EXISTING to "Skip existing",
                ImportConflictStrategy.UPDATE_EXISTING to "Update existing"
            )
            items(options, key = { it.first.name }) { (option, label) ->
                PlainFilterPill(
                    label = label,
                    selected = strategy == option,
                    onClick = { strategy = option }
                )
            }
        }

        Spacer(modifier = Modifier.height(PlainSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm, Alignment.End)
        ) {
            PlainSecondaryButton(text = "Cancel", onClick = onDismiss)
            PlainPrimaryButton(
                text = "Import",
                onClick = { onConfirm(strategy) }
            )
        }
    }
}

@Composable
private fun ThemePolarityPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Box(
        modifier = modifier
            .clip(PlainShapes.full)
            .background(if (selected) colors.surface else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, colors.primary, PlainShapes.full)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = if (selected) colors.onSurface else colors.mutedText,
            maxLines = 1
        )
    }
}
