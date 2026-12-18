package com.plainsuite.plainnotes.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.plainsuite.plainnotes.ui.theme.PlainMotion
import com.plainsuite.plainnotes.ui.theme.PlainShapes
import com.plainsuite.plainnotes.ui.theme.PlainSpacing
import com.plainsuite.plainnotes.ui.theme.PlainTheme

@Composable
fun PlainTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                horizontal = PlainSpacing.lg,
                vertical = PlainSpacing.md
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
        ) {
            if (navigationIcon != null) {
                navigationIcon()
            }
            Text(
                text = title,
                style = typography.headlineLg,
                color = colors.onBackground
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs),
            content = actions
        )
    }
}

@Composable
fun PlainIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PlainTheme.colors.mutedText,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(PlainShapes.md)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PlainFab(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = PlainIcons.Plus
) {
    val colors = PlainTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.size(56.dp),
        shape = PlainShapes.lg,
        color = colors.actionSolid,
        contentColor = colors.onActionSolid,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun PlainCard(
    modifier: Modifier = Modifier,
    shape: Shape = PlainShapes.lg,
    borderColor: Color = PlainTheme.colors.border,
    backgroundColor: Color = PlainTheme.colors.surface,
    contentPadding: PaddingValues = PaddingValues(PlainSpacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PlainTheme.colors
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        val columnModifier = if (onClick != null) {
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(contentPadding)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        }
        Column(modifier = columnModifier, content = content)
    }
}

@Composable
fun PlainFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.border,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.onSurface else colors.mutedText,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillText"
    )

    Box(
        modifier = modifier
            .clip(PlainShapes.full)
            .background(colors.surface)
            .border(1.dp, borderColor, PlainShapes.full)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = PlainSpacing.lg, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun PlainCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val colors = PlainTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (checked) colors.primary else Color.Transparent,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "checkboxBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.mutedText,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "checkboxBorder"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(PlainShapes.sm)
            .background(bgColor)
            .border(1.5.dp, borderColor, PlainShapes.sm)
            .clickable(role = Role.Checkbox, onClick = onCheckedChange),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = PlainIcons.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun PlainSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.border,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "switchTrack"
    )

    Box(
        modifier = modifier
            .width(44.dp)
            .height(24.dp)
            .clip(PlainShapes.full)
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = if (checked) 20.dp else 0.dp)
                .size(20.dp)
                .clip(PlainShapes.full)
                .background(colors.onPrimary)
        )
    }
}

@Composable
fun PlainPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = PlainShapes.md,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.actionSolid,
            contentColor = colors.onActionSolid,
            disabledContainerColor = colors.surface,
            disabledContentColor = colors.mutedText
        ),
        contentPadding = PaddingValues(horizontal = PlainSpacing.lg)
    ) {
        Text(text = text, style = typography.labelMd)
    }
}

@Composable
fun PlainSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = PlainShapes.md,
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ),
        contentPadding = PaddingValues(horizontal = PlainSpacing.lg)
    ) {
        Text(text = text, style = typography.labelMd)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlainBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PlainTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = PlainShapes.lg,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = PlainSpacing.md, bottom = PlainSpacing.xs)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(PlainShapes.full)
                    .background(colors.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlainSpacing.lg)
                .padding(bottom = PlainSpacing.xl),
            content = content
        )
    }
}

@Composable
fun PlainDivider(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(PlainTheme.colors.border)
    )
}
