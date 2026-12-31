package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.NoteState
import com.jehutyx.apps.trvehero.core.game.NoteStyle
import com.jehutyx.apps.trvehero.core.game.TapShape
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Sprite
import com.jehutyx.apps.trvehero.ui.theme.Yarn
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import com.jehutyx.apps.trvehero.ui.theme.drawGreca
import com.jehutyx.apps.trvehero.ui.theme.drawMotifDetail
import com.jehutyx.apps.trvehero.ui.theme.twistCord
import com.jehutyx.apps.trvehero.ui.theme.windYarn
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/**
 * The neck, its notes and its buttons in the Huichol style. They are where [NeckView] and [TapLook] say, as in the other
 * style, so what is touched is the same. All the yarn is wound once, when this is made, and then it is only moved.
 *
 * @param hasMarks false if the buttons have a name instead
 */
internal class YarnNeck(
    private val density: Density, private val view: NeckView, private val look: TapLook, style: NoteStyle, isDrums: Boolean, private val hasMarks: Boolean,
    private val pads: List<Pad> = emptyList()
) {
    val yarns: List<Yarn> = if (isDrums) Yarns.drums else Yarns.lanes
    private val thread = with(density) { 1.7.dp.toPx() }
    private val path = Path()

    private class Faces(val usual: Sprite, val furious: Sprite, val lost: Sprite)

    private val notes = List(if (view.across == null) view.lanes else view.lanes + 1) { lane ->
        fun face(yarn: Yarn, edge: Color, core: Color) = when {
            lane == view.across -> acrossNote(look.of(view, lane).note, yarn, edge, core)
            style == NoteStyle.FIGURES -> figure(lane, yarn, edge, core)
            else -> outlined(lane, look.note, yarn, edge, core)
        }
        val yarn = yarns[lane]
        // While the points are doubled they are white inside, with an edge of gold
        Faces(face(yarn, Yarns.Cream, yarn.light), face(yarn, Yarns.Yellow.base, Color.White), face(Yarns.Gray, Yarns.Gray.light, Yarns.Gray.light))
    }

    /** A button, and the same one with its light. */
    private class Medal(val rest: Sprite, val lit: Sprite)

    private val targets = List(view.lanes) { medal(it, look.button) }
    private val acrossLight = view.across?.let { acrossNote(look.of(view, it).button, yarns[it], Yarns.Cream, yarns[it].light) }
    private val medals = pads.map { it.lane to it.button(density, look.shape) }.distinct().associateWith { (lane, size) -> medal(lane, size) }
    private val labelSide = with(density) { 18.dp.toPx() }
    private val labelMarks = if (hasMarks) emptyList() else List(view.lanes) { lane -> plainMotif(lane, labelSide, yarns[lane].light) }
    private val neck = woundNeck()

    private fun shape(size: Size, shape: TapShape, middle: Offset) = Path().apply {
        val box = Rect(middle - Offset(size.width / 2, size.height / 2), size)
        when (shape) {
            TapShape.BAR -> addRoundRect(RoundRect(box, CornerRadius(minOf(size.height / 2, size.width / 4))))
            TapShape.ROUND -> addOval(box)
            TapShape.SQUARE -> addRoundRect(RoundRect(box, CornerRadius(size.width * 0.12f)))
            TapShape.DIAMOND -> {
                moveTo(middle.x, box.top)
                lineTo(box.right, middle.y)
                lineTo(middle.x, box.bottom)
                lineTo(box.left, middle.y)
                close()
            }
        }
    }

    private fun motif(lane: Int, side: Float, middle: Offset) = Motif.of(lane).path(side).apply { translate(middle) }

    private fun outlined(lane: Int, size: Size, yarn: Yarn, edge: Color, core: Color) = Sprite.of(density, size) {
        windYarn(shape(size, look.shape, center), listOf(edge to 1, yarn.deep to 1, yarn.base to 3), core, thread)
        // A diamond has less room in its middle
        val side = this.size.minDimension * if (look.shape == TapShape.DIAMOND) 0.5f else 0.66f
        drawPath(motif(lane, side, center), Yarns.Ink)
        drawMotifDetail(Motif.of(lane), center, side, edge)
    }

    private fun figure(lane: Int, yarn: Yarn, edge: Color, core: Color): Sprite {
        val side = minOf(view.laneWidth(1f) * 0.86f, look.button.height * 1.1f)
        return Sprite.of(density, Size(side * 1.12f, side * 1.12f)) {
            // Its ink tells it from the neck, and from another one behind
            val figure = motif(lane, side, center)
            // Without a dark thread: it is thin, and it would be lost over the neck
            windYarn(figure, listOf(edge to 1, yarn.base to 3), core, thread)
            drawMotifDetail(Motif.of(lane), center, side, Yarns.Ink)
        }
    }

    private fun acrossNote(size: Size, yarn: Yarn, edge: Color, core: Color) = Sprite.of(density, size) {
        windYarn(shape(size, TapShape.BAR, center), listOf(edge to 1, yarn.deep to 1, yarn.base to 2), yarn.base, thread, isWound = false)
        val tall = size.height - 11f * thread
        if (tall > 0f) drawGreca(path, 1f, Offset(size.height * 0.4f, (size.height - tall) / 2), Size(size.width - size.height * 0.8f, tall), listOf(yarn.deep, yarn.deep), core)
    }

    private fun plainMotif(lane: Int, side: Float, color: Color) = Sprite.of(density, Size(side * 1.1f, side * 1.1f)) {
        drawPath(motif(lane, side, center), color)
        drawMotifDetail(Motif.of(lane), center, side, Yarns.Ink)
    }

    private fun medal(lane: Int, size: Size): Medal {
        val yarn = yarns[lane]
        val hasMotif = hasMarks
        val side = minOf(size.minDimension * if (look.shape == TapShape.DIAMOND) 0.4f else 0.5f, with(density) { 64.dp.toPx() })
        val rest = Sprite.of(density, size) {
            windYarn(shape(size, look.shape, center), listOf(yarn.base to 2, yarn.deep to 1, yarn.light to 1, yarn.deep to 1), lerp(Yarns.Ink, yarn.deep, 0.35f), thread)
            if (hasMotif) {
                drawPath(motif(lane, side, center), yarn.base)
                drawMotifDetail(Motif.of(lane), center, side, Yarns.Cream)
            }
        }
        val lit = Sprite.of(density, size) {
            windYarn(shape(size, look.shape, center), listOf(Yarns.Cream to 2, yarn.deep to 1, yarn.base to 4), yarn.light, thread)
            if (hasMotif) {
                drawPath(motif(lane, side, center), Yarns.Ink)
                drawMotifDetail(Motif.of(lane), center, side, Yarns.Cream)
            }
        }
        return Medal(rest, lit)
    }

    /** All of the neck that doesn't move: its ground, its strings and the cord at both sides. */
    private fun woundNeck(): Pair<Sprite, Offset> {
        val near = view.scale(NeckView.NEAREST)
        val far = view.scale(1f)
        val lanes = view.lanes.toFloat()
        val thick = with(density) { 11.dp.toPx() }
        val area = Rect(view.x(0f, near) - thick, view.y(far) - thick, view.x(lanes, near) + thick, view.y(near) + thick)
        val sprite = Sprite.of(density, area.size) {
            translate(-area.left, -area.top) {
                path.trapezoid(view, 0f, lanes, far, near)
                drawPath(path, Yarns.Ink.copy(alpha = 0.9f))
                // Barely seen: the notes are read over it
                for (lane in 0 until view.lanes) for (line in 1 until THREADS) {
                    val at = lane + line / THREADS.toFloat()
                    drawLine(yarns[lane].base, Offset(view.x(at, far), view.y(far)), Offset(view.x(at, near), view.y(near)), 1.dp.toPx(), alpha = 0.10f)
                }
                for (edge in 1 until view.lanes) drawLine(
                    Brush.verticalGradient(listOf(Yarns.Purple.base.copy(alpha = 0.25f), Yarns.Purple.light.copy(alpha = 0.7f)), view.y(far), view.touchY),
                    Offset(view.x(edge.toFloat(), far), view.y(far)), Offset(view.x(edge.toFloat(), near), view.y(near)), 1.5.dp.toPx()
                )
                // As far from each other as they are thick
                val step = thick * 0.5f / (view.y(near) - view.y(far)) * (near - far)
                val steps = ceil(ln(near / far) / step).toInt()
                for (edge in floatArrayOf(0f, lanes)) twistCord(steps, Yarns.Pink.base, Yarns.Yellow.base) {
                    val scale = near * (far / near).pow(it / steps.toFloat())
                    val next = scale * 0.98f
                    val at = Offset(view.x(edge, scale), view.y(scale))
                    val way = Offset(view.x(edge, next), view.y(next)) - at
                    Triple(at, way / way.getDistance(), thick * scale)
                }
            }
        }
        return sprite to area.center
    }

    fun DrawScope.drawNeck(isFurious: Boolean) {
        with(neck.first) { draw(neck.second) }
        if (!isFurious) return
        val near = view.scale(NeckView.NEAREST)
        val far = view.scale(1f)
        for (edge in floatArrayOf(0f, view.lanes.toFloat())) for ((wide, light) in listOf(22 to 0.22f, 13 to 0.35f, 3 to 1f)) drawLine(
            Yarns.Yellow.base, Offset(view.x(edge, far), view.y(far)), Offset(view.x(edge, near), view.y(near)), wide.dp.toPx(), alpha = light
        )
    }

    /** Two threads that come with the notes. */
    fun DrawScope.drawFret(left: Offset, right: Offset, width: Float, light: Float) {
        drawLine(Yarns.Turquoise.base, left, right, width, alpha = 0.55f * light)
        drawLine(Yarns.Pink.base, left + Offset(0f, width), right + Offset(0f, width), width, alpha = 0.55f * light)
    }

    fun DrawScope.drawPads(flashes: Array<LaneFlash?>, isHeld: (Int) -> Boolean) {
        val now = System.nanoTime()
        for (pad in pads) {
            val medal = medals.getValue(pad.lane to pad.button(this, look.shape))
            val center = pad.middle(this, look.shape)
            val flash = flashes.getOrNull(pad.lane)
            drawMedal(medal, center, flash, isHeld(pad.lane), now, grows = 0f)
            if (flash?.touch == Touch.MISS) drawCross(center, pad.button(this, look.shape).minDimension * 0.2f, flash.light(now))
        }
    }

    fun DrawScope.drawTargets(flashes: Array<LaneFlash?>, isHeld: (Int) -> Boolean) {
        val now = System.nanoTime()
        val across = view.across
        if (across != null && acrossLight != null) {
            val light = flashes.getOrNull(across)?.takeIf { it.touch != Touch.MISS }.light(now)
            with(acrossLight) { draw(Offset(view.x(view.middle(across), 1f), view.touchY), alpha = 0.7f * light) }
        }
        for (lane in 0 until view.lanes) {
            val center = Offset(view.x(lane + 0.5f, 1f), view.touchY)
            val flash = flashes.getOrNull(lane)
            if (isHeld(lane)) drawBloom(yarns[lane], center, now)
            drawMedal(targets[lane], center, flash, isHeld(lane), now, grows = 0.2f)
            if (flash?.touch == Touch.MISS) drawCross(center, look.button.minDimension * 0.35f, flash.light(now))
        }
    }

    private fun DrawScope.drawMedal(medal: Medal, center: Offset, flash: LaneFlash?, isHeld: Boolean, now: Long, grows: Float) {
        with(medal.rest) { draw(center) }
        val light = if (flash?.touch == Touch.MISS) 0f else flash.light(now)
        if (isHeld || light > 0f) with(medal.lit) { draw(center, 1f + grows * light, if (isHeld) 1f else light) }
    }

    /** A finger that holds a note: petals open out of its button. */
    private fun DrawScope.drawBloom(yarn: Yarn, center: Offset, now: Long) {
        for (wave in 0 until BLOOMS) {
            val gone = (now % BLOOM_NS / BLOOM_NS.toFloat() + wave / BLOOMS.toFloat()) % 1f
            path.petals(center, look.button * (1.05f + 0.75f * gone), turn = gone)
            drawPath(path, if (wave % 2 == 0) yarn.light else Yarns.Cream, alpha = 1f - gone, style = Stroke((1f + 4f * (1f - gone)).dp.toPx()))
        }
    }

    fun DrawScope.drawLabels(labels: List<TextLayoutResult>) {
        labels.forEachIndexed { lane, label ->
            val inPads = pads.filter { it.lane == lane }.map { it.middle(this, look.shape) }
            for (center in inPads.ifEmpty { listOf(Offset(view.x(view.middle(lane), 1f), view.touchY)) }) {
                val mark = if (lane == view.across) 0f else labelSide
                val gap = if (mark == 0f) 0f else 8.dp.toPx()
                val left = center.x - (label.size.width + mark + gap) / 2
                val corner = Offset(left + mark + gap, center.y - label.size.height / 2f)
                // It is read over a button with light too
                val room = Size(label.size.width + mark + gap + 16.dp.toPx(), label.size.height + 8.dp.toPx())
                drawRoundRect(Yarns.Ink, Offset(center.x - room.width / 2, center.y - room.height / 2), room, CornerRadius(room.height / 2), alpha = 0.8f)
                if (mark > 0f) with(labelMarks[lane]) { draw(Offset(left + mark / 2, center.y)) }
                drawText(label, Yarns.Cream, corner)
            }
        }
    }

    fun DrawScope.drawNote(note: GameNote, state: NoteState, timeMs: Float, approachMs: Float, isFurious: Boolean, isCalm: Boolean) {
        val isLost = state == NoteState.MISSED || state == NoteState.LET_GO
        if (note.isLong && state != NoteState.HIT) {
            val start = if (state == NoteState.HELD) 0f else (note.timeMs - timeMs) / approachMs
            val end = ((note.endMs - timeMs) / approachMs).coerceAtMost(1f)
            if (end > start) drawSnake(note, if (isLost) Yarns.Gray else yarns[note.lane], start.coerceAtLeast(NeckView.NEAREST), end, timeMs, approachMs, state == NoteState.HELD, isCalm)
        }
        val ahead = (note.timeMs - timeMs) / approachMs
        if (state == NoteState.HIT || state == NoteState.HELD || ahead > 1f || ahead < NeckView.NEAREST) return
        val scale = view.scale(ahead)
        val faces = notes[note.lane]
        with(if (isLost) faces.lost else if (isFurious) faces.furious else faces.usual) {
            draw(Offset(view.x(view.middle(note.lane), scale), view.y(scale)), scale, alpha = (1f - ahead) * 5f)
        }
    }

    /** The bar of a long note: a snake, whose waves come with it. While it is held it crawls, and light runs down to the finger. */
    private fun DrawScope.drawSnake(note: GameNote, yarn: Yarn, start: Float, end: Float, timeMs: Float, approachMs: Float, isHeld: Boolean, isCalm: Boolean) {
        val seconds = (System.nanoTime() % 1_000_000_000L) / 1e9f
        val crawl = if (isHeld && !isCalm) seconds * 2f * TURN else 0f
        fun middle(ahead: Float): Float {
            val sinceMs = ahead * approachMs + timeMs - note.timeMs
            return note.lane + 0.5f + WAVE * sin(sinceMs / WAVE_MS * TURN + crawl)
        }
        // More steps where it is long
        val steps = (((end - start) * approachMs / WAVE_MS) * 10).toInt().coerceIn(6, 90)
        // Its tail is thin, once it is seen
        val hasTail = end < 1f
        fun body(widest: Float) {
            fun half(step: Int) = if (hasTail) widest * minOf(1f, 0.15f + (steps - step) / steps.toFloat() * 4f) else widest
            path.reset()
            for (step in 0..steps) {
                val ahead = start + (end - start) * step / steps
                val scale = view.scale(ahead)
                val x = view.x(middle(ahead) - half(step), scale)
                if (step == 0) path.moveTo(x, view.y(scale)) else path.lineTo(x, view.y(scale))
            }
            for (step in steps downTo 0) {
                val ahead = start + (end - start) * step / steps
                val scale = view.scale(ahead)
                path.lineTo(view.x(middle(ahead) + half(step), scale), view.y(scale))
            }
            path.close()
        }
        if (isHeld) {
            path.trapezoid(view, note.lane + 0.06f, note.lane + 0.94f, view.scale(end), view.scale(start))
            drawPath(path, yarn.base, alpha = 0.28f)
        }
        val light = if (isHeld) 1f else 0.75f
        body(0.17f)
        drawPath(path, if (isHeld) Yarns.Cream else yarn.light, alpha = light)
        body(0.14f)
        drawPath(path, yarn.deep)
        body(0.10f)
        drawPath(path, yarn.base, alpha = light)
        body(0.035f)
        drawPath(path, if (isHeld) Color.White else yarn.light, alpha = light)
        if (!isHeld || isCalm) return
        for (pulse in 0 until PULSES) {
            val ahead = 1f - (seconds * 2f + pulse / PULSES.toFloat()) % 1f
            if (ahead >= end) continue
            val scale = view.scale(ahead)
            val at = Offset(view.x(middle(ahead), scale), view.y(scale))
            val radius = view.laneWidth(scale) * 0.13f
            drawCircle(yarn.deep, radius * 1.3f, at)
            drawCircle(Color.White, radius, at)
        }
    }

    /** What is drawn for the first time in the middle of a song takes long. So it is drawn before, where nobody sees it. */
    fun DrawScope.warmUp() {
        val sprites = notes.flatMap { listOf(it.usual, it.furious, it.lost) } + targets.map { it.lit } + medals.values.map { it.lit } + listOfNotNull(acrossLight)
        for (sprite in sprites) with(sprite) { draw(Offset.Zero, scale = 0.6f) }
        val held = GameNote(0, 0, 1_000)
        translate(-view.x(0.5f, 1f), -view.touchY) {
            drawNote(held, NoteState.HELD, 0f, 1_000f, isFurious = true, isCalm = false)
            drawBloom(yarns[0], Offset(view.x(0.5f, 1f), view.touchY), System.nanoTime())
        }
    }

    private companion object {
        const val TURN = 2f * PI.toFloat()

        /** The strands that are guessed in each lane. */
        const val THREADS = 7
        const val WAVE = 0.12f
        const val WAVE_MS = 260f
        const val PULSES = 3
        const val BLOOMS = 3
        const val BLOOM_NS = 900_000_000L
    }
}

/** An edge of petals around something of [size]. */
internal fun Path.petals(center: Offset, size: Size, turn: Float = 0f) {
    reset()
    for (step in 0 until 72) {
        val angle = step * 2f * PI.toFloat() / 72
        val reach = 0.5f * (1f + 0.07f * cos(12f * angle + turn * 2f * PI.toFloat()))
        // Between an oval and a square, to go around any button
        val x = cos(angle).let { if (it < 0) -(-it).pow(0.75f) else it.pow(0.75f) }
        val y = sin(angle).let { if (it < 0) -(-it).pow(0.75f) else it.pow(0.75f) }
        val at = center + Offset(x * size.width * reach, y * size.height * reach)
        if (step == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
    }
    close()
}

/** A petal that points where [turn] says, with its middle in [at]. */
internal fun Path.petal(at: Offset, long: Float, turn: Float) {
    val way = Offset(cos(turn), sin(turn)) * long
    val side = Offset(-way.y, way.x) * 0.75f
    reset()
    moveTo(at.x - way.x, at.y - way.y)
    quadraticTo(at.x + side.x, at.y + side.y, at.x + way.x, at.y + way.y)
    quadraticTo(at.x - side.x, at.y - side.y, at.x - way.x, at.y - way.y)
    close()
}
