package com.plainsuite.plainnotes.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.plainsuite.plainnotes.PlainNotesApplication
import java.util.concurrent.TimeUnit

class TaskAutoClearWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as PlainNotesApplication).container
        if (!container.preferencesRepository.getAutoClearSnapshot()) {
            return Result.success()
        }
        val cutoffMillis = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24)
        container.taskRepository.clearExpiredCompletedTasks(cutoffMillis)
        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "plain_notes_task_auto_clear_periodic"
        private const val IMMEDIATE_WORK_NAME = "plain_notes_task_auto_clear_now"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<TaskAutoClearWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<TaskAutoClearWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
