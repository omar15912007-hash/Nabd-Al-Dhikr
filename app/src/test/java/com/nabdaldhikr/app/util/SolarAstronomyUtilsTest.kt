package com.nabdaldhikr.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

class SolarAstronomyUtilsTest {

    @Test
    fun solarPosition_cairoNoonIsDueSouthAndPositiveAltitude() {
        val cairoZone = ZoneId.of("Africa/Cairo")
        // 2026-06-21 solar noon in Cairo (UTC+3 DST) is ~13:00 local time
        val noonMillis = ZonedDateTime.of(2026, 6, 21, 12, 57, 0, 0, cairoZone).toInstant().toEpochMilli()
        val sunNoon = SolarAstronomyUtils.calculateSunPosition(30.0444, 31.2357, noonMillis)
        assertTrue("Noon azimuth should be near 180° South, got ${sunNoon.azimuthDeg}", abs(sunNoon.azimuthDeg - 180f) < 10f)
        assertTrue("Summer noon altitude in Cairo should be > 75°, got ${sunNoon.altitudeDeg}", sunNoon.altitudeDeg > 75f)

        // Morning in Cairo (~07:00) should be roughly East (< 115°)
        val morningMillis = ZonedDateTime.of(2026, 6, 21, 7, 0, 0, 0, cairoZone).toInstant().toEpochMilli()
        val sunMorning = SolarAstronomyUtils.calculateSunPosition(30.0444, 31.2357, morningMillis)
        assertTrue("Morning azimuth should be East-ish (50..115°), got ${sunMorning.azimuthDeg}", sunMorning.azimuthDeg in 50f..115f)
        assertTrue("Morning sun should be above horizon", sunMorning.altitudeDeg > 5f)
    }

    @Test
    fun dailyPrayerTimes_cairoWinterAndSummerWithinAccurateBounds() {
        val cairoZone = ZoneId.of("Africa/Cairo")
        val winter = SolarAstronomyUtils.calculateDailyPrayerTimes(30.0444, 31.2357, LocalDate.of(2026, 12, 27), cairoZone)
        assertEquals("الهيئة المصرية العامة للمساحة", winter.methodNameAr)
        assertTrue("Winter Fajr should be 05:00..05:45, got ${winter.fajr}", winter.fajr in LocalTime.of(5, 0)..LocalTime.of(5, 45))
        assertTrue("Winter Asr should be 14:20..15:10, got ${winter.asr}", winter.asr in LocalTime.of(14, 20)..LocalTime.of(15, 10))
        assertTrue("Winter Isha should be 18:00..19:00, got ${winter.isha}", winter.isha in LocalTime.of(18, 0)..LocalTime.of(19, 0))

        val riyadhZone = ZoneId.of("Asia/Riyadh")
        val riyadh = SolarAstronomyUtils.calculateDailyPrayerTimes(24.7136, 46.6753, LocalDate.of(2026, 6, 21), riyadhZone)
        assertEquals("أم القرى", riyadh.methodNameAr)
        assertTrue("Riyadh summer Fajr should be 03:20..04:10, got ${riyadh.fajr}", riyadh.fajr in LocalTime.of(3, 20)..LocalTime.of(4, 10))
    }

    @Test
    fun islamicDayKey_rollsAtRegionalFajrNotMidnight() {
        val cairoZone = ZoneId.of("Africa/Cairo")
        val beforeFajr = ZonedDateTime.of(2026, 12, 27, 2, 30, 0, 0, cairoZone)
        val afterFajr = ZonedDateTime.of(2026, 12, 27, 6, 0, 0, 0, cairoZone)

        val keyBefore = SolarAstronomyUtils.computeIslamicDayKey(beforeFajr, 30.0444, 31.2357)
        val keyAfter = SolarAstronomyUtils.computeIslamicDayKey(afterFajr, 30.0444, 31.2357)

        assertEquals("2026-12-26", keyBefore)
        assertEquals("2026-12-27", keyAfter)
    }

    @Test
    fun describeQiblaRelativeToSun_handlesAllDirections() {
        assertEquals("القبلة باتجاه الشمس تقريباً", SolarAstronomyUtils.describeQiblaRelativeToSun(136f, 140f))
        assertEquals("القبلة عكس اتجاه الشمس تماماً", SolarAstronomyUtils.describeQiblaRelativeToSun(136f, 316f))
        assertTrue(SolarAstronomyUtils.describeQiblaRelativeToSun(136f, 90f).contains("يمين الشمس"))
        assertTrue(SolarAstronomyUtils.describeQiblaRelativeToSun(136f, 180f).contains("يسار الشمس"))
    }

    @Test
    fun headingFusion_enforcesWarmupAndRecoversFrom180DegBoatDrift() {
        val fusion = QiblaHeadingFusion(warmupDurationMs = 350L, driftThresholdDeg = 20f, driftHoldMs = 1000L)

        // 1. Cold start frame (< 350ms) must NOT be marked ready
        val cold = fusion.update(
            nowMs = 100L,
            rvHeadingDeg = 316f, // bogus flipped RV frame
            magHeadingDeg = 136f,
            fieldStrengthMicroTesla = 44f,
            magAccuracy = 3
        )
        assertFalse(cold.isReady)

        // 2. Drift persists >= 1000ms while magnetic field is clean (44 µT, HIGH accuracy) -> auto-switch to magnetic!
        fusion.update(nowMs = 500L, rvHeadingDeg = 316f, magHeadingDeg = 136f, fieldStrengthMicroTesla = 44f, magAccuracy = 3)
        var recovered = fusion.update(nowMs = 1600L, rvHeadingDeg = 316f, magHeadingDeg = 136f, fieldStrengthMicroTesla = 44f, magAccuracy = 3)
        assertTrue(recovered.isReady)
        assertTrue("Watchdog must switch to direct magnetic reference on sustained 180° RV drift", recovered.isUsingDirectMagnetic)

        // Feed a few updates to let adaptive circular smoother settle on 136°
        for (t in 1700L..2500L step 100L) {
            recovered = fusion.update(nowMs = t, rvHeadingDeg = 316f, magHeadingDeg = 136f, fieldStrengthMicroTesla = 44f, magAccuracy = 3)
        }
        val err = abs(QiblaMathUtils.calculateShortestAngleDelta(recovered.headingDeg, 136f))
        assertTrue("Heading should recover near 136°, got ${recovered.headingDeg} (err=$err)", err < 10f)

        // 3. Strong steel-boat interference (110 µT) flags warning cleanly
        val interfered = fusion.update(nowMs = 2600L, rvHeadingDeg = 136f, magHeadingDeg = 10f, fieldStrengthMicroTesla = 110f, magAccuracy = 1)
        assertTrue(interfered.isInterfered)
        assertTrue(interfered.sourceLabelAr.contains("بالشمس"))
    }
}
