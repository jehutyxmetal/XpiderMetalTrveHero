package com.jehutyx.apps.trvehero.ui.game

import android.graphics.Paint
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.StageLook
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.CrowdPose
import com.jehutyx.apps.trvehero.core.game.Fight
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.Passerby
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.core.game.crowdPose
import com.jehutyx.apps.trvehero.ui.career.bandPicture
import com.jehutyx.apps.trvehero.ui.components.lit
import com.jehutyx.apps.trvehero.ui.theme.Neon
import com.jehutyx.apps.trvehero.ui.theme.Signal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.graphics.drawscope.scale

/**
 * The concert behind the neck: flat layers, each at its depth. The far ones move less than the near ones, and that is what
 * makes it look deep. The neck is not here, because what is touched never moves.
 */
@Composable
internal fun Scenery(viewModel: GameViewModel, options: GameOptions, look: StageLook, modifier: Modifier = Modifier) {
    val mood = remember { StageMood() }
    val pieces = bandPieces()
    val people = pixelCrowd()
    val players = pixelPlayers()
    val backdrop = Backdrop.of(look.venue)
    val picture = backdropPicture(backdrop)
    val face = bandPicture(look.band?.image.orEmpty())
    Spacer(modifier.drawWithCache {
        val place = StagePlace(size, options.quality, 1.dp.toPx(), look, backdrop, picture, face)
        val tools = StageTools(place)
        onDrawBehind {
            val show = viewModel.show ?: return@onDrawBehind
            val game = viewModel.session ?: return@onDrawBehind
            // The clock of the song: when it is paused, all of them stand still
            val timeMs = viewModel.timeMs
            mood.follow(timeMs, game.combo, game.isFurious)
            val now = StageMoment(
                timeMs = timeMs,
                beat = if (options.movesStage) show.beat(timeMs) else 0f,
                pulse = if (options.movesStage) show.pulse(timeMs) else 0f,
                energy = show.energy(timeMs),
                joy = mood.joy,
                fury = mood.fury,
                isCalm = !options.movesStage,
                isAngry = viewModel.hasCrowd && game.crowd < GameSession.ANGRY_CROWD
            )
            layer(place, now, depth = 0.25f) {
                if (backdrop != null && picture != null && place.area != null) drawPicture(backdrop, picture, place.area, place, tools, now)
                drawWall(place, tools, now)
            }
            layer(place, now, depth = 0.4f) { drawBeams(place, tools, now) }
            layer(place, now, depth = 0.6f, isPixel = look.lineup != null) { drawBand(place, tools, now, pieces, players) }
            // Before the band, and not before the crowd: it is far from who looks
            if (place.air != null) layer(place, now, depth = 0.7f) { with(place.air) { drawWeather(place.sky, now.timeMs, now.energy, now.isCalm) } }
            // In the lot anybody gets on the stage
            if (look.venue == Venue.GARAGE && !now.isCalm) layer(place, now, depth = 0.6f, isPixel = true) { drawFights(place, now, people) }
            for (row in 0 until place.crowdRows) layer(place, now, depth = 0.8f + 0.3f * row, isPixel = true) { drawCrowd(place, tools, now, row, people) }
        }
    })
}

/** What the drawing needs to know of an instant. [beat] counts them, and all from [pulse] on goes from 0 to 1. */
private class StageMoment(
    val timeMs: Float, val beat: Float, val pulse: Float, val energy: Float,
    /** How much the crowd likes it. */
    val joy: Float, val fury: Float, val isCalm: Boolean,
    /** When it is about to throw the band out. */
    val isAngry: Boolean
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

/** @property x and [floor] are parts of the screen, and [height] too. The far ones are smaller and darker */
private class Spot(val who: Post, val x: Float, val floor: Float, val height: Float, val light: Float)

private fun pixelSpots(isWide: Boolean) = if (isWide) listOf(
    // Between the boxes of the points and of the fury, and the neck
    Spot(Post.DRUMMER, 0.335f, 0.43f, 0.27f, 0.85f), Spot(Post.SINGER, 0.655f, 0.43f, 0.27f, 0.92f),
    Spot(Post.GUITARIST, 0.18f, 0.54f, 0.31f, 1f), Spot(Post.BASSIST, 0.79f, 0.57f, 0.25f, 1f), Spot(Post.WINDS, 0.92f, 0.57f, 0.25f, 1f)
) else listOf(
    // The neck ends under them
    Spot(Post.DRUMMER, 0.5f, 0.235f, 0.105f, 0.9f), Spot(Post.WINDS, 0.2f, 0.262f, 0.105f, 0.95f), Spot(Post.SINGER, 0.79f, 0.27f, 0.12f, 1f),
    Spot(Post.GUITARIST, 0.15f, 0.39f, 0.13f, 1f), Spot(Post.BASSIST, 0.86f, 0.40f, 0.13f, 1f)
)

/** Where everything is. Upright the band is over the neck, and lying down at both sides of it. */
private class StagePlace(val size: Size, quality: StageQuality, val unit: Float, val look: StageLook, val backdrop: Backdrop?, picture: PlacePicture?, val face: ImageBitmap?) {
    val accent = look.band?.let { Color(it.color.argb) } ?: Signal
    val isWide = size.width > size.height

    /** Where the wall ends and the stage begins. */
    val floor = size.height * if (isWide) 0.44f else 0.335f

    val logoCenters = (if (isWide) listOf(0.82f) else listOf(0.17f, 0.83f)).map { Offset(size.width * it, size.height * if (isWide) 0.085f else 0.17f) }

    val sight = look.gig?.let { Sight.of(it, look.sight) }

    /** Where the picture of the place goes. */
    val area: Rect? = picture?.let { backdrop?.place(Size(it.far.width.toFloat(), it.far.height.toFloat()), size, floor, sight) }

    val atmosphere = sight?.atmosphere
    val air = atmosphere?.let { Air(it, Air.countOf(quality), unit) }

    /** Where the weather is seen. */
    val sky = Rect(-size.width * 0.05f, 0f, size.width * 1.05f, size.height * if (isWide) 0.62f else 0.5f)
    val hung = sight?.let { Hung(it.dress, sky) }

    /** From the farthest to the nearest. The ones in 8 bits have what they play at their side, and need other places. */
    val spots = (if (look.lineup != null) pixelSpots(isWide) else if (isWide) listOf(
        Spot(Post.DRUMMER, 0.39f, 0.40f, 0.30f, 0.72f), Spot(Post.SINGER, 0.615f, 0.43f, 0.33f, 0.87f),
        Spot(Post.GUITARIST, 0.285f, 0.53f, 0.44f, 1f), Spot(Post.BASSIST, 0.67f, 0.55f, 0.42f, 1f)
    ) else listOf(
        Spot(Post.DRUMMER, 0.325f, 0.295f, 0.115f, 0.72f), Spot(Post.SINGER, 0.735f, 0.325f, 0.135f, 0.87f),
        Spot(Post.GUITARIST, 0.14f, 0.40f, 0.17f, 1f), Spot(Post.BASSIST, 0.89f, 0.40f, 0.165f, 1f)
    )).filter { it.who !in look.absent }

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
    fun rowTop(row: Int): Float = size.height * (if (isWide) 0.50f + 0.085f * row else 0.50f + 0.065f * row)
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
    val logoGap = place.unit * if (place.backdrop != null) 4.5f else if (place.isWide) 6f else 7f
    val logo: FloatArray = ArrayList<Float>().apply {
        val logo = place.look.band?.logo ?: return@apply
        for (center in place.logoCenters) for (row in 0 until Logo.SIDE) for (column in 0 until Logo.SIDE) if (logo.isOn(column, row)) {
            add(center.x + (column - Logo.SIDE / 2) * logoGap)
            add(center.y + (row - Logo.SIDE / 2) * logoGap)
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
    val ground = if (place.backdrop == null) Brush.verticalGradient(listOf(Color(0xFF242424), Color.Black), place.floor, place.floor + place.size.height * 0.3f)
    // The floor of the picture, until it is lost in the dark. Lying down it is a stage before the buildings
    else Brush.verticalGradient(listOf(Night.copy(alpha = if (place.isWide) 0.72f else 0f), Night), place.floor, darkAt(place))

    /** For the score to be read over any sky. */
    val shade = Brush.verticalGradient(listOf(Night.copy(alpha = 0.7f), Night.copy(alpha = 0f)), 0f, place.unit * 130f)

    /** For the ones in 8 bits that are far. */
    val spotLights = place.spots.map { if (it.light == 1f) null else dimmed(it.light, Color.White) }
    val crowds = List(place.crowdRows) { row -> Crowd(place, row, margin) }

    /** The crowd hides the end of the floor, if the picture gets there. */
    private fun darkAt(place: StagePlace): Float = if (place.isWide) place.size.height * 0.62f
    else minOf(place.rowTop(0) + place.headSize(0) * 2, (place.area?.bottom ?: place.size.height) - 8f * place.unit)

    private fun beam(color: Color, alpha: Float, place: StagePlace) =
        Brush.verticalGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), 0f, place.size.height * 0.75f)

    companion object {
        const val MARGIN = 0.08f
    }
}

/** A row of people. Each has a place, who it is, when it jumps, how high, and how soon it lifts its arms. */
private class Crowd(place: StagePlace, row: Int, margin: Float) {
    /** The dots of the drawings are whole, so that all of them are the same. */
    val pixel = (place.headSize(row) * 0.085f).roundToInt().coerceAtLeast(1)
    private val gap = pixel * 28f
    val count = ((place.size.width + 2 * margin) / gap).toInt() + 2
    private val chance = Random(11 + row)
    val x = FloatArray(count) { -margin + (it + 0.5f * (chance.nextFloat() - 0.5f)) * gap }
    val late = FloatArray(count) { chance.nextFloat() }
    val tall = FloatArray(count) { chance.nextFloat() }
    val shy = FloatArray(count) { 0.15f + 0.85f * chance.nextFloat() }

    /** No one is twice in the same row, unless the row is very long. */
    val who = List(count / Passerby.PEOPLE + 1) { (0 until Passerby.PEOPLE).shuffled(chance) }.flatten().take(count).toIntArray()

    /** The far ones get less light. */
    private val light = 1f - 0.17f * (place.crowdRows - 1 - row) - 0.12f
    val calmLight = dimmed(light)
    val furyLight = dimmed(light, Color(0xFFFF9AC0))
}

/** The dark of the pictures. */
private val Night = Color(0xFF0A0616)

private const val TURN = 2f * PI.toFloat()

/**
 * The camera goes from side to side, nearer on each beat, and shakes with the fury.
 *
 * @param isPixel for the drawings in 8 bits: it moves whole pixels and gets no nearer, or their dots would not be all the same
 */
private inline fun DrawScope.layer(place: StagePlace, now: StageMoment, depth: Float, isPixel: Boolean = false, draw: DrawScope.() -> Unit) {
    if (now.isCalm) return draw()
    val sway = sin(now.timeMs / 5_200f * TURN) * place.size.width * 0.022f
    val shake = now.fury * now.pulse * 5f * place.unit
    val zoom = 1f + (0.018f * now.pulse * (0.4f + 0.6f * now.energy) + 0.05f * now.fury) * depth
    withTransform({
        val x = (sway + shake * sin(now.timeMs * 0.09f)) * depth
        val y = shake * cos(now.timeMs * 0.11f) * depth
        if (isPixel) return@withTransform translate(x.roundToInt().toFloat(), y.roundToInt().toFloat())
        translate(x, y)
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

/** A picture from its other side. */
internal inline fun DrawScope.seenFrom(isMirrored: Boolean, area: Rect, draw: DrawScope.() -> Unit) = if (isMirrored) scale(-1f, 1f, area.center, draw) else draw()

/** The place where they play. The music gives it light, and the fury its color. */
private fun DrawScope.drawPicture(backdrop: Backdrop, picture: PlacePicture, area: Rect, place: StagePlace, tools: StageTools, now: StageMoment) {
    val filter = place.atmosphere?.filter
    val isMirrored = place.sight?.isMirrored == true
    seenFrom(isMirrored, area) { drawImage(
        picture.far, dstOffset = IntOffset(area.left.toInt(), area.top.toInt()), dstSize = IntSize(area.width.toInt() + 1, area.height.toInt() + 1),
        colorFilter = filter, filterQuality = FilterQuality.Medium
    ) }
    // Nearer than the buildings, so it goes farther when the camera moves
    val near = if (now.isCalm) 0f else sin(now.timeMs / 5_200f * TURN) * size.width * 0.006f
    val top = area.top + area.height * picture.nearTop
    seenFrom(isMirrored, area) { drawImage(
        picture.near, dstOffset = IntOffset((area.left + near).toInt(), top.toInt()), dstSize = IntSize(area.width.toInt() + 1, (area.bottom - top).toInt() + 1),
        colorFilter = filter, filterQuality = FilterQuality.Medium
    ) }
    place.air?.run { drawLamps(backdrop, area, now.beat, now.pulse, now.energy, isMirrored) }
    place.hung?.run { drawHung(now.timeMs, now.pulse, now.isCalm) }
    val margin = Offset(size.width * StageTools.MARGIN, size.height * StageTools.MARGIN)
    val all = Size(size.width + 2 * margin.x, size.height + 2 * margin.y)
    val light = 0.10f * now.energy + 0.06f * now.pulse
    drawRect(lerp(Night, Neon.Peyote, 0.45f * now.fury), -margin, all, alpha = (backdrop.dim + 0.08f - light).coerceAtLeast(0f))
    drawRect(tools.shade, -margin, all)
}

/** A wall of dots, where the music goes up and down, or what the band bought. Over a picture there is only what they bought. */
private fun DrawScope.drawWall(place: StagePlace, tools: StageTools, now: StageMoment) {
    val dots = tools.dots
    var lit = 0
    var dark = dots.size
    val gear = place.look.gear(GearKind.BACKDROP)
    if (place.backdrop != null && gear == Gear.BARS) return drawLogo(place, tools, now)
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
    if (place.backdrop == null) canvas.drawPoints(dots, dark, dots.size - dark, tools.paint)
    if (gear == Gear.BARS) {
        tools.paint.color = lerp(Color.White, Signal, now.fury).copy(alpha = 0.34f + 0.12f * now.pulse + 0.25f * now.fury).toArgb()
    } else {
        tools.paint.strokeWidth = place.dotGap * 0.5f
        tools.paint.color = lerp(place.accent, Signal, now.fury).copy(alpha = 0.35f + 0.25f * now.energy + 0.1f * now.pulse + 0.2f * now.fury).toArgb()
    }
    canvas.drawPoints(dots, 0, lit, tools.paint)
    drawLogo(place, tools, now)
}

private fun DrawScope.drawLogo(place: StagePlace, tools: StageTools, now: StageMoment) {
    if (place.face != null) return drawFace(place, place.face, tools, now)
    if (tools.logo.isEmpty()) return
    val canvas = drawContext.canvas.nativeCanvas
    // Over a shadow, to be read on any backdrop
    tools.paint.strokeWidth = tools.logoGap * if (place.backdrop == null) 2.2f else 1.6f
    tools.paint.color = Color.Black.toArgb()
    canvas.drawPoints(tools.logo, tools.paint)
    tools.paint.strokeWidth = tools.logoGap * 0.8f
    tools.paint.color = lerp(place.accent, Signal, now.fury).copy(alpha = 0.75f + 0.25f * now.pulse).toArgb()
    canvas.drawPoints(tools.logo, tools.paint)
}

/** The picture of the band, where the logo would be. */
private fun DrawScope.drawFace(place: StagePlace, face: ImageBitmap, tools: StageTools, now: StageMoment) {
    val side = tools.logoGap * Logo.SIDE
    val color = lerp(place.accent, Signal, now.fury).copy(alpha = 0.75f + 0.25f * now.pulse)
    for (center in place.logoCenters) {
        val corner = center - Offset(side / 2, side / 2)
        drawImage(face, dstOffset = IntOffset(corner.x.roundToInt(), corner.y.roundToInt()), dstSize = IntSize(side.roundToInt(), side.roundToInt()), alpha = 0.9f)
        drawRect(color, corner, Size(side, side), style = Stroke(1.5f * place.unit))
    }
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

private fun DrawScope.drawBand(place: StagePlace, tools: StageTools, now: StageMoment, pieces: Pieces, players: PixelPlayers) {
    val margin = size.width * StageTools.MARGIN
    drawRect(tools.ground, Offset(-margin, place.floor), Size(size.width + 2 * margin, size.height - place.floor))
    if (place.backdrop == null || place.isWide) drawLine(Color.White.copy(alpha = 0.35f), Offset(-margin, place.floor), Offset(size.width + margin, place.floor), place.unit)
    val lineup = place.look.lineup
    place.spots.forEachIndexed { index, spot ->
        val at = Offset(size.width * spot.x, size.height * spot.floor)
        val half = (size.height * spot.height / PLAYER_HALVES).roundToInt().coerceAtLeast(1)
        val auraMs = if (now.isCalm) 0f else now.timeMs
        val element = lineup?.of(spot.who)?.element ?: spot.who.element
        if (lineup != null) with(players) {
            drawPlayer(
                lineup.of(spot.who), at.x, at.y, half, now.beat, now.energy, now.pulse, isLeft = spot.x > 0.5f, tools.spotLights[index],
                now.fury, element, auraMs, isLeader = spot.who == lineup.leader
            )
        } else {
            translate(at.x, at.y) { with(Auras) { drawAura(element, half, auraMs, now.fury, isFront = false) } }
            Player(this, at, size.height * spot.height, spot.light, now, place, tools, pieces, spot.who).draw()
            translate(at.x, at.y) { with(Auras) { drawAura(element, half, auraMs, now.fury, isFront = true) } }
        }
    }
}

/** How tall somebody in 8 bits is, in half dots. */
private const val PLAYER_HALVES = 46f

/** What the band is made of: each one is the hero with other clothes and hair, and their arms are the same. */
private class Pieces(val members: Map<Post, MemberPieces>, val openHand: ImageBitmap, val fist: ImageBitmap)

/** Half as big as those of the hero. */
private class MemberPieces(val body: ImageBitmap, val shoulders: ImageBitmap, val head: ImageBitmap)

@Composable
private fun bandPieces() = Pieces(
    mapOf(
        Post.GUITARIST to MemberPieces(picture(R.drawable.band_guitarist_body), picture(R.drawable.band_guitarist_shoulders), picture(R.drawable.band_guitarist_head)),
        Post.BASSIST to MemberPieces(picture(R.drawable.band_bassist_body), picture(R.drawable.band_bassist_shoulders), picture(R.drawable.band_bassist_head)),
        Post.SINGER to MemberPieces(picture(R.drawable.band_singer_body), picture(R.drawable.band_singer_shoulders), picture(R.drawable.band_singer_head)),
        Post.DRUMMER to MemberPieces(picture(R.drawable.band_drummer_body), picture(R.drawable.band_drummer_shoulders), picture(R.drawable.band_drummer_head))
    ),
    picture(R.drawable.hero_arm_strumming), picture(R.drawable.hero_arm_holding)
)

/**
 * Somebody of the band, with what they play. The instruments are made of lines, whose measures are parts of how tall the
 * player is, from between the feet. The player is in the pixels of the drawing of the hero.
 */
private class Player(
    private val scope: DrawScope, private val at: Offset, private val tall: Float, private val light: Float,
    private val now: StageMoment, private val place: StagePlace, private val tools: StageTools, private val pieces: Pieces, private val who: Post
) {
    private val metal = lerp(Color.Black, Color(0xFFE8E8E8), light)
    private val accent = lerp(Color.Black, place.accent, light)
    private val filter = if (light == 1f) null else ColorFilter.tint(Color(light, light, light), BlendMode.Modulate)
    private val edge = tall * 0.012f
    private var isEdge = false

    /** The bassist is turned around, for its neck to go to the other side. */
    private val side = if (who == Post.BASSIST) -1f else 1f

    /** 1 with the head down, on the beat. */
    private val bang = (0.5f + 0.5f * cos(now.beat * TURN)) * (0.25f + 0.75f * now.energy)

    private fun point(x: Float, y: Float) = Offset(at.x + x * side * tall, at.y - y * tall)

    private fun line(fromX: Float, fromY: Float, toX: Float, toY: Float, width: Float, color: Color = metal) = scope.drawLine(
        if (isEdge) Color.Black else color, point(fromX, fromY), point(toX, toY), width * tall + if (isEdge) edge * 2 else 0f, StrokeCap.Round
    )

    private fun disc(x: Float, y: Float, radius: Float, color: Color = metal) =
        scope.drawCircle(if (isEdge) Color.Black else color, radius * tall + if (isEdge) edge else 0f, point(x, y))

    /** First all of it in black and a little bigger, to have an outline as the player does. */
    private inline fun outlined(draw: () -> Unit) {
        isEdge = true
        draw()
        isEdge = false
        draw()
    }

    /** In the pixels of the drawing. */
    private inline fun inDrawing(draw: DrawScope.() -> Unit) = with(scope) {
        withTransform({
            translate(at.x - FEET.x, at.y - FEET.y)
            scale(side * tall / HERO_TALL, tall / HERO_TALL, FEET)
        }) { draw() }
    }

    fun draw() = when (who) {
        Post.DRUMMER -> drummer()
        Post.SINGER -> singer()
        Post.GUITARIST, Post.BASSIST -> guitarist()
        // Only in the band in 8 bits
        Post.WINDS -> Unit
    }

    private fun DrawScope.half(image: ImageBitmap, x: Int, y: Int) = drawImage(
        image, dstOffset = IntOffset(x, y), dstSize = IntSize(image.width * 2, image.height * 2), colorFilter = filter, filterQuality = FilterQuality.Medium
    )

    /** All but the hands, which go over the instrument. */
    private fun body(leftElbow: Offset, leftHand: Offset, leftLength: Float, rightElbow: Offset, rightHand: Offset, turn: Float) = inDrawing {
        val mine = pieces.members.getValue(who)
        half(mine.body, 258, 296)
        drawSleeve(tools.path, LEFT_SHOULDER, leftElbow, leftHand, leftLength, light)
        drawSleeve(tools.path, RIGHT_SHOULDER, rightElbow, rightHand, HOLDING_LENGTH, light)
        half(mine.shoulders, 258, 296)
        withTransform({
            translate(0f, 24f * bang)
            rotate(turn, Offset(FEET.x, 345f))
        }) { half(mine.head, 340, 100) }
    }

    private fun guitarist() {
        val isBass = who == Post.BASSIST
        val hip = 0.50f
        val reach = if (isBass) 0.50f else 0.42f
        val strum = 30f * sin(now.beat * TURN * if (isBass) 1f else 2f) * (0.3f + 0.7f * now.energy)
        val leftElbow = Offset(312f, 545f)
        val leftHand = Offset(415f, 572f + strum)
        // On the neck, which goes up from the hip
        val rightHand = Offset(FEET.x + reach * 0.62f * HERO_TALL, FEET.y - (hip + 0.124f) * HERO_TALL)
        val rightElbow = Offset(632f, 552f)
        body(leftElbow, leftHand, HANGING_LENGTH, rightElbow, rightHand, turn = 5f * sin(now.beat * TURN / 2) * bang)
        outlined { guitar(hip, reach) }
        // Its strings
        line(-0.10f, hip - 0.05f, reach - 0.01f, hip + 0.195f, 0.006f)
        inDrawing {
            drawOpenHand(pieces.openHand, leftElbow, leftHand, filter)
            drawFist(pieces.fist, rightElbow, rightHand, filter)
        }
    }

    private fun guitar(hip: Float, reach: Float) {
        val gear = place.look.gear(GearKind.GUITAR)
        if (gear == Gear.CLASSIC || gear == Gear.TWO_NECKS) {
            disc(-0.10f, hip - 0.04f, 0.10f, accent)
            disc(0.01f, hip + 0.01f, 0.075f, accent)
        } else {
            line(0f, hip, -0.20f, hip + 0.06f, 0.07f, accent)
            line(0f, hip, -0.17f, hip - 0.11f, 0.07f, accent)
        }
        if (gear == Gear.SPIKES) {
            line(-0.02f, hip, 0.08f, hip + 0.15f, 0.03f, accent)
            line(-0.02f, hip, 0.13f, hip - 0.10f, 0.03f, accent)
            line(-0.20f, hip + 0.06f, -0.27f, hip + 0.16f, 0.025f, accent)
            line(-0.17f, hip - 0.11f, -0.22f, hip - 0.21f, 0.025f, accent)
        }
        if (gear == Gear.TWO_NECKS) line(0f, hip - 0.05f, (reach + 0.03f), hip + 0.09f, 0.03f, accent)
        line(0f, hip, reach, hip + 0.20f, 0.032f, accent)
        line(reach, hip + 0.20f, reach + 0.05f, hip + 0.235f, 0.05f, accent)
    }

    private fun singer() {
        // The other arm goes up when the song does
        val up = now.energy * (0.75f + 0.25f * now.joy)
        val leftElbow = Offset(332f - 42f * up, 505f - 75f * up)
        val leftHand = Offset(328f - 60f * up, 640f - 345f * up)
        val rightElbow = Offset(598f, 520f)
        val rightHand = Offset(512f, 432f + 10f * bang)
        body(leftElbow, leftHand, HANGING_LENGTH, rightElbow, rightHand, turn = -4f * up)
        inDrawing {
            // The microphone, up to the mouth
            val end = Offset(478f, 352f + 24f * bang)
            for (extra in floatArrayOf(10f, 0f)) {
                val isInk = extra > 0f
                drawLine(if (isInk) Color.Black else metal, rightHand + Offset(8f, 24f), end, 15f + extra, StrokeCap.Round)
                drawCircle(if (isInk) Color.Black else accent, 18f + extra / 2, end)
            }
            drawOpenHand(pieces.openHand, leftElbow, leftHand, filter)
            drawFist(pieces.fist, rightElbow, rightHand, filter)
        }
    }

    /** @param x of its middle */
    private fun kick(x: Float) {
        outlined { disc(x, 0.22f, 0.22f) }
        // It sounds on the beat
        scope.drawCircle(Color.Black, 0.19f * tall, point(x, 0.22f))
        scope.drawCircle(accent, (0.10f + 0.06f * now.pulse) * tall, point(x, 0.22f), style = Stroke(0.02f * tall))
    }

    private fun drummer() {
        val gear = place.look.gear(GearKind.DRUMS)
        if (gear == Gear.GONG) {
            outlined { disc(0f, 0.86f, 0.42f, accent) }
            scope.drawCircle(Color.Black, 0.38f * tall, point(0f, 0.86f))
        }
        // One hand and then the other
        fun up(which: Int) = (0.5f + 0.5f * sin(now.beat * TURN + which * PI.toFloat() / 2)) * (0.3f + 0.7f * now.energy)
        fun hand(which: Int) = Offset(FEET.x + which * 205f, 505f - 150f * up(which))
        fun elbow(which: Int) = Offset(FEET.x + which * 178f, 600f)
        body(elbow(-1), hand(-1), HOLDING_LENGTH, elbow(1), hand(1), turn = 3f * sin(now.beat * TURN / 2))
        outlined {
            for (which in intArrayOf(-1, 1)) {
                line(which * 0.47f, 0.02f, which * 0.47f, 0.62f, 0.016f)
                line(which * 0.36f, 0.64f, which * 0.58f, 0.60f, 0.025f, accent)
                disc(which * 0.27f, 0.40f, 0.10f)
            }
        }
        if (gear == Gear.ONE_KICK) kick(0f) else for (which in intArrayOf(-1, 1)) kick(which * 0.23f)
        inDrawing {
            for (which in intArrayOf(-1, 1)) {
                val hand = hand(which)
                val tip = hand + Offset(which * 95f, 15f - 110f * up(which))
                drawLine(Color.Black, hand, tip, 20f, StrokeCap.Round)
                drawLine(metal, hand, tip, 11f, StrokeCap.Round)
                drawFist(pieces.fist, elbow(which), hand, filter)
            }
        }
    }
}

/** How tall the hero is, in the pixels of the drawing. */
private const val HERO_TALL = 830f

/** People in 8 bits. With more notes in a row more of them jump and lift their arms. */
private fun DrawScope.drawCrowd(place: StagePlace, tools: StageTools, now: StageMoment, row: Int, people: PixelCrowd) {
    val crowd = tools.crowds[row]
    val pixel = crowd.pixel
    val floor = place.rowTop(row) + PERSON_DOTS * pixel
    val wild = now.joy * (0.4f + 0.6f * now.energy)
    val filter = if (now.fury > 0.5f) crowd.furyLight else crowd.calmLight
    val margin = size.width * StageTools.MARGIN
    for (one in 0 until crowd.count) {
        val late = crowd.late[one]
        val jump = abs(sin((now.beat - 0.18f * late) * PI.toFloat())) * (1.6f + 14f * wild) * (0.6f + 0.4f * crowd.tall[one])
        val pose = crowdPose(now.beat, now.joy, now.fury > 0.5f, now.isAngry, crowd.shy[one], late)
        with(people.people) {
            draw(crowd.who[one], pose.column, crowd.x[one], floor - (6f * crowd.tall[one]).roundToInt() * pixel - jump.roundToInt() * pixel, pixel, late < 0.5f, filter)
        }
    }
    // Somebody always has to get to the other side
    if (!now.isCalm && (row < place.crowdRows - 1 || place.crowdRows == 1)) Passerby.at(now.timeMs.toLong().coerceAtLeast(0), lane = row)?.let {
        with(people) { drawPasserby(it, -margin, size.width + margin, floor + 10f * pixel, pixel, filter) }
    }
}

/** How tall the people are, in dots. */
private const val PERSON_DOTS = 44

/** The ones that fight on the stage, at the sides of the neck. */
private fun DrawScope.drawFights(place: StagePlace, now: StageMoment, people: PixelCrowd) {
    val pixel = (size.height * (if (place.isWide) 0.19f else 0.085f) / PERSON_DOTS).roundToInt().coerceAtLeast(1)
    val floor = size.height * if (place.isWide) 0.55f else 0.485f
    for (side in 0..1) {
        val fight = Fight.at(now.timeMs.toLong().coerceAtLeast(0), side) ?: continue
        // To the middle of the screen
        val inward = if (side == 0) 1 else -1
        val middle = if (side == 0) FIGHT_DOTS * pixel else size.width - FIGHT_DOTS * pixel
        for (one in fight.fighters) {
            // These two are drawn to the right, and the others to the left
            val isToRight = one.pose == CrowdPose.PUNCH || one.pose == CrowdPose.STICK
            with(people.people) {
                draw(one.who, one.pose.column, middle + one.x.roundToInt() * pixel * inward, floor - one.lift * pixel, pixel, isMirrored = (one.looksInward == (side == 0)) != isToRight)
            }
        }
        fight.hitX?.let { drawHit(middle + it * pixel * inward, floor - 26f * pixel, pixel.toFloat()) }
    }
}

/** A star where the blow lands. */
private fun DrawScope.drawHit(x: Float, y: Float, pixel: Float) {
    for (isInk in listOf(true, false)) for (at in -4..4) {
        val edge = if (isInk) pixel else 0f
        val isShort = abs(at) > 2
        for ((dotX, dotY) in listOf(at to 0, 0 to at, at to at, at to -at)) if (!isShort || dotX == 0 || dotY == 0) {
            drawRect(if (isInk) Color(0xFF0D0A12) else Neon.Solar, Offset(x + dotX * pixel - edge, y + dotY * pixel - edge), Size(pixel + 2 * edge, pixel + 2 * edge))
        }
    }
}

/** How far from the border of the screen they fight, in dots. */
private const val FIGHT_DOTS = 32f
