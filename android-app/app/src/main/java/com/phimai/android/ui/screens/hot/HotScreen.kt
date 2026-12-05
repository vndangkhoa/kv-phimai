package com.phimai.android.ui.screens.hot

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.phimai.android.R
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleEmptyState
import com.phimai.android.ui.components.CenteredContent
import com.phimai.android.ui.components.FilmCard
import com.phimai.android.ui.components.appleHoverHighlight
import com.phimai.android.ui.components.gridHorizontalSpacing
import com.phimai.android.ui.components.gridVerticalSpacing
import com.phimai.android.ui.components.rememberVideoGridCells
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

@Composable
fun HotScreen(
    onFilmClick: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    viewModel: HotViewModel = hiltViewModel()
) {
    val palette = cinema
    val state by viewModel.uiState.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    val chromeInsets = LocalChromeInsets.current
    val hPad = if (LocalWindowState.current.isWide) 20.dp else 16.dp

    CenteredContent {
        when {
            state.isLoading && state.hotFilms.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.gold)
                }
            }
            state.error != null && state.hotFilms.isEmpty() -> {
                AppleEmptyState(
                    icon = Icons.Filled.CloudOff,
                    title = "Không tải được bảng xếp hạng",
                    subtitle = state.error ?: "Vui lòng kiểm tra kết nối máy chủ PhimAI.",
                    actionLabel = "Thử lại",
                    onAction = { viewModel.refresh() },
                    modifier = Modifier.padding(top = chromeInsets.topPadding, bottom = chromeInsets.bottomPadding)
                )
            }
            else -> {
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
                        Column {
                            Text(
                                text = "Thịnh hành",
                                style = MaterialTheme.typography.displayMedium,
                                color = palette.ivory
                            )
                            Text(
                                text = "Top phim AI được xem và đánh giá cao nhất tuần",
                                color = palette.textMuted,
                                fontSize = 13.5.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    if (state.topWeek.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = palette.crimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Bảng Xếp Hạng Tuần",
                                        color = palette.ivory,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    itemsIndexed(state.topWeek) { idx, entry ->
                                        val film = entry.film
                                        val thumb = PhimAiUtils.resolveServerUrl(
                                            serverUrl,
                                            film.thumbnailUrl.ifBlank { PhimAiUtils.thumbUrl(serverUrl, film.id) }
                                        )
                                        val cardShape = RoundedCornerShape(CinemaRadius.container)
                                        Surface(
                                            shape = cardShape,
                                            color = palette.slate,
                                            modifier = Modifier
                                                .width(256.dp)
                                                .clip(cardShape)
                                                .border(0.5.dp, palette.border, cardShape)
                                                .appleHoverHighlight(cardShape)
                                                .clickable { onFilmClick(film.id) }
                                        ) {
                                            Column {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(16f / 9f)
                                                        .background(palette.slateRaised)
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.ic_phimai_logo),
                                                        contentDescription = null,
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .align(Alignment.Center)
                                                            .alpha(0.24f)
                                                    )
                                                    AsyncImage(
                                                        model = thumb,
                                                        contentDescription = film.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .align(Alignment.BottomCenter)
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                                                )
                                                            )
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(10.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(
                                                                if (idx < 3) palette.gold else Color.Black.copy(alpha = 0.80f)
                                                            )
                                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                                    ) {
                                                        Text(
                                                            text = "#${idx + 1}",
                                                            color = if (idx < 3) palette.accentOnGold else Color.White,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Column(Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = film.title,
                                                        color = palette.ivory,
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 19.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = film.channel.ifBlank { "PhimAI Studio" },
                                                        color = palette.textSecondary,
                                                        fontSize = 12.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "Đang Xem Nhiều",
                            color = palette.ivory,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(state.hotFilms, key = { it.id }) { film ->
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
            }
        }
    }
}
