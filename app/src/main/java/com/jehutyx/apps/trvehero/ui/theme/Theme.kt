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
import com.jehutyx.apps.trvehero.core.game.ArtStyle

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

/** The same roles in yarn: figures of bright threads over ink. */
internal val HuicholScheme = darkColorScheme(
    primary = Yarns.Yellow.base,
    onPrimary = Yarns.Ink,
    primaryContainer = Color(0xFF2A1850),
    onPrimaryContainer = Yarns.Cream,
    secondary = Yarns.Turquoise.light,
    onSecondary = Yarns.Ink,
    secondaryContainer = Yarns.Purple.deep,
    onSecondaryContainer = Yarns.Cream,
    tertiary = Yarns.Pink.light,
    onTertiary = Yarns.Ink,
    background = Color(0xFF0D0719),
    onBackground = Yarns.Cream,
    surface = Color(0xFF0D0719),
    onSurface = Yarns.Cream,
    surfaceVariant = Color(0xFF2A1850),
    onSurfaceVariant = Color(0xFFC3B2DC),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF2A1850),
    surfaceDim = Color(0xFF0D0719),
    surfaceContainerLowest = Color(0xFF0D0719),
    surfaceContainerLow = Color(0xFF170D2E),
    surfaceContainer = Color(0xFF1D1138),
    surfaceContainerHigh = Color(0xFF1D1138),
    surfaceContainerHighest = Color(0xFF1D1138),
    outline = Color(0xFF7C58C4),
    outlineVariant = Color(0xFF3A2466),
    error = Yarns.Hot,
    onError = Yarns.Ink
)

/** Technical for what is small, and never rounder than a card. The buttons are pills. */
private val XpiderShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun TrveHeroTheme(art: ArtStyle, content: @Composable () -> Unit) = MaterialTheme(if (art == ArtStyle.HUICHOL) HuicholScheme else DarkScheme, XpiderShapes, XpiderTypography) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground, LocalArt provides art, content = content)
}
