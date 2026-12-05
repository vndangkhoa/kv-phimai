package com.phimai.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val CinemaDarkColorScheme = darkColorScheme(
    primary = CinemaDarkPalette.gold,
    onPrimary = CinemaDarkPalette.accentOnGold,
    primaryContainer = CinemaDarkPalette.goldMuted.compositeOver(CinemaDarkPalette.slate),
    onPrimaryContainer = CinemaDarkPalette.gold,
    secondary = CinemaDarkPalette.amber,
    onSecondary = CinemaDarkPalette.accentOnGold,
    secondaryContainer = CinemaDarkPalette.slateRaised,
    onSecondaryContainer = CinemaDarkPalette.ivory,
    tertiary = CinemaDarkPalette.crimson,
    onTertiary = CinemaDarkPalette.ivory,
    background = CinemaDarkPalette.obsidian,
    onBackground = CinemaDarkPalette.ivory,
    surface = CinemaDarkPalette.slate,
    onSurface = CinemaDarkPalette.ivory,
    surfaceVariant = CinemaDarkPalette.slateRaised,
    onSurfaceVariant = CinemaDarkPalette.textSecondary,
    surfaceContainerLowest = CinemaDarkPalette.obsidian,
    surfaceContainerLow = CinemaDarkPalette.slate,
    surfaceContainer = CinemaDarkPalette.slate,
    surfaceContainerHigh = CinemaDarkPalette.slateRaised,
    surfaceContainerHighest = CinemaDarkPalette.surfaceTertiary,
    outline = CinemaDarkPalette.borderEmphasized.compositeOver(CinemaDarkPalette.obsidian),
    outlineVariant = CinemaDarkPalette.border.compositeOver(CinemaDarkPalette.obsidian),
    error = CinemaDarkPalette.crimson,
    onError = CinemaDarkPalette.ivory,
    errorContainer = CinemaDarkPalette.crimsonMuted.compositeOver(CinemaDarkPalette.obsidian),
    onErrorContainer = CinemaDarkPalette.crimsonSoft,
    scrim = CinemaDarkPalette.overlay
)

private val CinemaLightColorScheme = lightColorScheme(
    primary = CinemaLightPalette.gold,
    onPrimary = CinemaLightPalette.accentOnGold,
    primaryContainer = CinemaLightPalette.goldMuted.compositeOver(CinemaLightPalette.slate),
    onPrimaryContainer = CinemaLightPalette.gold,
    secondary = CinemaLightPalette.amber,
    onSecondary = CinemaLightPalette.accentOnGold,
    secondaryContainer = CinemaLightPalette.slateRaised,
    onSecondaryContainer = CinemaLightPalette.ivory,
    tertiary = CinemaLightPalette.crimson,
    onTertiary = Color.White,
    background = CinemaLightPalette.obsidian,
    onBackground = CinemaLightPalette.ivory,
    surface = CinemaLightPalette.slate,
    onSurface = CinemaLightPalette.ivory,
    surfaceVariant = CinemaLightPalette.slateRaised,
    onSurfaceVariant = CinemaLightPalette.textSecondary,
    surfaceContainerLowest = CinemaLightPalette.obsidian,
    surfaceContainerLow = CinemaLightPalette.backgroundGrouped,
    surfaceContainer = CinemaLightPalette.slate,
    surfaceContainerHigh = CinemaLightPalette.slateRaised,
    surfaceContainerHighest = CinemaLightPalette.surfaceTertiary,
    outline = CinemaLightPalette.borderEmphasized.compositeOver(CinemaLightPalette.obsidian),
    outlineVariant = CinemaLightPalette.border.compositeOver(CinemaLightPalette.obsidian),
    error = CinemaLightPalette.crimson,
    onError = Color.White,
    errorContainer = CinemaLightPalette.crimsonMuted.compositeOver(CinemaLightPalette.obsidian),
    onErrorContainer = CinemaLightPalette.crimson,
    scrim = CinemaLightPalette.overlay
)

val CinemaShapes = Shapes(
    extraSmall = RoundedCornerShape(CinemaRadius.inner),
    small = RoundedCornerShape(CinemaRadius.element),
    medium = RoundedCornerShape(CinemaRadius.container),
    large = RoundedCornerShape(CinemaRadius.page),
    extraLarge = RoundedCornerShape(CinemaRadius.page)
)

@Composable
fun PhimAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) CinemaDarkPalette else CinemaLightPalette
    val colorScheme = if (darkTheme) CinemaDarkColorScheme else CinemaLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalCinemaNoir provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhimAiTypography,
            shapes = CinemaShapes,
            content = content
        )
    }
}

val cinema: CinemaNoirColors
    @Composable get() = LocalCinemaNoir.current
