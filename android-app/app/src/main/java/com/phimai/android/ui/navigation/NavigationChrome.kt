package com.phimai.android.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.components.AppleGlassSurface
import com.phimai.android.ui.components.AppleInsetDivider
import com.phimai.android.ui.components.DesktopSidebarWidthDp
import com.phimai.android.ui.components.GlassVariant
import com.phimai.android.ui.components.PhimAiLogo
import com.phimai.android.ui.components.VerticalRailWidthDp
import com.phimai.android.ui.components.appleHoverHighlight
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val topLevelTabs = listOf(
    TopLevelTab(Screen.Home.route, "Trang chủ", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelTab(Screen.Channels.route, "Kênh", Icons.Filled.Tv, Icons.Outlined.Tv),
    TopLevelTab(Screen.Hot.route, "Thịnh hành", Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    TopLevelTab(Screen.Library.route, "Thư viện", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    TopLevelTab(Screen.Settings.route, "Cài đặt", Icons.Filled.Settings, Icons.Outlined.Settings)
)

internal fun handleNavTabClick(
    navController: NavController,
    route: String,
    currentRoute: String?,
    onTabClick: (String) -> Unit
) {
    onTabClick(route)
    if (currentRoute == route) {
        TabReselect.notify(route)
    } else if (navController.popBackStack(route, inclusive = false)) {
        // popped back to existing tab destination
    } else {
        navController.navigate(route) {
            popUpTo(Screen.Home.route)
            launchSingleTop = true
        }
    }
}

private fun isTabSelected(tab: TopLevelTab, currentRoute: String?): Boolean =
    currentRoute == tab.route ||
        (tab.route == Screen.Channels.route && currentRoute?.startsWith("channel/") == true)

/**
 * iOS & Foldable Portrait floating Liquid Glass capsule tab bar.
 */
@Composable
fun FloatingGlassBottomTabBar(
    navController: NavController,
    modifier: Modifier = Modifier,
    onTabClick: (String) -> Unit = {}
) {
    val palette = cinema
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = RoundedCornerShape(32.dp),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(62.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                topLevelTabs.forEach { tab ->
                    val selected = isTabSelected(tab, currentRoute)
                    val fgColor = if (selected) palette.gold else palette.textSecondary
                    val pillShape = RoundedCornerShape(24.dp)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(pillShape)
                            .background(if (selected) palette.goldMuted else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                handleNavTabClick(navController, tab.route, currentRoute, onTabClick)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = fgColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = fgColor,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Foldable Landscape / iPhone Duo vertical Liquid Glass side rail preserving full vertical content height.
 */
@Composable
fun FoldableVerticalGlassRail(
    navController: NavController,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTabClick: (String) -> Unit = {}
) {
    val palette = cinema
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(
                WindowInsets.systemBars.only(
                    WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
                )
            )
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
    ) {
        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 16.dp,
            modifier = Modifier
                .width((VerticalRailWidthDp - 10).dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.slateRaised)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Tìm kiếm",
                        tint = palette.ivory,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = isTabSelected(tab, currentRoute)
                        val fgColor = if (selected) palette.gold else palette.textSecondary
                        val pillShape = RoundedCornerShape(14.dp)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(pillShape)
                                .background(if (selected) palette.goldMuted else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    handleNavTabClick(navController, tab.route, currentRoute, onTabClick)
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = fgColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = fgColor,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * iPadOS / Tablet top floating Liquid Glass tab bar pill + sidebar toggle + trailing search action.
 */
@Composable
fun TabletTopGlassBar(
    navController: NavController,
    isSidebarOpen: Boolean,
    showTabPill: Boolean,
    onToggleSidebar: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTabClick: (String) -> Unit = {}
) {
    val palette = cinema
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = CircleShape,
            shadowElevation = 12.dp,
            modifier = Modifier.size(44.dp)
        ) {
            IconButton(
                onClick = onToggleSidebar,
                modifier = Modifier
                    .fillMaxSize()
                    .appleHoverHighlight(CircleShape)
            ) {
                Icon(
                    imageVector = if (isSidebarOpen) Icons.AutoMirrored.Filled.MenuOpen else Icons.Filled.Menu,
                    contentDescription = if (isSidebarOpen) "Ẩn thanh bên" else "Hiện thanh bên",
                    tint = palette.ivory,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (showTabPill) {
            AppleGlassSurface(
                variant = GlassVariant.Regular,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 14.dp,
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = isTabSelected(tab, currentRoute)
                        val fgColor = if (selected) palette.gold else palette.textSecondary
                        val pillShape = RoundedCornerShape(22.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .clip(pillShape)
                                .background(if (selected) palette.goldMuted else Color.Transparent)
                                .appleHoverHighlight(pillShape)
                                .clickable {
                                    handleNavTabClick(navController, tab.route, currentRoute, onTabClick)
                                }
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = fgColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tab.label,
                                color = fgColor,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = CircleShape,
            shadowElevation = 12.dp,
            modifier = Modifier.size(44.dp)
        ) {
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .fillMaxSize()
                    .appleHoverHighlight(CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Tìm kiếm",
                    tint = palette.ivory,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * macOS / Desktop collapsible 2-level Liquid Glass Sidebar.
 * All navigation + categories live inside the scrollable column so nothing pins awkwardly to bottom edge.
 */
@Composable
fun DesktopGlassSidebar(
    navController: NavController,
    onlineCount: Int,
    onCollapseClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTabClick: (String) -> Unit = {}
) {
    val palette = cinema
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val activeCategory by CategoryNav.selectedCategory.collectAsState()

    Row(modifier = modifier.fillMaxHeight()) {
        Box(
            modifier = Modifier
                .width(DesktopSidebarWidthDp.dp)
                .fillMaxHeight()
                .background(palette.glassRegularFill)
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
                    )
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhimAiLogo(
                            iconSize = 24.dp,
                            showWordmark = true,
                            show4KBadge = true,
                            onlineCount = null
                        )
                        IconButton(
                            onClick = onCollapseClick,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .appleHoverHighlight(CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuOpen,
                                contentDescription = "Thu gọn thanh bên",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.slateRaised,
                        border = BorderStroke(0.5.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .appleHoverHighlight(RoundedCornerShape(12.dp))
                            .clickable { onSearchClick() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Tìm kiếm…",
                                    color = palette.textMuted,
                                    fontSize = 13.5.sp
                                )
                            }
                            Text(
                                text = "Ctrl K",
                                color = palette.textDisabled,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.slate)
                                    .border(0.5.dp, palette.border, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                item {
                    SidebarGroupLabel("KHÁM PHÁ")
                }

                val exploreTabs = topLevelTabs.filter { it.route != Screen.Settings.route }
                items(exploreTabs, key = { "nav_${it.route}" }) { tab ->
                    val selected = isTabSelected(tab, currentRoute)
                    SidebarNavRow(
                        label = tab.label,
                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        selected = selected,
                        onClick = { handleNavTabClick(navController, tab.route, currentRoute, onTabClick) }
                    )
                }

                item {
                    Spacer(Modifier.height(10.dp))
                    AppleInsetDivider(startInset = 4.dp)
                    Spacer(Modifier.height(10.dp))
                    SidebarGroupLabel("THỂ LOẠI")
                }

                items(PhimAiUtils.CAT_ORDER, key = { "cat_$it" }) { cat ->
                    val label = PhimAiUtils.CAT_LABEL[cat] ?: cat
                    val selected = currentRoute == Screen.Home.route && activeCategory == cat
                    SidebarNavRow(
                        label = label,
                        icon = Icons.Outlined.MovieFilter,
                        selected = selected,
                        onClick = {
                            CategoryNav.select(cat)
                            if (currentRoute != Screen.Home.route) {
                                handleNavTabClick(navController, Screen.Home.route, currentRoute, onTabClick)
                            } else {
                                onTabClick(Screen.Home.route)
                            }
                        }
                    )
                }
            }
                AppleInsetDivider(startInset = 12.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    val settingsTab = topLevelTabs.first { it.route == Screen.Settings.route }
                    val selected = isTabSelected(settingsTab, currentRoute)
                    SidebarNavRow(
                        label = settingsTab.label,
                        icon = if (selected) settingsTab.selectedIcon else settingsTab.unselectedIcon,
                        selected = selected,
                        onClick = {
                            handleNavTabClick(navController, settingsTab.route, currentRoute, onTabClick)
                        }
                    )
                }
            }
        }
        VerticalDivider(thickness = 0.5.dp, color = palette.border)
    }
}

@Composable
private fun SidebarGroupLabel(title: String) {
    Text(
        text = title,
        color = cinema.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun SidebarNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = cinema
    val shape = RoundedCornerShape(10.dp)
    val fgColor = if (selected) palette.gold else palette.ivory

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(shape)
            .background(if (selected) palette.goldMuted else Color.Transparent)
            .appleHoverHighlight(shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.gold else palette.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = fgColor,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
