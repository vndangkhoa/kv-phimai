package com.phimai.android.ui.screens.library

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleEmptyState
import com.phimai.android.ui.components.AppleSegmentedControl
import com.phimai.android.ui.components.CenteredContent
import com.phimai.android.ui.components.ChannelInitialAvatar
import com.phimai.android.ui.components.FilmCard
import com.phimai.android.ui.components.appleHoverHighlight
import com.phimai.android.ui.components.gridHorizontalSpacing
import com.phimai.android.ui.components.gridVerticalSpacing
import com.phimai.android.ui.components.rememberChannelGridCells
import com.phimai.android.ui.components.rememberVideoGridCells
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

@Composable
fun LibraryScreen(
    onFilmClick: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    onBrowseHome: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val palette = cinema
    val serverUrl by viewModel.serverUrl.collectAsState()
    val saved by viewModel.savedFilms.collectAsState()
    val history by viewModel.history.collectAsState()
    val subs by viewModel.subscriptions.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val chromeInsets = LocalChromeInsets.current
    val hPad = if (LocalWindowState.current.isWide) 20.dp else 16.dp

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.slate,
            title = {
                Text("Xóa lịch sử xem?", color = palette.ivory, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Toàn bộ ${history.size} mục trong lịch sử và tiến độ phát trên thiết bị này sẽ bị xóa vĩnh viễn.",
                    color = palette.textSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        showClearConfirm = false
                    }
                ) {
                    Text("Xóa tất cả", color = palette.crimsonSoft, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Hủy", color = palette.gold, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    CenteredContent {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = chromeInsets.topPadding + 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Thư viện",
                    style = MaterialTheme.typography.displayMedium,
                    color = palette.ivory
                )

                AppleSegmentedControl(
                    options = listOf(
                        "Xem sau (${saved.size})",
                        "Lịch sử (${history.size})",
                        "Kênh (${subs.size})"
                    ),
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(10.dp))

            when (tabIndex) {
                0 -> {
                    if (saved.isEmpty()) {
                        AppleEmptyState(
                            icon = Icons.Filled.BookmarkBorder,
                            title = "Danh sách Xem sau trống",
                            subtitle = "Nhấn biểu tượng dấu trang trên bất kỳ phim AI nào để lưu vào kho riêng của bạn.",
                            actionLabel = "Khám phá phim",
                            onAction = onBrowseHome,
                            modifier = Modifier.padding(bottom = chromeInsets.bottomPadding)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = rememberVideoGridCells(),
                            contentPadding = PaddingValues(
                                start = hPad,
                                end = hPad,
                                top = 6.dp,
                                bottom = chromeInsets.bottomPadding + 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing()),
                            verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing())
                        ) {
                            items(saved, key = { it.filmId }) { entry ->
                                val film = entry.toFilm()
                                FilmCard(
                                    film = film,
                                    serverUrl = serverUrl,
                                    isSaved = film.id in savedIds,
                                    progressFraction = progressMap[film.id],
                                    onFilmClick = { onFilmClick(film.id) },
                                    onToggleSave = { viewModel.toggleSave(it) },
                                    onChannelClick = onChannelClick
                                )
                            }
                        }
                    }
                }
                1 -> {
                    if (history.isEmpty()) {
                        AppleEmptyState(
                            icon = Icons.Filled.History,
                            title = "Chưa có lịch sử xem",
                            subtitle = "Những bộ phim và tập bạn đã mở sẽ tự động lưu tiến độ tại đây để xem tiếp.",
                            actionLabel = "Khám phá phim",
                            onAction = onBrowseHome,
                            modifier = Modifier.padding(bottom = chromeInsets.bottomPadding)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = rememberVideoGridCells(),
                            contentPadding = PaddingValues(
                                start = hPad,
                                end = hPad,
                                top = 4.dp,
                                bottom = chromeInsets.bottomPadding + 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing()),
                            verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing())
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { showClearConfirm = true }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = null,
                                            tint = palette.crimsonSoft,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Xóa lịch sử",
                                            color = palette.crimsonSoft,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            items(history, key = { it.filmId }) { entry ->
                                val film = entry.toFilm()
                                FilmCard(
                                    film = film,
                                    serverUrl = serverUrl,
                                    isSaved = film.id in savedIds,
                                    progressFraction = progressMap[film.id],
                                    onFilmClick = { onFilmClick(film.id) },
                                    onToggleSave = { viewModel.toggleSave(it) },
                                    onChannelClick = onChannelClick
                                )
                            }
                        }
                    }
                }
                else -> {
                    if (subs.isEmpty()) {
                        AppleEmptyState(
                            icon = Icons.Filled.Tv,
                            title = "Chưa theo dõi kênh nào",
                            subtitle = "Khám phá các kênh AI studio để theo dõi phim mới phát hành hàng ngày.",
                            modifier = Modifier.padding(bottom = chromeInsets.bottomPadding)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = rememberChannelGridCells(),
                            contentPadding = PaddingValues(
                                start = hPad,
                                end = hPad,
                                top = 6.dp,
                                bottom = chromeInsets.bottomPadding + 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(subs, key = { it.name }) { sub ->
                                val shape = RoundedCornerShape(CinemaRadius.container)
                                Surface(
                                    shape = shape,
                                    color = palette.slate,
                                    border = BorderStroke(0.5.dp, palette.border),
                                    modifier = Modifier
                                        .clip(shape)
                                        .appleHoverHighlight(shape)
                                        .clickable { onChannelClick(sub.name) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ChannelInitialAvatar(name = sub.name, size = 44.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                sub.name,
                                                color = palette.ivory,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (sub.filmCount > 0) {
                                                Text("${sub.filmCount} phim AI", color = palette.textSecondary, fontSize = 12.5.sp)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(CinemaRadius.pill),
                                            color = palette.slateRaised,
                                            border = BorderStroke(0.5.dp, palette.border),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(CinemaRadius.pill))
                                                .clickable { viewModel.unsubscribe(sub.name) }
                                        ) {
                                            Text(
                                                text = "Bỏ theo dõi",
                                                color = palette.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
    }
}
