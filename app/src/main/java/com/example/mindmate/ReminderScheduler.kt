package com.example.mindmate

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun scheduleReminder(
        context: Context,
        uniqueWorkName: String,
        title: String,
        message: String,
        triggerAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val delayMs = triggerAtMillis - nowMillis
        if (delayMs <= 0L) return

        val input = Data.Builder()
            .putString(ReminderWorker.KEY_TITLE, title)
            .putString(ReminderWorker.KEY_MESSAGE, message)
            .putInt(ReminderWorker.KEY_NOTIFICATION_ID, uniqueWorkName.hashCode())
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(uniqueWorkName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelReminder(context: Context, uniqueWorkName: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName)
    }

    fun taskWorkName(taskId: Long) = "task_reminder_$taskId"

    fun sessionWorkName(sessionId: Long) = "session_reminder_$sessionId"
}
