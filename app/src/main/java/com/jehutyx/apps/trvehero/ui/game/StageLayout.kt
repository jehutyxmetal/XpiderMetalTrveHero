package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.TapArea
import com.jehutyx.apps.trvehero.core.game.TapSize
import com.jehutyx.apps.trvehero.ui.theme.NeonDrums
import com.jehutyx.apps.trvehero.ui.theme.NeonLanes

/** Where a finger slides from the first lane to the last one, which has all the [lanes]. */
internal class SlideTrack(private val left: Float, private val width: Float, private val lanes: Int) {
    /** In lanes from the left. A finger that goes out of it stays at its edge. */
    fun at(x: Float): Float = ((x - left) / width * lanes).coerceIn(0f, lanes.toFloat())
}

/** A button for a thumb, out of the neck. */
internal class Pad(val lane: Int, val area: Rect)

/**
 * Where the neck is, and what each place of the screen touches. Upright, the neck takes the whole width and is touched
 * itself. Lying down it is in the middle, where no thumb gets, and there are [pads] at both sides.
 *
 * The kick of the drums has no place in the neck, because it goes all across it: upright its pad is under the neck, and
 * lying down there is one for each hand, whichever is free.
 *
 * @param isSlide whether a finger slides: lying down, all the lanes are then at both sides, for the thumb that the player likes
 */
internal class StageLayout(
    density: Density, private val size: Size, instrument: Instrument, lanes: Int, private val options: GameOptions, val isWide: Boolean,
    private val isSlide: Boolean = false
) {
    private val kick: Int? = if (instrument == Instrument.DRUMS) Drum.KICK.ordinal else null
    private val inNeck = if (kick == null) lanes else lanes - 1

    /** What is left for the pads at each side. */
    private val side = if (isWide) sideWidth(density, size.width) else 0f
    private val neckWidth = size.width - 2 * side
    val look = TapLook(density, neckWidth / inNeck, options.shape, options.size, isWide, acrossWidth = if (kick == null) 0f else neckWidth)
    private val kickHeight = if (kick == null || isWide) 0f else with(density) { KICK_HEIGHT.toPx() }
    val neck = NeckView(
        neckWidth, size.height, inNeck, below = if (kickHeight > 0f) look.button.height / 2 + with(density) { 12.dp.toPx() } + kickHeight else look.below, 
        left = side, farLine = if (isWide) 0.03f else NeckView.FAR_LINE, across = kick, colors = if (kick == null) NeonLanes else NeonDrums
    )

    val pads: List<Pad> = if (!isWide) listOfNotNull(kick?.let { Pad(it, Rect(0f, size.height - kickHeight, size.width, size.height)) }) else with(density) {
        val wanted = if (kick == null) options.size.padHeight else maxOf(options.size.padHeight, LEAST_FOR_TWO)
        val height = minOf(wanted.toPx(), size.height - ABOVE_PADS.toPx())
        val top = size.height - height
        // The one in the middle, if there is, belongs to both hands
        val each = if (isSlide) inNeck else (inNeck + 1) / 2
        val width = side / each
        val bottom = if (kick == null) size.height else top + height * 0.55f
        val left = List(each) { Pad(it, Rect(it * width, top, (it + 1) * width, bottom)) }
        val right = List(each) {
            val from = size.width - side + it * width
            Pad(inNeck - each + it, Rect(from, top, from + width, bottom))
        }
        val kicks = kick?.let { listOf(Pad(it, Rect(0f, bottom, side, size.height)), Pad(it, Rect(size.width - side, bottom, size.width, size.height))) }
        left + right + kicks.orEmpty()
    }

    /** Nobody touches exactly on it. */
    private val slack = with(density) { 28.dp.toPx() }

    /** Null where a finger does nothing. */
    fun laneAt(x: Float, y: Float): Int? {
        if (isWide && (x < side || x >= size.width - side)) {
            // The lowest one that begins over the finger, or a little under it if it is the first
            return pads.filter { x >= it.area.left && x < it.area.right && y >= it.area.top }.maxByOrNull { it.area.top }?.lane
                ?: pads.firstOrNull { x >= it.area.left && x < it.area.right }?.takeIf { y >= it.area.top - slack / 2 }?.lane
        }
        if (kickHeight > 0f && y >= size.height - kickHeight) return kick
        if (options.area == TapArea.BUTTON && y < neck.touchY - look.button.height / 2 - slack) return null
        return NeckView.laneAt(x - side, neckWidth, inNeck)
    }

    /** Null where a finger that comes down doesn't slide. */
    fun trackAt(x: Float, y: Float): SlideTrack? {
        if (!isWide || x >= side && x < size.width - side) return SlideTrack(side, neckWidth, inNeck)
        if (y < pads.minOf { it.area.top } - slack / 2) return null
        return SlideTrack(if (x < side) 0f else size.width - side, side, inNeck)
    }

    companion object {
        /** For the score, and for the combo or the fury, over the pads. */
        val HEADER = 64.dp
        val SLOT = 84.dp
        private val ABOVE_PADS = HEADER + SLOT
        private val KICK_HEIGHT = 88.dp

        /** For a pad over another. */
        private val LEAST_FOR_TWO = 180.dp

        /** In a tablet a thumb doesn't get farther, and the neck takes the rest. */
        fun sideWidth(density: Density, width: Float): Float = minOf(width * 0.29f, with(density) { 340.dp.toPx() })

        private val TapSize.padHeight
            get() = when (this) {
                TapSize.NORMAL -> 120.dp
                TapSize.LARGE -> 180.dp
                TapSize.HUGE -> 300.dp
            }
    }
}
