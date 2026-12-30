package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The one signal of each screen: Fury, or a new record. */
val Signal = Color(0xFFD71921)

/** The one of XpiderMetal: OLED black with white data. The game is always dark. */
private val DarkScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF1A1A1A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF999999),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFE8E8E8),
    onTertiary = Color.Black,
    background = Color.Black,
    onBackground = Color(0xFFE8E8E8),
    surface = Color.Black,
    onSurface = Color(0xFFE8E8E8),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF999999),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF1A1A1A),
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF111111),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF111111),
    surfaceContainerHighest = Color(0xFF111111),
    outline = Color(0xFF333333),
    outlineVariant = Color(0xFF222222),
    error = Signal,
    onError = Color.White
)

/** Technical for what is small, and never rounder than a card. The buttons are pills. */
private val XpiderShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun TrveHeroTheme(content: @Composable () -> Unit) = MaterialTheme(DarkScheme, XpiderShapes, XpiderTypography) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground, content = content)
}
