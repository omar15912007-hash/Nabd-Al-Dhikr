package com.nabdaldhikr.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * موقع الشمس الفلكي بالنسبة لموقع المستخدم (زاوية السمت عن الشمال الحقيقي والارتفاع عن الأفق).
 */
data class SunPosition(
    val azimuthDeg: Float,
    val altitudeDeg: Float
)

/**
 * مواقيت الصلاة اليومية المحسوبة فلكياً دون إنترنت وفق طريقة الحساب المناسبة لمنطقة المستخدم.
 */
data class DailyPrayerSchedule(
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime,
    val methodNameAr: String
)

private data class SolarMethod(
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaOffsetMinutes: Int?,
    val nameAr: String
)

/**
 * حسابات فلكية دقيقة للشمس ومواقيت الصلاة المحلية (خوارزمية NOAA) بدون إنترنت أو اعتماديات خارجية.
 */
object SolarAstronomyUtils {

    private const val SUNRISE_SUNSET_ZENITH_ANGLE = -0.833 // الانكسار الجوي + نصف قطر قرص الشمس

    fun calculateSunPosition(
        latitude: Double,
        longitude: Double,
        timeMillis: Long = System.currentTimeMillis()
    ): SunPosition {
        val instant = Instant.ofEpochMilli(timeMillis)
        val utc = instant.atZone(ZoneOffset.UTC)
        val dayFraction = (
            utc.hour * 3600.0 + utc.minute * 60.0 + utc.second + utc.nano / 1_000_000_000.0
        ) / 86400.0

        val jd = julianDay(utc.year, utc.monthValue, utc.dayOfMonth) + dayFraction - 0.5
        val (declRad, eqTimeMinutes) = solarDeclinationAndEqTime(jd)

        val trueSolarTimeMinutes = (dayFraction * 1440.0 + eqTimeMinutes + 4.0 * longitude).let {
            ((it % 1440.0) + 1440.0) % 1440.0
        }
        val hourAngleDeg = if (trueSolarTimeMinutes / 4.0 < 0.0) {
            trueSolarTimeMinutes / 4.0 + 180.0
        } else {
            trueSolarTimeMinutes / 4.0 - 180.0
        }
        val hourAngleRad = Math.toRadians(hourAngleDeg)
        val latRad = Math.toRadians(latitude.coerceIn(-89.9, 89.9))

        val sinAlt = (sin(latRad) * sin(declRad) + cos(latRad) * cos(declRad) * cos(hourAngleRad))
            .coerceIn(-1.0, 1.0)
        val altRad = asin(sinAlt)

        // azimuth clockwise from North: atan2(-cos(decl)*sin(H), sin(decl)*cos(lat) - cos(decl)*sin(lat)*cos(H))
        val y = -cos(declRad) * sin(hourAngleRad)
        val x = sin(declRad) * cos(latRad) - cos(declRad) * sin(latRad) * cos(hourAngleRad)
        val azimuthDeg = QiblaMathUtils.normalize360(Math.toDegrees(atan2(y, x))).toFloat()
        val altitudeDeg = Math.toDegrees(altRad).toFloat()

        return SunPosition(azimuthDeg = azimuthDeg, altitudeDeg = altitudeDeg)
    }

    fun calculateDailyPrayerTimes(
        latitude: Double,
        longitude: Double,
        date: LocalDate,
        zoneId: ZoneId
    ): DailyPrayerSchedule {
        val method = selectRegionalMethod(latitude, longitude)
        val safeLat = latitude.coerceIn(-65.0, 65.0)
        val latRad = Math.toRadians(safeLat)

        // منتصف النهار المحلي بالتوقيت العالمي
        val jdNoon = julianDay(date.year, date.monthValue, date.dayOfMonth) - longitude / 360.0
        val (declRad, eqTimeMin) = solarDeclinationAndEqTime(jdNoon)

        val zoneOffsetHours = zoneId.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val dhuhrHoursUtc = 12.0 - eqTimeMin / 60.0 - longitude / 15.0
        val dhuhrLocalHours = dhuhrHoursUtc + zoneOffsetHours

        val sunriseDiff = hourAngleHoursForAltitude(latRad, declRad, SUNRISE_SUNSET_ZENITH_ANGLE) ?: 6.0
        val fajrDiff = hourAngleHoursForAltitude(latRad, declRad, -method.fajrAngle) ?: (sunriseDiff + 1.4)

        // العصر (مذهب الجمهور / الشافعي: طول الظل = طول الشيء + ظل الزوال)
        val asrAltDeg = Math.toDegrees(atan(1.0 / (1.0 + tan(abs(latRad - declRad)))))
        val asrDiff = hourAngleHoursForAltitude(latRad, declRad, asrAltDeg) ?: 3.5

        val maghribLocalHours = dhuhrLocalHours + sunriseDiff
        val ishaLocalHours = if (method.ishaOffsetMinutes != null) {
            maghribLocalHours + method.ishaOffsetMinutes / 60.0
        } else {
            val ishaDiff = hourAngleHoursForAltitude(latRad, declRad, -(method.ishaAngle ?: 17.0))
                ?: (sunriseDiff + 1.35)
            dhuhrLocalHours + ishaDiff
        }

        return DailyPrayerSchedule(
            fajr = hoursToLocalTime(dhuhrLocalHours - fajrDiff),
            sunrise = hoursToLocalTime(dhuhrLocalHours - sunriseDiff),
            dhuhr = hoursToLocalTime(dhuhrLocalHours),
            asr = hoursToLocalTime(dhuhrLocalHours + asrDiff),
            maghrib = hoursToLocalTime(maghribLocalHours),
            isha = hoursToLocalTime(ishaLocalHours),
            methodNameAr = method.nameAr
        )
    }

    /**
     * مفتاح اليوم الشرعي (يبدأ عند فجر المنطقة الزمنية للمستخدم وليس منتصف الليل).
     * يحافظ على أذكار النوم بعد منتصف الليل ويُصفّر الأذكار تلقائياً عند الفجر أو عند تغيير المنطقة.
     */
    fun computeIslamicDayKey(
        now: ZonedDateTime,
        latitude: Double,
        longitude: Double
    ): String {
        val schedule = calculateDailyPrayerTimes(latitude, longitude, now.toLocalDate(), now.zone)
        return if (now.toLocalTime().isBefore(schedule.fajr)) {
            now.toLocalDate().minusDays(1).toString()
        } else {
            now.toLocalDate().toString()
        }
    }

    /**
     * وصف اتجاه القبلة بالنسبة لموقع الشمس الحقيقي للتحقق البصري الفوري (100% مقاومة للتشويش المغناطيسي).
     */
    fun describeQiblaRelativeToSun(qiblaBearing: Float, sunAzimuth: Float): String {
        val delta = QiblaMathUtils.calculateShortestAngleDelta(sunAzimuth, qiblaBearing)
        val absDelta = abs(delta)
        return when {
            absDelta <= 10f -> "القبلة باتجاه الشمس تقريباً"
            absDelta >= 170f -> "القبلة عكس اتجاه الشمس تماماً"
            delta > 0f -> "القبلة يمين الشمس بـ ${delta.roundToInt()}°"
            else -> "القبلة يسار الشمس بـ ${absDelta.roundToInt()}°"
        }
    }

    private fun selectRegionalMethod(latitude: Double, longitude: Double): SolarMethod = when {
        latitude in 21.5..32.0 && longitude in 24.0..37.0 -> SolarMethod(
            fajrAngle = 19.5,
            ishaAngle = 17.5,
            ishaOffsetMinutes = null,
            nameAr = "الهيئة المصرية العامة للمساحة"
        )
        latitude in 12.0..32.0 && longitude in 34.0..60.0 -> SolarMethod(
            fajrAngle = 18.5,
            ishaAngle = null,
            ishaOffsetMinutes = 90,
            nameAr = "أم القرى"
        )
        longitude < -50.0 -> SolarMethod(
            fajrAngle = 15.0,
            ishaAngle = 15.0,
            ishaOffsetMinutes = null,
            nameAr = "ISNA"
        )
        else -> SolarMethod(
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            ishaOffsetMinutes = null,
            nameAr = "رابطة العالم الإسلامي"
        )
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun solarDeclinationAndEqTime(jd: Double): Pair<Double, Double> {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = QiblaMathUtils.normalize360(280.46646 + t * (36000.76983 + t * 0.0003032))
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val mRad = Math.toRadians(m)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        val sunEqOfCenter = sin(mRad) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2.0 * mRad) * (0.019993 - 0.000101 * t) +
            sin(3.0 * mRad) * 0.000289

        val trueLong = l0 + sunEqOfCenter
        val omega = 125.04 - 1934.136 * t
        val apparentLongRad = Math.toRadians(trueLong - 0.00569 - 0.00478 * sin(Math.toRadians(omega)))

        val meanObliqDeg = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliqCorrRad = Math.toRadians(meanObliqDeg + 0.00256 * cos(Math.toRadians(omega)))

        val declRad = asin((sin(obliqCorrRad) * sin(apparentLongRad)).coerceIn(-1.0, 1.0))

        val y = tan(obliqCorrRad / 2.0).let { it * it }
        val l0Rad = Math.toRadians(l0)
        val eqTimeMinutes = 4.0 * Math.toDegrees(
            y * sin(2.0 * l0Rad) -
                2.0 * e * sin(mRad) +
                4.0 * e * y * sin(mRad) * cos(2.0 * l0Rad) -
                0.5 * y * y * sin(4.0 * l0Rad) -
                1.25 * e * e * sin(2.0 * mRad)
        )

        return declRad to eqTimeMinutes
    }

    private fun hourAngleHoursForAltitude(latRad: Double, declRad: Double, altitudeDeg: Double): Double? {
        val numerator = sin(Math.toRadians(altitudeDeg)) - sin(latRad) * sin(declRad)
        val denominator = cos(latRad) * cos(declRad)
        if (abs(denominator) < 1e-9) return null
        val cosH = numerator / denominator
        if (cosH < -1.0 || cosH > 1.0) return null
        return Math.toDegrees(acos(cosH)) / 15.0
    }

    private fun hoursToLocalTime(hours: Double): LocalTime {
        val wrappedMinutes = (((hours * 60.0) % 1440.0) + 1440.0) % 1440.0
        val totalMin = wrappedMinutes.roundToInt() % 1440
        return LocalTime.of(totalMin / 60, totalMin % 60)
    }
}
