package com.phimai.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Apple HIG dual-mode semantic color system for PhimAI:
 * - Dark: Apple TV OLED Black (#000000) + Elevated Slate (#1C1C1E / #2C2C2E) + Tungsten Gold (#FFD875)
 * - Light: Apple Studio Crisp White (#FFFFFF) + Grouped Gray (#F2F2F7) + Deep Amber Accent (#B45309)
 */
@Immutable
data class CinemaNoirColors(
    val isDark: Boolean = true,
    val obsidian: Color = Color(0xFF000000),
    val backgroundGrouped: Color = Color(0xFF000000),
    val slate: Color = Color(0xFF1C1C1E),
    val slateRaised: Color = Color(0xFF2C2C2E),
    val surfaceTertiary: Color = Color(0xFF3A3A3C),
    val gold: Color = Color(0xFFFFD875),
    val accentOnGold: Color = Color(0xFF000000),
    val goldMuted: Color = Color(0x29FFD875),
    val amber: Color = Color(0xFFE6B949),
    val crimson: Color = Color(0xFFFF453A),
    val crimsonSoft: Color = Color(0xFFFF6961),
    val crimsonMuted: Color = Color(0x2EFF453A),
    val emerald: Color = Color(0xFF30D158),
    val ivory: Color = Color(0xFFF5F5F7),
    val textSecondary: Color = Color(0xFFAEAEB2),
    val textMuted: Color = Color(0xFF8E8E93),
    val textDisabled: Color = Color(0xFF636366),
    val border: Color = Color(0x24FFFFFF),
    val borderEmphasized: Color = Color(0x42FFFFFF),
    val overlay: Color = Color(0xC7000000),
    val info: Color = Color(0xFF0A84FF),
    val glassRegularFill: Color = Color(0xEE18181C),
    val glassClearFill: Color = Color(0x66121216),
    val glassTopBorder: Color = Color(0x47FFFFFF),
    val glassBottomBorder: Color = Color(0x16FFFFFF),
    val segmentedTrack: Color = Color(0xFF1C1C1E),
    val segmentedThumb: Color = Color(0xFF3A3A3C),
    val hoverOverlay: Color = Color(0x14FFFFFF),
    val shadowColor: Color = Color(0x66000000)
)

val CinemaDarkPalette = CinemaNoirColors(isDark = true)

val CinemaLightPalette = CinemaNoirColors(
    isDark = false,
    obsidian = Color(0xFFFFFFFF),
    backgroundGrouped = Color(0xFFF2F2F7),
    slate = Color(0xFFFFFFFF),
    slateRaised = Color(0xFFF2F2F7),
    surfaceTertiary = Color(0xFFE5E5EA),
    gold = Color(0xFFB45309),
    accentOnGold = Color(0xFFFFFFFF),
    goldMuted = Color(0x1FB45309),
    amber = Color(0xFFC2410C),
    crimson = Color(0xFFD70015),
    crimsonSoft = Color(0xFFD70015),
    crimsonMuted = Color(0x1FD70015),
    emerald = Color(0xFF248A3D),
    ivory = Color(0xFF1C1C1E),
    textSecondary = Color(0xFF48484A),
    textMuted = Color(0xFF636366),
    textDisabled = Color(0xFF8E8E93),
    border = Color(0x1A000000),
    borderEmphasized = Color(0x33000000),
    overlay = Color(0x88000000),
    info = Color(0xFF007AFF),
    glassRegularFill = Color(0xF5FAFAFC),
    glassClearFill = Color(0x73141418),
    glassTopBorder = Color(0xCCFFFFFF),
    glassBottomBorder = Color(0x1F000000),
    segmentedTrack = Color(0xFFE5E5EA),
    segmentedThumb = Color(0xFFFFFFFF),
    hoverOverlay = Color(0x0F000000),
    shadowColor = Color(0x26000000)
)

val CinemaPalette = CinemaDarkPalette

object CinemaRadius {
    val inner = 8.dp
    val element = 12.dp
    val container = 16.dp
    val page = 22.dp
    val pill = 100.dp
}

val LocalCinemaNoir = staticCompositionLocalOf { CinemaDarkPalette }
