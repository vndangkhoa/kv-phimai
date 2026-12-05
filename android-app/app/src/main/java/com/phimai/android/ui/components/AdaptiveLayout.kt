package com.phimai.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.phimai.android.ui.adaptive.LocalWidthClass
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.adaptive.WidthClass
import com.phimai.android.ui.adaptive.WindowState

const val DesktopSidebarWidthDp = 248
const val VerticalRailWidthDp = 80
const val NavRailWidthDp = 88
const val WideGridPaddingDp = 20
const val WideGridSpacingDp = 16
const val MaxGridContentWidthDp = 2400
const val MaxReadableWidthDp = 760

val LocalSidebarOpen = compositionLocalOf { false }

private fun availableGridWidthDp(windowState: WindowState, sidebarOpen: Boolean): Int {
    val chromeWidth = when {
        windowState.useVerticalSideRail -> VerticalRailWidthDp
        sidebarOpen -> DesktopSidebarWidthDp
        else -> 0
    }
    return (windowState.widthDp - chromeWidth - 2 * WideGridPaddingDp).coerceAtLeast(320)
}

/**
 * Film grid columns across Mobile, Foldable, Tablet & Desktop.
 * Enforces even column counts (2) when unfolded on Foldable / Book hinge posture
 * so cards split cleanly across the center fold (designing-for-iphone-duo.md).
 */
fun videoGridColumnCount(
    windowState: WindowState,
    sidebarOpen: Boolean = windowState.useDesktopSidebar
): Int = when {
    windowState.isBook -> 2
    windowState.widthClass == WidthClass.Compact -> 1
    windowState.widthClass == WidthClass.Medium -> 2
    windowState.widthClass == WidthClass.Expanded -> if (sidebarOpen && windowState.widthDp < 1000) 2 else 3
    else -> { // Desktop >= 1100dp
        val avail = availableGridWidthDp(windowState, sidebarOpen)
        if (avail >= 1400) 5 else 4
    }
}

fun videoGridColumnCount(windowState: WindowState): Int =
    videoGridColumnCount(windowState, sidebarOpen = windowState.useDesktopSidebar)

fun channelGridColumnCount(
    windowState: WindowState,
    sidebarOpen: Boolean = windowState.useDesktopSidebar
): Int = when {
    windowState.isBook -> 2
    windowState.widthClass == WidthClass.Compact -> 1
    windowState.widthClass == WidthClass.Medium -> 2
    windowState.widthClass == WidthClass.Expanded -> 2
    else -> {
        val avail = availableGridWidthDp(windowState, sidebarOpen)
        (avail / 360f).toInt().coerceIn(3, 4)
    }
}

fun channelGridColumnCount(windowState: WindowState): Int =
    channelGridColumnCount(windowState, sidebarOpen = windowState.useDesktopSidebar)

@Composable
fun rememberVideoGridCells(): GridCells {
    val ws = LocalWindowState.current
    val sidebarOpen = LocalSidebarOpen.current
    return remember(ws.widthClass, ws.widthDp, ws.isBook, ws.useVerticalSideRail, sidebarOpen) {
        GridCells.Fixed(videoGridColumnCount(ws, sidebarOpen))
    }
}

@Composable
fun rememberChannelGridCells(): GridCells {
    val ws = LocalWindowState.current
    val sidebarOpen = LocalSidebarOpen.current
    return remember(ws.widthClass, ws.widthDp, ws.isBook, ws.useVerticalSideRail, sidebarOpen) {
        GridCells.Fixed(channelGridColumnCount(ws, sidebarOpen))
    }
}

@Composable
fun gridHorizontalSpacing(): Dp =
    if (LocalWidthClass.current.isWide) WideGridSpacingDp.dp else 12.dp

@Composable
fun gridVerticalSpacing(): Dp =
    if (LocalWidthClass.current.isWide) 22.dp else 18.dp

@Composable
fun CenteredContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = MaxGridContentWidthDp.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxSize(),
            content = content
        )
    }
}
