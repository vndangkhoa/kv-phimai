package com.phimai.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.phimai.android.data.repository.PhimAiRepository
import com.phimai.android.player.PlaybackManager
import com.phimai.android.ui.adaptive.ChromeInsets
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleEmptyState
import com.phimai.android.ui.components.AppleGlassSurface
import com.phimai.android.ui.components.AppleScrollEdgeFade
import com.phimai.android.ui.components.CenteredContent
import com.phimai.android.ui.components.FilmCard
import com.phimai.android.ui.components.FloatingMiniPlayer
import com.phimai.android.ui.components.GlassVariant
import com.phimai.android.ui.components.LocalSidebarOpen
import com.phimai.android.ui.components.MiniPlayer
import com.phimai.android.ui.components.PhimAiLogo
import com.phimai.android.ui.components.appleHoverHighlight
import com.phimai.android.ui.components.gridHorizontalSpacing
import com.phimai.android.ui.components.gridVerticalSpacing
import com.phimai.android.ui.components.rememberVideoGridCells
import com.phimai.android.ui.navigation.DesktopGlassSidebar
import com.phimai.android.ui.navigation.FloatingGlassBottomTabBar
import com.phimai.android.ui.navigation.FoldableVerticalGlassRail
import com.phimai.android.ui.navigation.PhimAiNavGraph
import com.phimai.android.ui.navigation.Screen
import com.phimai.android.ui.navigation.TabletTopGlassBar
import com.phimai.android.ui.navigation.handleNavTabClick
import com.phimai.android.ui.screens.search.SearchUiState
import com.phimai.android.ui.screens.search.SearchViewModel
import com.phimai.android.ui.theme.cinema
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import javax.inject.Inject

@HiltViewModel
class ShellViewModel @Inject constructor(
    val playbackManager: PlaybackManager,
    val fullscreenController: FullscreenController,
    val repository: PhimAiRepository
) : ViewModel()

@Composable
fun MainScreen() {
    val palette = cinema
    val navController = rememberNavController()
    val searchViewModel: SearchViewModel = hiltViewModel()
    val shellViewModel: ShellViewModel = hiltViewModel()

    var isSearchActive by remember { mutableStateOf(false) }
    val searchUiState by searchViewModel.uiState.collectAsState()
    val searchServerUrl by searchViewModel.serverUrl.collectAsState()
    val searchSavedIds by searchViewModel.savedIds.collectAsState()
    val searchProgress by searchViewModel.progressMap.collectAsState()

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val playbackManager = shellViewModel.playbackManager
    val nowPlaying by playbackManager.nowPlaying.collectAsState()
    val isPlayerFullscreen by shellViewModel.fullscreenController.isFullscreen.collectAsState()

    var onlineCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        runCatching { shellViewModel.repository.getStats() }
            .onSuccess { onlineCount = it.online }
    }

    val windowState = LocalWindowState.current
    var isSidebarOpen by remember(windowState.useDesktopSidebar) {
        mutableStateOf(windowState.useDesktopSidebar)
    }

    val isWatchRoute = currentRoute?.startsWith("watch/") == true
    val isChannelDetailRoute = currentRoute?.startsWith("channel/") == true
    val showMiniPlayer = remember(nowPlaying, currentRoute) {
        nowPlaying != null && !isWatchRoute
    }

    BackHandler(enabled = isSearchActive) {
        if (searchUiState.query.isNotEmpty()) {
            searchViewModel.onQueryChanged("")
            focusRequester.requestFocus()
        } else {
            isSearchActive = false
        }
    }

    val hideScaffoldChrome = isPlayerFullscreen || isWatchRoute
    val showDesktopOrExpandedSidebar = !hideScaffoldChrome &&
        (windowState.isDesktop || windowState.isTablet) && isSidebarOpen
    val showFoldableRail = !hideScaffoldChrome && windowState.useVerticalSideRail
    val showFloatingBottomBar = !hideScaffoldChrome && windowState.useBottomFloatingTabBar && !showDesktopOrExpandedSidebar
    val showTabletTopChrome = !hideScaffoldChrome && !showDesktopOrExpandedSidebar && !showFoldableRail &&
        (windowState.useTopFloatingTabBar || (windowState.isDesktop && !isSidebarOpen))
    val showMobileTopBrandBar = !hideScaffoldChrome && windowState.useBottomFloatingTabBar && !isChannelDetailRoute && !showDesktopOrExpandedSidebar
    val showFullSearch = isSearchActive && (searchUiState.hasSearched || searchUiState.isLoading || searchUiState.results.isNotEmpty() || searchUiState.query.isNotBlank())

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val topChromeHeight = when {
        hideScaffoldChrome -> 0.dp
        isSearchActive -> statusBarTop + 68.dp
        showTabletTopChrome -> statusBarTop + 66.dp
        showMobileTopBrandBar -> statusBarTop + 58.dp
        showFoldableRail || showDesktopOrExpandedSidebar -> statusBarTop + 12.dp
        else -> statusBarTop + 8.dp
    }
    val bottomChromeHeight = when {
        hideScaffoldChrome -> 0.dp
        showFloatingBottomBar -> navBarBottom + 86.dp + (if (showMiniPlayer) 72.dp else 0.dp)
        else -> navBarBottom + 16.dp
    }

    val onNavTabClick: (String) -> Unit = {
        isSearchActive = false
        searchViewModel.onQueryChanged("")
        focusManager.clearFocus()
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.obsidian)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val mod = ev.isCtrlPressed || ev.isMetaPressed
                when {
                    mod && ev.key == Key.K -> {
                        isSearchActive = true
                        true
                    }
                    mod && ev.key == Key.Comma -> {
                        handleNavTabClick(navController, Screen.Settings.route, currentRoute, onNavTabClick)
                        true
                    }
                    mod && ev.key == Key.B && (windowState.isDesktop || windowState.isTablet) -> {
                        isSidebarOpen = !isSidebarOpen
                        true
                    }
                    ev.key == Key.Slash && !isSearchActive && !isWatchRoute -> {
                        isSearchActive = true
                        true
                    }
                    ev.key == Key.Escape && isSearchActive -> {
                        isSearchActive = false
                        searchViewModel.onQueryChanged("")
                        focusManager.clearFocus()
                        true
                    }
                    else -> false
                }
            }
    ) {
        if (showFoldableRail) {
            FoldableVerticalGlassRail(
                navController = navController,
                onSearchClick = { isSearchActive = true },
                onTabClick = onNavTabClick
            )
        }

        AnimatedVisibility(
            visible = showDesktopOrExpandedSidebar,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            DesktopGlassSidebar(
                navController = navController,
                onlineCount = onlineCount,
                onCollapseClick = { isSidebarOpen = false },
                onSearchClick = { isSearchActive = true },
                onTabClick = onNavTabClick
            )
        }

        CompositionLocalProvider(
            LocalChromeInsets provides ChromeInsets(topPadding = topChromeHeight, bottomPadding = bottomChromeHeight),
            LocalSidebarOpen provides showDesktopOrExpandedSidebar
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Edge-to-edge Content Layer flowing beneath floating Liquid Glass bars
                if (showFullSearch) {
                    SearchResultsGrid(
                        uiState = searchUiState,
                        serverUrl = searchServerUrl,
                        savedIds = searchSavedIds,
                        progressMap = searchProgress,
                        onFilmClick = { id ->
                            isSearchActive = false
                            searchViewModel.onQueryChanged("")
                            navController.navigate(Screen.Watch.createRoute(id))
                        },
                        onToggleSave = { searchViewModel.toggleSave(it) },
                        onChannelClick = { ch ->
                            isSearchActive = false
                            searchViewModel.onQueryChanged("")
                            navController.navigate(Screen.ChannelDetail.createRoute(ch))
                        }
                    )
                } else {
                    PhimAiNavGraph(navController = navController)
                }

                // Subtle scroll edge dissolves under top & bottom floating Liquid Glass layers
                if (!hideScaffoldChrome && (showMobileTopBrandBar || showTabletTopChrome || isSearchActive)) {
                    AppleScrollEdgeFade(
                        isTop = true,
                        height = topChromeHeight + 12.dp,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                if (showFloatingBottomBar) {
                    AppleScrollEdgeFade(
                        isTop = false,
                        height = navBarBottom + 96.dp,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                // Floating Top Functional Chrome Layer
                if (!hideScaffoldChrome) {
                    when {
                        isSearchActive -> {
                            FloatingGlassSearchHeader(
                                query = searchUiState.query,
                                focusRequester = focusRequester,
                                onQueryChange = { searchViewModel.onQueryChanged(it) },
                                onSubmit = {
                                    searchViewModel.searchImmediate(searchUiState.query)
                                    focusManager.clearFocus()
                                },
                                onBack = {
                                    if (searchUiState.query.isNotEmpty()) {
                                        searchViewModel.onQueryChanged("")
                                        focusRequester.requestFocus()
                                    } else {
                                        isSearchActive = false
                                        focusManager.clearFocus()
                                    }
                                },
                                onClear = {
                                    searchViewModel.onQueryChanged("")
                                    focusRequester.requestFocus()
                                },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                        showTabletTopChrome -> {
                            TabletTopGlassBar(
                                navController = navController,
                                isSidebarOpen = isSidebarOpen,
                                showTabPill = windowState.isTablet,
                                onToggleSidebar = { isSidebarOpen = !isSidebarOpen },
                                onSearchClick = { isSearchActive = true },
                                onTabClick = onNavTabClick,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                        showMobileTopBrandBar -> {
                            MobileFloatingTopHeader(
                                onlineCount = if (windowState.isWide && onlineCount > 0) onlineCount else null,
                                onSearchClick = { isSearchActive = true },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                    }
                }

                // Floating Bottom Chrome Layer (Mobile/Foldable Portrait Tab Bar + MiniPlayer)
                if (showFloatingBottomBar) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            nowPlaying?.let { np ->
                                MiniPlayer(
                                    nowPlaying = np,
                                    player = playbackManager.player,
                                    onOpen = {
                                        navController.navigate(Screen.Watch.createRoute(np.filmId)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onClose = { playbackManager.stopAndClear() },
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                        FloatingGlassBottomTabBar(
                            navController = navController,
                            onTabClick = onNavTabClick
                        )
                    }
                }

                // Wide-screen Corner Floating MiniPlayer (Foldable Landscape / Tablet / Desktop)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showMiniPlayer && !showFloatingBottomBar && !hideScaffoldChrome,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = navBarBottom + 18.dp)
                ) {
                    nowPlaying?.let { np ->
                        FloatingMiniPlayer(
                            nowPlaying = np,
                            player = playbackManager.player,
                            onOpen = {
                                navController.navigate(Screen.Watch.createRoute(np.filmId)) {
                                    launchSingleTop = true
                                }
                            },
                            onClose = { playbackManager.stopAndClear() }
                        )
                    }
                }
            }
        }
    }

    if (isSearchActive) {
        LaunchedEffect(isSearchActive) {
            runCatching {
                delay(100)
                focusRequester.requestFocus()
            }
        }
    }
}

@Composable
private fun MobileFloatingTopHeader(
    onlineCount: Int?,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = cinema
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = RoundedCornerShape(100.dp),
            shadowElevation = 10.dp
        ) {
            PhimAiLogo(
                iconSize = 24.dp,
                showWordmark = true,
                show4KBadge = true,
                onlineCount = onlineCount,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = CircleShape,
            shadowElevation = 10.dp,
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

@Composable
private fun FloatingGlassSearchHeader(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = cinema
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        AppleGlassSurface(
            variant = GlassVariant.Regular,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = palette.ivory
                    )
                }
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            "Tìm kiếm phim AI, kênh, thể loại...",
                            color = palette.textMuted,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = palette.ivory,
                        unfocusedTextColor = palette.ivory,
                        cursorColor = palette.gold
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() })
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Xóa từ khóa",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultsGrid(
    uiState: SearchUiState,
    serverUrl: String,
    savedIds: Set<String>,
    progressMap: Map<String, Float>,
    onFilmClick: (String) -> Unit,
    onToggleSave: (com.phimai.android.data.model.Film) -> Unit,
    onChannelClick: (String) -> Unit
) {
    val palette = cinema
    val chromeInsets = LocalChromeInsets.current

    CenteredContent {
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.gold)
            }
            uiState.error != null -> AppleEmptyState(
                icon = Icons.Filled.SearchOff,
                title = "Không thể tìm kiếm",
                subtitle = uiState.error ?: "Vui lòng kiểm tra kết nối máy chủ PhimAI."
            )
            uiState.hasSearched && uiState.results.isEmpty() -> AppleEmptyState(
                icon = Icons.Filled.SearchOff,
                title = "Không tìm thấy kết quả",
                subtitle = "Thử tìm với tên phim, thể loại hoặc kênh studio khác cho \"${uiState.query}\"."
            )
            else -> LazyVerticalGrid(
                columns = rememberVideoGridCells(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = chromeInsets.topPadding + 8.dp,
                    bottom = chromeInsets.bottomPadding + 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing()),
                verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing())
            ) {
                items(uiState.results, key = { it.id }) { film ->
                    FilmCard(
                        film = film,
                        serverUrl = serverUrl,
                        isSaved = film.id in savedIds,
                        progressFraction = progressMap[film.id],
                        onFilmClick = { clicked -> onFilmClick(clicked.id) },
                        onToggleSave = onToggleSave,
                        onChannelClick = onChannelClick
                    )
                }
            }
        }
    }
}
