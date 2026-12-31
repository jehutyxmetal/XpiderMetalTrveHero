package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.jehutyx.apps.trvehero.ui.components.Beads
import com.jehutyx.apps.trvehero.ui.components.drawBead
import com.jehutyx.apps.trvehero.ui.components.drawBeadEdge
import com.jehutyx.apps.trvehero.ui.components.drawGlow
import com.jehutyx.apps.trvehero.ui.components.lit
import com.jehutyx.apps.trvehero.ui.theme.Glass
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Neon
import com.jehutyx.apps.trvehero.ui.theme.NeonLost
import com.jehutyx.apps.trvehero.ui.theme.Sprite
import com.jehutyx.apps.trvehero.ui.theme.drawMotifDetail
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/**
 * The neck, its notes and its buttons in glass beads. They are where [NeckView] and [TapLook] say. All the beads are strung once, when this is made, and then they are only moved.
 *
 * @param hasMarks false if the buttons have a name instead
 */
internal class NeonNeck(
    private val density: Density, private val view: NeckView, private val look: TapLook, style: NoteStyle, private val hasMarks: Boolean,
    private val pads: List<Pad> = emptyList()
) {
    private val glasses = view.colors
    private val bead = with(density) { 4.5.dp.toPx() }

    /** Room for the light around what is drawn. */
    private val halo = with(density) { 7.dp.toPx() }
    private val path = Path()

    private class Faces(val usual: Sprite, val furious: Sprite, val lost: Sprite)

    private val notes = List(if (view.across == null) view.lanes else view.lanes + 1) { lane ->
        fun face(glass: Glass, edge: Color, core: Color) = when {
            lane == view.across -> acrossNote(look.of(view, lane).note, glass, edge, core)
            style == NoteStyle.FIGURES -> figure(lane, glass, edge, core)
            else -> outlined(lane, look.note, glass, edge, core)
        }
        val glass = glasses[lane]
        // While the points are doubled they are white inside, with an edge of gold
        Faces(face(glass, glass.base, glass.light), face(glass, Neon.Solar, Color.White), face(NeonLost, NeonLost.base, NeonLost.light))
    }

    /** A button, and the same one with its light. */
    private class Medal(val rest: Sprite, val lit: Sprite)

    private val targets = List(view.lanes) { medal(it, look.button) }
    private val acrossLight = view.across?.let { acrossNote(look.of(view, it).button, glasses[it], Color.White, glasses[it].light) }
    private val medals = pads.map { it.lane to it.button(density, look.shape) }.distinct().associateWith { (lane, size) -> medal(lane, size) }
    private val labelSide = with(density) { 18.dp.toPx() }
    private val labelMarks = if (hasMarks) emptyList() else List(view.lanes) { lane -> plainMotif(lane, labelSide, glasses[lane].light) }
    private val beads = glasses.map { looseBead(it.base) }
    private val lostBead = looseBead(NeonLost.base)
    private val whiteBead = looseBead(Color.White)
    private val neck = strungNeck()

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

    /** Glass with light behind it, and beads around it. */
    private fun DrawScope.drawGlass(path: Path, glass: Glass, edge: Color, core: Color) {
        drawGlow(path, edge, 0.8f)
        drawPath(path, Brush.verticalGradient(listOf(core, lerp(core, glass.base, 0.35f)), path.getBounds().top, path.getBounds().bottom))
        drawBeadEdge(path, edge, bead)
    }

    private fun outlined(lane: Int, size: Size, glass: Glass, edge: Color, core: Color) = glassSprite(size) {
        drawGlass(shape(inside(size), look.shape, center), glass, edge, core)
        // A diamond has less room in its middle
        val side = size.minDimension * if (look.shape == TapShape.DIAMOND) 0.46f else 0.6f
        drawPath(motif(lane, side, center), Neon.Obsidian)
        drawMotifDetail(Motif.of(lane), center, side, core)
    }

    private fun figure(lane: Int, glass: Glass, edge: Color, core: Color): Sprite {
        val side = minOf(view.laneWidth(1f) * 0.86f, look.button.height * 1.1f)
        return glassSprite(Size(side * 1.12f, side * 1.12f)) {
            drawGlass(motif(lane, side, center), glass, edge, core)
            drawMotifDetail(Motif.of(lane), center, side, Neon.Obsidian)
        }
    }

    private fun acrossNote(size: Size, glass: Glass, edge: Color, core: Color) = glassSprite(size) {
        val bar = shape(inside(size), TapShape.BAR, center)
        drawGlow(bar, edge, 0.8f)
        drawPath(bar, glass.deep)
        drawBeadEdge(bar, edge, bead)
        val radius = (size.height / 2 - bead * 1.3f).coerceAtMost(bead * 1.6f)
        if (radius <= 0f) return@glassSprite
        val count = ((size.width - size.height) / (radius * 2.2f)).toInt()
        for (at in 0..count) drawBead(center + Offset((at - count / 2f) * radius * 2.2f, 0f), radius, if (at % 2 == 0) core else glass.base)
    }

    private fun inside(size: Size) = Size(size.width - bead, size.height - bead)

    private fun glassSprite(size: Size, draw: DrawScope.() -> Unit) = Sprite.of(density, Size(size.width + 2 * halo, size.height + 2 * halo), draw)

    private fun looseBead(color: Color): Sprite {
        val radius = with(density) { LOOSE.toPx() }
        return Sprite.of(density, Size(radius * 2.4f, radius * 2.4f)) {
            drawCircle(Neon.Obsidian, radius * 1.18f)
            drawBead(center, radius, color)
        }
    }

    private fun plainMotif(lane: Int, side: Float, color: Color) = Sprite.of(density, Size(side * 1.1f, side * 1.1f)) {
        drawPath(motif(lane, side, center), color)
        drawMotifDetail(Motif.of(lane), center, side, Neon.Obsidian)
    }

    private fun medal(lane: Int, size: Size): Medal {
        val glass = glasses[lane]
        val hasMotif = hasMarks
        val side = minOf(size.minDimension * if (look.shape == TapShape.DIAMOND) 0.4f else 0.5f, with(density) { 64.dp.toPx() })
        val figure = lerp(glass.base, glass.light, 0.45f)
        val rest = glassSprite(size) {
            val button = shape(inside(size), look.shape, center)
            drawGlow(button, glass.base, 0.7f)
            drawPath(button, lerp(Neon.Obsidian, glass.base, 0.16f))
            drawBeadEdge(button, glass.base, bead * 1.15f)
            if (hasMotif) {
                drawPath(motif(lane, side, center), figure)
                drawMotifDetail(Motif.of(lane), center, side, Neon.Obsidian)
            }
        }
        val lit = glassSprite(size) {
            drawGlass(shape(inside(size), look.shape, center), glass, Color.White, glass.light)
            if (hasMotif) {
                drawPath(motif(lane, side, center), Neon.Obsidian)
                drawMotifDetail(Motif.of(lane), center, side, glass.light)
            }
        }
        return Medal(rest, lit)
    }

    /** All of the neck that doesn't move: its ground, its strings and the beads at both sides. */
    private fun strungNeck(): Pair<Sprite, Offset> {
        val near = view.scale(NeckView.NEAREST)
        val far = view.scale(1f)
        val lanes = view.lanes.toFloat()
        val thick = with(density) { 11.dp.toPx() }
        val area = Rect(view.x(0f, near) - thick, view.y(far) - thick, view.x(lanes, near) + thick, view.y(near) + thick)
        val sprite = Sprite.of(density, area.size) {
            translate(-area.left, -area.top) {
                path.trapezoid(view, 0f, lanes, far, near)
                drawPath(path, Neon.Obsidian.copy(alpha = 0.9f))
                // Barely seen: the notes are read over it
                for (lane in 0 until view.lanes) for (line in 1 until THREADS) {
                    val at = lane + line / THREADS.toFloat()
                    drawLine(glasses[lane].base, Offset(view.x(at, far), view.y(far)), Offset(view.x(at, near), view.y(near)), 1.dp.toPx(), alpha = 0.10f)
                }
                for (edge in 1 until view.lanes) drawLine(
                    Brush.verticalGradient(listOf(Neon.Turquoise.copy(alpha = 0.12f), Neon.Turquoise.copy(alpha = 0.5f)), view.y(far), view.touchY),
                    Offset(view.x(edge.toFloat(), far), view.y(far)), Offset(view.x(edge.toFloat(), near), view.y(near)), 1.5.dp.toPx()
                )
                // As far from each other as they are thick, and the near ones over the far ones
                val step = thick * 0.95f / (view.y(near) - view.y(far)) * (near - far)
                val steps = ceil(ln(near / far) / step).toInt()
                for (edge in floatArrayOf(0f, lanes)) {
                    drawLine(Neon.Obsidian, Offset(view.x(edge, far), view.y(far)), Offset(view.x(edge, near), view.y(near)), thick * 0.5f)
                    for (at in steps downTo 0) {
                        val scale = near * (far / near).pow(at / steps.toFloat())
                        val place = Offset(view.x(edge, scale), view.y(scale))
                        drawCircle(Neon.Obsidian, thick * 0.58f * scale, place)
                        drawBead(place, thick * 0.47f * scale, Beads[at % Beads.size])
                    }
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
        for (edge in floatArrayOf(0f, view.lanes.toFloat())) for ((wide, light) in FuryLight) drawLine(
            Neon.Solar, Offset(view.x(edge, far), view.y(far)), Offset(view.x(edge, near), view.y(near)), wide.dp.toPx(), alpha = light
        )
    }

    /** The frets of the neck, which come with the notes. Thin, not to be taken for one of them. */
    fun DrawScope.drawFrets(timeMs: Float, approachMs: Float) {
        val every = approachMs / FRETS
        var fret = ceil((timeMs + NeckView.NEAREST * approachMs) / every) * every
        while (fret < timeMs + approachMs) {
            val ahead = (fret - timeMs) / approachMs
            val scale = view.scale(ahead)
            val y = view.y(scale)
            fret += every
            // The fury is down there. And they come out of the dark, as the notes do
            if (y <= size.height) drawFret(Offset(view.x(0f, scale), y), Offset(view.x(view.lanes.toFloat(), scale), y), 3.dp.toPx() * scale, ((1f - ahead) * 4f).coerceIn(0f, 1f))
        }
    }

    private fun DrawScope.drawFret(left: Offset, right: Offset, width: Float, light: Float) {
        drawLine(Neon.Turquoise, left, right, width * 3f, alpha = 0.12f * light)
        drawLine(Neon.Turquoise, left, right, width * 0.8f, alpha = 0.5f * light)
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
            if (isHeld(lane)) drawBloom(glasses[lane], center, now)
            drawMedal(targets[lane], center, flash, isHeld(lane), now, grows = 0.2f)
            if (flash?.touch == Touch.MISS) drawCross(center, look.button.minDimension * 0.35f, flash.light(now))
        }
    }

    private fun DrawScope.drawMedal(medal: Medal, center: Offset, flash: LaneFlash?, isHeld: Boolean, now: Long, grows: Float) {
        with(medal.rest) { draw(center) }
        val light = if (flash?.touch == Touch.MISS) 0f else flash.light(now)
        if (isHeld || light > 0f) with(medal.lit) { draw(center, 1f + grows * light, if (isHeld) 1f else light) }
    }

    /** A finger that holds a note: rings of beads open out of its button. */
    private fun DrawScope.drawBloom(glass: Glass, center: Offset, now: Long) {
        for (wave in 0 until BLOOMS) {
            val gone = (now % BLOOM_NS / BLOOM_NS.toFloat() + wave / BLOOMS.toFloat()) % 1f
            drawBeadRing(center, look.button * (1.05f + 0.75f * gone), turn = gone * 0.2f, radius = (2f + 2.5f * (1f - gone)).dp.toPx(), if (wave % 2 == 0) glass.base else glass.light, 1f - gone)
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
                drawRoundRect(Neon.Obsidian, Offset(center.x - room.width / 2, center.y - room.height / 2), room, CornerRadius(room.height / 2), alpha = 0.8f)
                if (mark > 0f) with(labelMarks[lane]) { draw(Offset(left + mark / 2, center.y)) }
                drawText(label, Neon.Text, corner)
            }
        }
    }

    fun DrawScope.drawNote(note: GameNote, state: NoteState, timeMs: Float, approachMs: Float, isFurious: Boolean, isCalm: Boolean) {
        val isLost = state == NoteState.MISSED || state == NoteState.LET_GO
        if (note.isLong && state != NoteState.HIT) {
            val start = if (state == NoteState.HELD) 0f else (note.timeMs - timeMs) / approachMs
            val end = ((note.endMs - timeMs) / approachMs).coerceAtMost(1f)
            if (end > start) drawSnake(note, isLost, start.coerceAtLeast(NeckView.NEAREST), end, timeMs, approachMs, state == NoteState.HELD, isCalm)
        }
        val ahead = (note.timeMs - timeMs) / approachMs
        if (state == NoteState.HIT || state == NoteState.HELD || ahead > 1f || ahead < NeckView.NEAREST) return
        val scale = view.scale(ahead)
        val faces = notes[note.lane]
        with(if (isLost) faces.lost else if (isFurious) faces.furious else faces.usual) {
            draw(Offset(view.x(view.middle(note.lane), scale), view.y(scale)), scale, alpha = (1f - ahead) * 5f)
        }
    }

    /** The bar of a long note: a snake of beads, whose waves come with it. While it is held it crawls, and light runs down to the finger. */
    private fun DrawScope.drawSnake(note: GameNote, isLost: Boolean, start: Float, end: Float, timeMs: Float, approachMs: Float, isHeld: Boolean, isCalm: Boolean) {
        val glass = if (isLost) NeonLost else glasses[note.lane]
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
            drawPath(path, glass.base, alpha = 0.28f)
        }
        val light = if (isHeld) 1f else 0.75f
        body(0.17f)
        drawPath(path, if (isHeld) Color.White else glass.base, alpha = light)
        body(0.14f)
        drawPath(path, Neon.Obsidian)
        body(0.06f)
        drawPath(path, glass.light, alpha = 0.6f * light)
        // Always in the same places of the bar, so that they come with it
        val sprite = if (isLost) lostBead else beads[note.lane]
        val first = ceil((start * approachMs + timeMs - note.timeMs) / BEAD_MS).toInt().coerceAtLeast(0)
        val last = ((end * approachMs + timeMs - note.timeMs) / BEAD_MS).toInt()
        val big = view.laneWidth(1f) * 0.115f / LOOSE.toPx()
        for (at in last downTo first) {
            val ahead = (at * BEAD_MS + note.timeMs - timeMs) / approachMs
            val scale = view.scale(ahead)
            val thin = if (hasTail) minOf(1f, 0.3f + (last - at) * 0.1f) else 1f
            with(sprite) { draw(Offset(view.x(middle(ahead), scale), view.y(scale)), scale * big * thin, light) }
        }
        if (!isHeld || isCalm) return
        for (pulse in 0 until PULSES) {
            val ahead = 1f - (seconds * 2f + pulse / PULSES.toFloat()) % 1f
            if (ahead >= end) continue
            val scale = view.scale(ahead)
            val at = Offset(view.x(middle(ahead), scale), view.y(scale))
            with(whiteBead) { draw(at, scale * big * 1.4f) }
        }
    }

    /** What is drawn for the first time in the middle of a song takes long. So it is drawn before, where nobody sees it. */
    fun DrawScope.warmUp() {
        val sprites = notes.flatMap { listOf(it.usual, it.furious, it.lost) } + targets.map { it.lit } + medals.values.map { it.lit } + listOfNotNull(acrossLight) + beads + lostBead + whiteBead
        for (sprite in sprites) with(sprite) { draw(Offset.Zero, scale = 0.6f) }
        val held = GameNote(0, 0, 1_000)
        translate(-view.x(0.5f, 1f), -view.touchY) {
            drawNote(held, NoteState.HELD, 0f, 1_000f, isFurious = true, isCalm = false)
            drawBloom(glasses[0], Offset(view.x(0.5f, 1f), view.touchY), System.nanoTime())
        }
    }

    private companion object {
        const val TURN = 2f * PI.toFloat()

        /** The strands that are guessed in each lane. */
        const val THREADS = 7

        /** How many frets are seen at once. */
        const val FRETS = 6
        const val WAVE = 0.12f
        const val WAVE_MS = 260f
        const val PULSES = 3
        const val BLOOMS = 3
        const val BLOOM_NS = 900_000_000L

        /** How far from each other the beads of a long note are. */
        const val BEAD_MS = 18f
        val LOOSE = 8.dp

        /** How wide the light of the fury is at the edges, in dp, and how strong. */
        val FuryLight = listOf(22 to 0.22f, 13 to 0.35f, 3 to 1f)
    }
}

/** Beads around something of [size]. It is drawn in every frame, so they are few. */
internal fun DrawScope.drawBeadRing(center: Offset, size: Size, turn: Float, radius: Float, color: Color, alpha: Float) {
    for (at in 0 until RING) {
        val angle = (at + turn * RING) * 2f * PI.toFloat() / RING
        // Between an oval and a square, to go around any button
        val x = cos(angle).let { if (it < 0) -(-it).pow(0.75f) else it.pow(0.75f) }
        val y = sin(angle).let { if (it < 0) -(-it).pow(0.75f) else it.pow(0.75f) }
        drawBead(center + Offset(x * size.width / 2, y * size.height / 2), radius, color, alpha)
    }
}

private const val RING = 18
