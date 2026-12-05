package com.phimai.android.ui.screens.channels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleEmptyState
import com.phimai.android.ui.components.AppleGlassSurface
import com.phimai.android.ui.components.AppleSegmentedControl
import com.phimai.android.ui.components.CenteredContent
import com.phimai.android.ui.components.ChannelInitialAvatar
import com.phimai.android.ui.components.FilmCard
import com.phimai.android.ui.components.GlassVariant
import com.phimai.android.ui.components.gridHorizontalSpacing
import com.phimai.android.ui.components.gridVerticalSpacing
import com.phimai.android.ui.components.rememberVideoGridCells
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

@Composable
fun ChannelDetailScreen(
    channelName: String,
    onBack: () -> Unit,
    onFilmClick: (String) -> Unit,
    viewModel: ChannelsViewModel = hiltViewModel()
) {
    CenteredContent {
        ChannelDetailPane(
            channelName = channelName,
            showBackButton = true,
            onBack = onBack,
            onFilmClick = onFilmClick,
            viewModel = viewModel
        )
    }
}

@Composable
fun ChannelDetailPane(
    channelName: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onFilmClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    gridColumns: GridCells? = null,
    viewModel: ChannelsViewModel = hiltViewModel()
) {
    val palette = cinema
    val state by viewModel.detailState.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    val chromeInsets = LocalChromeInsets.current
    val hPad = if (LocalWindowState.current.isWide) 20.dp else 16.dp

    LaunchedEffect(channelName) {
        viewModel.loadChannelDetail(channelName)
    }

    val sorts = listOf("newest" to "Mới nhất", "popular" to "Xem nhiều", "oldest" to "Cũ nhất")
    val selectedSortIndex = sorts.indexOfFirst { it.first == state.sort }.coerceAtLeast(0)

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.isLoading && state.detail == null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.gold)
                }
            }
            state.error != null && state.detail == null -> {
                AppleEmptyState(
                    icon = Icons.Filled.CloudOff,
                    title = "Không tải được kênh",
                    subtitle = state.error ?: "Kiểm tra lại kết nối máy chủ PhimAI.",
                    actionLabel = "Thử lại",
                    onAction = { viewModel.loadChannelDetail(channelName) },
                    modifier = Modifier.padding(top = chromeInsets.topPadding, bottom = chromeInsets.bottomPadding)
                )
            }
            else -> {
                val detail = state.detail ?: return@Box
                val bannerUrl = PhimAiUtils.resolveServerUrl(serverUrl, detail.banner)
                val thumbUrl = PhimAiUtils.resolveServerUrl(serverUrl, detail.thumbnail)
                val topPad = if (showBackButton) 0.dp else chromeInsets.topPadding + 8.dp

                LazyVerticalGrid(
                    columns = gridColumns ?: rememberVideoGridCells(),
                    contentPadding = PaddingValues(
                        start = hPad,
                        end = hPad,
                        top = topPad,
                        bottom = chromeInsets.bottomPadding + 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing()),
                    verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing())
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (showBackButton) Modifier.statusBarsPadding().padding(top = 8.dp) else Modifier)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(152.dp)
                                    .clip(RoundedCornerShape(CinemaRadius.page))
                                    .background(palette.slateRaised)
                                    .border(0.5.dp, palette.border, RoundedCornerShape(CinemaRadius.page))
                            ) {
                                if (bannerUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = bannerUrl,
                                        contentDescription = detail.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Black.copy(alpha = 0.78f)
                                                )
                                            )
                                        )
                                )
                                if (showBackButton) {
                                    AppleGlassSurface(
                                        variant = GlassVariant.Clear,
                                        shape = CircleShape,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                            .size(42.dp)
                                    ) {
                                        IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Quay lại",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (thumbUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = thumbUrl,
                                        contentDescription = detail.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(palette.slateRaised)
                                            .border(0.75.dp, palette.border, CircleShape)
                                    )
                                } else {
                                    ChannelInitialAvatar(name = detail.name, size = 56.dp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = detail.name,
                                            color = palette.ivory,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = palette.gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "${detail.count} phim • ${PhimAiUtils.formatViewsVN(detail.totalViews.toString())} • ${detail.fullCount} trọn bộ",
                                        color = palette.textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(CinemaRadius.pill),
                                    color = if (state.isSubscribed) palette.slateRaised else palette.gold,
                                    border = BorderStroke(0.5.dp, if (state.isSubscribed) palette.border else palette.gold),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(CinemaRadius.pill))
                                        .clickable {
                                            viewModel.toggleChannelSubscription(detail.name, thumbUrl, detail.count)
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (state.isSubscribed) "Đang theo dõi" else "Theo dõi",
                                            color = if (state.isSubscribed) palette.ivory else palette.accentOnGold,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            AppleSegmentedControl(
                                options = sorts.map { it.second },
                                selectedIndex = selectedSortIndex,
                                onSelect = { idx -> viewModel.selectDetailSort(channelName, sorts[idx].first) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    items(state.displayFilms, key = { it.id }) { film ->
                        FilmCard(
                            film = film,
                            serverUrl = serverUrl,
                            isSaved = film.id in savedIds,
                            progressFraction = progressMap[film.id],
                            onFilmClick = { clicked -> onFilmClick(clicked.id) },
                            onToggleSave = { viewModel.toggleSaveFilm(it) },
                            onChannelClick = {}
                        )
                    }
                }
            }
        }
    }
}
