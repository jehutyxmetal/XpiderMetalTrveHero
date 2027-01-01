package com.jehutyx.apps.trvehero.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.core.game.TapShape
import com.jehutyx.apps.trvehero.core.game.TapSize
import com.jehutyx.apps.trvehero.ui.components.drawBead
import com.jehutyx.apps.trvehero.ui.theme.Glass
import com.jehutyx.apps.trvehero.ui.theme.NeonLanes
import com.jehutyx.apps.trvehero.ui.theme.NeonParty
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.flow.map

/** How long a note is seen before it has to be touched. */
internal val GameLevel.approachMs: Float
    get() = when (this) {
        GameLevel.EASY -> 2_000f
        GameLevel.NORMAL -> 1_700f
        GameLevel.HARD -> 1_400f
        GameLevel.EXPERT -> 1_150f
    }

/** Where things are on a neck that goes away from the player. */
internal class NeckView(
    private val width: Float,
    private val height: Float,
    val lanes: Int,
    /** What has to fit under the line, for big buttons. */
    below: Float = 0f,
    private val left: Float = 0f,
    /** Where the far end is, from the top. */
    private val farLine: Float = FAR_LINE,
    /** The lane that is not one, because its notes go across all the others. */
    val across: Int? = null,
    /** The glass of each lane. */
    val colors: List<Glass> = NeonLanes
) {
    /** The middle of a lane, to use with [x]. */
    fun middle(lane: Int): Float = if (lane == across) lanes / 2f else lane + 0.5f

    val touchY = minOf(height * TOUCH_LINE, height - below)

    /** 1 where the notes are touched, and smaller the farther they are. [ahead] is 0 there and 1 at the far end. */
    fun scale(ahead: Float): Float = 1f / (1f + DEPTH * ahead.coerceIn(NEAREST, 1f))

    fun y(scale: Float): Float = touchY - (touchY - height * farLine) * (1f - scale) / (1f - 1f / (1f + DEPTH))

    /** [lane] can be between two of them: 0.5 is the middle of the first one. */
    fun x(lane: Float, scale: Float): Float = left + width / 2f + (lane / lanes - 0.5f) * width * scale

    fun laneWidth(scale: Float): Float = width / lanes * scale

    companion object {
        const val DEPTH = 3f

        /** They are seen for a little while after the line. */
        const val NEAREST = -0.12f
        private const val TOUCH_LINE = 0.95f

        /** Over it there is room for the place, the band and the combo, which would hide the notes that come. */
        const val FAR_LINE = 0.25f

        fun laneAt(x: Float, width: Float, lanes: Int): Int = (x / width * lanes).toInt().coerceIn(0, lanes - 1)
    }
}

/** The neck with its notes. All that moves is read while drawing, so that nothing is composed again with each frame. */
@Composable
internal fun Fretboard(viewModel: GameViewModel, options: GameOptions, isWide: Boolean, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    val writer = rememberTextMeasurer()
    // A drum has a name, and a string only its color
    val names = Drum.entries.map { stringResource(it.label).uppercase() }
    val style = MaterialTheme.typography.labelLarge
    Spacer(modifier.drawWithCache {
        val level = viewModel.level
        val layout = StageLayout(this, size, viewModel.instrument, viewModel.lanes, options, isWide, isSlide = viewModel.style != PlayStyle.TAPS)
        val view = layout.neck
        val look = layout.look
        val labels = if (viewModel.instrument == Instrument.DRUMS) names.map { writer.measure(it, style) } else emptyList()
        val neck = NeonNeck(this, view, look, options.notes, hasMarks = labels.isEmpty(), layout.pads)
        onDrawBehind {
            val game = viewModel.session ?: return@onDrawBehind
            val timeMs = viewModel.timeMs
            with(neck) {
                drawNeck(game.isFurious)
                drawFrets(timeMs, level.approachMs)
                drawPads(viewModel.flashes, game::isHeld)
                drawTargets(viewModel.flashes, game::isHeld)
                drawLabels(labels)
            }
            val slides = viewModel.slides
            if (slides != null) for (path in slides.paths) with(neck) { drawSlide(path, game, timeMs, level.approachMs, isCalm = !options.movesStage, hasEnd = slides.startsWithTouch) }
            // The farthest first, so that the near ones are over them
            val last = game.notes.indexOfLast { it.timeMs <= timeMs + level.approachMs }
            val from = game.notes.indexOfFirst { it.endMs >= timeMs - 400f }
            if (from >= 0) {
                for (index in last downTo from) {
                    val note = game.notes[index]
                    with(neck) { drawNote(note, game.stateOf(index), timeMs, level.approachMs, game.isFurious, isCalm = !options.movesStage, game.bendOf(note.lane), game.movedOf(note.lane), hasBar = slides?.pathOf(index) == null, isSlid = slides?.isSlid(index) == true) }
                }
            }
            // Where nothing is followed, the buttons say enough
            val under = slides?.let { if (it.startsWithTouch) it.pathAt(timeMs) else it.paths.first() }
            if (under != null) with(neck) { game.finger?.let { drawFinger(it, isOnPath = abs(it - under.at(timeMs)) < 0.5f) } }
            if (game.isFurious && options.movesStage) drawStringSparks(view, if (options.quality == StageQuality.LOW) 5 else 10)
            drawBursts(view, look, path, viewModel.bursts)
            if (viewModel.phase == GamePhase.Countdown) warmUp(view, look, path, neck)
        }
    })
}

/** As big as its shape lets it be. */
internal fun Pad.button(density: Density, shape: TapShape): Size = with(density) {
    val room = Size(area.width - 10.dp.toPx(), area.height - 10.dp.toPx())
    if (shape == TapShape.BAR) room else Size(room.minDimension, room.minDimension)
}

/** At hand, and not in the middle of a tall one. */
internal fun Pad.middle(density: Density, shape: TapShape): Offset =
    Offset(area.center.x, area.bottom - with(density) { 5.dp.toPx() } - button(density, shape).height / 2)

@get:StringRes
internal val Drum.label: Int
    get() = when (this) {
        Drum.SNARE -> R.string.game_snare
        Drum.CYMBAL -> R.string.game_cymbals
        Drum.KICK -> R.string.game_kick
    }

internal fun LaneFlash?.light(now: Long): Float = if (this == null) 0f else (1f - (now - atNs) / FLASH_NS).coerceIn(0f, 1f)

/**
 * The first time that something is drawn takes long, and the notes would stop with the first one that is touched. So all of
 * it is drawn before, in a single point where nobody sees it.
 */
private fun DrawScope.warmUp(view: NeckView, look: TapLook, path: Path, neck: NeonNeck) = clipRect(0f, 0f, 1f, 1f) {
    val now = System.nanoTime()
    val burst = NoteBurst(0, now - now % NoteBurst.LASTS_NS.toLong(), NoteBurst.FURIOUS)
    with(neck) { warmUp() }
    translate(-view.x(0.5f, 1f), -view.touchY) {
        drawBursts(view, look, path, listOf(burst))
        drawStringSparks(view, 1)
    }
}

/** How big the buttons and the notes are where they are touched. */
/** @param acrossWidth how wide the notes that go across the neck are. 0 if there are none */
internal class TapLook(density: Density, laneWidth: Float, val shape: TapShape, size: TapSize, isWide: Boolean = false, acrossWidth: Float = 0f) {
    // Lying down the big ones are the pads, and the neck is short
    private val height = with(density) { (if (isWide) minOf(size.heightDp, 44) else size.heightDp).dp.toPx() }
    private val side = minOf(laneWidth * 0.94f, height * 1.25f)
    /** A note across the neck is always a thin bar: it comes together with the ones of the lanes, which are over it. */
    fun of(view: NeckView, lane: Int): TapLook = if (lane == view.across) across ?: this else this

    private val across: TapLook? = if (acrossWidth == 0f) null else TapLook(density, acrossWidth, TapShape.BAR, TapSize.NORMAL, isWide)

    val button: Size = if (shape == TapShape.BAR) Size(laneWidth * 0.9f, height) else Size(side, side)

    /** Under the line. Upright, a finger that touches a little too low is still in its lane, and doesn't start the fury. */
    val below: Float = button.height / 2 + with(density) { (if (isWide) 10 else 36).dp.toPx() }

    /** Flatter, to tell when it is over its button. */
    val note: Size = if (shape == TapShape.BAR) Size(laneWidth * 0.8f, height * 0.35f + with(density) { 15.dp.toPx() }) else Size(side * 0.88f, side * 0.7f)
}

private fun DrawScope.drawShape(path: Path, shape: TapShape, color: Color, center: Offset, size: Size) {
    val corner = Offset(center.x - size.width / 2, center.y - size.height / 2)
    when (shape) {
        TapShape.BAR -> drawRoundRect(color, corner, size, CornerRadius(minOf(size.height / 2, size.width / 4)))
        TapShape.ROUND -> drawOval(color, corner, size)
        TapShape.SQUARE -> drawRoundRect(color, corner, size, CornerRadius(size.width * 0.12f))
        TapShape.DIAMOND -> {
            path.reset()
            path.moveTo(center.x, corner.y)
            path.lineTo(corner.x + size.width, center.y)
            path.lineTo(center.x, corner.y + size.height)
            path.lineTo(corner.x, center.y)
            path.close()
            drawPath(path, color)
        }
    }
}

/** A note explodes: its light goes up the lane, a wave with its shape opens, and it leaves beads, sparks and embers. */
internal fun DrawScope.drawBursts(view: NeckView, look: TapLook, path: Path, bursts: Collection<NoteBurst>) {
    val now = System.nanoTime()
    fun isSeen(burst: NoteBurst) = now - burst.atNs in 0..NoteBurst.LASTS_NS.toLong()
    // In a blast beat all of them together would hide the notes that come
    val calm = (CALM_BURSTS / bursts.count(::isSeen).coerceAtLeast(1)).coerceIn(0.2f, 1f)
    // The light goes under all the pieces
    for (burst in bursts) if (isSeen(burst)) drawBlast(view, look.of(view, burst.lane), path, burst, (now - burst.atNs) / 1e9f, calm)
    for (burst in bursts) if (isSeen(burst)) drawPieces(view, look.of(view, burst.lane), path, burst, (now - burst.atNs) / 1e9f, calm)
}

/** 1 at the beginning, and 0 from [lasts] on. */
private fun fading(seconds: Float, lasts: Float): Float = (1f - seconds / lasts).coerceIn(0f, 1f)

private fun DrawScope.drawBlast(view: NeckView, look: TapLook, path: Path, burst: NoteBurst, seconds: Float, calm: Float) {
    val color = view.colors[burst.lane].base
    val center = Offset(view.x(view.middle(burst.lane), 1f), view.touchY)
    // One that goes across the neck lights all of it
    val light = fading(seconds, 0.32f) * calm * if (burst.lane == view.across) 0.6f else 1f
    if (light > 0f) {
        val half = if (burst.lane == view.across) view.lanes / 2f else 0.5f
        path.trapezoid(view, view.middle(burst.lane) - half, view.middle(burst.lane) + half, view.scale(0.45f), 1f)
        drawPath(path, Brush.verticalGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = 0.5f * light * burst.power.coerceAtMost(1f))), view.y(view.scale(0.45f)), view.touchY))
        val radius = look.button.maxDimension * (0.7f + 0.5f * burst.power) * (1.15f - 0.4f * light).coerceAtMost(if (calm < 1f) 0.9f else 1.15f)
        drawCircle(
            Brush.radialGradient(0f to Color.White.copy(alpha = 0.85f * light), 0.35f to color.copy(alpha = 0.7f * light), 1f to color.copy(alpha = 0f), center = center, radius = radius),
            radius, center
        )
    }
    // The note itself, white hot for an instant
    val hot = fading(seconds, 0.12f)
    if (hot > 0f) drawShape(path, look.shape, Color.White.copy(alpha = hot), center, look.note * (1.3f - 0.3f * hot))
    for (wave in 0 until if (burst.power >= NoteBurst.PERFECT) 2 else 1) {
        val since = seconds - wave * 0.08f
        val left = fading(since, 0.45f)
        if (since < 0f || left == 0f) continue
        // Fast at first
        val open = 1f - left * left
        // Around all the neck it would hide the other buttons
        val isAcross = burst.lane == view.across
        if (isAcross && wave > 0) continue
        drawBeadRing(
            center, look.button * (1f + (0.6f + 0.5f * burst.power) * open), turn = open * 0.1f, radius = (1.5f + 4.5f * left * burst.power).dp.toPx(),
            if (wave == 0) color else Color.White, left * if (isAcross) 0.4f else 1f
        )
    }
}

private fun DrawScope.drawPieces(view: NeckView, look: TapLook, path: Path, burst: NoteBurst, seconds: Float, calm: Float) {
    val many = calm.coerceAtLeast(0.35f)
    val color = view.colors[burst.lane].base
    val center = Offset(view.x(view.middle(burst.lane), 1f), view.touchY)
    val lasts = NoteBurst.LASTS_NS / 1e9f
    val unit = 1.dp.toPx()
    // The air stops them
    fun gone(time: Float, drag: Float) = (1f - exp(-drag * time)) / drag

    for (piece in 0 until (NoteBurst.SHARDS * burst.power * many).toInt().coerceAtMost(NoteBurst.SHARDS)) {
        val x = burst.chance(piece, 0)
        val y = burst.chance(piece, 1)
        val life = lasts * (0.72f + 0.28f * burst.chance(piece, 2))
        val left = fading(seconds, life)
        if (left == 0f) continue
        val way = gone(seconds, 3.2f)
        val place = center + Offset(
            x * look.note.width / 2 + (x * 330f + burst.chance(piece, 2) * 110f) * unit * way * burst.power,
            y * look.note.height / 2 + ((y * 170f - 330f) * way * burst.power + 520f * seconds * seconds) * unit
        )
        val size = (13f + 6f * burst.chance(piece, 3)) * unit * (0.45f + 0.55f * left)
        // Most of them are of the lane
        val tint = if (piece % 3 == 0) NeonParty[piece / 3 % NeonParty.size] else color
        drawBead(place, size * 0.42f, tint, (left * 2.2f).coerceAtMost(1f))
    }

    val spark = if (burst.power > NoteBurst.PERFECT) FuriousSpark else lerp(color, Color.White, 0.55f)
    for (piece in NoteBurst.SHARDS until NoteBurst.SHARDS + (NoteBurst.SPARKS * burst.power * many).toInt().coerceAtMost(NoteBurst.SPARKS)) {
        val left = fading(seconds, 0.42f + 0.12f * burst.chance(piece, 0))
        if (left == 0f) continue
        // All around, but mostly up
        val angle = -PI.toFloat() / 2 + burst.chance(piece, 1) * abs(burst.chance(piece, 1)).coerceAtLeast(0.35f) * PI.toFloat()
        val speed = (620f + 260f * burst.chance(piece, 2)) * unit * burst.power
        fun at(time: Float) = center + Offset(cos(angle), sin(angle)) * (look.button.minDimension * 0.3f + speed * gone(time, 4.5f)) + Offset(0f, 220f * unit * time * time)
        drawLine(spark, at((seconds - 0.055f).coerceAtLeast(0f)), at(seconds), strokeWidth = (1.2f + 2.2f * left) * unit, cap = StrokeCap.Round, alpha = left)
    }

    for (piece in NoteBurst.SHARDS + NoteBurst.SPARKS until NoteBurst.SHARDS + NoteBurst.SPARKS + NoteBurst.EMBERS) {
        val left = fading(seconds, lasts * (0.85f + 0.15f * burst.chance(piece, 0)))
        if (left == 0f || seconds < 0.05f) continue
        val sway = sin(seconds * 9f + burst.chance(piece, 1) * 3f) * 5f
        val place = center + Offset(
            burst.chance(piece, 2) * look.button.width * (0.45f + 0.35f * seconds) + sway * unit,
            burst.chance(piece, 3) * look.button.height * 0.35f - (110f + 70f * burst.chance(piece, 4)) * unit * seconds * burst.power
        )
        val radius = (2.4f + 1.1f * burst.chance(piece, 5)) * unit * (0.4f + 0.6f * left)
        drawCircle(color, radius * 2.4f, place, alpha = 0.22f * left)
        drawCircle(lerp(color, Color.White, 0.6f * left), radius, place, alpha = left)
    }
}

/** A mistake has its own shape: a color would be that of some lane. */
internal fun DrawScope.drawCross(center: Offset, reach: Float, light: Float) {
    for (side in intArrayOf(-1, 1)) {
        drawLine(
            Color.White, center - Offset(reach, side * reach), center + Offset(reach, side * reach),
            strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round, alpha = light
        )
    }
}

/** From 0 to 1, always the same for the same three. */
private fun chance(string: Int, spark: Int, time: Int, which: Int): Float {
    var mixed = string * 374_761_393 + spark * 668_265_263 + time * 1_274_126_177 + which * 1_103_515_245
    mixed = (mixed xor (mixed ushr 13)) * 1_274_126_177
    return ((mixed xor (mixed ushr 16)) and 0xFFFF) / 65_535f
}

/** With the fury, the strings throw sparks. [each] is how many of them a string has at once. Thin, not to be taken for notes. */
private fun DrawScope.drawStringSparks(view: NeckView, each: Int) {
    val now = System.nanoTime() / 1e9
    val unit = 1.dp.toPx()
    for (string in 0..view.lanes) for (spark in 0 until each) {
        val tint = NeonParty[(string + spark) % NeonParty.size]
        val turns = now / SPARK_SECONDS + spark / each.toDouble() + string * 0.37
        val time = (turns.toLong() % 100_000).toInt()
        val gone = (turns % 1.0).toFloat()
        fun chance(which: Int) = chance(string, spark, time, which)
        // The near ones are the big ones
        val scale = view.scale(0.9f * chance(0))
        val from = Offset(view.x(string.toFloat(), scale), view.y(scale))
        val side = if (chance(1) < 0.5f) -1f else 1f
        val speed = Offset(side * (45f + 95f * chance(2)), -(60f + 140f * chance(3))) * (unit * (0.35f + 0.65f * scale))
        val left = 1f - gone
        fun at(part: Float) = from + speed * part + Offset(0f, 120f * unit * scale * part * part)
        // Where it comes out of the string
        val flash = 1f - gone * 4f
        if (flash > 0f) {
            drawCircle(tint, 16f * unit * scale, from, alpha = 0.4f * flash)
            drawCircle(Color.White, 6f * unit * scale, from, alpha = flash)
        }
        drawLine(
            lerp(tint, Color.White, left * left * 0.6f), at((gone - 0.22f).coerceAtLeast(0f)), at(gone),
            strokeWidth = (1.2f + 2.6f * left) * unit * (0.35f + 0.65f * scale), cap = StrokeCap.Round, alpha = left
        )
    }
}

internal fun Path.trapezoid(view: NeckView, left: Float, right: Float, far: Float, near: Float) {
    reset()
    moveTo(view.x(left, far), view.y(far))
    lineTo(view.x(right, far), view.y(far))
    lineTo(view.x(right, near), view.y(near))
    lineTo(view.x(left, near), view.y(near))
    close()
}

private val FuriousSpark = Color(0xFFFFD60A)

/** How many notes can break at once with all their light. */
private const val CALM_BURSTS = 2.5f
private const val FLASH_NS = 220_000_000f


private const val SPARK_SECONDS = 0.45
