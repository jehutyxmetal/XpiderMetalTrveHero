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
import kotlin.math.atan2
import kotlin.math.cos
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

/**
 * How somebody hits with an instrument. In the dots of its picture, from its corner.
 *
 * @property gripX where it is held, and [headX] what hits
 * @property size how much bigger it is than when it is played
 */
private class Grip(val gripX: Int, val gripY: Int, val headX: Int, val headY: Int, val size: Float = 1f)

private val Tool.grip: Grip
    get() = when (this) {
        // By the neck, as an axe
        Tool.GUITAR, Tool.BASS -> Grip(57, 14, 14, 34)
        Tool.VIOLIN -> Grip(54, 6, 18, 34)
        Tool.FLUTE -> Grip(11, 40, 58, 20, size = 1.25f)
        Tool.TRUMPET -> Grip(5, 31, 58, 32, size = 1.25f)
        // The heavy ones are lifted with both hands, over the head
        Tool.HARP, Tool.CANS, Tool.XYLOPHONE, Tool.DRUMS, Tool.ACCORDION, Tool.ORGAN -> Grip(34, 45, 34, 20)
        Tool.MICROPHONE -> Grip(39, 45, 33, 37, size = 1.6f)
    }

private val Tool.isHeavy: Boolean get() = grip.gripX == grip.headX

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
     * @param edge what the instrument is full of
     */
    fun DrawScope.drawPlayer(member: Member, x: Float, floor: Float, half: Int, beat: Float, energy: Float, pulse: Float = 0f, isLeft: Boolean = false, filter: ColorFilter? = null, fury: Float = 0f, element: Element = Element.FIRE, timeMs: Float = 0f, isLeader: Boolean = false, edge: Edge? = null) {
        if (fury > 0.5f && member.evolution != Evolution.CELESTIAL) return drawPlayer(member.copy(evolution = Evolution.CELESTIAL), x, floor, half, beat, energy, pulse, isLeft, filter, fury, element, timeMs, isLeader, edge)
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
            if (hold.isBehind) drawTool(member, hold, half, 0, 1f, filter, edge)
            val column = if (isSinging && energy > 0.5f && (beat / 2).toInt() % 2 != 0) ARMS_UP else PLAY
            // The nod is of the body: the feet go a little under the floor
            drawCell(who, cell, column, row, hold.shift * half, nod + half * 2 - jump, half.toFloat(), if (isSinging && timeMs > 0f && fury in 0.3f..0.7f) Change else filter)
            if (!hold.isBehind) drawTool(member, hold, half, nod / 2 - if (member.tool.hasSticks) 0 else jump, if (member.tool == Tool.ACCORDION && isSecond) 0.84f else 1f, filter, edge)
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

    /**
     * Who hits with what it plays: a guitar is an axe, the drums fall on the others, and a microphone is a whip.
     *
     * @param part until 1 it runs with it up and brings it down. It lands at 1, and goes on a bit after it
     * @param edge what the instrument is full of
     */
    fun DrawScope.drawBlow(member: Member, x: Float, floor: Float, half: Int, part: Float, isLeft: Boolean = false, filter: ColorFilter? = null, edge: Edge? = null) {
        val tool = member.tool
        val grip = tool.grip
        val isUp = part < SWINGS_AT
        // Slow first, and then all of it at once
        val swing = ((part - SWINGS_AT) / (1f - SWINGS_AT)).coerceIn(0f, 1f).let { it * it }
        val after = (part - 1f).coerceIn(0f, 0.4f)
        val step = if (isUp && (part * 8).toInt() % 2 != 0) half * 2 else 0
        val dot = (half * tool.hold.size * grip.size).roundToInt().coerceAtLeast(1)
        // Where the hands are, and to where what they hold points
        val handX = (if (isUp) 13f else 13f + 7f * swing) * half
        // As high as its head, for an axolotl is not as tall as a viking
        val top = Tall[member.who] - 8f
        val handY = (-top + (top - 19f) * swing) * half - step
        val up = -125f - 14f * sin((part / SWINGS_AT).coerceAtMost(1f) * Math.PI.toFloat())
        fun turnAt(swing: Float) = up + (28f - up) * swing + after * 45f

        withTransform({
            translate(x.roundToInt().toFloat(), floor.roundToInt().toFloat())
            if (isLeft) scale(-1f, 1f, Offset.Zero)
        }) {
            drawCell(cast, WHO, if (isUp) ARMS_UP else PLAY, member.who, (4 * swing).roundToInt() * half, half * 2 - step, half.toFloat(), filter)
            val rest = Math.toDegrees(atan2((grip.headY - grip.gripY).toDouble(), (grip.headX - grip.gripX).toDouble())).toFloat()
            fun held(handX: Float, handY: Float, turn: Float, alpha: Float) = withTransform({
                translate(handX.roundToInt().toFloat(), handY.roundToInt().toFloat())
                // In steps, as what is drawn by hand
                rotate((turn / 7.5f).roundToInt() * 7.5f - rest, Offset.Zero)
            }) { drawEdged(edge.takeIf { alpha == 1f }, member, (TOOL.width / 2 - grip.gripX) * dot, (TOOL.height - grip.gripY) * dot, dot, filter ?: if (alpha < 1f) edge?.let { Edges.washOf(it) } else null, alpha) }
            val isFalling = swing > 0f && after < 0.12f
            when {
                tool == Tool.MICROPHONE -> {
                    // It turns over the head, and then the cable is stretched
                    val turn = if (isUp) part * 4f * Math.PI.toFloat() else 0f
                    val far = if (isUp) 17f else 17f + 27f * swing - after * 30f
                    val headX = handX + cos(turn) * far * half
                    val headY = handY + (if (isUp) sin(turn) * 7f - 8f else 0f) * half
                    for (at in 0..14) {
                        val share = at / 14f
                        val sag = sin(share * Math.PI.toFloat()) * (if (isUp) 3f else 7f * (1f - swing)) * half
                        val corner = Offset(((handX + (headX - handX) * share) / half).roundToInt() * half.toFloat(), ((handY + (headY - handY) * share + sag) / half).roundToInt() * half.toFloat())
                        drawRect(Ink, corner - Offset(half.toFloat(), half.toFloat()), Size(half * 4f, half * 3f))
                        drawRect(Cable, corner, Size(half * 2f, half.toFloat()), colorFilter = filter)
                    }
                    held(headX, headY, if (isUp) Math.toDegrees(turn.toDouble()).toFloat() else 0f, 1f)
                }
                tool.isHeavy -> {
                    // From over the head to in front of the feet, turning as it falls
                    fun put(swing: Float, alpha: Float) = held((2f + 30f * sin(swing * Math.PI.toFloat() / 2)) * half, (-top - 1f + (top - 10f) * swing * swing) * half - step, -90f + 55f * swing + after * 20f, alpha)
                    if (isFalling) for (ghost in 2 downTo 1) put((swing - ghost * 0.22f).coerceAtLeast(0f), 0.3f / ghost)
                    put(swing, 1f)
                }
                else -> {
                    if (isFalling) for (ghost in 3 downTo 1) held(handX, handY, turnAt((swing - ghost * 0.16f).coerceAtLeast(0f)), 0.36f / ghost)
                    held(handX, handY, turnAt(swing), 1f)
                }
            }
            if (!isUp || tool == Tool.MICROPHONE) {
                val at = if (tool.isHeavy) Offset((2f + 26f * sin(swing * Math.PI.toFloat() / 2)) * half, (-top + 2f + (top - 16f) * swing) * half) else Offset(handX, handY)
                drawCell(cast, WHO, HAND, member.who, at.x.roundToInt(), at.y.roundToInt() + half * 6, half.toFloat(), filter)
            }
        }
    }

    private fun DrawScope.drawCrown(x: Int, floor: Int, half: Int) = Crown.forEachIndexed { row, dots ->
        dots.forEachIndexed { column, dot ->
            val color = when (dot) { '#' -> Ink; 'o' -> Neon.Solar; 'r' -> Neon.Peyote; else -> null }
            if (color != null) drawRect(color, Offset(x + (column - dots.length / 2f) * 2 * half, floor + (row - Crown.size) * 2f * half), Size(half * 2f, half * 2f))
        }
    }

    /** Only who it is, standing. */
    fun DrawScope.drawWho(who: Int, x: Float, floor: Float, dot: Int, filter: ColorFilter? = null, isHappy: Boolean = false) = drawCell(cast, WHO, if (isHappy) ARMS_UP else 0, who, x.roundToInt(), floor.roundToInt(), dot.toFloat(), filter)

    /** @param filter to show what can't be played yet */
    fun DrawScope.drawTool(tool: Tool, evolution: Evolution, x: Float, floor: Float, dot: Int, filter: ColorFilter? = null) =
        drawCell(tools, TOOL, evolution.ordinal, tool.ordinal, x.roundToInt(), floor.roundToInt(), dot.toFloat(), filter)

    private fun DrawScope.drawTool(member: Member, hold: Hold, half: Int, lift: Int, wide: Float, filter: ColorFilter?, edge: Edge?) {
        // The ones with a bell already go down
        val isUpsideDown = member.tool == Tool.FLUTE && member.evolution != Evolution.NORDIC
        // Whole, for all of its dots to be the same
        val dot = (half * hold.size).roundToInt().coerceAtLeast(1)
        // Its last rows are the lowest part, also when it is turned around
        val floor = hold.floor * half + lift - if (isUpsideDown) FLUTE_TALL * dot else 0
        withTransform({ scale(wide, if (isUpsideDown) -1f else 1f, Offset(hold.x * half.toFloat(), floor.toFloat())) }) {
            drawEdged(edge, member, hold.x * half, floor, dot, filter)
        }
    }

    /** What somebody plays, with the element that it is full of. */
    private fun DrawScope.drawEdged(edge: Edge?, member: Member, x: Int, floor: Int, dot: Int, filter: ColorFilter?, alpha: Float = 1f) {
        fun put(right: Int, down: Int, filter: ColorFilter?) = drawCell(tools, TOOL, member.evolution.ordinal, member.tool.ordinal, x + right, floor + down, dot.toFloat(), filter, alpha)
        if (edge == null) return put(0, 0, filter)
        val middle = Offset(x.toFloat(), floor - TOOL.height * dot / 2f)
        val wide = TOOL.width * dot * 0.8f
        val tall = TOOL.height * dot * 0.85f
        with(Edges) {
            drawOutline(edge, middle, wide, tall, dot) { right, down, color -> put(right, down, color) }
            put(0, 0, filter)
            if (filter == null) put(0, 0, washOf(edge))
            drawBits(edge, middle, wide, tall, dot)
        }
    }

    /** @param x of its middle, and [floor] of its lowest part */
    private fun DrawScope.drawCell(image: ImageBitmap, cell: IntSize, column: Int, row: Int, x: Int, floor: Int, dot: Float, filter: ColorFilter?, alpha: Float = 1f) {
        val size = IntSize((cell.width * dot).roundToInt(), (cell.height * dot).roundToInt())
        drawImage(image, IntOffset(column * cell.width, row * cell.height), cell, IntOffset(x - size.width / 2, floor - size.height), size, alpha, colorFilter = filter, filterQuality = FilterQuality.None)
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

        /** When what is held up begins to fall. */
        const val SWINGS_AT = 0.72f
        const val FLUTE_TALL = 28
        val Ink = Color(0xFF0D0A12)

        /** An instant, while one becomes the other. */
        val Change = ColorFilter.tint(Color(0xFFFFF0B0), BlendMode.SrcIn)
        val Wood = Color(0xFFE8CE96)
        val Cable = Color(0xFF8C8CA0)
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
