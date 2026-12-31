package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.jehutyx.apps.trvehero.R

/** For titles, usually in capitals. It has no other weight. */
val MetalMania = FontFamily(Font(R.font.metal_mania, FontWeight.Normal))

/** For everything else. It is thin, so its normal weight is already a strong one. */
val Rajdhani = FontFamily(
    Font(R.font.rajdhani_semibold, FontWeight.Normal),
    Font(R.font.rajdhani_bold, FontWeight.Bold)
)

private fun metal(size: Int, lineHeight: Int) = TextStyle(
    fontFamily = MetalMania,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = 0.06.em
)

private fun rajdhani(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) = TextStyle(
    fontFamily = Rajdhani,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.em
)

/** Rajdhani is small for its size, so it has a little more than usual. */
val NeonTypography = Typography(
    displayLarge = metal(72, 68),
    displayMedium = metal(48, 48),
    displaySmall = metal(40, 42),
    headlineLarge = metal(36, 40),
    headlineMedium = metal(26, 30),
    headlineSmall = metal(24, 28),
    titleLarge = rajdhani(20, 24, FontWeight.Bold),
    titleMedium = rajdhani(18, 22, FontWeight.Bold),
    titleSmall = rajdhani(16, 20, FontWeight.Bold),
    bodyLarge = rajdhani(18, 24),
    bodyMedium = rajdhani(16, 20),
    bodySmall = rajdhani(14, 18),
    labelLarge = rajdhani(15, 18, FontWeight.Bold, 0.1f),
    labelMedium = rajdhani(13, 16, FontWeight.Bold, 0.12f),
    labelSmall = rajdhani(12, 15, FontWeight.Bold, 0.1f)
)
