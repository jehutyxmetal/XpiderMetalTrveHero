package com.jehutyx.apps.trvehero.ui.game

import android.graphics.Paint
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.StageLook
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.ui.theme.Signal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * The concert behind the neck: flat layers, each at its depth. The far ones move less than the near ones, and that is what
 * makes it look deep. The neck is not here, because what is touched never moves.
 */
@Composable
internal fun Scenery(viewModel: GameViewModel, options: GameOptions, look: StageLook, modifier: Modifier = Modifier) {
    val mood = remember { StageMood() }
    Spacer(modifier.drawWithCache {
        val place = StagePlace(size, options.quality, 1.dp.toPx(), look)
        val tools = StageTools(place)
        onDrawBehind {
            val show = viewModel.show ?: return@onDrawBehind
            val game = viewModel.session ?: return@onDrawBehind
            // The clock of the song: when it is paused, all of them stand still
            val timeMs = viewModel.timeMs
            mood.follow(timeMs, game.combo, game.isFurious)
            val now = StageMoment(
                timeMs = timeMs,
                beat = show.beat(timeMs),
                pulse = if (options.movesStage) show.pulse(timeMs) else 0f,
                energy = show.energy(timeMs),
                joy = mood.joy,
                fury = mood.fury,
                isCalm = !options.movesStage
            )
            layer(place, now, depth = 0.25f) { drawWall(place, tools, now) }
            layer(place, now, depth = 0.4f) { drawBeams(place, tools, now) }
            layer(place, now, depth = 0.6f) { drawBand(place, tools, now) }
            for (row in 0 until place.crowdRows) layer(place, now, depth = 0.8f + 0.3f * row) { drawCrowd(place, tools, now, row) }
        }
    })
}

/** What the drawing needs to know of an instant. [beat] counts them, and all from [pulse] on goes from 0 to 1. */
private class StageMoment(
    val timeMs: Float, val beat: Float, val pulse: Float, val energy: Float,
    /** How much the crowd likes it. */
    val joy: Float, val fury: Float, val isCalm: Boolean
)

/** It changes little by little, although the notes in a row begin again at once. */
private class StageMood {
    var joy = 0f
        private set
    var fury = 0f
        private set
    private var lastMs = 0f

    fun follow(timeMs: Float, combo: Int, isFurious: Boolean) {
        val gone = (timeMs - lastMs).coerceIn(0f, 100f)
        lastMs = timeMs
        val wanted = if (isFurious) 1f else (combo / JOYFUL_COMBO).coerceAtMost(1f)
        joy += (wanted - joy) * (1f - exp(-gone / 700f))
        fury += ((if (isFurious) 1f else 0f) - fury) * (1f - exp(-gone / 250f))
    }

    private companion object {
        const val JOYFUL_COMBO = 25f
    }
}

private enum class Musician { DRUMMER, SINGER, GUITARIST, BASSIST }

/** @property x and [floor] are parts of the screen, and [height] too. The far ones are smaller and darker */
private class Spot(val who: Musician, val x: Float, val floor: Float, val height: Float, val light: Float)

/** Where everything is. Upright the band is over the neck, and lying down at both sides of it. */
private class StagePlace(val size: Size, quality: StageQuality, val unit: Float, val look: StageLook) {
    val accent = look.band?.let { Color(it.color.argb) } ?: Signal
    val isWide = size.width > size.height

    /** Where the wall ends and the stage begins. */
    val floor = size.height * if (isWide) 0.44f else 0.335f

    /** From the farthest to the nearest. */
    val spots = if (isWide) listOf(
        Spot(Musician.DRUMMER, 0.39f, 0.40f, 0.30f, 0.5f), Spot(Musician.SINGER, 0.63f, 0.43f, 0.33f, 0.75f),
        Spot(Musician.GUITARIST, 0.285f, 0.53f, 0.44f, 1f), Spot(Musician.BASSIST, 0.695f, 0.55f, 0.42f, 1f)
    ) else listOf(
        Spot(Musician.DRUMMER, 0.325f, 0.295f, 0.115f, 0.5f), Spot(Musician.SINGER, 0.735f, 0.325f, 0.135f, 0.75f),
        Spot(Musician.GUITARIST, 0.14f, 0.40f, 0.17f, 1f), Spot(Musician.BASSIST, 0.89f, 0.40f, 0.165f, 1f)
    )

    val dotGap = unit * when (quality) {
        StageQuality.LOW -> 22f
        StageQuality.MEDIUM -> 15f
        StageQuality.HIGH -> 11f
    }
    val beams = when (quality) {
        StageQuality.LOW -> 0
        StageQuality.MEDIUM -> 4
        StageQuality.HIGH -> 7
    }.coerceAtMost((look.venue?.crowd ?: 3) * 3 - 1)
    val crowdRows = when (quality) {
        StageQuality.LOW -> 1
        StageQuality.MEDIUM -> 2
        StageQuality.HIGH -> 3
    }.coerceAtMost(look.venue?.crowd ?: 3)

    /** The heads of a row, from the top. */
    fun rowTop(row: Int): Float = size.height * (if (isWide) 0.60f + 0.075f * row else 0.50f + 0.065f * row)
    fun headSize(row: Int): Float = unit * (17f + 6f * row)
}

/** What is made only once for each size of the screen. */
private class StageTools(place: StagePlace) {
    val path = Path()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    // A layer that moves shows a little of what is out of the screen
    private val margin = place.size.width * MARGIN
    val columns = ((place.size.width + 2 * margin) / place.dotGap).toInt() + 1
    val rows = (place.floor / place.dotGap).toInt() + 1
    val left = -margin

    /** Two numbers for each dot: the ones that are lit begin in one end, and the others in the other one. */
    val dots = FloatArray(columns * rows * 2)

    /** Which way and how far each dot is from the middle of the wall, for the backdrops that are round. */
    val angles = FloatArray(columns * rows)
    val reaches = FloatArray(columns * rows)

    /** The logo of the band, at both sides of the wall. Lying down there is only one free place, over the bar of the fury. */
    val logoGap = place.unit * if (place.isWide) 6f else 7f
    val logo: FloatArray = ArrayList<Float>().apply {
        val logo = place.look.band?.logo ?: return@apply
        for (side in if (place.isWide) floatArrayOf(0.82f) else floatArrayOf(0.17f, 0.83f)) for (row in 0 until Logo.SIDE) for (column in 0 until Logo.SIDE) if (logo.isOn(column, row)) {
            add(place.size.width * side + (column - Logo.SIDE / 2) * logoGap)
            add(place.size.height * (if (place.isWide) 0.085f else 0.17f) + (row - Logo.SIDE / 2) * logoGap)
        }
    }.toFloatArray()

    init {
        for (column in 0 until columns) for (row in 0 until rows) {
            val x = left + column * place.dotGap - place.size.width / 2
            val y = place.floor / 2 - (row + 0.5f) * place.dotGap
            angles[column * rows + row] = atan2(y, x)
            reaches[column * rows + row] = hypot(x, y) / place.unit
        }
    }
    val whiteBeam = beam(Color.White, 0.20f, place)
    val redBeam = beam(Signal, 0.55f, place)
    val ground = Brush.verticalGradient(listOf(Color(0xFF242424), Color.Black), place.floor, place.floor + place.size.height * 0.3f)

    val crowds = List(place.crowdRows) { row -> Crowd(place, row, margin) }

    private fun beam(color: Color, alpha: Float, place: StagePlace) =
        Brush.verticalGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), 0f, place.size.height * 0.75f)

    companion object {
        const val MARGIN = 0.08f
    }
}

/** A row of people. Each has a place, when it jumps, how tall it is, and how soon it lifts its arms. */
private class Crowd(place: StagePlace, row: Int, margin: Float) {
    private val gap = place.headSize(row) * 1.75f
    val count = ((place.size.width + 2 * margin) / gap).toInt() + 2
    private val chance = Random(11 + row)
    val x = FloatArray(count) { -margin + (it + 0.6f * (chance.nextFloat() - 0.5f)) * gap }
    val late = FloatArray(count) { chance.nextFloat() }
    val tall = FloatArray(count) { chance.nextFloat() }
    val shy = FloatArray(count) { 0.15f + 0.85f * chance.nextFloat() }
    val heads = FloatArray(count * 2)
    val bodies = FloatArray(count * 4)

    /** Two arms with two pieces each. */
    val arms = FloatArray(count * 16)
}

private const val TURN = 2f * PI.toFloat()

/** The camera goes from side to side, nearer on each beat, and shakes with the fury. */
private inline fun DrawScope.layer(place: StagePlace, now: StageMoment, depth: Float, draw: DrawScope.() -> Unit) {
    if (now.isCalm) return draw()
    val sway = sin(now.timeMs / 5_200f * TURN) * place.size.width * 0.022f
    val shake = now.fury * now.pulse * 5f * place.unit
    val zoom = 1f + (0.018f * now.pulse * (0.4f + 0.6f * now.energy) + 0.05f * now.fury) * depth
    withTransform({
        translate((sway + shake * sin(now.timeMs * 0.09f)) * depth, shake * cos(now.timeMs * 0.11f) * depth)
        scale(zoom, zoom, Offset(place.size.width / 2, place.floor))
    }) { draw() }
}

/**
 * Whether a dot of a round backdrop has light. The drawing moves slowly. With the music it gets farther and brighter,
 * but not thicker: it would not be read any more.
 *
 * @param reach how far from the middle it is
 * @param gap from one dot to the next one
 */
private fun isLit(gear: Gear, angle: Float, reach: Float, gap: Float, now: StageMoment): Boolean = reach < 90f + 420f * now.energy && when (gear) {
    Gear.RAYS -> sin(angle * 10f + now.beat * 0.4f) > 0.45f
    Gear.RINGS -> (reach / (gap * 5) - now.beat * 0.25f).mod(1f) < 0.3f
    Gear.WEB -> {
        // Ten threads from the middle, and others that hang between them
        val part = (angle / TURN * 10f).mod(1f)
        val toThread = minOf(part, 1f - part)
        toThread / 10f * TURN * reach < gap * 0.55f || (reach * (1f + 0.4f * toThread)).mod(gap * 5) < gap
    }
    else -> false
}

/** A wall of dots, where the music goes up and down, or what the band bought. */
private fun DrawScope.drawWall(place: StagePlace, tools: StageTools, now: StageMoment) {
    val dots = tools.dots
    var lit = 0
    var dark = dots.size
    val gear = place.look.gear(GearKind.BACKDROP)
    for (column in 0 until tools.columns) {
        val x = tools.left + column * place.dotGap
        // The same at both sides
        val far = abs(column - tools.columns / 2) * place.dotGap / place.unit
        val wave = 0.5f + 0.3f * sin(far * 0.035f - now.beat * PI.toFloat() / 2) + 0.2f * sin(far * 0.083f + now.beat * PI.toFloat() / 4)
        val height = tools.rows * (0.06f + (0.75f * wave + 0.15f * now.pulse) * now.energy)
        for (row in 0 until tools.rows) {
            val y = place.floor - (row + 0.5f) * place.dotGap
            if (if (gear == Gear.BARS) row < height else isLit(gear, tools.angles[column * tools.rows + row], tools.reaches[column * tools.rows + row], place.dotGap / place.unit, now)) {
                dots[lit++] = x
                dots[lit++] = y
            } else {
                dots[--dark] = y
                dots[--dark] = x
            }
        }
    }
    val canvas = drawContext.canvas.nativeCanvas
    tools.paint.strokeWidth = place.dotGap * 0.3f
    tools.paint.color = Color.White.copy(alpha = 0.10f).toArgb()
    canvas.drawPoints(dots, dark, dots.size - dark, tools.paint)
    if (gear == Gear.BARS) {
        tools.paint.color = lerp(Color.White, Signal, now.fury).copy(alpha = 0.34f + 0.12f * now.pulse + 0.25f * now.fury).toArgb()
    } else {
        tools.paint.strokeWidth = place.dotGap * 0.5f
        tools.paint.color = lerp(place.accent, Signal, now.fury).copy(alpha = 0.35f + 0.25f * now.energy + 0.1f * now.pulse + 0.2f * now.fury).toArgb()
    }
    canvas.drawPoints(dots, 0, lit, tools.paint)
    if (tools.logo.isEmpty()) return
    // Over a shadow, to be read on any backdrop
    tools.paint.strokeWidth = tools.logoGap * 2.2f
    tools.paint.color = Color.Black.toArgb()
    canvas.drawPoints(tools.logo, tools.paint)
    tools.paint.strokeWidth = tools.logoGap * 0.8f
    tools.paint.color = lerp(place.accent, Signal, now.fury).copy(alpha = 0.75f + 0.25f * now.pulse).toArgb()
    canvas.drawPoints(tools.logo, tools.paint)
}

private fun DrawScope.drawBeams(place: StagePlace, tools: StageTools, now: StageMoment) {
    val time = if (now.isCalm) 0f else now.beat / 8f
    for (beam in 0 until place.beams) {
        val from = Offset(size.width * (beam + 0.5f) / place.beams, -8f * place.unit)
        val angle = 24f * sin((time + beam * 0.31f) * TURN) - 16f * (from.x / size.width - 0.5f) * 2f
        tools.path.reset()
        tools.path.moveTo(from.x - 5f * place.unit, from.y)
        tools.path.lineTo(from.x + 5f * place.unit, from.y)
        tools.path.lineTo(from.x + 46f * place.unit, size.height * 0.75f)
        tools.path.lineTo(from.x - 46f * place.unit, size.height * 0.75f)
        tools.path.close()
        rotate(angle, from) {
            val light = 0.35f + 0.65f * now.energy
            if (now.fury < 1f) drawPath(tools.path, tools.whiteBeam, alpha = light * (1f - now.fury))
            if (now.fury > 0f) drawPath(tools.path, tools.redBeam, alpha = light * now.fury)
        }
    }
}

private fun DrawScope.drawBand(place: StagePlace, tools: StageTools, now: StageMoment) {
    val margin = size.width * StageTools.MARGIN
    drawRect(tools.ground, Offset(-margin, place.floor), Size(size.width + 2 * margin, size.height - place.floor))
    drawLine(Color.White.copy(alpha = 0.35f), Offset(-margin, place.floor), Offset(size.width + margin, place.floor), place.unit)
    for (spot in place.spots) {
        val body = Body(this, Offset(size.width * spot.x, size.height * spot.floor), size.height * spot.height, spot.light, now, place)
        // First a black edge, to be told from the lights behind
        for (isEdge in listOf(true, false)) body.draw(spot.who, isEdge)
    }
}

/** Somebody made of a few lines. All the measures are parts of how tall it is, from between its feet. */
private class Body(private val scope: DrawScope, private val at: Offset, private val tall: Float, light: Float, private val now: StageMoment, private val place: StagePlace) {
    private val skin = lerp(Color.Black, Color(0xFFE8E8E8), light * 0.85f)
    private val accent = lerp(Color.Black, place.accent, 0.35f + 0.65f * light)
    private val edge = tall * 0.035f
    private var isEdge = false

    /** 1 with the head down, on the beat. */
    private val bang = (0.5f + 0.5f * cos(now.beat * TURN)) * (0.25f + 0.75f * now.energy)
    private val knees = 0.03f * bang

    private fun point(x: Float, y: Float) = Offset(at.x + x * tall, at.y - y * tall)

    private fun line(fromX: Float, fromY: Float, toX: Float, toY: Float, width: Float, color: Color = skin) = scope.drawLine(
        if (isEdge) Color.Black else color, point(fromX, fromY), point(toX, toY), width * tall + if (isEdge) edge * 2 else 0f, StrokeCap.Round
    )

    private fun disc(x: Float, y: Float, radius: Float, color: Color = skin) =
        scope.drawCircle(if (isEdge) Color.Black else color, radius * tall + if (isEdge) edge else 0f, point(x, y))

    fun draw(who: Musician, isEdge: Boolean) {
        this.isEdge = isEdge
        when (who) {
            Musician.DRUMMER -> drummer()
            Musician.SINGER -> singer()
            Musician.GUITARIST -> guitarist(side = 1f, isBass = false)
            Musician.BASSIST -> guitarist(side = -1f, isBass = true)
        }
    }

    private fun trunk(lean: Float) {
        val hip = 0.47f - knees
        for (side in intArrayOf(-1, 1)) {
            line(side * 0.05f, hip, side * 0.13f, 0.24f, 0.075f)
            line(side * 0.13f, 0.24f, side * 0.15f, 0.02f, 0.065f)
        }
        line(0f, hip, lean * 0.5f, 0.76f - knees, 0.15f)
        head(lean, 0.90f - knees)
    }

    /** The hair is what is seen of a head that goes up and down. */
    private fun head(lean: Float, y: Float) {
        val x = lean + 0.05f * bang * if (lean < 0f) -1 else 1
        val down = y - 0.05f * bang
        disc(x, down, 0.065f)
        for (hair in -1..1) line(x + hair * 0.035f, down + 0.02f, x + hair * 0.055f + 0.04f * bang * if (lean < 0f) -1 else 1, down - 0.13f + 0.03f * bang, 0.03f)
    }

    /** @param side where the neck of the guitar goes: 1 is to the right */
    private fun guitarist(side: Float, isBass: Boolean) {
        trunk(lean = 0.03f * side)
        val shoulder = 0.76f - knees
        val hip = 0.50f - knees
        val reach = if (isBass) 0.46f else 0.38f
        // As abstract as the rest
        val gear = place.look.gear(GearKind.GUITAR)
        if (gear == Gear.CLASSIC || gear == Gear.TWO_NECKS) {
            disc(-0.10f * side, hip - 0.04f, 0.10f, accent)
            disc(0.01f * side, hip + 0.01f, 0.075f, accent)
        } else {
            line(0f, hip, -0.20f * side, hip + 0.06f, 0.07f, accent)
            line(0f, hip, -0.17f * side, hip - 0.11f, 0.07f, accent)
        }
        if (gear == Gear.SPIKES) {
            line(-0.02f * side, hip, 0.08f * side, hip + 0.15f, 0.03f, accent)
            line(-0.02f * side, hip, 0.13f * side, hip - 0.10f, 0.03f, accent)
            line(-0.20f * side, hip + 0.06f, -0.27f * side, hip + 0.16f, 0.025f, accent)
            line(-0.17f * side, hip - 0.11f, -0.22f * side, hip - 0.21f, 0.025f, accent)
        }
        if (gear == Gear.TWO_NECKS) line(0f, hip - 0.05f, (reach + 0.03f) * side, hip + 0.09f, 0.03f, accent)
        line(0f, hip, reach * side, hip + 0.20f, 0.03f, accent)
        val strum = 0.035f * sin(now.beat * TURN * if (isBass) 1f else 2f) * (0.3f + 0.7f * now.energy)
        line(-0.07f * side, shoulder, -0.19f * side, hip + 0.10f, 0.05f)
        line(-0.19f * side, hip + 0.10f, -0.05f * side, hip + strum, 0.045f)
        line(0.08f * side, shoulder, 0.20f * side, hip + 0.03f, 0.05f)
        line(0.20f * side, hip + 0.03f, reach * 0.72f * side, hip + 0.15f, 0.045f)
    }

    private fun singer() {
        trunk(lean = -0.03f)
        val shoulder = 0.76f - knees
        line(-0.17f, 0.02f, -0.17f, 0.79f, 0.018f)
        line(-0.25f, 0.01f, -0.09f, 0.01f, 0.018f)
        disc(-0.165f, 0.82f, 0.024f, accent)
        line(-0.07f, shoulder, -0.20f, 0.60f, 0.05f)
        line(-0.20f, 0.60f, -0.17f, 0.73f, 0.045f)
        // The other arm goes up when the song does
        val up = now.energy * (0.75f + 0.25f * now.joy)
        val hand = 0.48f + 0.58f * up
        line(0.07f, shoulder, 0.19f, 0.60f + 0.20f * up, 0.05f)
        line(0.19f, 0.60f + 0.20f * up, 0.20f, hand, 0.045f)
        if (up > 0.6f) for (finger in intArrayOf(-1, 1)) line(0.20f + finger * 0.015f, hand, 0.20f + finger * 0.04f, hand + 0.06f, 0.016f)
    }

    /** @param x of its middle */
    private fun kick(x: Float) {
        disc(x, 0.22f, 0.22f)
        if (isEdge) return
        // It sounds on the beat
        scope.drawCircle(Color.Black, 0.19f * tall, point(x, 0.22f))
        scope.drawCircle(accent, (0.10f + 0.06f * now.pulse) * tall, point(x, 0.22f), style = Stroke(0.02f * tall))
    }

    private fun drummer() {
        val gear = place.look.gear(GearKind.DRUMS)
        if (gear == Gear.GONG) {
            disc(0f, 0.86f, 0.40f, accent)
            if (!isEdge) scope.drawCircle(Color.Black, 0.36f * tall, point(0f, 0.86f))
            if (!isEdge) scope.drawCircle(accent, 0.10f * tall, point(0f, 1.12f))
        }
        line(0f, 0.40f, 0f, 0.74f, 0.17f)
        head(0.01f, 0.90f)
        for (side in intArrayOf(-1, 1)) {
            // One hand and then the other
            val up = (0.5f + 0.5f * sin(now.beat * TURN + side * PI.toFloat() / 2)) * (0.3f + 0.7f * now.energy)
            val hand = 0.52f + 0.20f * up
            line(side * 0.09f, 0.74f, side * 0.24f, 0.58f, 0.055f)
            line(side * 0.24f, 0.58f, side * 0.26f, hand, 0.05f)
            line(side * 0.26f, hand, side * 0.36f, hand + 0.02f + 0.16f * up, 0.018f)
            line(side * 0.46f, 0.02f, side * 0.46f, 0.70f, 0.016f)
            line(side * 0.36f, 0.71f, side * 0.56f, 0.67f, 0.025f)
            disc(side * 0.30f, 0.42f, 0.09f)
        }
        if (gear == Gear.ONE_KICK) kick(0f) else for (side in intArrayOf(-1, 1)) kick(side * 0.23f)
    }
}

/** Heads, shoulders and arms, darker the nearer they are. With more notes in a row more people jump and lift their arms. */
private fun DrawScope.drawCrowd(place: StagePlace, tools: StageTools, now: StageMoment, row: Int) {
    val crowd = tools.crowds[row]
    val head = place.headSize(row)
    val top = place.rowTop(row)
    val wild = now.joy * (0.4f + 0.6f * now.energy)
    var arms = 0
    for (one in 0 until crowd.count) {
        val phase = (now.beat - 0.18f * crowd.late[one]) * PI.toFloat()
        val jump = abs(sin(phase)) * head * (0.10f + 0.65f * wild) * (0.6f + 0.4f * crowd.tall[one])
        val x = crowd.x[one]
        val y = top - head * 0.35f * crowd.tall[one] - jump
        crowd.heads[one * 2] = x
        crowd.heads[one * 2 + 1] = y
        crowd.bodies.put(one * 4, x, y + head * 1.25f, x, y + head * 4f)
        // From nothing to straight up, each one when it wants
        val up = ((now.joy - crowd.shy[one]) * 4f).coerceIn(0f, 1f)
        if (up == 0f) continue
        val wave = sin(phase + crowd.late[one] * 3f) * head * 0.18f
        for (side in intArrayOf(-1, 1)) {
            // Some lift only one
            if (side == 1 && crowd.late[one] < 0.45f) continue
            val elbowX = x + side * head * 0.72f
            val elbowY = y + head * (0.75f - 0.75f * up)
            arms = crowd.arms.put(arms, x + side * head * 0.5f, y + head * 0.8f, elbowX, elbowY)
            arms = crowd.arms.put(arms, elbowX, elbowY, elbowX + wave - side * head * 0.12f, elbowY - head * 1.05f * up)
        }
    }
    val color = when (place.crowdRows - row) {
        1 -> Color(0xFF0B0B0B)
        2 -> Color(0xFF1B1B1B)
        else -> Color(0xFF2C2C2C)
    }
    val canvas = drawContext.canvas.nativeCanvas
    val paint = tools.paint
    // A light from the stage draws their edge, and over it goes the shadow of each one
    for (isEdge in listOf(true, false)) {
        val more = if (isEdge) 2.5f * place.unit else 0f
        paint.color = (if (isEdge) lerp(Color(0xFF5A5A5A), Signal, now.fury) else color).toArgb()
        paint.strokeWidth = head * 0.30f + more
        canvas.drawLines(crowd.arms, 0, arms, paint)
        paint.strokeWidth = head + more
        canvas.drawPoints(crowd.heads, paint)
        paint.strokeWidth = head * 1.45f + more
        canvas.drawLines(crowd.bodies, paint)
    }
    val margin = size.width * StageTools.MARGIN
    drawRect(color, Offset(-margin, top + head * 2.2f), Size(size.width + 2 * margin, size.height - top))
}

private fun FloatArray.put(at: Int, fromX: Float, fromY: Float, toX: Float, toY: Float): Int {
    this[at] = fromX
    this[at + 1] = fromY
    this[at + 2] = toX
    this[at + 3] = toY
    return at + 4
}
