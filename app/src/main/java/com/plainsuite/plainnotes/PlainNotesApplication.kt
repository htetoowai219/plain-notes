package com.plainsuite.plainnotes

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.plainsuite.plainnotes.alarm.ReminderScheduler
import com.plainsuite.plainnotes.data.export.NoteDocumentExporter
import com.plainsuite.plainnotes.data.local.PlainNotesDatabase
import com.plainsuite.plainnotes.data.media.NoteImageManager
import com.plainsuite.plainnotes.data.preferences.PreferencesRepository
import com.plainsuite.plainnotes.data.repository.NoteRepository
import com.plainsuite.plainnotes.data.repository.ReminderRepository
import com.plainsuite.plainnotes.data.repository.TaskRepository
import com.plainsuite.plainnotes.worker.TaskAutoClearWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val database: PlainNotesDatabase = PlainNotesDatabase.getInstance(context)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(context)
    val noteImageManager: NoteImageManager = NoteImageManager(context)
    val noteDocumentExporter: NoteDocumentExporter = NoteDocumentExporter(
        context = context,
        imageManager = noteImageManager
    )

    val taskRepository: TaskRepository = TaskRepository(
        context = context,
        taskDao = database.taskDao()
    )
    val noteRepository: NoteRepository = NoteRepository(
        database = database,
        noteDao = database.noteDao(),
        folderDao = database.folderDao(),
        imageManager = noteImageManager
    )
    val reminderRepository: ReminderRepository = ReminderRepository(
        reminderDao = database.reminderDao(),
        scheduler = reminderScheduler
    )
}

class PlainNotesApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        appScope.launch {
            container.noteRepository.seedWelcomeNoteIfNeeded(container.preferencesRepository)
        }
        TaskAutoClearWorker.schedulePeriodic(this)
        TaskAutoClearWorker.runNow(this)
    }

    private fun createNotificationChannels() {
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            getString(R.string.notification_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.notification_channel_reminders_desc)
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "plain_notes_reminders"
    }
}
