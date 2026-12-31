package com.jehutyx.apps.trvehero.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.NoteState
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.core.game.TapShape
import com.jehutyx.apps.trvehero.core.game.TapSize
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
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
    }

/** One for each lane, from the left. */
internal val LaneColors = listOf(
    Color(0xFF35C759), Color(0xFFFF3B30), Color(0xFFFFD60A), Color(0xFF2F8CFF), Color(0xFFFF8C1A)
)

/** One for each [Drum], none of them near another. */
internal val DrumColors = listOf(Color(0xFFFF3B30), Color(0xFFFFD60A), Color(0xFF2F8CFF))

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
    val colors: List<Color> = LaneColors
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

        /** Over it there is room for the combo, which would hide the notes that come. */
        const val FAR_LINE = 0.15f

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
        val layout = StageLayout(this, size, viewModel.instrument, viewModel.lanes, options, isWide)
        val view = layout.neck
        val look = layout.look
        val labels = if (viewModel.instrument == Instrument.DRUMS) names.map { writer.measure(it, style) } else emptyList()
        val yarn = if (options.art == ArtStyle.HUICHOL) YarnNeck(this, view, look, options.notes, viewModel.instrument == Instrument.DRUMS, hasMarks = labels.isEmpty(), layout.pads) else null
        onDrawBehind {
            val game = viewModel.session ?: return@onDrawBehind
            val timeMs = viewModel.timeMs
            if (yarn != null) with(yarn) { drawNeck(game.isFurious) } else drawNeck(view, path, isFurious = game.isFurious)
            drawFrets(view, timeMs, level.approachMs, yarn)
            if (yarn != null) with(yarn) {
                drawPads(viewModel.flashes, game::isHeld)
                drawTargets(viewModel.flashes, game::isHeld)
                drawLabels(labels)
            } else {
                drawPads(layout, path, viewModel.flashes, game::isHeld)
                drawTargets(view, look, path, viewModel.flashes, hasMarks = labels.isEmpty(), game::isHeld)
                drawLabels(layout, path, labels)
            }
            // The farthest first, so that the near ones are over them
            val last = game.notes.indexOfLast { it.timeMs <= timeMs + level.approachMs }
            val from = game.notes.indexOfFirst { it.endMs >= timeMs - 400f }
            if (from >= 0) {
                for (index in last downTo from) {
                    val note = game.notes[index]
                    if (yarn != null) with(yarn) { drawNote(note, game.stateOf(index), timeMs, level.approachMs, game.isFurious, isCalm = !options.movesStage) }
                    else drawNote(view, look.of(view, note.lane), path, note, game.stateOf(index), timeMs, level.approachMs, game.isFurious, isCalm = !options.movesStage)
                }
            }
            if (game.isFurious && options.movesStage) drawStringSparks(view, if (options.quality == StageQuality.LOW) 5 else 10, isYarn = yarn != null)
            drawBursts(view, look, path, viewModel.bursts, yarn)
            if (viewModel.phase == GamePhase.Countdown) warmUp(view, look, path, yarn)
        }
    })
}

/** In the pads, or in the buttons of the neck if they are what is touched. A string has only its mark. */
private fun DrawScope.drawLabels(layout: StageLayout, path: Path, labels: List<TextLayoutResult>) {
    if (labels.isEmpty()) {
        for (pad in layout.pads) drawMark(path, LaneMark.of(pad.lane), Color.White.copy(alpha = 0.85f), pad.middle(this, layout.look.shape), 26.dp.toPx())
        return
    }
    labels.forEachIndexed { lane, label ->
        val pads = layout.pads.filter { it.lane == lane }.map { it.middle(this, layout.look.shape) }
        for (center in pads.ifEmpty { listOf(Offset(layout.neck.x(layout.neck.middle(lane), 1f), layout.neck.touchY)) }) {
            val mark = if (lane == layout.neck.across) 0f else 12.dp.toPx()
            val gap = if (mark == 0f) 0f else 10.dp.toPx()
            val left = center.x - (label.size.width + mark + gap) / 2
            if (mark > 0f) drawMark(path, LaneMark.of(lane), Color.White.copy(alpha = 0.85f), Offset(left + mark / 2, center.y), mark)
            drawText(label, Color.White, Offset(left + mark + gap, center.y - label.size.height / 2f), alpha = 0.85f)
        }
    }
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

/** They light up as the buttons of the neck do, which is where the player looks. */
private fun DrawScope.drawPads(layout: StageLayout, path: Path, flashes: Array<LaneFlash?>, isHeld: (Int) -> Boolean) {
    val now = System.nanoTime()
    for (pad in layout.pads) {
        val flash = flashes.getOrNull(pad.lane)
        val light = flash.light(now)
        val isMistake = flash?.touch == Touch.MISS
        val isOn = isHeld(pad.lane)
        val color = layout.neck.colors[pad.lane]
        val size = pad.button(this, layout.look.shape)
        val center = pad.middle(this, layout.look.shape)
        val fill = if (isOn) 0.7f else if (isMistake) 0.16f else 0.16f + 0.5f * light
        // As under the neck, or what is behind would change its color
        drawShape(path, layout.look.shape, Color.Black.copy(alpha = 0.82f), center, size)
        drawShape(path, layout.look.shape, color.copy(alpha = fill), center, size)
        if (light > 0f && isMistake) drawCross(center, size.minDimension * 0.2f, light)
        drawShape(path, layout.look.shape, if (isOn) lerp(color, Color.White, 0.7f) else color, center, size, Stroke(2.dp.toPx()))
    }
}

internal fun LaneFlash?.light(now: Long): Float = if (this == null) 0f else (1f - (now - atNs) / FLASH_NS).coerceIn(0f, 1f)

/**
 * The first time that something is drawn takes long, and the notes would stop with the first one that is touched. So all of
 * it is drawn before, in a single point where nobody sees it.
 */
private fun DrawScope.warmUp(view: NeckView, look: TapLook, path: Path, yarn: YarnNeck?) = clipRect(0f, 0f, 1f, 1f) {
    val now = System.nanoTime()
    val burst = NoteBurst(0, now - now % NoteBurst.LASTS_NS.toLong(), NoteBurst.FURIOUS)
    if (yarn != null) with(yarn) { warmUp() }
    translate(-view.x(0.5f, 1f), -view.touchY) {
        drawBursts(view, look, path, listOf(burst), yarn)
        drawStringSparks(view, 1, isYarn = yarn != null)
        if (yarn != null) return@translate
        drawHeld(look, path, view.colors[0], Offset(view.x(0.5f, 1f), view.touchY), now)
        val held = GameNote(0, 0, 1_000)
        drawNote(view, look, path, held, NoteState.HELD, 0f, 1_000f, isFurious = true, isCalm = false)
    }
}

private fun DrawScope.drawNeck(view: NeckView, path: Path, isFurious: Boolean) {
    val near = view.scale(NeckView.NEAREST)
    val far = view.scale(1f)
    val lanes = view.lanes.toFloat()
    path.trapezoid(view, 0f, lanes, far, near)
    // The notes are read over it, whatever the stage does behind
    drawPath(path, Color.Black.copy(alpha = 0.82f))
    val fading = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = if (isFurious) 1f else 0.45f)), view.y(far), view.touchY
    )
    for (edge in 0..view.lanes) {
        val isBorder = edge == 0 || edge == view.lanes
        drawLine(
            fading,
            Offset(view.x(edge.toFloat(), far), view.y(far)),
            Offset(view.x(edge.toFloat(), near), view.y(near)),
            strokeWidth = (if (!isBorder) 1.dp else if (isFurious) 5.dp else 2.dp).toPx(),
            alpha = if (isBorder) 1f else 0.5f
        )
    }
}

/** The frets of the neck, which come with the notes. Thin and gray, not to be taken for one of them. */
private fun DrawScope.drawFrets(view: NeckView, timeMs: Float, approachMs: Float, yarn: YarnNeck?) {
    val every = approachMs / FRETS
    var fret = ceil((timeMs + NeckView.NEAREST * approachMs) / every) * every
    while (fret < timeMs + approachMs) {
        val ahead = (fret - timeMs) / approachMs
        val scale = view.scale(ahead)
        val y = view.y(scale)
        fret += every
        // The fury is down there
        if (y > size.height) continue
        val left = view.x(0f, scale)
        val right = view.x(view.lanes.toFloat(), scale)
        // It comes out of the dark, as the notes do
        val light = ((1f - ahead) * 4f).coerceIn(0f, 1f)
        val width = 3.dp.toPx() * scale
        if (yarn != null) {
            with(yarn) { drawFret(Offset(left, y), Offset(right, y), width, light) }
            continue
        }
        // Metal over the wood: its shadow, its body and the light on it
        drawLine(Color.Black, Offset(left, y + width), Offset(right, y + width), strokeWidth = width, alpha = 0.6f * light)
        drawLine(FretMetal, Offset(left, y), Offset(right, y), strokeWidth = width, alpha = 0.6f * light)
        drawLine(Color.White, Offset(left, y - width * 0.3f), Offset(right, y - width * 0.3f), strokeWidth = width * 0.3f, alpha = 0.5f * light)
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

    /** The mark of the lane, in the button and in the note. */
    val markSide: Float = height * 0.16f + with(density) { 6.dp.toPx() }

    /** Flatter, to tell when it is over its button. */
    val note: Size = if (shape == TapShape.BAR) Size(laneWidth * 0.8f, height * 0.35f + with(density) { 15.dp.toPx() }) else Size(side * 0.88f, side * 0.7f)
}

private fun DrawScope.drawShape(path: Path, shape: TapShape, color: Color, center: Offset, size: Size, style: DrawStyle = Fill) {
    val corner = Offset(center.x - size.width / 2, center.y - size.height / 2)
    when (shape) {
        TapShape.BAR -> drawRoundRect(color, corner, size, CornerRadius(minOf(size.height / 2, size.width / 4)), style)
        TapShape.ROUND -> drawOval(color, corner, size, style = style)
        TapShape.SQUARE -> drawRoundRect(color, corner, size, CornerRadius(size.width * 0.12f), style)
        TapShape.DIAMOND -> {
            path.reset()
            path.moveTo(center.x, corner.y)
            path.lineTo(corner.x + size.width, center.y)
            path.lineTo(center.x, corner.y + size.height)
            path.lineTo(corner.x, center.y)
            path.close()
            drawPath(path, color, style = style)
        }
    }
}

internal fun DrawScope.drawTargets(view: NeckView, look: TapLook, path: Path, flashes: Array<LaneFlash?>, hasMarks: Boolean, isHeld: (Int) -> Boolean) {
    val now = System.nanoTime()
    view.across?.let { lane ->
        // It is touched somewhere else, and here only its light is seen
        val light = flashes.getOrNull(lane)?.takeIf { it.touch != Touch.MISS }.light(now)
        val wide = look.of(view, lane)
        if (light > 0f) drawShape(path, wide.shape, view.colors[lane].copy(alpha = 0.6f * light), Offset(view.x(view.middle(lane), 1f), view.touchY), wide.button)
    }
    for (lane in 0 until view.lanes) {
        val center = Offset(view.x(lane + 0.5f, 1f), view.touchY)
        val flash = flashes.getOrNull(lane)
        val light = flash.light(now)
        val isMistake = flash?.touch == Touch.MISS
        val color = view.colors[lane]
        drawShape(path, look.shape, color.copy(alpha = 0.14f), center, look.button)
        if (isHeld(lane)) drawHeld(look, path, color, center, now)
        if (light > 0f && isMistake) drawCross(center, look.button.minDimension * 0.35f, light)
        if ((light > 0f && !isMistake) || isHeld(lane)) {
            drawShape(path, look.shape, color.copy(alpha = if (isHeld(lane)) 0.85f else 0.6f * light), center, look.button * (1f + 0.25f * light))
        }
        drawShape(path, look.shape, if (isHeld(lane)) lerp(color, Color.White, 0.7f) else color, center, look.button, Stroke(3.dp.toPx()))
        if (hasMarks && !(isMistake && light > 0f)) drawMark(path, LaneMark.of(lane), if (isHeld(lane)) Color.Black else color, center, look.markSide)
    }
}

/** A finger that holds a note: the button stays lit, and waves with its shape go out of it. */
private fun DrawScope.drawHeld(look: TapLook, path: Path, color: Color, center: Offset, now: Long) {
    val radius = look.button.maxDimension * 1.05f
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.75f), color.copy(alpha = 0f)), center, radius), radius, center)
    for (wave in 0 until HELD_WAVES) {
        val gone = (now % HELD_WAVE_NS / HELD_WAVE_NS.toFloat() + wave / HELD_WAVES.toFloat()) % 1f
        drawShape(
            path, look.shape, lerp(color, Color.White, 0.4f).copy(alpha = (1f - gone) * 0.9f), center,
            look.button * (1f + 0.75f * gone), Stroke((1f + 4f * (1f - gone)).dp.toPx())
        )
    }
}

/** A note explodes: its light goes up the lane, a wave with its shape opens, and it leaves shards, sparks and embers. */
internal fun DrawScope.drawBursts(view: NeckView, look: TapLook, path: Path, bursts: Collection<NoteBurst>, yarn: YarnNeck? = null) {
    val now = System.nanoTime()
    fun isSeen(burst: NoteBurst) = now - burst.atNs in 0..NoteBurst.LASTS_NS.toLong()
    // In a blast beat all of them together would hide the notes that come
    val calm = (CALM_BURSTS / bursts.count(::isSeen).coerceAtLeast(1)).coerceIn(0.2f, 1f)
    // The light goes under all the pieces
    for (burst in bursts) if (isSeen(burst)) drawBlast(view, look.of(view, burst.lane), path, burst, (now - burst.atNs) / 1e9f, calm, yarn)
    for (burst in bursts) if (isSeen(burst)) drawPieces(view, look.of(view, burst.lane), path, burst, (now - burst.atNs) / 1e9f, calm, yarn)
}

/** 1 at the beginning, and 0 from [lasts] on. */
private fun fading(seconds: Float, lasts: Float): Float = (1f - seconds / lasts).coerceIn(0f, 1f)

private fun DrawScope.drawBlast(view: NeckView, look: TapLook, path: Path, burst: NoteBurst, seconds: Float, calm: Float, yarn: YarnNeck?) {
    val color = view.colors[burst.lane]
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
        if (yarn != null) {
            // Around all the neck it would hide the other buttons
            val isAcross = burst.lane == view.across
            if (isAcross && wave > 0) continue
            path.petals(center, look.button * (1f + (0.6f + 0.5f * burst.power) * open), turn = open * 0.5f)
            val tint = yarn.yarns[burst.lane]
            drawPath(path, if (wave == 0) tint.light else Yarns.Cream, alpha = left * if (isAcross) 0.4f else 1f, style = Stroke((1f + 7f * left * burst.power).dp.toPx()))
            continue
        }
        drawShape(
            path, look.shape, lerp(color, Color.White, if (wave == 0) 0.35f else 0f).copy(alpha = left), center,
            look.button * (1f + (0.55f + 0.45f * burst.power) * open), Stroke((1f + 6f * left * burst.power).dp.toPx())
        )
    }
}

private fun DrawScope.drawPieces(view: NeckView, look: TapLook, path: Path, burst: NoteBurst, seconds: Float, calm: Float, yarn: YarnNeck?) {
    val many = calm.coerceAtLeast(0.35f)
    val color = view.colors[burst.lane]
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
        val turn = burst.chance(piece, 4) * (PI.toFloat() + 14f * seconds)
        if (yarn != null) {
            // Most of them are of the lane
            val tint = if (piece % 3 == 0) Yarns.party[piece / 3 % Yarns.party.size] else yarn.yarns[burst.lane]
            path.petal(place, size, turn)
            drawPath(path, tint.base, alpha = (left * 2.2f).coerceAtMost(1f))
            drawPath(path, Yarns.Cream, alpha = left * 0.8f, style = Stroke(unit))
            path.petal(place, size * 0.5f, turn)
            drawPath(path, tint.light, alpha = (left * 2.2f).coerceAtMost(1f))
            continue
        }
        path.reset()
        for (corner in 0 until 3) {
            val angle = turn + corner * 2.1f + burst.chance(piece, 5) * 0.5f * corner
            val reach = if (corner == 0) size * 1.25f else size * 0.75f
            val at = place + Offset(cos(angle) * reach, sin(angle) * reach)
            if (corner == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
        }
        path.close()
        // They cool down
        drawPath(path, lerp(color, Color.White, 0.15f + fading(seconds, 0.45f) * 0.75f), alpha = (left * 2.2f).coerceAtMost(1f))
        // A bright edge, to be seen over any color
        drawPath(path, Color.White, alpha = left * 0.55f, style = Stroke(unit))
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

internal fun DrawScope.drawNote(
    view: NeckView, look: TapLook, path: Path, note: GameNote, state: NoteState, timeMs: Float, approachMs: Float, isFurious: Boolean, isCalm: Boolean
) {
    val isLost = state == NoteState.MISSED || state == NoteState.LET_GO
    val color = if (isLost) Color(0xFF666666) else view.colors[note.lane]
    if (note.isLong && state != NoteState.HIT) {
        val start = if (state == NoteState.HELD) 0f else (note.timeMs - timeMs) / approachMs
        val end = ((note.endMs - timeMs) / approachMs).coerceAtMost(1f)
        if (end > start) {
            if (state == NoteState.HELD) drawHeldBar(view, look, path, note.lane + 0.5f, color, end, isCalm) else {
                path.trapezoid(view, note.lane + 0.36f, note.lane + 0.64f, view.scale(end), view.scale(start))
                drawPath(path, color.copy(alpha = 0.4f))
            }
        }
    }
    val ahead = (note.timeMs - timeMs) / approachMs
    if (state == NoteState.HIT || state == NoteState.HELD || ahead > 1f || ahead < NeckView.NEAREST) return
    val scale = view.scale(ahead)
    val center = Offset(view.x(view.middle(note.lane), scale), view.y(scale))
    val size = look.note * scale
    // It comes out of the dark
    val alpha = ((1f - ahead) * 5f).coerceIn(0f, 1f)
    drawShape(path, look.shape, color.copy(alpha = alpha), center, size)
    // White inside while the points are doubled
    if (isFurious && !isLost) {
        drawShape(path, look.shape, Color.White.copy(alpha = alpha), center, Size(size.width * 0.6f, size.height * 0.62f))
    }
    if (note.lane != view.across) drawMark(path, LaneMark.of(note.lane), Color.Black.copy(alpha = alpha), center, look.markSide * scale)
}

/**
 * The bar of a note while it is held: it shines, its string shakes, and its energy runs down to the finger.
 *
 * @param end how far its end is
 */
private fun DrawScope.drawHeldBar(view: NeckView, look: TapLook, path: Path, middle: Float, color: Color, end: Float, isCalm: Boolean) {
    val seconds = (System.nanoTime() % HELD_TURN_NS) / 1e9f
    val turn = seconds * 2f * PI.toFloat()
    val beat = if (isCalm) 0.5f else 0.5f + 0.5f * sin(turn * 3f)
    val far = view.scale(end)
    // It melts into its button
    val last = view.touchY - look.button.height * 0.2f
    val first = last - look.button.height * 1.4f
    fun melting(tint: Color, alpha: Float) = Brush.verticalGradient(listOf(tint.copy(alpha = alpha), tint.copy(alpha = 0f)), first, last)
    for (halo in 3 downTo 1) {
        val half = 0.14f + (0.07f + 0.03f * beat) * halo
        path.trapezoid(view, middle - half, middle + half, far, 1f)
        drawPath(path, melting(color, 0.16f))
    }
    path.trapezoid(view, middle - 0.15f, middle + 0.15f, far, 1f)
    drawPath(path, melting(lerp(color, Color.White, 0.12f + 0.13f * beat), 1f))
    if (isCalm) {
        path.trapezoid(view, middle - 0.05f, middle + 0.05f, far, 1f)
        return drawPath(path, melting(Color.White, 0.85f))
    }
    for (pulse in 0 until HELD_PULSES) {
        val ahead = 1f - (seconds * 2f + pulse / HELD_PULSES.toFloat()) % 1f
        if (ahead >= end) continue
        path.trapezoid(view, middle - 0.15f, middle + 0.15f, view.scale((ahead + 0.07f).coerceAtMost(end)), view.scale(ahead))
        drawPath(path, melting(Color.White, 0.6f))
    }
    // It is still at its end, and at the finger
    path.reset()
    for (step in 0..HELD_STEPS) {
        val part = step / HELD_STEPS.toFloat()
        val scale = far + (1f - far) * part
        val x = view.x(middle + 0.12f * sin(part * PI.toFloat()) * sin(part * 26f - turn * 9f), scale)
        if (step == 0) path.moveTo(x, view.y(scale)) else path.lineTo(x, view.y(scale))
    }
    drawPath(path, melting(Color.White, 0.95f), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
}

/** From 0 to 1, always the same for the same three. */
private fun chance(string: Int, spark: Int, time: Int, which: Int): Float {
    var mixed = string * 374_761_393 + spark * 668_265_263 + time * 1_274_126_177 + which * 1_103_515_245
    mixed = (mixed xor (mixed ushr 13)) * 1_274_126_177
    return ((mixed xor (mixed ushr 16)) and 0xFFFF) / 65_535f
}

/** With the fury, the strings throw sparks. [each] is how many of them a string has at once. Thin, not to be taken for notes. */
private fun DrawScope.drawStringSparks(view: NeckView, each: Int, isYarn: Boolean) {
    val now = System.nanoTime() / 1e9
    val unit = 1.dp.toPx()
    for (string in 0..view.lanes) for (spark in 0 until each) {
        val tint = if (isYarn) Yarns.party[(string + spark) % Yarns.party.size].base else FuriousSpark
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
            lerp(tint, Color.White, left * left * if (isYarn) 0.6f else 1f), at((gone - 0.22f).coerceAtLeast(0f)), at(gone),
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
private val FretMetal = Color(0xFF9A9AA2)

/** How many are seen at once. */
private const val FRETS = 6
private const val HELD_WAVES = 3
private const val HELD_PULSES = 3
private const val HELD_STEPS = 40

/** All that moves in a held bar begins again with it. */
private const val HELD_TURN_NS = 1_000_000_000L
private const val SPARK_SECONDS = 0.45
private const val HELD_WAVE_NS = 900_000_000L
