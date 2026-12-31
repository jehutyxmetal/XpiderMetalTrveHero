package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The red of the lights of the stage. */
val Signal = Color(0xFFD71921)

/** The game is always dark. */
internal val NeonScheme = darkColorScheme(
    primary = Neon.Turquoise,
    onPrimary = Neon.Obsidian,
    primaryContainer = Color(0xFF1C1028),
    onPrimaryContainer = Neon.Text,
    secondary = Neon.Solar,
    onSecondary = Neon.Obsidian,
    secondaryContainer = Color(0xFF1C1028),
    onSecondaryContainer = Neon.Text,
    tertiary = Neon.Marigold,
    onTertiary = Neon.Obsidian,
    background = Neon.Obsidian,
    onBackground = Neon.Text,
    surface = Neon.Obsidian,
    onSurface = Neon.Text,
    surfaceVariant = Color(0xFF1C1028),
    onSurfaceVariant = Neon.QuietText,
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF1C1028),
    surfaceDim = Neon.Obsidian,
    surfaceContainerLowest = Neon.Obsidian,
    surfaceContainerLow = Color(0xFF0B0612),
    surfaceContainer = Color(0xFF130A1C),
    surfaceContainerHigh = Color(0xFF130A1C),
    surfaceContainerHighest = Color(0xFF130A1C),
    outline = Color(0xFF6B7280),
    outlineVariant = Color(0xFF2E2438),
    error = Neon.Peyote,
    onError = Neon.Obsidian
)

/** Technical for what is small, and never rounder than a card. The buttons are pills. */
private val NeonShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun TrveHeroTheme(moves: Boolean, content: @Composable () -> Unit) = MaterialTheme(NeonScheme, NeonShapes, NeonTypography) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground, LocalMoves provides moves, LocalBackstage provides remember { Backstage() }, content = content)
}
