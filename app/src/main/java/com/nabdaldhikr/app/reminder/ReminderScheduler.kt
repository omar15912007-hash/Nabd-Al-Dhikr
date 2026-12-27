package com.nabdaldhikr.app.reminder

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.nabdaldhikr.app.data.LocationPreferences
import com.nabdaldhikr.app.util.DailyPrayerSchedule
import com.nabdaldhikr.app.util.SolarAstronomyUtils
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ReminderPreviewTimes(
    val morningTime: String,
    val eveningTime: String,
    val sleepTime: String,
    val regionLabel: String,
    val methodNameAr: String,
    val isGpsVerified: Boolean
)

object ReminderScheduler {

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

        val workManager = WorkManager.getInstance(context)
        if (!reminderEnabled) {
            workManager.cancelUniqueWork(MORNING_WORK)
            workManager.cancelUniqueWork(EVENING_WORK)
            workManager.cancelUniqueWork(SLEEP_WORK)
            return
        }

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

        val delayMillis = Duration.between(now, targetDateTime).toMillis().coerceAtLeast(60_000L)
        val workName = workNameFor(type)

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag("${type}_reminder")
            .setInputData(buildNotificationInput(type))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request
        )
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

    private fun workNameFor(type: String): String = when (type) {
        "morning" -> MORNING_WORK
        "evening" -> EVENING_WORK
        else -> SLEEP_WORK
    }

    private fun formatArabicTime(time: LocalTime): String {
        val fmt = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
        return time.format(fmt)
            .replace("AM", "ص")
            .replace("PM", "م")
    }

    private fun buildNotificationInput(type: String): Data {
        val text = when (type) {
            "morning" -> "حان وقت أذكار الصباح بتوقيت منطقتك."
            "evening" -> "حان وقت أذكار المساء بتوقيت منطقتك."
            else -> "لا تنسَ أذكار النوم قبل أن تنام."
        }
        return Data.Builder()
            .putString("reminder_type", type)
            .putString("text", text)
            .build()
    }
}
