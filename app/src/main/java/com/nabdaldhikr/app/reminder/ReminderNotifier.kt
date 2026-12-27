package com.nabdaldhikr.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nabdaldhikr.app.MainActivity
import com.nabdaldhikr.app.R

/**
 * محرك موحّد لعرض إشعارات الأذكار (يُستخدم عبر AlarmManager وWorkManager وزر تجربة الإشعار).
 */
object ReminderNotifier {

    const val CHANNEL_ID = "azkar_reminders_v2"

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "تذكيرات الأذكار",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تذكير بأذكار الصباح والمساء والنوم حسب موقعك"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun showReminder(context: Context, type: String): Boolean {
        if (!canPostNotifications(context)) return false
        ensureChannel(context)

        val (notificationId, title, text) = when (type) {
            "morning" -> Triple(1001, "أذكار الصباح", "حان وقت أذكار الصباح بتوقيت منطقتك.")
            "evening" -> Triple(1002, "أذكار المساء", "حان وقت أذكار المساء بتوقيت منطقتك.")
            "sleep" -> Triple(1003, "أذكار النوم", "لا تنسَ أذكار النوم قبل أن تنام.")
            else -> Triple(1099, "نبض الذكر", "إشعار تجريبي — تذكيرات الأذكار تعمل بنجاح في وقتها.")
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
