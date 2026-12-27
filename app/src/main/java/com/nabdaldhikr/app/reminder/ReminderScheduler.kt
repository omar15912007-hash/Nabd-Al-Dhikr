package com.nabdaldhikr.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.WorkManager
import com.nabdaldhikr.app.data.LocationPreferences
import com.nabdaldhikr.app.util.DailyPrayerSchedule
import com.nabdaldhikr.app.util.SolarAstronomyUtils
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ReminderPreviewTimes(
    val morningTime: String,
    val eveningTime: String,
    val sleepTime: String,
    val regionLabel: String,
    val methodNameAr: String,
    val isGpsVerified: Boolean
)

object ReminderScheduler {

    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

    const val MORNING_WORK = "morning_azkar_reminder"
    const val EVENING_WORK = "evening_azkar_reminder"
    const val SLEEP_WORK = "sleep_azkar_reminder"

    private const val PREFS_NAME = "nabd_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"

    private val MORNING_OFFSET_MIN = 15L
    private val EVENING_OFFSET_MIN = 15L
    private val SLEEP_OFFSET_MIN = 45L

    private val FALLBACK_MORNING = LocalTime.of(5, 30)
    private val FALLBACK_EVENING = LocalTime.of(16, 0)
    private val FALLBACK_SLEEP = LocalTime.of(21, 30)

    fun schedule(context: Context, reminderEnabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, reminderEnabled)
            .apply()

        // إلغاء أي مهام WorkManager قديمة لمنع تكرار الإشعارات
        cancelLegacyWorkManagerJobs(context)

        if (!reminderEnabled) {
            cancelAlarm(context, "morning")
            cancelAlarm(context, "evening")
            cancelAlarm(context, "sleep")
            return
        }

        ReminderNotifier.ensureChannel(context)
        scheduleNext(context, "morning")
        scheduleNext(context, "evening")
        scheduleNext(context, "sleep")
    }

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun rescheduleIfEnabled(context: Context) {
        if (isEnabled(context)) {
            cancelLegacyWorkManagerJobs(context)
            ReminderNotifier.ensureChannel(context)
            scheduleNext(context, "morning")
            scheduleNext(context, "evening")
            scheduleNext(context, "sleep")
        }
    }

    fun scheduleNext(context: Context, type: String) {
        if (!isEnabled(context)) return

        val loc = LocationPreferences.getEffectiveLocation(context)
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)

        val todaySchedule = SolarAstronomyUtils.calculateDailyPrayerTimes(
            latitude = loc.latitude,
            longitude = loc.longitude,
            date = now.toLocalDate(),
            zoneId = zone
        )
        var targetDateTime = now.with(targetTimeFor(type, todaySchedule)).withSecond(0).withNano(0)
        if (!targetDateTime.isAfter(now.plusSeconds(30))) {
            val tomorrow = now.toLocalDate().plusDays(1)
            val tomorrowSchedule = SolarAstronomyUtils.calculateDailyPrayerTimes(
                latitude = loc.latitude,
                longitude = loc.longitude,
                date = tomorrow,
                zoneId = zone
            )
            targetDateTime = ZonedDateTime.of(tomorrow, targetTimeFor(type, tomorrowSchedule), zone)
        }

        val triggerAtMillis = targetDateTime.toInstant().toEpochMilli()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(context, type)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun getTodayReminderTimes(context: Context): ReminderPreviewTimes {
        val loc = LocationPreferences.getEffectiveLocation(context)
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val schedule = SolarAstronomyUtils.calculateDailyPrayerTimes(
            latitude = loc.latitude,
            longitude = loc.longitude,
            date = now.toLocalDate(),
            zoneId = zone
        )
        return ReminderPreviewTimes(
            morningTime = formatArabicTime(targetTimeFor("morning", schedule)),
            eveningTime = formatArabicTime(targetTimeFor("evening", schedule)),
            sleepTime = formatArabicTime(targetTimeFor("sleep", schedule)),
            regionLabel = loc.cityName,
            methodNameAr = schedule.methodNameAr,
            isGpsVerified = loc.isGpsVerified
        )
    }

    private fun cancelAlarm(context: Context, type: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent(context, type))
    }

    private fun cancelLegacyWorkManagerJobs(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(MORNING_WORK)
        wm.cancelUniqueWork(EVENING_WORK)
        wm.cancelUniqueWork(SLEEP_WORK)
    }

    private fun buildAlarmPendingIntent(context: Context, type: String): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(type),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(type: String): Int = when (type) {
        "morning" -> 2001
        "evening" -> 2002
        else -> 2003
    }

    private fun targetTimeFor(type: String, schedule: DailyPrayerSchedule): LocalTime = try {
        when (type) {
            "morning" -> schedule.fajr.plusMinutes(MORNING_OFFSET_MIN)
            "evening" -> schedule.asr.plusMinutes(EVENING_OFFSET_MIN)
            "sleep" -> schedule.isha.plusMinutes(SLEEP_OFFSET_MIN)
            else -> FALLBACK_MORNING
        }
    } catch (_: Exception) {
        when (type) {
            "morning" -> FALLBACK_MORNING
            "evening" -> FALLBACK_EVENING
            else -> FALLBACK_SLEEP
        }
    }

    private fun formatArabicTime(time: LocalTime): String {
        val fmt = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
        return time.format(fmt)
            .replace("AM", "ص")
            .replace("PM", "م")
    }
}
