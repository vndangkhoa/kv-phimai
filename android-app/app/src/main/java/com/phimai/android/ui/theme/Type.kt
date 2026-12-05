package com.phimai.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.phimai.android.R

val FigtreeFamily = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold)
)

private fun style(
    size: Double,
    weight: FontWeight,
    line: Double = size * 1.35,
    tracking: Double = 0.0
) = TextStyle(
    fontFamily = FigtreeFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

/**
 * Mapped to Apple HIG Large (default) typographic hierarchy with >= 11sp legibility floor.
 */
val PhimAiTypography = Typography(
    displayLarge = style(40.0, FontWeight.Bold, 48.0, -0.8),
    displayMedium = style(32.0, FontWeight.Bold, 38.0, -0.6),   // Apple Large Title
    displaySmall = style(28.0, FontWeight.Bold, 34.0, -0.4),    // Title 1
    headlineLarge = style(26.0, FontWeight.Bold, 32.0, -0.3),
    headlineMedium = style(22.0, FontWeight.Bold, 28.0, -0.2),  // Title 2
    headlineSmall = style(19.0, FontWeight.SemiBold, 24.0, -0.1),
    titleLarge = style(19.0, FontWeight.SemiBold, 24.0, -0.1),  // Title 3
    titleMedium = style(16.0, FontWeight.SemiBold, 21.0),       // Headline
    titleSmall = style(14.0, FontWeight.Medium, 19.0),
    bodyLarge = style(16.0, FontWeight.Normal, 22.0),           // Body
    bodyMedium = style(15.0, FontWeight.Normal, 20.0),          // Subhead
    bodySmall = style(13.0, FontWeight.Normal, 18.0),           // Footnote
    labelLarge = style(15.0, FontWeight.SemiBold, 20.0),
    labelMedium = style(12.0, FontWeight.Medium, 16.0),         // Caption 1
    labelSmall = style(11.0, FontWeight.SemiBold, 14.0)         // Caption 2 (11sp min floor)
)
