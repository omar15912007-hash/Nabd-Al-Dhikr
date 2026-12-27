package com.nabdaldhikr.app.data

import android.content.Context
import com.nabdaldhikr.app.reminder.ReminderScheduler
import java.time.ZoneId

data class SavedRegionLocation(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val cityName: String,
    val isGpsVerified: Boolean
)

/**
 * مخزن مشترك لموقع المستخدم والمنطقة الزمنية لربط مواقيت التذكيرات والتصفير اليومي بالقبلة.
 */
object LocationPreferences {
    private const val PREFS_NAME = "nabd_region_location"
    private const val KEY_LAT = "lat_bits"
    private const val KEY_LON = "lon_bits"
    private const val KEY_ALT = "alt_bits"
    private const val KEY_CITY = "city_name"
    private const val KEY_GPS_VERIFIED = "gps_verified"

    private val timezoneFallbacks = mapOf(
        "Africa/Cairo" to SavedRegionLocation(30.0444, 31.2357, 23.0, "القاهرة، مصر", false),
        "Asia/Riyadh" to SavedRegionLocation(24.7136, 46.6753, 612.0, "الرياض، السعودية", false),
        "Asia/Dubai" to SavedRegionLocation(25.2048, 55.2708, 5.0, "دبي، الإمارات", false),
        "Asia/Kuwait" to SavedRegionLocation(29.3759, 47.9774, 16.0, "مدينة الكويت", false),
        "Asia/Qatar" to SavedRegionLocation(25.2854, 51.5310, 10.0, "الدوحة، قطر", false),
        "Asia/Amman" to SavedRegionLocation(31.9454, 35.9284, 773.0, "عمّان، الأردن", false),
        "Asia/Baghdad" to SavedRegionLocation(33.3152, 44.3661, 40.0, "بغداد، العراق", false),
        "Asia/Damascus" to SavedRegionLocation(33.5138, 36.2765, 700.0, "دمشق، سوريا", false),
        "Africa/Casablanca" to SavedRegionLocation(33.5731, -7.5898, 25.0, "الدار البيضاء، المغرب", false),
        "Africa/Algiers" to SavedRegionLocation(36.7538, 3.0588, 20.0, "الجزائر", false),
        "Africa/Tunis" to SavedRegionLocation(36.8065, 10.1815, 10.0, "تونس", false),
        "Europe/Istanbul" to SavedRegionLocation(41.0082, 28.9784, 40.0, "إسطنبول، تركيا", false),
        "Europe/London" to SavedRegionLocation(51.5074, -0.1278, 11.0, "لندن", false),
        "America/New_York" to SavedRegionLocation(40.7128, -74.0060, 10.0, "نيويورك", false)
    )

    private val defaultMakkah = SavedRegionLocation(21.4225, 39.8262, 277.0, "مكة المكرمة", false)

    fun getEffectiveLocation(context: Context): SavedRegionLocation {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_LAT) && prefs.contains(KEY_LON)) {
            val lat = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LAT, 0L))
            val lon = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LON, 0L))
            val alt = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_ALT, 0L))
            val city = prefs.getString(KEY_CITY, "").orEmpty().ifBlank { defaultCityForZone() }
            val verified = prefs.getBoolean(KEY_GPS_VERIFIED, false)
            if (!lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0) {
                return SavedRegionLocation(lat, lon, alt, city, verified)
            }
        }
        return inferFromTimezone()
    }

    fun saveLocation(
        context: Context,
        latitude: Double,
        longitude: Double,
        altitude: Double = 0.0,
        cityName: String? = null
    ) {
        if (latitude.isNaN() || longitude.isNaN()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(latitude))
            .putLong(KEY_LON, java.lang.Double.doubleToRawLongBits(longitude))
            .putLong(KEY_ALT, java.lang.Double.doubleToRawLongBits(altitude))
            .putBoolean(KEY_GPS_VERIFIED, true)
        if (!cityName.isNullOrBlank()) {
            editor.putString(KEY_CITY, cityName)
        }
        editor.apply()

        ReminderScheduler.rescheduleIfEnabled(context)
    }

    fun saveCityName(context: Context, cityName: String) {
        if (cityName.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CITY, cityName)
            .apply()
    }

    private fun inferFromTimezone(): SavedRegionLocation {
        val zoneId = ZoneId.systemDefault().id
        return timezoneFallbacks[zoneId] ?: defaultMakkah.copy(cityName = zoneId)
    }

    private fun defaultCityForZone(): String {
        val zoneId = ZoneId.systemDefault().id
        return timezoneFallbacks[zoneId]?.cityName ?: zoneId
    }
}
