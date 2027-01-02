package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val Blood = Color(0xFFE0102A)
private val Ember = Color(0xFFFF7A1A)
private val Heat = Color(0xFFFFE9A8)

/** In seconds: how long it takes to grow, and how long each attack and the burst of all of them are seen. */
private const val GROWS_S = 1.1f
private const val HIT_S = 0.55f
private const val BURST_S = 2.6f

/**
 * The fifth of a boss: all goes dark and red, it rises over the battle as a giant, lets go its four final attacks one after the other,
 * and all of them burst at once, over the band or over itself if they were stopped.
 */
@Composable
internal fun Wrath(run: BattleRun, state: StoryState, spots: Spots, modifier: Modifier) {
    val played = run.played ?: return
    if (played.act != Act.Wrath) return
    val boss = state.bossOf(run.battle, played.who) ?: return
    val figure = bossFigure(boss)
    val moves = LocalMoves.current
    val clock by effectClock(run)
    val begun = remember(run.count) { clock }
    val since = remember(run.count, run.hasLanded) { clock }
    val hit = remember(run.count, run.hits) { clock }
    // Which ones were stopped
    val stopped = remember(run.count) { HashSet<Int>() }
    val isStopped = run.judged?.timing == Timing.PERFECT
    remember(run.hits) { if (run.hits > 0 && isStopped) stopped += run.hits }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val time = clock - begun
        val band = spots.filterKeys { it < Battle.BAND }.values.map { it - corner }
        val home = (spots[played.who] ?: return@Canvas) - corner
        if (band.isEmpty()) return@Canvas
        val small = (size.minDimension / 180f).toInt().coerceAtLeast(2)
        val target = Offset(band.map { it.x }.average().toFloat(), (band.minOf { it.y } + band.maxOf { it.y }) / 2f - 22f * small)
        val isWide = size.width > size.height
        val landed = clock - since
        // All the light goes out, and comes back after the burst
        val dark = if (!moves) 0.6f else if (run.hasLanded) 0.6f * (1f - landed / 1.1f).coerceIn(0f, 1f) else 0.78f * (time / 0.4f).coerceIn(0f, 1f)
        drawRect(Color.Black, -Offset(size.width, size.height), size * 3f, dark)
        val giant = minOf(size.width * (if (isWide) 0.42f else 0.88f) / 104f, size.height * (if (isWide) 0.72f else 0.44f) / 104f).toInt().coerceAtLeast(1)
        val body = bossDot(spots.rooms[played.who] ?: return@Canvas)
        val grown = if (moves) (time / GROWS_S).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) } else 1f
        val dot = (body + (giant - body) * grown).roundToInt().coerceAtLeast(1)
        // From its place to over all of them
        val great = Offset(size.width * if (isWide) 0.66f else 0.56f, size.height * if (isWide) 0.66f else 0.46f)
        val at = home + (great - home) * grown
        val middle = at - Offset(0f, 48f * dot)
        if (!run.hasLanded && run.mirror == null) {
            val beat = if (moves) 0.5f + 0.5f * sin(clock * 11f) else 0.5f
            if (moves) drawLines(middle, clock, grown)
            drawCircle(Brush.radialGradient(listOf(Ember.copy(alpha = 0.75f), Blood.copy(alpha = 0.45f), Color.Transparent), middle, 92f * dot), 92f * dot, middle, grown * (0.65f + 0.35f * beat), blendMode = BlendMode.Plus)
            // Its shadows of fire
            val attack = (run.hits - 1).coerceAtLeast(0)
            val isOut = run.hits > 0 && clock - hit < HIT_S * 0.7f
            val shake = if (moves) Offset(sin(clock * 71f), sin(clock * 53f)) * (dot * if (run.hits > 0) 1.6f else grown) else Offset.Zero
            fun draw(x: Float, y: Float, filter: ColorFilter?) = with(figure) { if (isOut) drawMoment(attack, Moment.UNLEASH, x, y, dot, filter) else drawState(BossState.FURY, x, y, dot, filter) }
            if (moves) for ((step, color) in listOf(2 to Blood, 1 to Ember)) {
                val wide = 1f + step * (0.07f + 0.05f * beat) * grown
                withTransform({ scale(wide, wide, middle) }) { draw(at.x, at.y, ColorFilter.tint(color.copy(alpha = 0.5f / step), BlendMode.SrcIn)) }
            }
            draw((at.x + shake.x).roundToInt().toFloat(), (at.y + shake.y).roundToInt().toFloat(), null)
            if (moves) with(Blasts) {
                // All that it has comes to it, and then goes where it hits
                if (run.hits == 0) boss.blasts.distinct().forEachIndexed { index, blast -> drawCharge(blast, middle, (52f + index * 9f) * dot, small, clock + index * 0.37f, (time / 2f).coerceIn(0f, 1f) * 0.6f) }
                if (run.hits < boss.blasts.size && (run.hits > 0 || time > Act.Wrath.actMs / 1000f - 0.35f)) drawStream(boss.blasts[run.hits], middle, target, 34f * dot, small, clock, if (run.hits == 0) ((time - Act.Wrath.actMs / 1000f) / 0.35f + 1f).coerceIn(0f, 1f) else ((clock - hit) / 0.5f).coerceIn(0f, 1f))
            }
        }
        // The ground stays broken where each one arrived
        val reach = size.minDimension * 0.42f
        val isBack = played.counter != null
        for (index in 1..run.hits) {
            val age = if (index == run.hits) clock - hit else HIT_S
            val where = placeOf(index, target, reach)
            if (!run.hasLanded || !isBack) drawCracks(where + Offset(0f, 18f * small), reach * 0.7f, index, (age / 0.12f).coerceIn(0f, 1f), if (run.hasLanded) (1f - landed / BURST_S).coerceIn(0f, 1f) else 1f, small)
        }
        if (run.hits > 0 && !run.hasLanded && run.mirror == null) {
            val age = clock - hit
            val index = run.hits
            val where = placeOf(index, target, reach)
            val was = index in stopped
            if (age < HIT_S || !moves) {
                val full = minOf(size.width * (if (isWide) 0.5f else 0.9f) / 162f, size.height * 0.6f / 118f).toInt().coerceAtLeast(1)
                // What is stopped doesn't get to be big
                val its = (if (was) full * 0.6f else if (moves && age < 0.05f) full * 0.6f else full.toFloat()).toInt().coerceAtLeast(1)
                val tremble = if (moves) (if ((age * 32).toInt() % 2 == 0) 1 else -1) * its else 0
                with(figure) { drawMoment(index - 1, Moment.IMPACT, where.x + tremble, where.y + 50f * its, its) }
            }
            if (moves) {
                with(Blasts) { drawBurst(boss.blasts[index - 1], where, reach * if (was) 0.6f else 1f, small, age, 0.9f) }
                drawRing(where, reach * 2.2f, age / 0.5f, small, if (was) Color(0xFF9FF3FF) else Ember)
                drawRect(if (was) Color(0xFFBFF7FF) else Heat, -Offset(size.width, size.height), size * 3f, 0.55f * (1f - age / 0.13f).coerceIn(0f, 1f))
            }
        }
        if (run.hasLanded) {
            // All of them at once
            val where = if (isBack) home - Offset(0f, 50f * body) else target
            if (moves) {
                val far = size.maxDimension
                drawColumn(where, size.minDimension * 0.3f, landed, small)
                with(Blasts) { boss.blasts.distinct().forEachIndexed { index, blast -> (landed - index * 0.14f).let { if (it > 0f) drawBurst(blast, where, size.minDimension * (0.34f + 0.07f * index), small, it, BURST_S - 0.4f) } } }
                for (ring in 0..3) drawRing(where, far * 0.8f, (landed - ring * 0.16f) / 0.9f, small * 2, listOf(Heat, Ember, Blood, Heat)[ring])
                drawCircle(Brush.radialGradient(listOf(Color.White, Heat.copy(alpha = 0.7f), Ember.copy(alpha = 0.3f), Color.Transparent), where, far * 0.7f), far * 0.7f, where, (1f - landed / 0.9f).coerceIn(0f, 1f))
                drawRect(Color.White, -Offset(size.width, size.height), size * 3f, (1f - landed / 0.28f).coerceIn(0f, 1f) * 0.9f)
                drawEmbers(landed, small)
            } else drawCircle(Brush.radialGradient(listOf(Heat, Ember.copy(alpha = 0.5f), Color.Transparent), where, reach), reach, where, 0.5f)
        }
    }
}

/** Each one falls in its own place, around the middle of the band. */
private fun placeOf(index: Int, target: Offset, reach: Float): Offset =
    target + listOf(Offset(0f, -0.55f), Offset(0.22f, 0.5f), Offset(-0.12f, -0.1f), Offset(0.08f, 0.15f))[(index - 1) % 4] * reach

/** Everything runs to it. */
private fun DrawScope.drawLines(at: Offset, time: Float, strength: Float) {
    val far = size.maxDimension
    for (one in 0 until 44) {
        val turn = (one * 2.399f + (time * 9f).toInt() * 0.7f) % (2f * PI.toFloat())
        val near = far * (0.3f + one % 7 * 0.035f)
        val side = 0.006f + one % 4 * 0.004f
        val path = Path().apply {
            moveTo(at.x + cos(turn) * near, at.y + sin(turn) * near)
            lineTo(at.x + cos(turn - side) * far * 1.5f, at.y + sin(turn - side) * far * 1.5f)
            lineTo(at.x + cos(turn + side) * far * 1.5f, at.y + sin(turn + side) * far * 1.5f)
            close()
        }
        drawPath(path, if (one % 3 == 0) Heat else Blood, 0.5f * strength)
    }
}

/** Broken lines that open from a point, with fire inside. */
private fun DrawScope.drawCracks(at: Offset, reach: Float, seed: Int, part: Float, alpha: Float, dot: Int) {
    if (alpha <= 0f) return
    for (one in 0 until 9) {
        val turn = (one / 9f + seed * 0.083f) * 2f * PI.toFloat()
        val path = Path().apply { moveTo(at.x, at.y) }
        var x = at.x
        var y = at.y
        for (step in 1..5) {
            val off = ((one * 37 + step * 53 + seed * 29) % 17 / 8f - 1f) * 0.5f
            x += cos(turn + off) * reach * part * (0.14f + one % 3 * 0.05f)
            // The ground is seen from a side
            y += sin(turn + off) * reach * part * (0.14f + one % 3 * 0.05f) * 0.45f
            path.lineTo(x, y)
        }
        drawPath(path, Blood, alpha * 0.55f, Stroke(dot * 4f))
        drawPath(path, Ember, alpha * 0.9f, Stroke(dot * 2f))
        drawPath(path, Heat, alpha, Stroke(dot * 0.8f))
    }
}

/** @param part from 0 to 1, how far it has gone */
private fun DrawScope.drawRing(at: Offset, far: Float, part: Float, dot: Int, color: Color) {
    if (part !in 0f..1f) return
    val reach = far * (1f - (1f - part) * (1f - part))
    drawCircle(color, reach, at, 1f - part, Stroke(dot * (1f + 7f * (1f - part))), blendMode = BlendMode.Plus)
}

/** A pillar of light up to the sky. */
private fun DrawScope.drawColumn(at: Offset, wide: Float, time: Float, dot: Int) {
    val light = (1f - time / 1.5f).coerceIn(0f, 1f)
    if (light <= 0f) return
    for ((share, color) in listOf(1f to Blood, 0.66f to Ember, 0.34f to Heat, 0.14f to Color.White)) {
        val half = (wide * share * light * (1f + 0.08f * sin(time * 60f)) / dot).roundToInt() * dot.toFloat()
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, color, color, Color.Transparent), at.x - half, at.x + half), Offset(at.x - half, -size.height), Size(half * 2, at.y + size.height + half * 0.3f), 0.8f * light, blendMode = BlendMode.Plus)
    }
}

/** What is left of it goes up, burning. */
private fun DrawScope.drawEmbers(time: Float, dot: Int) {
    for (one in 0 until 70) {
        val goes = time * (0.25f + one % 6 * 0.07f)
        val fade = (1f - time / BURST_S).coerceIn(0f, 1f) * if ((time * 12f + one).toInt() % 4 == 0) 0.4f else 1f
        val x = (one * 0.618f % 1f) * size.width + sin(time * 3f + one) * 8f * dot
        val y = size.height * (1f - goes - one * 0.377f % 1f * 0.9f)
        drawRect(if (one % 3 == 0) Heat else Ember, Offset((x / dot).roundToInt() * dot.toFloat(), (y / dot).roundToInt() * dot.toFloat()), Size(dot * (1f + one % 2), dot * (1f + one % 2)), fade)
    }
}
