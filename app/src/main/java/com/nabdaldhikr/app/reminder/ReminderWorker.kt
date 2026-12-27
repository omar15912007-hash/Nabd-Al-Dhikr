package com.nabdaldhikr.app.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminderType = inputData.getString("reminder_type") ?: "morning"
        ReminderNotifier.showReminder(applicationContext, reminderType)
        ReminderScheduler.scheduleNext(applicationContext, reminderType)
        return Result.success()
    }
}
