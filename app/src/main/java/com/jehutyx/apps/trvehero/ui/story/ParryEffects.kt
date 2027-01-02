package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Blast
import com.jehutyx.apps.trvehero.core.battle.Played
import com.jehutyx.apps.trvehero.core.story.Speaker
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** How many times bigger all is seen in a parry. */
private const val ZOOM = 0.75f

/** From where a battle is seen, also the place behind it. */
@Stable
internal class Lens {
    /** From 0, when nothing is closer. */
    val near = Animatable(0f)

    /** What it goes close to, and how much that moves to the middle. */
    var at by mutableStateOf(Offset.Zero)
    var shift by mutableStateOf(Offset.Zero)
}

/** It is only drawn closer: nothing changes its place. */
@Composable
internal fun Modifier.seenThrough(lens: Lens): Modifier {
    var corner by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { corner = it.positionInRoot() }.drawWithContent {
        val near = lens.near.value
        if (near <= 0f) return@drawWithContent drawContent()
        withTransform({
            translate(lens.shift.x * near, lens.shift.y * near)
            scale(1f + ZOOM * near, 1f + ZOOM * near, lens.at - corner)
        }) { this@drawWithContent.drawContent() }
    }
}

/** Goes close to who stopped a blow, at once, and comes back when the blow does. */
@Composable
internal fun ParryCamera(run: BattleRun, spots: Spots, lens: Lens) {
    if (!LocalMoves.current) return
    LaunchedEffect(run.mirror) {
        val who = run.mirror
        if (who != null) {
            val half = Offset(0f, (spots.rooms[who] ?: return@LaunchedEffect).height / 2)
            val body = (spots[who] ?: return@LaunchedEffect) - half
            val all = spots.values.toList()
            lens.at = body
            lens.shift = (Offset((all.minOf { it.x } + all.maxOf { it.x }) / 2, (all.minOf { it.y } + all.maxOf { it.y }) / 2) - half - body) * 0.6f
            lens.near.animateTo(1f, tween(170, easing = LinearOutSlowInEasing))
            lens.near.animateTo(1.18f, tween((MIRROR_MS - 170).toInt(), easing = LinearEasing))
        } else if (lens.near.value > 0f) lens.near.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
    }
}

/** Where a rival is when it hits: next to who it hits, or a bit nearer all of them. See Figure. */
internal fun Spots.standOf(played: Played, density: Density): Offset? {
    val home = this[played.who] ?: return null
    val target = played.effects.map { it.who }.filter { it != played.who }.distinct().singleOrNull()
    return when (played.act) {
        Act.Strike -> target?.let(::get)?.let { it + Offset(with(density) { 60.dp.toPx() }, 0f) } ?: home
        Act.Rampage -> home - Offset((rooms[played.who]?.width ?: 0f) * 0.6f, 0f)
        else -> home
    }
}

private val Glass = Color(0xFF9FF3FF)
private val Edge = listOf(Neon.Solar, Neon.Turquoise, Neon.Crimson, Neon.Solar)

/** Half of how wide and tall it is, in dots. */
private const val WIDE = 12
private const val TALL = 25

/** A mirror with an edge of beads before who stops a blow, with who gave it inside. The blow goes back from it, and it breaks. */
@Composable
internal fun Mirrors(run: BattleRun, state: StoryState, spots: Spots, modifier: Modifier) {
    val played = run.played ?: return
    val isOn = run.mirror != null
    if (!isOn && !(run.hasLanded && played.counter != null)) return
    val moves = LocalMoves.current
    val boss = state.bossOf(run.battle, played.who)?.let { bossFigure(it) }
    val figures = fightFigures()
    val rival = state.rivalFigure(run.battle, played.who)
    val clock by effectClock(run)
    val since = remember(run.count, isOn) { clock }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val time = clock - since
        if (!isOn && (!moves || time > BREAKS_S)) return@Canvas
        val from = (spots.standOf(played, this) ?: return@Canvas) - corner - Offset(0f, (spots.rooms[played.who] ?: return@Canvas).let { if (boss != null) 52f * bossDot(it) else it.height / 2 })
        for (id in played.effects.map { it.who }.distinct().filter { it < Battle.BAND }.ifEmpty { listOfNotNull(played.counter) }) {
            val room = spots.rooms[id] ?: continue
            val dot = personDot(room)
            val at = (spots[id] ?: continue) - corner + Offset(20f * dot, -26f * dot)
            if (!isOn) {
                drawShards(at, dot, time / BREAKS_S)
                continue
            }
            val part = if (moves) time / (MIRROR_MS / 1000f) else 0.5f
            drawMirror(at, dot, part, moves) {
                // The other way round, as in every mirror
                scale(-1f, 1f, at) {
                    if (boss != null) boss.run { drawState(BossState.FURY, at.x, at.y + 24f * dot, (dot / 2).coerceAtLeast(1)) }
                    else if (rival != null) figures.run { drawFigure(rival, null, Mood.STRIKE, looksRight = false, 0f, at.x, at.y + 24f * dot, dot, null) }
                }
            }
            // And then it goes back to who gave it
            if (moves && part > 0.68f) with(Blasts) { drawStream(Blast.LIGHT, at, from, TALL * 1f * dot, dot, clock, ((part - 0.68f) / 0.32f).coerceIn(0f, 1f)) }
        }
    }
}

private const val BREAKS_S = 0.6f

private fun DrawScope.drawMirror(at: Offset, dot: Int, part: Float, moves: Boolean, drawReflected: DrawScope.() -> Unit) {
    // It opens at once, from a line
    val open = (part / 0.12f).coerceIn(0.1f, 1f)
    val side = Size(dot.toFloat(), dot.toFloat())
    val rows = (-TALL..TALL).associateWith { row -> (WIDE * open * sqrt(1f - (row.toFloat() / (TALL + 1)).let { it * it })).roundToInt() }
    val x = at.x.roundToInt().toFloat()
    val y = at.y.roundToInt().toFloat()
    val glass = Path()
    for ((row, half) in rows) glass.addRect(Rect(Offset(x - half * dot, y + row * dot), Size((half * 2 + 1f) * dot, side.height)))
    drawPath(glass, Color(0xF0101C36))
    clipPath(glass) {
        drawReflected()
        drawPath(glass, Glass, 0.22f)
        // Two lights that cross the glass
        val shine = if (moves) (part * 1.6f % 1f) * (WIDE * 4 + TALL) - WIDE * 2 - TALL / 2f else 0f
        for ((row, half) in rows) for (column in -half..half) {
            val far = column + row / 2f - shine
            if (far in 0f..3f || far in 5f..6f) drawRect(Color.White, Offset(x + column * dot, y + row * dot), side, 0.75f)
        }
    }
    for ((row, half) in rows) {
        // Where the curve is flat the beads go on until the next row
        val next = rows[row + if (row < 0) -1 else 1] ?: -1
        for (column in (next + 1).coerceAtMost(half)..half) for (way in listOf(-1, 1)) {
            drawRect(Edge[abs(row + column) / 2 % Edge.size], Offset(x + way * (column + 1) * dot, y + row * dot), side)
            drawRect(Neon.Obsidian, Offset(x + way * (column + 2) * dot, y + row * dot), side)
        }
    }
    // The blow against it
    if (moves && part < 0.25f) drawCircle(Color.White, TALL * dot * (0.6f + part * 5f), at, 1f - part / 0.25f, Stroke(dot * 1.5f))
}

/** What is left of it, which flies away and falls. */
private fun DrawScope.drawShards(at: Offset, dot: Int, part: Float) {
    for (one in 0 until 34) {
        val turn = one * 2.399f
        val far = (6f + one * 37 % 23) * (0.6f + part * 2.4f)
        val x = at.x + cos(turn) * far * 0.8f * dot + part * 16f * dot
        val y = at.y + sin(turn) * far * 1.3f * dot + part * part * 34f * dot
        val wide = 1 + one % 3
        drawRect(
            if (one % 4 == 0) Edge[one / 4 % Edge.size] else if (one % 3 == 0) Color.White else Glass,
            Offset((x / dot).roundToInt() * dot.toFloat(), (y / dot).roundToInt() * dot.toFloat()), Size(wide * dot.toFloat(), (1 + one % 2) * dot.toFloat()), 1f - part
        )
    }
}
