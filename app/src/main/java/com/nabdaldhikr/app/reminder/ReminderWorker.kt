package com.nabdaldhikr.app.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nabdaldhikr.app.MainActivity
import com.nabdaldhikr.app.R

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminderType = inputData.getString("reminder_type") ?: "morning"
        val text = inputData.getString("text")
            ?: when (reminderType) {
                "morning" -> "حان وقت أذكار الصباح بتوقيت منطقتك."
                "evening" -> "حان وقت أذكار المساء بتوقيت منطقتك."
                else -> "لا تنسَ أذكار النوم قبل أن تنام."
            }

        showNotification(reminderType, text)

        // جدولة إشعار اليوم التالي فلكياً وفق أحدث موقع ومنطقة زمنية
        ReminderScheduler.scheduleNext(applicationContext, reminderType)
        return Result.success()
    }

    private fun showNotification(type: String, text: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelId = "azkar_reminders_v2"
        val channel = NotificationChannel(
            channelId,
            "تذكيرات الأذكار",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تذكير بأذكار الصباح والمساء والنوم حسب موقعك"
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)

        val (notificationId, title) = when (type) {
            "morning" -> 1001 to "أذكار الصباح"
            "evening" -> 1002 to "أذكار المساء"
            else -> 1003 to "أذكار النوم"
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, builder.build())
        }
    }
}
