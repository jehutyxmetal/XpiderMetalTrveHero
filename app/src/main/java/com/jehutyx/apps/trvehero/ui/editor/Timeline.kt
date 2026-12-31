package com.jehutyx.apps.trvehero.ui.editor

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.WaveFinder
import com.jehutyx.apps.trvehero.core.util.DurationFormatter
import com.jehutyx.apps.trvehero.ui.components.isYarn
import com.jehutyx.apps.trvehero.ui.game.DrumColors
import com.jehutyx.apps.trvehero.ui.game.LaneColors
import com.jehutyx.apps.trvehero.ui.game.LaneMark
import com.jehutyx.apps.trvehero.ui.game.drawMark
import com.jehutyx.apps.trvehero.ui.game.label
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Yarn
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import com.jehutyx.apps.trvehero.ui.theme.signal
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal enum class Grab { NOTE, END }

/**
 * Where each time and each lane are. Upright the time goes up, as the notes come in the game, and lying down it goes to
 * the right. The time under the line is always in the same place.
 *
 * @param unit the pixels of a dp
 */
internal class TimelineView(private val size: Size, val isWide: Boolean, private val lanes: Int, private val cursorMs: Float, private val pxPerMs: Float, private val unit: Float) {
    private val length = if (isWide) size.width else size.height
    private val across = if (isWide) size.height else size.width
    private val lineAt = length * 0.25f
    val waveSize = 52f * unit
    val laneSize = (across - waveSize) / lanes
    val noteSize = NOTE * unit
    val fromMs = cursorMs - lineAt / pxPerMs
    val toMs = cursorMs + (length - lineAt) / pxPerMs

    /** @param side how far it is from the edge where the wave is */
    fun point(timeMs: Float, side: Float): Offset {
        val along = lineAt + (timeMs - cursorMs) * pxPerMs
        return if (isWide) Offset(along, side) else Offset(side, size.height - along)
    }

    fun along(point: Offset): Float = if (isWide) point.x else size.height - point.y
    fun timeAt(point: Offset): Float = cursorMs + (along(point) - lineAt) / pxPerMs

    /** Null over the wave. */
    fun laneAt(point: Offset): Int? {
        val side = (if (isWide) point.y else point.x) - waveSize
        return if (side < 0) null else (side / laneSize).toInt().coerceAtMost(lanes - 1)
    }

    fun middle(lane: Int): Float = waveSize + (lane + 0.5f) * laneSize

    /** What is dragged to make a note longer. */
    fun handle(note: GameNote): Offset = point(note.endMs + HANDLE * unit / pxPerMs, middle(note.lane))

    fun grab(point: Offset, note: GameNote?, hasLength: Boolean): Grab? = when {
        note == null -> null
        hasLength && (handle(note) - point).getDistance() < REACH * unit && along(point) > along(point(note.endMs.toFloat(), 0f)) + noteSize / 2 -> Grab.END
        noteAt(point, listOf(note)) != null -> Grab.NOTE
        else -> null
    }

    /** The nearest one under the finger, also by its tail. */
    fun noteAt(point: Offset, notes: List<GameNote>): GameNote? {
        val lane = laneAt(point) ?: return null
        val timeMs = timeAt(point)
        val reach = REACH * unit / pxPerMs
        return notes.filter { it.lane == lane && timeMs > it.timeMs - reach && timeMs < it.endMs + (if (it.isLong) 0f else reach) }.minByOrNull { abs(it.timeMs - timeMs) }
    }

    companion object {
        const val NOTE = 16f
        private const val REACH = 22f
        private const val HANDLE = 32f
    }
}

@Composable
internal fun Timeline(viewModel: EditorViewModel, isWide: Boolean, modifier: Modifier) {
    val notes = viewModel.notes.orEmpty()
    val instrument = viewModel.instrument
    val lanes = viewModel.lanes
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val names = if (instrument == Instrument.DRUMS) Drum.entries.map { stringResource(it.label).uppercase() } else List(lanes) { "${it + 1}" }
    val said = stringResource(R.string.editor_timeline)
    val loudest = remember(viewModel.wave) { (viewModel.wave.maxOrNull() ?: 0).coerceAtLeast(1).toFloat() }
    val job = remember { arrayOfNulls<Job>(1) }
    val isYarn = isYarn
    val signal = signal()
    val screen = LocalDensity.current
    val ink = remember(isYarn, instrument, screen) { TimelineInk(isYarn, instrument, with(screen) { TimelineView.NOTE.dp.toPx() }) }
    Canvas(
        modifier.clipToBounds().semantics { contentDescription = said }.systemGestureExclusion().pointerInput(viewModel, isWide, lanes) {
            fun view() = TimelineView(Size(size.width.toFloat(), size.height.toFloat()), isWide, lanes, viewModel.cursorMs, viewModel.dpPerMs * density, density)
            awaitEachGesture {
                val down = awaitFirstDown()
                job[0]?.cancel()
                viewModel.stop()
                val first = view()
                val note = viewModel.selected
                val grab = first.grab(down.position, note, viewModel.hasLongNotes)
                val gap = if (grab == Grab.END) first.timeAt(down.position) - (note?.endMs ?: 0) else 0f
                val speed = VelocityTracker()
                var isMoved = false
                var isZoomed = false
                var isDragging = false
                while (true) {
                    val event = awaitPointerEvent()
                    val fingers = event.changes.filter { it.pressed }
                    if (fingers.isEmpty()) break
                    if (grab == null && fingers.size > 1) {
                        isZoomed = true
                        viewModel.zoom(event.calculateZoom())
                        event.changes.forEach { it.consume() }
                        continue
                    }
                    val finger = event.changes.firstOrNull { it.id == down.id } ?: continue
                    speed.addPosition(finger.uptimeMillis, finger.position)
                    if (!isMoved && (finger.position - down.position).getDistance() > viewConfiguration.touchSlop) isMoved = true
                    if (isMoved && !isZoomed) {
                        if (grab != null && !isDragging) {
                            isDragging = true
                            viewModel.startDrag()
                        }
                        when (grab) {
                            Grab.END -> viewModel.stretch(first.timeAt(finger.position) - gap)
                            Grab.NOTE -> {
                                // From one lane to another the finger never goes straight
                                val far = first.along(finger.position) - first.along(down.position)
                                val byMs = if (abs(far) < STRAIGHT * density) 0f else far / (viewModel.dpPerMs * density)
                                viewModel.drag(byMs, first.laneAt(finger.position) ?: 0)
                            }
                            null -> viewModel.moveTo(viewModel.cursorMs - finger.positionChange().let { if (isWide) it.x else -it.y } / (viewModel.dpPerMs * density))
                        }
                    }
                    finger.consume()
                }
                when {
                    isDragging -> viewModel.endDrag()
                    isZoomed -> Unit
                    isMoved -> {
                        val velocity = speed.calculateVelocity().let { if (isWide) it.x else -it.y } / (viewModel.dpPerMs * density)
                        job[0] = scope.launch {
                            var last = 0f
                            AnimationState(initialValue = 0f, initialVelocity = -velocity).animateDecay(exponentialDecay(frictionMultiplier = 2f, absVelocityThreshold = 20f)) {
                                viewModel.moveTo(viewModel.cursorMs + value - last)
                                last = value
                            }
                        }
                    }
                    else -> {
                        val touched = first.noteAt(down.position, viewModel.notes.orEmpty())
                        val lane = first.laneAt(down.position)
                        when {
                            touched != null -> viewModel.select(touched.takeIf { it != viewModel.selected })
                            lane != null -> viewModel.put(first.timeAt(down.position), lane)
                            else -> viewModel.select(null)
                        }
                    }
                }
            }
        }
    ) {
        val view = TimelineView(size, isWide, lanes, viewModel.cursorMs, viewModel.dpPerMs * density, density)
        drawWave(view, viewModel.wave, loudest, viewModel.songMs, ink)
        drawLines(view, viewModel, lanes, ink)
        val selected = viewModel.selected
        notes.forEach { if (it != selected && it.endMs > view.fromMs - 200 && it.timeMs < view.toMs + 200) drawNote(view, it, ink, isSelected = false, viewModel.hasLongNotes, hasMark = instrument == Instrument.GUITAR || it.lane != Drum.KICK.ordinal) }
        // Over the others, for its handle to be seen
        selected?.let { drawNote(view, it, ink, isSelected = true, viewModel.hasLongNotes, hasMark = instrument == Instrument.GUITAR || it.lane != Drum.KICK.ordinal) }
        drawLine(signal, view.point(viewModel.cursorMs, 0f), view.point(viewModel.cursorMs, size.maxDimension), 2.dp.toPx())
        drawTexts(view, measurer, style, names, viewModel.songMs, ink)
    }
}

/** The colors of the picture in each style. What is made only once is here too. */
private class TimelineInk(isYarn: Boolean, instrument: Instrument, noteSize: Float) {
    private val isDrums = instrument == Instrument.DRUMS
    val yarns: List<Yarn>? = if (!isYarn) null else if (isDrums) Yarns.drums else Yarns.lanes
    val colors = yarns?.map { it.base } ?: if (isDrums) DrumColors else LaneColors
    val motifs = yarns.orEmpty().indices.map { Motif.of(it).path(noteSize * 0.72f) }
    val back = if (isYarn) Yarns.Ink else Color.Black
    val wave = if (isYarn) Yarns.Turquoise.base else Color(0xFF8A8A8A)
    val beat = if (isYarn) Color(0xFF6A4BB0) else Color(0xFF555555)
    val part = if (isYarn) Color(0xFF2A1850) else Color(0xFF262626)
    val edge = if (isYarn) Yarns.Pink.base else Color(0xFF999999)
    val lane = if (isYarn) Color(0xFF3A2466) else Color(0xFF333333)
}

/** @param loudest of all the song, for a quiet one to be seen as well */
private fun DrawScope.drawWave(view: TimelineView, wave: ByteArray, loudest: Float, songMs: Int, ink: TimelineInk) {
    val bar = 3.dp.toPx()
    val middle = view.waveSize / 2
    // Bars that belong to the song and not to the screen, or they would tremble while it moves
    val barMs = (bar / (view.point(1_000f, 0f) - view.point(0f, 0f)).getDistance() * 1_000f / WaveFinder.STEP_MS).toInt().coerceAtLeast(1) * WaveFinder.STEP_MS
    var timeMs = maxOf(0, (view.fromMs / barMs).toInt() * barMs)
    val end = minOf(songMs.toFloat(), view.toMs)
    while (timeMs < end) {
        var loud = 0
        val first = timeMs / WaveFinder.STEP_MS
        for (step in first until minOf(first + barMs / WaveFinder.STEP_MS, wave.size)) loud = maxOf(loud, wave[step].toInt())
        val half = maxOf(1f, loud / loudest * (middle - 3.dp.toPx()))
        drawLine(ink.wave, view.point(timeMs + barMs / 2f, middle - half), view.point(timeMs + barMs / 2f, middle + half), bar * 0.6f)
        timeMs += barMs
    }
}

private fun DrawScope.drawLines(view: TimelineView, viewModel: EditorViewModel, lanes: Int, ink: TimelineInk) {
    val far = view.waveSize + view.laneSize * lanes
    // Nothing can be put outside of the song
    viewModel.grid.lines(maxOf(0f, view.fromMs), minOf(viewModel.songMs.toFloat(), view.toMs), viewModel.snap) { timeMs, isBeat ->
        drawLine(if (isBeat) ink.beat else ink.part, view.point(timeMs, view.waveSize), view.point(timeMs, far), 1.dp.toPx())
    }
    for (edge in floatArrayOf(0f, viewModel.songMs.toFloat())) drawLine(ink.edge, view.point(edge, 0f), view.point(edge, far), 1.dp.toPx())
    for (lane in 0..lanes) {
        val side = view.waveSize + lane * view.laneSize
        drawLine(ink.lane, view.point(view.fromMs, side), view.point(view.toMs, side), 1.dp.toPx())
    }
}

private fun DrawScope.drawNote(view: TimelineView, note: GameNote, ink: TimelineInk, isSelected: Boolean, hasLength: Boolean, hasMark: Boolean) {
    val color = ink.colors[note.lane]
    val yarn = ink.yarns?.get(note.lane)
    val middle = view.middle(note.lane)
    val head = view.point(note.timeMs.toFloat(), middle)
    if (note.isLong) drawLine(color.copy(alpha = 0.5f), head, view.point(note.endMs.toFloat(), middle), view.noteSize * 0.6f)
    val wide = view.laneSize * 0.78f
    val size = if (view.isWide) Size(view.noteSize, wide) else Size(wide, view.noteSize)
    val corner = CornerRadius(view.noteSize / 2)
    val from = head - Offset(size.width / 2, size.height / 2)
    drawRoundRect(color, from, size, corner)
    if (yarn != null) {
        // From its edge to its middle
        for ((inset, tint) in listOf(0.09f to yarn.deep, 0.18f to yarn.base, 0.32f to yarn.light)) (inset * view.noteSize).let {
            drawRoundRect(tint, from + Offset(it, it), Size(size.width - 2 * it, size.height - 2 * it), CornerRadius(view.noteSize / 2 - it))
        }
        if (hasMark) translate(head.x, head.y) { drawPath(ink.motifs[note.lane], Yarns.Ink) }
    } else if (hasMark) drawMark(Path(), LaneMark.of(note.lane), Color.Black, head, view.noteSize * 0.55f)
    if (!isSelected) return
    val edge = 4.dp.toPx()
    drawRoundRect(Color.White, from - Offset(edge, edge), Size(size.width + edge * 2, size.height + edge * 2), CornerRadius(view.noteSize / 2 + edge), style = Stroke(2.dp.toPx()))
    if (!hasLength) return
    val handle = view.handle(note)
    drawLine(Color.White, view.point(note.endMs.toFloat(), middle), handle, 2.dp.toPx())
    drawCircle(Color.Black, 9.dp.toPx(), handle)
    drawCircle(Color.White, 9.dp.toPx(), handle, style = Stroke(2.dp.toPx()))
}

/** What each lane is, at its far end, and the seconds over the wave. */
private fun DrawScope.drawTexts(view: TimelineView, measurer: TextMeasurer, style: TextStyle, names: List<String>, songMs: Int, ink: TimelineInk) {
    names.forEachIndexed { lane, name ->
        val text = measurer.measure(name, style)
        val far = view.point(view.toMs, view.middle(lane))
        val at = if (view.isWide) Offset(size.width - text.size.width - 8.dp.toPx(), far.y - text.size.height / 2) else Offset(far.x - text.size.width / 2, 4.dp.toPx())
        drawRect(ink.back.copy(alpha = 0.7f), at - Offset(4.dp.toPx(), 2.dp.toPx()), Size(text.size.width + 8.dp.toPx(), text.size.height + 4.dp.toPx()))
        drawText(text, topLeft = at)
    }
    // As many as fit
    val everyMs = intArrayOf(1_000, 2_000, 5_000, 10_000, 30_000).firstOrNull { (view.point(it.toFloat(), 0f) - view.point(0f, 0f)).getDistance() > 56.dp.toPx() } ?: 60_000
    for (timeMs in (maxOf(0f, view.fromMs) / everyMs).toInt() * everyMs..minOf(songMs, view.toMs.toInt()) step everyMs) {
        val text = measurer.measure(DurationFormatter.formatMs(timeMs.toLong()), style)
        val at = view.point(timeMs.toFloat(), 0f) + if (view.isWide) Offset(3.dp.toPx(), 0f) else Offset(2.dp.toPx(), -text.size.height.toFloat())
        drawRect(ink.back.copy(alpha = 0.7f), at, Size(text.size.width.toFloat(), text.size.height.toFloat()))
        drawText(text, topLeft = at)
    }
}

/** In dp. */
private const val STRAIGHT = 12f
