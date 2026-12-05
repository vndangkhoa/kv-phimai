package com.phimai.android

import com.phimai.android.ui.adaptive.FoldPosture
import com.phimai.android.ui.adaptive.WidthClass
import com.phimai.android.ui.adaptive.computeWindowState
import com.phimai.android.ui.components.channelGridColumnCount
import com.phimai.android.ui.components.videoGridColumnCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowStateTest {

    @Test
    fun compactPhoneLayoutUsesFloatingBottomTabBarAndSingleColumn() {
        val state = computeWindowState(widthDp = 412, heightDp = 915)
        assertEquals(WidthClass.Compact, state.widthClass)
        assertTrue(state.isCompact)
        assertFalse(state.isWide)
        assertTrue(state.useBottomFloatingTabBar)
        assertFalse(state.useVerticalSideRail)
        assertFalse(state.useTopFloatingTabBar)
        assertFalse(state.useDesktopSidebar)
        assertEquals(1, videoGridColumnCount(state))
        assertEquals(1, channelGridColumnCount(state))
    }

    @Test
    fun mediumFoldablePortraitLayoutUsesTwoEvenColumns() {
        val state = computeWindowState(widthDp = 680, heightDp = 840)
        assertEquals(WidthClass.Medium, state.widthClass)
        assertTrue(state.isWide)
        assertTrue(state.useBottomFloatingTabBar)
        assertTrue(state.isFoldablePortraitWatch)
        assertFalse(state.useVerticalSideRail)
        assertFalse(state.useDesktopSidebar)
        assertEquals(2, videoGridColumnCount(state))
        assertEquals(2, channelGridColumnCount(state))
    }

    @Test
    fun mediumFoldableLandscapeUsesVerticalSideRailAndTwoColumns() {
        val state = computeWindowState(widthDp = 820, heightDp = 520)
        assertEquals(WidthClass.Medium, state.widthClass)
        assertTrue(state.useVerticalSideRail)
        assertFalse(state.useBottomFloatingTabBar)
        assertTrue(state.isLandscapeTwoPaneWatch)
        assertEquals(2, videoGridColumnCount(state))
    }

    @Test
    fun expandedTabletLandscapeUsesTopFloatingTabBarAndSplitView() {
        val state = computeWindowState(widthDp = 1024, heightDp = 768)
        assertEquals(WidthClass.Expanded, state.widthClass)
        assertTrue(state.isTablet)
        assertTrue(state.useTopFloatingTabBar)
        assertTrue(state.useSplitView)
        assertFalse(state.useDesktopSidebar)
        assertTrue(state.isLandscapeTwoPaneWatch)
        assertEquals(3, videoGridColumnCount(state))
        assertEquals(2, channelGridColumnCount(state))
    }

    @Test
    fun desktopModeUsesSidebarSplitViewAndFourPlusColumns() {
        val state = computeWindowState(widthDp = 1280, heightDp = 720)
        assertEquals(WidthClass.Desktop, state.widthClass)
        assertTrue(state.isDesktop)
        assertTrue(state.useDesktopSidebar)
        assertTrue(state.useSplitView)
        assertTrue(state.useNavigationRail)
        assertFalse(state.useTopFloatingTabBar)
        assertEquals(4, videoGridColumnCount(state))
        assertEquals(3, channelGridColumnCount(state))
    }

    @Test
    fun foldableTabletopPosturePreservesHorizontalHinge() {
        val state = computeWindowState(
            widthDp = 840,
            heightDp = 720,
            isHalfOpened = true,
            isHorizontalHinge = true,
            hingeTopDp = 350f,
            hingeHeightDp = 12f
        )
        assertEquals(FoldPosture.Tabletop, state.foldPosture)
        assertTrue(state.isTabletop)
        assertEquals(350f, state.hingeTopDp, 0.01f)
        assertEquals(12f, state.hingeHeightDp, 0.01f)
        assertEquals(0f, state.hingeStartDp, 0.01f)
    }

    @Test
    fun foldableBookPostureEnforcesEvenColumnsAndTwoPaneWatch() {
        val state = computeWindowState(
            widthDp = 860,
            heightDp = 900,
            isHalfOpened = true,
            isHorizontalHinge = false,
            hingeStartDp = 422f,
            hingeWidthDp = 16f
        )
        assertEquals(FoldPosture.Book, state.foldPosture)
        assertTrue(state.isBook)
        assertTrue(state.useSplitView)
        assertTrue(state.isLandscapeTwoPaneWatch)
        assertFalse(state.isFoldablePortraitWatch)
        assertEquals(2, videoGridColumnCount(state))
        assertEquals(422f, state.hingeStartDp, 0.01f)
        assertEquals(16f, state.hingeWidthDp, 0.01f)
    }
}
