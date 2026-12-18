# Keep Glance ActionCallback instantiated by reflection
-keep class com.plainsuite.plainnotes.widget.ToggleTaskAction { *; }
-keep class com.plainsuite.plainnotes.widget.PlainTasksWidgetReceiver { *; }
-keep class com.plainsuite.plainnotes.widget.PlainTasksWidget { *; }

# Keep BroadcastReceivers and WorkManager Worker
-keep class com.plainsuite.plainnotes.alarm.ReminderAlarmReceiver { *; }
-keep class com.plainsuite.plainnotes.alarm.BootCompletedReceiver { *; }
-keep class com.plainsuite.plainnotes.worker.TaskAutoClearWorker { *; }

# Keep Room entities & enum converters
-keep class com.plainsuite.plainnotes.data.local.entity.** { *; }
