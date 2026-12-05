package com.phimai.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phimai.android.ui.theme.CinemaRadius
import com.phimai.android.ui.theme.cinema

enum class GlassVariant { Regular, Clear }

/**
 * Apple Liquid Glass functional-layer surface.
 * Reserved strictly for floating chrome: tab bars, top pills, sidebars, mini-players, and player HUD.
 * Never place on content cards or list rows.
 */
@Composable
fun AppleGlassSurface(
    modifier: Modifier = Modifier,
    variant: GlassVariant = GlassVariant.Regular,
    shape: Shape = RoundedCornerShape(CinemaRadius.container),
    shadowElevation: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = cinema
    val fill = if (variant == GlassVariant.Regular) palette.glassRegularFill else palette.glassClearFill
    val topRim = if (variant == GlassVariant.Regular) palette.glassTopBorder else Color(0x52FFFFFF)
    val bottomRim = if (variant == GlassVariant.Regular) palette.glassBottomBorder else Color(0x14FFFFFF)
    val sheenTop = if (variant == GlassVariant.Regular) {
        if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.36f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor
            )
            .clip(shape)
            .background(fill)
            .background(
                Brush.verticalGradient(
                    colors = listOf(sheenTop, Color.Transparent)
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(colors = listOf(topRim, bottomRim)),
                shape = shape
            ),
        content = content
    )
}

/**
 * Subtle scroll edge dissolve gradient separating scrolling content from floating Liquid Glass chrome.
 */
@Composable
fun AppleScrollEdgeFade(
    isTop: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val edgeColor = cinema.obsidian.copy(alpha = 0.92f)
    val colors = if (isTop) listOf(edgeColor, Color.Transparent) else listOf(Color.Transparent, edgeColor)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(colors = colors))
    )
}

/**
 * Apple segmented picker control (rounded track with elevated active pill thumb).
 */
@Composable
fun AppleSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = cinema
    val trackShape = RoundedCornerShape(12.dp)
    val thumbShape = RoundedCornerShape(9.dp)

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(trackShape)
            .background(palette.segmentedTrack)
            .border(0.5.dp, palette.border, trackShape)
            .padding(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (selected) palette.segmentedThumb else Color.Transparent,
                    animationSpec = tween(160),
                    label = "segBg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (selected) Modifier.shadow(2.dp, thumbShape, ambientColor = palette.shadowColor)
                            else Modifier
                        )
                        .clip(thumbShape)
                        .background(bg)
                        .appleHoverHighlight(thumbShape)
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) palette.ivory else palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Apple Inset-Grouped settings/info section with uppercase caption header and optional footnote.
 */
@Composable
fun AppleGroupedSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = cinema
    val cardShape = RoundedCornerShape(CinemaRadius.container)
    Column(modifier = modifier.fillMaxWidth()) {
        if (!header.isNullOrBlank()) {
            Text(
                text = header.uppercase(),
                color = palette.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 16.dp, bottom = 7.dp)
            )
        }
        Surface(
            shape = cardShape,
            color = palette.slate,
            border = BorderStroke(0.5.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                color = palette.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
            )
        }
    }
}

@Composable
fun AppleInsetDivider(startInset: Dp = 16.dp) {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = cinema.border,
        modifier = Modifier.padding(start = startInset)
    )
}

@Composable
fun AppleEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = cinema
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.slateRaised)
                    .border(0.5.dp, palette.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                color = palette.ivory,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(CinemaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.gold,
                        contentColor = palette.accentOnGold
                    ),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ApplePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    accentCrimson: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val palette = cinema
    val shape = RoundedCornerShape(CinemaRadius.pill)
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && accentCrimson -> palette.crimson
            selected -> palette.gold
            else -> palette.slateRaised
        },
        animationSpec = tween(150),
        label = "pillBg"
    )
    val fgColor = when {
        selected && accentCrimson -> Color.White
        selected -> palette.accentOnGold
        else -> palette.ivory
    }
    val borderColor = when {
        selected && accentCrimson -> palette.crimson
        selected -> palette.gold
        else -> palette.border
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(0.5.dp, borderColor),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(shape)
            .appleHoverHighlight(shape)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                color = fgColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
            if (count != null && count > 0) {
                Text(
                    text = "$count",
                    color = fgColor.copy(alpha = if (selected) 0.78f else 0.58f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Adds desktop/trackpad pointer hover feedback without altering touch click behavior.
 */
fun Modifier.appleHoverHighlight(shape: Shape = RoundedCornerShape(CinemaRadius.container)): Modifier =
    composed {
        val interactionSource = remember { MutableInteractionSource() }
        val isHovered by interactionSource.collectIsHoveredAsState()
        val hoverColor = cinema.hoverOverlay
        this
            .hoverable(interactionSource = interactionSource)
            .then(
                if (isHovered) Modifier.background(hoverColor, shape) else Modifier
            )
    }
