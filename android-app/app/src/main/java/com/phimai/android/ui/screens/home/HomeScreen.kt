package com.phimai.android.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.phimai.android.R
import com.phimai.android.data.model.Film
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleEmptyState
import com.phimai.android.ui.components.AppleGlassSurface
import com.phimai.android.ui.components.ApplePillChip
import com.phimai.android.ui.components.CenteredContent
import com.phimai.android.ui.components.FilmCard
import com.phimai.android.ui.components.GlassVariant
import com.phimai.android.ui.components.LocalSidebarOpen
import com.phimai.android.ui.components.gridHorizontalSpacing
import com.phimai.android.ui.components.gridVerticalSpacing
import com.phimai.android.ui.components.rememberVideoGridCells
import com.phimai.android.ui.navigation.Screen
import com.phimai.android.ui.navigation.TabReselect
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onFilmClick: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val palette = cinema
    val state by viewModel.uiState.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    val gridState = rememberLazyGridState()
    val chromeInsets = LocalChromeInsets.current
    val windowState = LocalWindowState.current
    val sidebarOpen = LocalSidebarOpen.current

    LaunchedEffect(Unit) {
        TabReselect.events.collect { route ->
            if (route == Screen.Home.route) {
                gridState.animateScrollToItem(0)
                viewModel.loadInitial(refresh = true)
            }
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val total = layout.totalItemsCount
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 8
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    val heroFilms = remember(state.displayFilms) {
        state.displayFilms.take(5)
    }
    val gridFilms = remember(state.displayFilms, heroFilms) {
        if (heroFilms.size >= 3) state.displayFilms.drop(1) else state.displayFilms
    }
    val hPad = if (windowState.isWide) 20.dp else 16.dp

    CenteredContent {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadInitial(refresh = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.isLoading && state.displayFilms.isEmpty() -> {
                    LazyVerticalGrid(
                        columns = rememberVideoGridCells(),
                        contentPadding = PaddingValues(
                            start = hPad,
                            end = hPad,
                            top = chromeInsets.topPadding + 8.dp,
                            bottom = chromeInsets.bottomPadding + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing()),
                        verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing())
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.45f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.slateRaised)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (windowState.isWide) Modifier.height(280.dp)
                                            else Modifier.aspectRatio(16f / 10f)
                                        )
                                        .clip(RoundedCornerShape(CinemaRadius.page))
                                        .background(palette.slateRaised)
                                )
                            }
                        }
                        items(6) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(CinemaRadius.container))
                                        .background(palette.slateRaised)
                                )
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.82f)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(palette.slateRaised)
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.48f)
                                        .height(13.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(palette.slate)
                                )
                            }
                        }
                    }
                }

                state.error != null && state.displayFilms.isEmpty() -> {
                    AppleEmptyState(
                        icon = Icons.Filled.CloudOff,
                        title = "Không kết nối được máy chủ",
                        subtitle = state.error ?: "Kiểm tra kết nối mạng hoặc địa chỉ máy chủ PhimAI trong Cài đặt.",
                        actionLabel = "Thử lại",
                        onAction = { viewModel.loadInitial() },
                        modifier = Modifier.padding(top = chromeInsets.topPadding, bottom = chromeInsets.bottomPadding)
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = rememberVideoGridCells(),
                        contentPadding = PaddingValues(
                            start = hPad,
                            end = hPad,
                            top = chromeInsets.topPadding + 8.dp,
                            bottom = chromeInsets.bottomPadding + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing()),
                        verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing())
                    ) {
                        // Editorial Apple Large Title Header
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Khám phá",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = palette.ivory
                                )
                                val subtitle = buildString {
                                    val count = state.catCounts["all"] ?: state.total
                                    if (count > 0) append("$count phim AI chọn lọc")
                                    else append("Rạp phim AI 4K • Cập nhật liên tục")
                                    if (state.selectedCat != "all") {
                                        append(" • ")
                                        append(PhimAiUtils.CAT_LABEL[state.selectedCat] ?: state.selectedCat)
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    color = palette.textMuted,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        // Spotlight Hero Carousel
                        if (heroFilms.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SpotlightHeroCarousel(
                                    films = heroFilms,
                                    serverUrl = serverUrl,
                                    savedIds = savedIds,
                                    isWide = windowState.isWide,
                                    onWatchClick = { onFilmClick(it.id) },
                                    onToggleSave = { viewModel.toggleSave(it) }
                                )
                            }
                        }

                        // Category Pills (shown when sidebar isn't displaying categories)
                        if (!sidebarOpen) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(PhimAiUtils.CAT_ORDER) { cat ->
                                        ApplePillChip(
                                            label = PhimAiUtils.CAT_LABEL[cat] ?: cat,
                                            count = state.catCounts[cat],
                                            selected = state.selectedCat == cat,
                                            onClick = { viewModel.selectCategory(cat) }
                                        )
                                    }
                                }
                            }
                        }

                        // Sort & Full-Series Filter Strip
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    ApplePillChip(
                                        label = "Trọn bộ FULL",
                                        selected = state.fullOnly,
                                        accentCrimson = true,
                                        leadingIcon = Icons.Filled.CheckCircle,
                                        onClick = { viewModel.toggleFullOnly() }
                                    )
                                }
                                items(PhimAiUtils.SORT_OPTIONS) { sortOpt ->
                                    ApplePillChip(
                                        label = sortOpt.label,
                                        selected = state.selectedSort == sortOpt.id,
                                        onClick = { viewModel.selectSort(sortOpt.id) }
                                    )
                                }
                            }
                        }

                        if (state.displayFilms.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                AppleEmptyState(
                                    icon = Icons.Filled.Movie,
                                    title = "Chưa có phim phù hợp",
                                    subtitle = "Thử bỏ lọc Trọn bộ hoặc chuyển sang thể loại khác.",
                                    actionLabel = "Xem tất cả",
                                    onAction = { viewModel.selectCategory("all") },
                                    modifier = Modifier.heightIn(min = 260.dp)
                                )
                            }
                        } else {
                            items(gridFilms, key = { it.id }) { film ->
                                FilmCard(
                                    film = film,
                                    serverUrl = serverUrl,
                                    isSaved = film.id in savedIds,
                                    progressFraction = progressMap[film.id],
                                    onFilmClick = { clicked -> onFilmClick(clicked.id) },
                                    onToggleSave = { viewModel.toggleSave(it) },
                                    onChannelClick = onChannelClick
                                )
                            }
                        }

                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = palette.gold,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightHeroCarousel(
    films: List<Film>,
    serverUrl: String,
    savedIds: Set<String>,
    isWide: Boolean,
    onWatchClick: (Film) -> Unit,
    onToggleSave: (Film) -> Unit
) {
    val palette = cinema
    val pagerState = rememberPagerState(pageCount = { films.size })

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val film = films[page]
            val thumbUrl = remember(film.id, film.thumbnailUrl, serverUrl) {
                PhimAiUtils.resolveServerUrl(
                    serverUrl,
                    film.thumbnailUrl.ifBlank { PhimAiUtils.thumbUrl(serverUrl, film.id) }
                )
            }
            val heroShape = RoundedCornerShape(CinemaRadius.page)
            val isSaved = film.id in savedIds

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isWide) Modifier.height(310.dp)
                        else Modifier.aspectRatio(16f / 10.5f)
                    )
                    .clip(heroShape)
                    .background(palette.slateRaised)
                    .border(0.75.dp, palette.border, heroShape)
                    .clickable { onWatchClick(film) }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_phimai_logo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center)
                        .alpha(0.24f)
                )
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(thumbUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = film.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Cinematic gradient scrim preserving poster highlight while guaranteeing contrast for white/gold CTA text
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.08f),
                                    0.42f to Color.Black.copy(alpha = 0.36f),
                                    1.0f to Color.Black.copy(alpha = 0.90f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = if (isWide) 24.dp else 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tool = film.tool.split('•').firstOrNull()?.trim().orEmpty().ifBlank { "AI Cinema" }
                    Text(
                        text = buildString {
                            append("ĐỀ XUẤT NỔI BẬT • ")
                            append(tool.uppercase())
                            if (film.dur.isNotBlank()) {
                                append(" • ")
                                append(film.dur)
                            }
                        },
                        color = Color(0xFFFFD875),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = film.title,
                        color = Color.White,
                        fontSize = if (isWide) 23.sp else 18.sp,
                        lineHeight = if (isWide) 29.sp else 23.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val meta = listOfNotNull(
                        film.channel.takeIf { it.isNotBlank() },
                        PhimAiUtils.formatViewsVN(film.views).takeIf { it.isNotBlank() },
                        PhimAiUtils.catLabel(film.cat).takeIf { it.isNotBlank() }
                    ).joinToString(" • ")

                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onWatchClick(film) },
                            shape = RoundedCornerShape(CinemaRadius.pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD875),
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Xem ngay",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        AppleGlassSurface(
                            variant = GlassVariant.Clear,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .clickable { onToggleSave(film) }
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isSaved) "Bỏ lưu" else "Xem sau",
                                    tint = if (isSaved) Color(0xFFFFD875) else Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (films.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(films.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) palette.gold else palette.textDisabled.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}
