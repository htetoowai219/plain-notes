package com.plainsuite.plainnotes.ui.reminders

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainnotes.data.local.entity.ReminderEntity
import com.plainsuite.plainnotes.data.local.entity.RepeatInterval
import com.plainsuite.plainnotes.ui.components.PlainBottomSheet
import com.plainsuite.plainnotes.ui.components.PlainFab
import com.plainsuite.plainnotes.ui.components.PlainFilterPill
import com.plainsuite.plainnotes.ui.components.PlainIconButton
import com.plainsuite.plainnotes.ui.components.PlainIcons
import com.plainsuite.plainnotes.ui.components.PlainPrimaryButton
import com.plainsuite.plainnotes.ui.components.PlainSecondaryButton
import com.plainsuite.plainnotes.ui.components.PlainTopBar
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme
import com.plainsuite.plainnotes.util.DateTimeFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    onNavigateArchive: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var actionTargetReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PlainTheme.colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlainTopBar(
                title = "Reminders",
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

            if (uiState.reminders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(PlainSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No reminders scheduled. Tap + to create one.",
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
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                ) {
                    items(uiState.reminders, key = { it.id }) { reminder ->
                        ReminderCard(
                            reminder = reminder,
                            onClick = { editingReminder = reminder },
                            onToggleActive = {
                                ensureNotificationPermission()
                                viewModel.toggleActive(reminder.id)
                            },
                            onLongClick = { actionTargetReminder = reminder }
                        )
                    }
                }
            }
        }

        PlainFab(
            onClick = {
                ensureNotificationPermission()
                editingReminder = null
                showCreateSheet = true
            },
            contentDescription = "Add reminder",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(PlainSpacing.lg)
        )
    }

    if (showCreateSheet || editingReminder != null) {
        ReminderEditorSheet(
            initial = editingReminder,
            onDismiss = {
                showCreateSheet = false
                editingReminder = null
            },
            onSave = { title, body, triggerAtMillis, repeatInterval ->
                ensureNotificationPermission()
                viewModel.saveReminder(
                    id = editingReminder?.id ?: 0L,
                    title = title,
                    body = body,
                    triggerAtMillis = triggerAtMillis,
                    repeatInterval = repeatInterval
                )
                showCreateSheet = false
                editingReminder = null
            }
        )
    }

    actionTargetReminder?.let { reminder ->
        PlainBottomSheet(onDismissRequest = { actionTargetReminder = null }) {
            Text(
                text = reminder.title,
                style = PlainTheme.typography.titleMd,
                color = PlainTheme.colors.onSurface
            )
            Spacer(modifier = Modifier.height(PlainSpacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
            ) {
                PlainSecondaryButton(
                    text = "Archive",
                    onClick = {
                        viewModel.archiveReminder(reminder.id)
                        actionTargetReminder = null
                    },
                    modifier = Modifier.weight(1f)
                )
                PlainPrimaryButton(
                    text = "Delete",
                    onClick = {
                        viewModel.deleteReminder(reminder.id)
                        actionTargetReminder = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReminderCard(
    reminder: ReminderEntity,
    onClick: () -> Unit,
    onToggleActive: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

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
        Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
            Text(
                text = reminder.title,
                style = typography.titleMd,
                color = if (reminder.isActive) colors.onSurface else colors.mutedText
            )
            if (reminder.body.isNotBlank()) {
                Text(
                    text = reminder.body,
                    style = typography.bodySm,
                    color = colors.mutedText
                )
            }
        }

        val pillBorder = if (reminder.isActive) colors.primary else colors.border
        val pillTint = if (reminder.isActive) colors.primary else colors.mutedText
        val icon = if (reminder.repeatInterval != RepeatInterval.NONE) {
            PlainIcons.Repeat
        } else {
            PlainIcons.Clock
        }

        Row(
            modifier = Modifier
                .padding(top = PlainSpacing.xs)
                .clip(PlainShapes.full)
                .background(colors.background)
                .border(1.dp, pillBorder, PlainShapes.full)
                .clickable(onClick = onToggleActive)
                .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pillTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = DateTimeFormatters.formatReminderSchedule(
                    reminder.triggerAtMillis,
                    reminder.repeatInterval
                ),
                style = typography.monoSm,
                color = pillTint
            )
        }
    }
}

@Composable
private fun ReminderEditorSheet(
    initial: ReminderEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String, triggerAtMillis: Long, repeat: RepeatInterval) -> Unit
) {
    val context = LocalContext.current
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val zone = ZoneId.systemDefault()

    val defaultDateTime = remember(initial) {
        if (initial != null) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(initial.triggerAtMillis), zone)
        } else {
            LocalDateTime.now(zone).plusHours(1).withMinute(0).withSecond(0).withNano(0)
        }
    }

    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var body by rememberSaveable(initial?.id) { mutableStateOf(initial?.body ?: "") }
    var selectedDate by remember(initial?.id) { mutableStateOf(defaultDateTime.toLocalDate()) }
    var selectedTime by remember(initial?.id) { mutableStateOf(defaultDateTime.toLocalTime()) }
    var repeatInterval by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.repeatInterval ?: RepeatInterval.NONE)
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.US) }

    PlainBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = if (initial == null) "New reminder" else "Edit reminder",
            style = typography.titleMd,
            color = colors.onSurface
        )
        Spacer(modifier = Modifier.height(PlainSpacing.md))

        // Title input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PlainShapes.md)
                .background(colors.background)
                .border(1.dp, colors.border, PlainShapes.md)
                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md)
        ) {
            if (title.isEmpty()) {
                Text(text = "Reminder title", style = typography.bodyMd, color = colors.mutedText)
            }
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                textStyle = typography.bodyMd.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.sm))

        // Optional body input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PlainShapes.md)
                .background(colors.background)
                .border(1.dp, colors.border, PlainShapes.md)
                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md)
        ) {
            if (body.isEmpty()) {
                Text(text = "Optional note", style = typography.bodySm, color = colors.mutedText)
            }
            BasicTextField(
                value = body,
                onValueChange = { body = it },
                singleLine = true,
                textStyle = typography.bodySm.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        // Date & Time pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(PlainShapes.md)
                    .background(colors.background)
                    .border(1.dp, colors.border, PlainShapes.md)
                    .clickable {
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> selectedDate = LocalDate.of(y, m + 1, d) },
                            selectedDate.year,
                            selectedDate.monthValue - 1,
                            selectedDate.dayOfMonth
                        ).show()
                    }
                    .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.md)
            ) {
                Text(
                    text = selectedDate.format(dateFormatter),
                    style = typography.monoSm,
                    color = colors.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .clip(PlainShapes.md)
                    .background(colors.background)
                    .border(1.dp, colors.border, PlainShapes.md)
                    .clickable {
                        TimePickerDialog(
                            context,
                            { _, h, min -> selectedTime = LocalTime.of(h, min) },
                            selectedTime.hour,
                            selectedTime.minute,
                            true
                        ).show()
                    }
                    .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md)
            ) {
                Text(
                    text = selectedTime.format(timeFormatter),
                    style = typography.monoSm,
                    color = colors.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(PlainSpacing.md))

        Text(
            text = "Repeat",
            style = typography.labelMd,
            color = colors.mutedText
        )
        Spacer(modifier = Modifier.height(PlainSpacing.sm))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
            val options = listOf(
                RepeatInterval.NONE to "Once",
                RepeatInterval.DAILY to "Daily",
                RepeatInterval.WEEKLY to "Weekly",
                RepeatInterval.MONTHLY to "Monthly"
            )
            items(options, key = { it.first.name }) { (interval, label) ->
                PlainFilterPill(
                    label = label,
                    selected = repeatInterval == interval,
                    onClick = { repeatInterval = interval }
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
                text = "Save",
                enabled = title.isNotBlank(),
                onClick = {
                    val triggerMillis = LocalDateTime.of(selectedDate, selectedTime)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                    onSave(title, body, triggerMillis, repeatInterval)
                }
            )
        }
    }
}
