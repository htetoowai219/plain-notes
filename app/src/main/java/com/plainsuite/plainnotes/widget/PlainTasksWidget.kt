package com.plainsuite.plainnotes.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.plainsuite.plainnotes.MainActivity
import com.plainsuite.plainnotes.PlainNotesApplication
import com.plainsuite.plainnotes.R
import com.plainsuite.plainnotes.data.local.entity.TaskEntity

private val TaskIdParamKey = ActionParameters.Key<Long>("widget_task_id")

class PlainTasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as PlainNotesApplication
        val isDark = app.container.preferencesRepository.getIsDarkThemeSnapshot()
        val tasks = app.container.database.taskDao().getActiveTasksSnapshot()

        provideContent {
            PlainTasksWidgetContent(
                context = context,
                isDark = isDark,
                tasks = tasks
            )
        }
    }
}

@Composable
private fun PlainTasksWidgetContent(
    context: Context,
    isDark: Boolean,
    tasks: List<TaskEntity>
) {
    val bgDrawable = if (isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
    val addBtnDrawable = if (isDark) R.drawable.widget_add_btn_dark else R.drawable.widget_add_btn_light
    val plusIconDrawable = if (isDark) R.drawable.ic_widget_plus_dark else R.drawable.ic_widget_plus_light
    val checkboxDrawable = if (isDark) R.drawable.widget_checkbox_dark else R.drawable.widget_checkbox_light
    val markDrawable = if (isDark) R.drawable.ic_boot_splash_dark else R.drawable.ic_boot_splash_light

    val onSurface = if (isDark) Color(0xFFF2F4F3) else Color(0xFF1C1E1D)
    val mutedText = if (isDark) Color(0xFF949C98) else Color(0xFF626763)
    val borderColor = if (isDark) Color(0xFF323634) else Color(0xFFE2DDD3)

    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_TASKS)
        putExtra(MainActivity.EXTRA_QUICK_ADD_TASK, true)
    }

    val openTasksIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_TASKS)
    }

    val visibleTasks = tasks.take(3)
    val remainingCount = (tasks.size - visibleTasks.size).coerceAtLeast(0)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(bgDrawable))
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openTasksIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(markDrawable),
                    contentDescription = null,
                    modifier = GlanceModifier.size(16.dp)
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "Plain Tasks",
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .background(ImageProvider(addBtnDrawable))
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(plusIconDrawable),
                    contentDescription = "Quick add task",
                    modifier = GlanceModifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (visibleTasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(actionStartActivity(quickAddIntent)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "No active tasks. Tap + to add.",
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 13.sp
                    )
                )
            }
        } else {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
            ) {
                for (task in visibleTasks) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(
                                actionRunCallback<ToggleTaskAction>(
                                    actionParametersOf(TaskIdParamKey to task.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(16.dp)
                                .background(ImageProvider(checkboxDrawable))
                        ) {}
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        Text(
                            text = task.title,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(onSurface),
                                fontSize = 13.sp
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(borderColor)
        ) {}
        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openTasksIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val footerText = when {
                remainingCount > 0 -> "$remainingCount more"
                tasks.isEmpty() -> "All clear"
                else -> "${tasks.size} active"
            }
            Text(
                text = footerText,
                style = TextStyle(
                    color = ColorProvider(mutedText),
                    fontSize = 12.sp
                )
            )
        }
    }
}

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[TaskIdParamKey] ?: return
        val app = context.applicationContext as PlainNotesApplication
        app.container.taskRepository.toggleTask(taskId)
    }
}

class PlainTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlainTasksWidget()
}
