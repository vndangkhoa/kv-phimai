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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.phimai.android.data.model.ChannelInfo
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.adaptive.LocalChromeInsets
import com.phimai.android.ui.adaptive.LocalWindowState
import com.phimai.android.ui.components.AppleEmptyState
import com.phimai.android.ui.components.AppleSegmentedControl
import com.phimai.android.ui.components.CenteredContent
import com.phimai.android.ui.components.ChannelInitialAvatar
import com.phimai.android.ui.components.appleHoverHighlight
import com.phimai.android.ui.components.rememberChannelGridCells
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

@Composable
fun ChannelsDirectoryScreen(
    onChannelClick: (String) -> Unit,
    onFilmClick: (String) -> Unit,
    viewModel: ChannelsViewModel = hiltViewModel()
) {
    val palette = cinema
    val state by viewModel.dirState.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val subscribed by viewModel.subscribedNames.collectAsState()
    val chromeInsets = LocalChromeInsets.current
    val windowState = LocalWindowState.current

    val sortOptions = listOf("popular" to "Phổ biến", "count" to "Nhiều phim", "name" to "A–Z")
    val selectedSortIndex = sortOptions.indexOfFirst { it.first == state.sort }.coerceAtLeast(0)

    var selectedChannelName by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.channels) {
        if (windowState.useSplitView && selectedChannelName == null && state.channels.isNotEmpty()) {
            selectedChannelName = state.channels.first().name
        }
    }

    if (windowState.useSplitView) {
        // Apple iPadOS / macOS Master-Detail Split View
        val masterWidth = if (windowState.isDesktop) 380.dp else 330.dp
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(masterWidth)
                    .fillMaxHeight()
                    .background(palette.obsidian)
                    .padding(top = chromeInsets.topPadding + 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Kênh AI",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.ivory
                    )
                    ChannelSearchField(
                        query = state.query,
                        onQueryChange = { viewModel.onDirectoryQueryChange(it) }
                    )
                    AppleSegmentedControl(
                        options = sortOptions.map { it.second },
                        selectedIndex = selectedSortIndex,
                        onSelect = { idx -> viewModel.selectDirectorySort(sortOptions[idx].first) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))

                when {
                    state.isLoading && state.channels.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.gold)
                        }
                    }
                    state.error != null && state.channels.isEmpty() -> {
                        AppleEmptyState(
                            icon = Icons.Filled.CloudOff,
                            title = "Lỗi tải danh sách kênh",
                            subtitle = state.error ?: "Kiểm tra lại kết nối máy chủ PhimAI.",
                            actionLabel = "Thử lại",
                            onAction = { viewModel.loadChannels() }
                        )
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 4.dp,
                                bottom = chromeInsets.bottomPadding + 16.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(state.channels, key = { it.name }) { ch ->
                                val isSelected = selectedChannelName.equals(ch.name, ignoreCase = true)
                                val isSub = ch.name.lowercase() in subscribed
                                MasterChannelRow(
                                    channel = ch,
                                    serverUrl = serverUrl,
                                    isSelected = isSelected,
                                    isSubscribed = isSub,
                                    onSelect = { selectedChannelName = ch.name },
                                    onToggleSub = {
                                        val thumb = PhimAiUtils.resolveServerUrl(serverUrl, ch.thumbnail)
                                        viewModel.toggleChannelSubscription(ch.name, thumb, ch.count)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            VerticalDivider(thickness = 0.5.dp, color = palette.border)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(palette.obsidian)
            ) {
                val activeName = selectedChannelName
                if (activeName != null) {
                    ChannelDetailPane(
                        channelName = activeName,
                        showBackButton = false,
                        onBack = {},
                        onFilmClick = onFilmClick,
                        gridColumns = GridCells.Fixed(if (windowState.isDesktop) 2 else 2)
                    )
                } else {
                    AppleEmptyState(
                        icon = Icons.Filled.Tv,
                        title = "Chọn một kênh AI Studio",
                        subtitle = "Nhấn vào bất kỳ studio nào bên trái để xem kho phim và bộ sưu tập của kênh."
                    )
                }
            }
        }
    } else {
        // Mobile & Foldable Portrait Grid Layout
        CenteredContent {
            val hPad = if (windowState.isWide) 20.dp else 16.dp
            when {
                state.isLoading && state.channels.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.gold)
                    }
                }
                state.error != null && state.channels.isEmpty() -> {
                    AppleEmptyState(
                        icon = Icons.Filled.CloudOff,
                        title = "Lỗi tải danh sách kênh",
                        subtitle = state.error ?: "Kiểm tra lại kết nối máy chủ PhimAI.",
                        actionLabel = "Thử lại",
                        onAction = { viewModel.loadChannels() },
                        modifier = Modifier.padding(top = chromeInsets.topPadding, bottom = chromeInsets.bottomPadding)
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = rememberChannelGridCells(),
                        contentPadding = PaddingValues(
                            start = hPad,
                            end = hPad,
                            top = chromeInsets.topPadding + 8.dp,
                            bottom = chromeInsets.bottomPadding + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Kênh AI",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = palette.ivory
                                )
                                ChannelSearchField(
                                    query = state.query,
                                    onQueryChange = { viewModel.onDirectoryQueryChange(it) }
                                )
                                AppleSegmentedControl(
                                    options = sortOptions.map { it.second },
                                    selectedIndex = selectedSortIndex,
                                    onSelect = { idx -> viewModel.selectDirectorySort(sortOptions[idx].first) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        items(state.channels, key = { it.name }) { ch ->
                            val isSub = ch.name.lowercase() in subscribed
                            val thumb = PhimAiUtils.resolveServerUrl(serverUrl, ch.thumbnail)
                            val cardShape = RoundedCornerShape(CinemaRadius.container)

                            Surface(
                                shape = cardShape,
                                color = palette.slate,
                                border = BorderStroke(0.5.dp, palette.border),
                                modifier = Modifier
                                    .clip(cardShape)
                                    .appleHoverHighlight(cardShape)
                                    .clickable { onChannelClick(ch.name) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (thumb.isNotBlank()) {
                                            AsyncImage(
                                                model = thumb,
                                                contentDescription = ch.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.slateRaised)
                                            )
                                        } else {
                                            ChannelInitialAvatar(name = ch.name, size = 44.dp)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = ch.name,
                                                    color = palette.ivory,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Icon(
                                                    Icons.Filled.Verified,
                                                    contentDescription = null,
                                                    tint = palette.gold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = "${ch.count} phim • ${PhimAiUtils.formatViewsVN(ch.totalViews.toString())}",
                                                color = palette.textMuted,
                                                fontSize = 12.sp,
                                                maxLines = 1
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(CinemaRadius.pill),
                                            color = if (isSub) palette.slateRaised else palette.gold,
                                            border = BorderStroke(0.5.dp, if (isSub) palette.border else palette.gold),
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(CinemaRadius.pill))
                                                .clickable { viewModel.toggleChannelSubscription(ch.name, thumb, ch.count) }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isSub) "Đang theo dõi" else "Theo dõi",
                                                    color = if (isSub) palette.textSecondary else palette.accentOnGold,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    if (ch.previewFilms.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            ch.previewFilms.take(3).forEach { pf ->
                                                val pThumb = PhimAiUtils.thumbUrl(serverUrl, pf.id)
                                                AsyncImage(
                                                    model = pThumb,
                                                    contentDescription = pf.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(16f / 9f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.slateRaised)
                                                        .clickable { onFilmClick(pf.id) }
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
}

@Composable
private fun ChannelSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val palette = cinema
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Tìm kênh AI studio, nhóm review...", color = palette.textMuted, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = palette.textMuted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.slate,
            unfocusedContainerColor = palette.slate,
            focusedBorderColor = palette.gold,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.ivory,
            unfocusedTextColor = palette.ivory
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun MasterChannelRow(
    channel: ChannelInfo,
    serverUrl: String,
    isSelected: Boolean,
    isSubscribed: Boolean,
    onSelect: () -> Unit,
    onToggleSub: () -> Unit
) {
    val palette = cinema
    val thumb = PhimAiUtils.resolveServerUrl(serverUrl, channel.thumbnail)
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) palette.goldMuted else palette.slate)
            .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) palette.gold.copy(alpha = 0.55f) else palette.border,
                shape = shape
            )
            .appleHoverHighlight(shape)
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (thumb.isNotBlank()) {
            AsyncImage(
                model = thumb,
                contentDescription = channel.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.slateRaised)
            )
        } else {
            ChannelInitialAvatar(name = channel.name, size = 40.dp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = channel.name,
                    color = if (isSelected) palette.gold else palette.ivory,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    Icons.Filled.Verified,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = "${channel.count} phim • ${PhimAiUtils.formatViewsVN(channel.totalViews.toString())}",
                color = palette.textMuted,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        if (isSubscribed) {
            Text(
                text = "Đã lưu",
                color = palette.gold,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(CinemaRadius.pill))
                    .clickable { onToggleSub() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
