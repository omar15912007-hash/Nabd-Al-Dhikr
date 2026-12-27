package com.nabdaldhikr.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * لوحة ألوان «المخطوطة المعاصرة» لتطبيق نبض الذكر
 */
@Immutable
data class NabdPalette(
    val isDark: Boolean,
    val bg: Color,
    val bgElevated: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderGold: Color,
    val gold: Color,
    val goldMuted: Color,
    val goldSoft: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val track: Color,
    val completed: Color,
    val completedSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val onGold: Color
)

/**
 * ليالي المحراب — Obsidian Pine & Antique Gold (متناغم مع شعار التطبيق)
 */
val DarkNabdPalette = NabdPalette(
    isDark = true,
    bg = Color(0xFF07120E),
    bgElevated = Color(0xFF0C1B15),
    surface = Color(0xFF10221B),
    surfaceElevated = Color(0xFF152C23),
    border = Color(0xFF1E3A2F),
    borderGold = Color(0x47D4B46A),
    gold = Color(0xFFD4B46A),
    goldMuted = Color(0xFFA68B4E),
    goldSoft = Color(0x1FD4B46A),
    inkPrimary = Color(0xFFF2ECE1),
    inkSecondary = Color(0xFF98A99F),
    inkMuted = Color(0xFF64786E),
    track = Color(0xFF1F3B30),
    completed = Color(0xFF59A878),
    completedSoft = Color(0x1F59A878),
    danger = Color(0xFFD96B6B),
    dangerSoft = Color(0x26D96B6B),
    warning = Color(0xFFD8A24A),
    warningSoft = Color(0x24D8A24A),
    onGold = Color(0xFF07120E)
)

/**
 * النهار الزمردي — Alabaster Sage & Royal Emerald + Antique Gold
 */
val LightNabdPalette = NabdPalette(
    isDark = false,
    bg = Color(0xFFF3F6F4),
    bgElevated = Color(0xFFE8EFEA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0xFFD7E2DC),
    borderGold = Color(0xFFCBB173),
    gold = Color(0xFF14533C),
    goldMuted = Color(0xFF8C6D2E),
    goldSoft = Color(0x1414533C),
    inkPrimary = Color(0xFF0F211B),
    inkSecondary = Color(0xFF475E54),
    inkMuted = Color(0xFF72877E),
    track = Color(0xFFDCE7E1),
    completed = Color(0xFF1E7E55),
    completedSoft = Color(0x1A1E7E55),
    danger = Color(0xFFB83B3B),
    dangerSoft = Color(0x1AB83B3B),
    warning = Color(0xFF9C6914),
    warningSoft = Color(0x1A9C6914),
    onGold = Color(0xFFFFFFFF)
)

// =====================================================================
// ثوابت التوافق الخلفي لشاشات القبلة والتحديث التلقائي (مرتبطة باللوحة الجديدة)
// =====================================================================
val ScreenBg = DarkNabdPalette.bg
val HeaderBg = DarkNabdPalette.bgElevated
val CardBg = DarkNabdPalette.surface
val CardBgElevated = DarkNabdPalette.surfaceElevated
val PrimaryGold = DarkNabdPalette.gold
val CompletedGreen = DarkNabdPalette.completed
val TextPrimary = DarkNabdPalette.inkPrimary
val TextSecondary = DarkNabdPalette.inkSecondary
val ProgressTrack = DarkNabdPalette.track
val DialogBg = DarkNabdPalette.surfaceElevated
val CardBorder = DarkNabdPalette.border
val GoldGlow = DarkNabdPalette.goldSoft
val AiSheetBg = DarkNabdPalette.bgElevated
val AiChipBg = DarkNabdPalette.surfaceElevated
val WarningAmber = DarkNabdPalette.warning

val ScreenGradient = Brush.verticalGradient(
    listOf(Color(0xFF06100C), DarkNabdPalette.bg, Color(0xFF06100C))
)
val CardGradient = Brush.verticalGradient(
    listOf(DarkNabdPalette.surfaceElevated, DarkNabdPalette.surface)
)
val GoldGradient = Brush.horizontalGradient(
    listOf(DarkNabdPalette.goldMuted, DarkNabdPalette.gold, Color(0xFFE4CEA0))
)
val CompletedGradient = Brush.horizontalGradient(
    listOf(Color(0xFF3E835A), DarkNabdPalette.completed, Color(0xFF73BC90))
)
