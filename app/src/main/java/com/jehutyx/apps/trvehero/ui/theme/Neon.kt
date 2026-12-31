package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The colors of the huichol-design skill: glass beads that shine over obsidian. */
object Neon {
    val Obsidian = Color(0xFF07040A)

    /** Behind a card, a menu or a dialog. What is under it is seen a little. */
    val Panel = Color(0xE00B0612)

    /** What is on, and options. */
    val Turquoise = Color(0xFF00F0FF)

    /** Subtitles, and warnings. */
    val Peyote = Color(0xFFFF007F)

    /** What matters most, stars and the shop. */
    val Solar = Color(0xFFFFD700)

    /** Extras. */
    val Marigold = Color(0xFFFF6600)

    /** Going back, deleting and the tour. Too dark for a small text. */
    val Crimson = Color(0xFFE60026)

    /** Only for drawings and gradients: a text can't be read with it. */
    val Cobalt = Color(0xFF0044FF)

    /** Playing, accepting and what went well. */
    val Green = Color(0xFF00E676)

    val Text = Color.White
    val QuietText = Color(0xFFD1D5DB)

    /** What to write in an empty field. The skill has less light, 0.45, and it would not be read well. */
    val Hint = QuietText.copy(alpha = 0.6f)
}

/** A color of glass: its shade, itself and its light. */
data class Glass(val deep: Color, val base: Color, val light: Color)

/** One for each lane, from the left. */
val NeonLanes = listOf(
    Glass(Color(0xFF006B38), Neon.Green, Color(0xFFA6FFCF)),
    Glass(Color(0xFF6B0014), Neon.Crimson, Color(0xFFFF8A9B)),
    Glass(Color(0xFF7A5F00), Neon.Solar, Color(0xFFFFF2A8)),
    Glass(Color(0xFF001F80), Neon.Cobalt, Color(0xFF80B4FF)),
    Glass(Color(0xFF7A3000), Neon.Marigold, Color(0xFFFFBE94))
)

/** One for each drum. */
val NeonDrums = listOf(NeonLanes[1], NeonLanes[2], NeonLanes[3])

/** What was missed: glass with no light. */
val NeonLost = Glass(Color(0xFF2B2833), Color(0xFF6B7280), Color(0xFF9CA3AF))

/** For what only celebrates, and belongs to no lane. */
val NeonParty = listOf(Neon.Peyote, Neon.Marigold, Neon.Solar, Neon.Turquoise, Neon.Green)

/** From gold to turquoise, for the titles. */
val WarmGradient = Brush.verticalGradient(0f to Neon.Solar, 0.4f to Neon.Marigold, 0.75f to Neon.Peyote, 1f to Neon.Turquoise)

/** From cold to hot, for what fills. */
val FillGradient = listOf(Neon.Cobalt, Neon.Turquoise, Neon.Solar, Neon.Peyote)

/** How many windows are open over the screen. What is behind them is blurred, and stays still. */
class Backstage {
    var windows by mutableIntStateOf(0)
}

val LocalBackstage = staticCompositionLocalOf { Backstage() }

/** Whether what only decorates may move, as the user chose. */
val LocalMoves = staticCompositionLocalOf { true }
