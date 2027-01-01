package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Member
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private const val PLAY = 1
private const val ARMS_UP = 2
private const val HAND = 3
private val WHO = IntSize(80, 56)
private val TOOL = IntSize(68, 46)

/** Taller than the others, for its feathers. */
private val WARRIOR = IntSize(80, 84)

/** What a hand does on each side of the beat. In half dots: from the middle of who plays, and from the floor. */
private class Hand(val x: Int, val y: Int, val thenX: Int, val thenY: Int)

/**
 * How an instrument is held. All is in half dots, which are the ones of the drawings of who plays it.
 *
 * @property x of its middle, and [floor] of its lowest part
 * @property size how big each of its dots is, for it to fit whoever plays it: a body is 36 wide and 44 tall
 * @property shift where who plays it goes, for both to fit
 */
private class Hold(val x: Int, val floor: Int, val hands: List<Hand>, val size: Float = 1f, val shift: Int = 0, val isBehind: Boolean = false)

private val Tool.hold: Hold
    get() = when (this) {
        Tool.GUITAR -> Hold(5, -5, listOf(Hand(-5, -14, -3, -10), Hand(17, -23, 14, -21)), size = 0.7f)
        Tool.BASS -> Hold(6, -5, listOf(Hand(-5, -14, -3, -10), Hand(20, -23, 16, -21)), size = 0.72f)
        Tool.VIOLIN -> Hold(10, -8, listOf(Hand(13, -28, 13, -28), Hand(0, -11, 8, -16)), size = 0.66f)
        Tool.HARP -> Hold(17, 2, listOf(Hand(11, -20, 16, -22), Hand(19, -16, 12, -12)))
        Tool.FLUTE -> Hold(15, -11, listOf(Hand(9, -18, 12, -17), Hand(19, -15, 22, -13)), size = 0.6f)
        Tool.TRUMPET -> Hold(19, -14, listOf(Hand(11, -17, 12, -18), Hand(18, -17, 18, -16)), size = 0.56f)
        Tool.CANS -> Hold(0, 2, listOf(Hand(-15, -28, -13, -21), Hand(13, -21, 15, -28)), size = 0.9f)
        Tool.XYLOPHONE -> Hold(0, 2, listOf(Hand(-15, -27, -13, -20), Hand(13, -20, 15, -27)), size = 0.8f)
        Tool.DRUMS -> Hold(0, 3, listOf(Hand(-18, -32, -16, -24), Hand(16, -24, 18, -32)), size = 1.05f)
        Tool.ACCORDION -> Hold(0, -4, listOf(Hand(-15, -13, -12, -14), Hand(15, -13, 12, -14)), size = 0.68f)
        Tool.ORGAN -> Hold(12, 0, listOf(Hand(-2, -18, 2, -17), Hand(6, -17, 9, -18)), size = 0.95f, shift = -14, isBehind = true)
        Tool.MICROPHONE -> Hold(12, -16, listOf(Hand(14, -16, 14, -18)), size = 0.9f)
    }

private val Tool.hasSticks: Boolean get() = this == Tool.CANS || this == Tool.XYLOPHONE || this == Tool.DRUMS

/** The ones of the template and those of the game, playing in 8 bits. */
internal class PixelPlayers(private val cast: ImageBitmap, private val tools: ImageBitmap, private val warrior: ImageBitmap) {
    // Around the origin, to be moved and made bigger
    private val lights = Evolution.entries.associateWith { evolution ->
        val color = when (evolution) {
            Evolution.COMMON -> return@associateWith null
            Evolution.HUICHOL -> Neon.Marigold
            Evolution.NORDIC -> Neon.Turquoise
            Evolution.BONE -> Color(0xFFCFC6B0)
            Evolution.CELESTIAL -> Neon.Solar
        }
        Brush.radialGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0f)), Offset.Zero, LIGHT)
    }

    /**
     * @param half the side of a half dot, in pixels: whole, for all of them to be the same
     * @param beat counts them
     * @param energy how strong the music is, from 0 to 1. Without it they barely move
     * @param isLeft whether what they play goes to the left
     * @param fury how strong it is, from 0 to 1. With it what they play is the sacred one, and [element] surrounds them
     * @param isLeader with a crown
     */
    fun DrawScope.drawPlayer(member: Member, x: Float, floor: Float, half: Int, beat: Float, energy: Float, pulse: Float = 0f, isLeft: Boolean = false, filter: ColorFilter? = null, fury: Float = 0f, element: Element = Element.FIRE, timeMs: Float = 0f, isLeader: Boolean = false) {
        if (fury > 0.5f && member.evolution != Evolution.CELESTIAL) return drawPlayer(member.copy(evolution = Evolution.CELESTIAL), x, floor, half, beat, energy, pulse, isLeft, filter, fury, element, timeMs, isLeader)
        val hold = member.tool.hold
        // Twice in each beat, or once if the song is calm
        val isSecond = (beat * if (energy > 0.35f) 2f else 1f).toInt() % 2 != 0
        val nod = if (beat.toInt() % 2 != 0) half * 2 else 0
        val jump = (abs(sin(beat * Math.PI.toFloat())) * 4f * (energy - 0.45f).coerceAtLeast(0f)).roundToInt() * half * 2
        val isSinging = member.tool == Tool.MICROPHONE
        // Whoever sings is an Aztec warrior while the fury lasts
        val isWarrior = isSinging && fury > 0.5f
        val who = if (isWarrior) warrior else cast
        val cell = if (isWarrior) WARRIOR else WHO
        val row = if (isWarrior) 0 else member.who
        withTransform({
            translate(x.roundToInt().toFloat(), floor.roundToInt().toFloat())
            if (isLeft) scale(-1f, 1f, Offset.Zero)
        }) {
            with(Auras) { drawAura(element, half, timeMs, fury, isFront = false) }
            // In the fury the light is the one of the element
            if (fury < 0.5f) lights.getValue(member.evolution)?.let { light ->
                withTransform({
                    translate(hold.x * half.toFloat(), -20f * half)
                    scale(half * (40f + 8f * pulse) / LIGHT, half * (34f + 8f * pulse) / LIGHT, Offset.Zero)
                }) { drawCircle(light, LIGHT, Offset.Zero) }
            }
            if (hold.isBehind) drawTool(member, hold, half, 0, 1f, filter)
            val column = if (isSinging && energy > 0.5f && (beat / 2).toInt() % 2 != 0) ARMS_UP else PLAY
            // The nod is of the body: the feet go a little under the floor
            drawCell(who, cell, column, row, hold.shift * half, nod + half * 2 - jump, half.toFloat(), if (isSinging && timeMs > 0f && fury in 0.3f..0.7f) Change else filter)
            if (!hold.isBehind) drawTool(member, hold, half, nod / 2 - if (member.tool.hasSticks) 0 else jump, if (member.tool == Tool.ACCORDION && isSecond) 0.84f else 1f, filter)
            // The feathers are already a crown
            if (isLeader && !isWarrior) drawCrown(hold.shift * half, nod + half * 2 - jump - (Tall[member.who] + 1) * half, half)
            hold.hands.forEachIndexed { index, hand ->
                val at = if (isSecond) IntOffset(hand.thenX, hand.thenY) else IntOffset(hand.x, hand.y)
                val lift = if (member.tool.hasSticks) 0 else nod / 2 - jump
                val isUp = hand.thenY != hand.y && at.y == minOf(hand.y, hand.thenY)
                if (member.tool.hasSticks) drawStick(at, half, if (index == 0) 1 else -1, isUp, filter)
                if (member.tool == Tool.VIOLIN && index == 1) drawBow(at, half, lift, filter)
                // The hand is at the floor of its cell
                drawCell(who, cell, HAND, row, at.x * half, at.y * half + half * 6 + lift, half.toFloat(), filter)
            }
            with(Auras) { drawAura(element, half, timeMs, fury, isFront = true) }
        }
    }

    private fun DrawScope.drawCrown(x: Int, floor: Int, half: Int) = Crown.forEachIndexed { row, dots ->
        dots.forEachIndexed { column, dot ->
            val color = when (dot) { '#' -> Ink; 'o' -> Neon.Solar; 'r' -> Neon.Peyote; else -> null }
            if (color != null) drawRect(color, Offset(x + (column - dots.length / 2f) * 2 * half, floor + (row - Crown.size) * 2f * half), Size(half * 2f, half * 2f))
        }
    }

    /** Only who it is, standing. */
    fun DrawScope.drawWho(who: Int, x: Float, floor: Float, dot: Int, filter: ColorFilter? = null) = drawCell(cast, WHO, 0, who, x.roundToInt(), floor.roundToInt(), dot.toFloat(), filter)

    /** @param filter to show what can't be played yet */
    fun DrawScope.drawTool(tool: Tool, evolution: Evolution, x: Float, floor: Float, dot: Int, filter: ColorFilter? = null) =
        drawCell(tools, TOOL, evolution.ordinal, tool.ordinal, x.roundToInt(), floor.roundToInt(), dot.toFloat(), filter)

    private fun DrawScope.drawTool(member: Member, hold: Hold, half: Int, lift: Int, wide: Float, filter: ColorFilter?) {
        // The ones with a bell already go down
        val isUpsideDown = member.tool == Tool.FLUTE && member.evolution != Evolution.NORDIC
        // Whole, for all of its dots to be the same
        val dot = (half * hold.size).roundToInt().coerceAtLeast(1).toFloat()
        // Its last rows are the lowest part, also when it is turned around
        val floor = hold.floor * half + lift - if (isUpsideDown) (FLUTE_TALL * dot).roundToInt() else 0
        withTransform({ scale(wide, if (isUpsideDown) -1f else 1f, Offset(hold.x * half.toFloat(), floor.toFloat())) }) {
            drawCell(tools, TOOL, member.evolution.ordinal, member.tool.ordinal, hold.x * half, floor, dot, filter)
        }
    }

    /** @param x of its middle, and [floor] of its lowest part */
    private fun DrawScope.drawCell(image: ImageBitmap, cell: IntSize, column: Int, row: Int, x: Int, floor: Int, dot: Float, filter: ColorFilter?) {
        val size = IntSize((cell.width * dot).roundToInt(), (cell.height * dot).roundToInt())
        drawImage(image, IntOffset(column * cell.width, row * cell.height), cell, IntOffset(x - size.width / 2, floor - size.height), size, colorFilter = filter, filterQuality = FilterQuality.None)
    }

    /** From the hand to what it hits: flat when it is up. */
    private fun DrawScope.drawStick(hand: IntOffset, half: Int, way: Int, isUp: Boolean, filter: ColorFilter?) {
        for (at in 0 until 9) {
            val corner = Offset((hand.x + way * at) * half.toFloat(), (hand.y - 2 + if (isUp) at / 3 else at) * half.toFloat())
            drawRect(Ink, corner - Offset(half.toFloat(), half.toFloat()), Size(half * 3f, half * 3f))
            drawRect(Wood, corner, Size(half.toFloat(), half.toFloat()), colorFilter = filter)
        }
    }

    private fun DrawScope.drawBow(hand: IntOffset, half: Int, lift: Int, filter: ColorFilter?) {
        for (at in -14 until 18) {
            val corner = Offset((hand.x + at) * half.toFloat(), (hand.y - at / 2 - 4) * half.toFloat() + lift)
            drawRect(Hair, corner, Size(half.toFloat(), half.toFloat()), colorFilter = filter)
            drawRect(Bow, corner + Offset(0f, half.toFloat()), Size(half.toFloat(), half.toFloat()), colorFilter = filter)
        }
    }

    private companion object {
        const val LIGHT = 100f
        const val FLUTE_TALL = 28
        val Ink = Color(0xFF0D0A12)

        /** An instant, while one becomes the other. */
        val Change = ColorFilter.tint(Color(0xFFFFF0B0), BlendMode.SrcIn)
        val Wood = Color(0xFFE8CE96)
        val Hair = Color(0xFFF0E6D2)
        val Crown = listOf("#.##.##.#", "#o##o##o#", "#oo#o#oo#", "#oorrroo#", "#########")
        val Bow = Color(0xFF5A321E)
    }
}

@Composable
internal fun pixelPlayers(): PixelPlayers {
    val cast = picture(R.drawable.pixel_band)
    val tools = picture(R.drawable.pixel_instruments)
    val warrior = picture(R.drawable.pixel_warrior)
    return remember(cast, tools, warrior) { PixelPlayers(cast, tools, warrior) }
}

/** How tall each one of the cast is, in half dots: a hat is higher than the ears of a cat. */
private val Tall = intArrayOf(
    45, 46, 47, 46, 45, 46, 45, 45, 48, 47, 48, 47, 48, 45, 46, 46, 46, 46, 46, 47, 45, 44, 44, 44, 44, 44, 43,
    46, 44, 47, 40, 40, 38, 38, 38, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 34, 48, 38, 32, 48, 48, 48, 50,
    43, 43, 43, 42, 42, 43, 43, 44, 43, 42, 41, 42, 41, 42, 42, 42, 42, 41, 41, 40
)

/** What can't be played yet: only its shape. */
internal val Unknown = ColorFilter.tint(Color(0xFF3A3352), BlendMode.SrcIn)
