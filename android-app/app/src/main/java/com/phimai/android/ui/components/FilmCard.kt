package com.phimai.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.phimai.android.R
import com.phimai.android.data.model.Film
import com.phimai.android.data.util.PhimAiUtils
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

private const val MAX_EP_CHIPS = 4

@Composable
fun FilmCard(
    film: Film,
    serverUrl: String,
    isSaved: Boolean,
    progressFraction: Float? = null,
    onFilmClick: (Film) -> Unit,
    onToggleSave: (Film) -> Unit,
    onChannelClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = cinema
    val episodes = film.stackedEpisodes.takeIf { it.size > 1 }
    val displayTitle = remember(film.id, film.title, episodes) {
        if (episodes != null) {
            PhimAiUtils.getEpisodeInfo(film.title, film.channel).baseTitle.ifBlank { film.title }
        } else film.title
    }
    val thumbUrl = remember(film.id, film.thumbnailUrl, serverUrl) {
        PhimAiUtils.resolveServerUrl(
            serverUrl,
            film.thumbnailUrl.ifBlank { PhimAiUtils.thumbUrl(serverUrl, film.id) }
        )
    }
    val isFresh = "moi-nhat" in film.tags || film.rank > 9258
    val cardShape = RoundedCornerShape(CinemaRadius.container)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .appleHoverHighlight(cardShape)
    ) {
        // Subtle deck lines behind multi-episode series
        if (episodes != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                    .background(palette.gold.copy(alpha = 0.28f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(palette.slateRaised)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(cardShape)
                .background(palette.slateRaised)
                .border(0.5.dp, palette.border, cardShape)
                .clickable { onFilmClick(film) }
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_phimai_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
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
            // Soft bottom scrim for pill legibility over bright posters
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f))
                        )
                    )
            )

            // Top-left: Single MỚI badge when fresh (avoid noisy multi-badge clutter)
            if (isFresh) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.crimson)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "MỚI",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Top-right: 44dp hit target Clear-Glass bookmark orb
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(44.dp)
                    .clickable { onToggleSave(film) },
                contentAlignment = Alignment.Center
            ) {
                AppleGlassSurface(
                    variant = GlassVariant.Clear,
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Bỏ lưu" else "Lưu xem sau",
                            tint = if (isSaved) palette.gold else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bottom-right: Combined concise badge ("N tập • dur" or "dur")
            val bottomBadge = remember(episodes, film.dur) {
                when {
                    episodes != null && film.dur.isNotBlank() -> "${episodes.size} tập • ${film.dur}"
                    episodes != null -> "${episodes.size} tập"
                    else -> film.dur
                }
            }
            if (bottomBadge.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (episodes != null) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = bottomBadge,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (progressFraction != null && progressFraction > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomStart)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(palette.crimson)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Clean Apple TV+ editorial metadata
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            ChannelInitialAvatar(
                name = film.channel.ifBlank { "PhimAI" },
                size = 34.dp,
                modifier = Modifier.clickable {
                    if (film.channel.isNotBlank()) onChannelClick(film.channel)
                }
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    color = palette.ivory,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onFilmClick(film) }
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable {
                        if (film.channel.isNotBlank()) onChannelClick(film.channel)
                    }
                ) {
                    Text(
                        text = film.channel.ifBlank { "PhimAI" },
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = palette.gold,
                        modifier = Modifier.size(13.dp)
                    )
                    val secondMeta = if (episodes != null) {
                        val firstEp = PhimAiUtils.getEpisodeNumber(episodes.first().title)
                        val lastEp = PhimAiUtils.getEpisodeNumber(episodes.last().title)
                        if (firstEp != null && lastEp != null && lastEp != firstEp) "Tập $firstEp–$lastEp"
                        else "${episodes.size} tập"
                    } else {
                        PhimAiUtils.formatViewsVN(film.views)
                    }
                    if (secondMeta.isNotBlank()) {
                        Text("•", color = palette.textDisabled, fontSize = 12.sp)
                        Text(
                            text = secondMeta,
                            color = palette.textMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                if (episodes != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        episodes.take(MAX_EP_CHIPS).forEachIndexed { idx, ep ->
                            val epNum = PhimAiUtils.getEpisodeNumber(ep.title) ?: (idx + 1)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.slateRaised,
                                border = BorderStroke(0.5.dp, palette.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .appleHoverHighlight(RoundedCornerShape(8.dp))
                                    .clickable { onFilmClick(ep) }
                            ) {
                                Text(
                                    text = "Tập $epNum",
                                    color = palette.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (episodes.size > MAX_EP_CHIPS) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.goldMuted,
                                border = BorderStroke(0.5.dp, palette.gold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onFilmClick(episodes[MAX_EP_CHIPS]) }
                            ) {
                                Text(
                                    text = "+${episodes.size - MAX_EP_CHIPS}",
                                    color = palette.gold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
