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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val Gold = Color(0xFFFFE48A)
private val Warm = Color(0xFFFFB63D)
private val Pale = Color(0xFFFFFBE6)

/** In seconds: until when it comes down, and from when what it throws flies. */
private const val DOWN_S = 1.5f
private const val THROWS_S = 2f
private const val IMPACT_S = 1.35f

/** A boss that was beaten comes from the sky in a light, as an angel with its halo, does its attack and goes up again. */
@Composable
internal fun Summoned(run: BattleRun, spots: Spots, modifier: Modifier) {
    val played = run.played ?: return
    val act = played.act as? Act.Summon ?: return
    val figure = bossFigure(act.boss)
    val moves = LocalMoves.current
    val clock by effectClock(run)
    val since = remember(run.count, run.hasLanded) { clock }
    var corner by remember { mutableStateOf(Offset.Zero) }
    val hasLanded = run.hasLanded
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val time = clock - since
        val rivals = spots.filterKeys { it >= Battle.BAND }
        val band = spots.filterKeys { it < Battle.BAND }.values
        if (rivals.isEmpty() || band.isEmpty()) return@Canvas
        val room = rivals.keys.mapNotNull { spots.rooms[it] }.maxByOrNull { it.height } ?: return@Canvas
        // Never smaller than in a battle against it
        val dot = maxOf(bossDot(room), (minOf(size.width, size.height) / 300f).toInt()).coerceAtLeast(1)
        val target = Offset(rivals.values.map { it.x }.average().toFloat(), rivals.values.map { it.y }.average().toFloat()) - corner - Offset(0f, room.height * 0.4f)
        val x = ((band.map { it.x }.average().toFloat() + target.x + corner.x) / 2 - corner.x).roundToInt().toFloat()
        // It stays in the air, over all of them
        val floor = (target.y - 46f * dot).coerceAtLeast(112f * dot)
        val goes = act.landMs / 1000f
        // From 0, when it is in the sky, to 1
        val come = when {
            !moves -> 1f
            hasLanded -> 1f - ((time - goes + 0.75f) / 0.75f).coerceIn(0f, 1f).let { it * it }
            else -> 1f - (1f - (time / DOWN_S).coerceIn(0f, 1f)).let { it * it * it }
        }
        val light = when {
            !moves -> 1f
            hasLanded -> ((goes - time) / 0.5f).coerceIn(0f, 1f)
            else -> (time / 0.35f).coerceIn(0f, 1f)
        }
        // All gets darker, for the light to be seen. It goes out of this place, up to the edges
        drawRect(Color.Black, Offset(-size.width, -size.height), size * 3f, (if (hasLanded) 0.25f else 0.45f) * light)
        drawSky(x, floor, 40f * dot, light, if (moves) clock else 0f, dot)
        val float = if (moves) (sin(clock * 3f) * 2f).roundToInt() * dot else 0
        val sky = floor + corner.y + 30f * dot
        val y = (floor - sky * (1f - come)).roundToInt().toFloat() + float
        val throws = !hasLanded && time > DOWN_S
        val state = if (throws || hasLanded && time < IMPACT_S) BossState.FURY else BossState.QUIET
        // They look to the left, and now the rivals are on the other side
        with(figure) { scale(-1f, 1f, Offset(x, y)) { drawState(state, x, y, dot) } }
        drawHalo(x, y - figure.heightOf(state) * dot - 7f * dot, dot, clock)
        with(Blasts) {
            val small = (size.minDimension / 180f).toInt().coerceAtLeast(2)
            val body = Offset(x, y - 50f * dot)
            if (moves && throws) {
                if (time < THROWS_S) drawCharge(act.blast, body, 50f * dot, small, clock, (time - DOWN_S) / (THROWS_S - DOWN_S))
                else drawStream(act.blast, body, target, 46f * dot, small, clock, ((time - THROWS_S) / (act.actMs / 1000f - THROWS_S)).coerceIn(0f, 1f))
            }
            if (hasLanded && time < IMPACT_S) {
                val great = (minOf(size.width * 0.8f / 162f, size.height * 0.62f / 118f)).toInt().coerceAtLeast(1)
                val grown = if (!moves || time > 0.14f) great else (great * (if (time < 0.07f) 2 else 3) / 4).coerceAtLeast(1)
                val shake = if (moves) (if ((time * 28).toInt() % 2 == 0) 1 else -1) * grown else 0
                val at = Offset(target.x.coerceAtMost(size.width - 79f * great).coerceAtLeast(79f * great), target.y)
                with(figure) { drawMoment(act.attack, Moment.IMPACT, at.x + shake, at.y + 50f * grown, grown) }
            }
            if (hasLanded && moves) drawBurst(act.blast, target, size.minDimension * 0.4f, small, time, goes - 0.3f)
        }
    }
}

/** A light that opens from above, with rays that turn slowly and feathers that fall. */
private fun DrawScope.drawSky(x: Float, floor: Float, wide: Float, light: Float, time: Float, dot: Int) {
    if (light <= 0f) return
    val top = -size.height
    fun beam(half: Float, color: Color, alpha: Float) {
        val path = Path().apply {
            moveTo(x - half * 0.45f, top)
            lineTo(x + half * 0.45f, top)
            lineTo(x + half, floor)
            lineTo(x - half, floor)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(color, color.copy(alpha = 0.75f), color.copy(alpha = 0f)), top, floor + 2f), alpha * light, blendMode = BlendMode.Plus)
    }
    beam(wide * 1.7f * light, Warm, 0.3f)
    beam(wide * 1.15f * light, Warm, 0.38f)
    beam(wide * 0.6f * light, Gold, 0.5f)
    val middle = Offset(x, floor - wide)
    drawCircle(Brush.radialGradient(listOf(Pale, Gold.copy(alpha = 0.45f), Color.Transparent), middle, wide * 2.2f), wide * 2.2f, middle, 0.55f * light)
    for (ray in 0 until 12) {
        val turn = (ray / 12f * 2f * PI + time * 0.25f).toFloat()
        val far = wide * if (ray % 2 == 0) 2.5f else 1.9f
        val side = 0.06f
        val path = Path().apply {
            moveTo(middle.x, middle.y)
            lineTo(middle.x + cos(turn - side) * far, middle.y + sin(turn - side) * far)
            lineTo(middle.x + cos(turn + side) * far, middle.y + sin(turn + side) * far)
            close()
        }
        drawPath(path, Brush.radialGradient(listOf(Pale, Color.Transparent), middle, far), 0.45f * light)
    }
    for (one in 0 until 26) {
        val fall = (time * (0.16f + one % 5 * 0.03f) + one * 0.377f) % 1f
        val px = x + (one * 61 % 100 / 50f - 1f) * wide * 1.3f + sin(time * 2f + one) * 5f * dot
        val at = Offset((px / dot).roundToInt() * dot.toFloat(), ((floor + wide * 0.3f) * fall * 1.1f / dot).roundToInt() * dot.toFloat())
        val alpha = light * (1f - fall) * 0.95f
        // One of each three is a feather, and the others a light
        if (one % 3 == 0) {
            drawRect(Color.White, at, Size(4f * dot, dot.toFloat()), alpha)
            drawRect(Color.White, at + Offset(dot.toFloat(), -dot.toFloat()), Size(3f * dot, dot.toFloat()), alpha)
            drawRect(Gold, at + Offset(-dot.toFloat(), dot.toFloat()), Size(2f * dot, dot.toFloat()), alpha)
        } else {
            drawRect(Pale, at - Offset(dot.toFloat(), 0f), Size(3f * dot, dot.toFloat()), alpha)
            drawRect(Pale, at - Offset(0f, dot.toFloat()), Size(dot.toFloat(), 3f * dot), alpha)
        }
    }
}

/** A ring of gold in dots, seen from a side. */
private fun DrawScope.drawHalo(x: Float, y: Float, dot: Int, time: Float) {
    val at = Offset(x, y)
    drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.75f), Color.Transparent), at, 26f * dot), 26f * dot, at)
    val shine = (time * 14f).toInt()
    for (color in listOf(Color(0xFF8A5A10), Gold)) for (step in 0 until 72) {
        val turn = (step / 72f * 2f * PI).toFloat()
        val px = x + (cos(turn) * 15f).roundToInt() * dot
        val py = y + (sin(turn) * 4.4f).roundToInt() * dot + if (color == Gold) 0 else dot
        drawRect(if (color == Gold && (step + shine) % 24 < 5) Color.White else color, Offset(px, py), Size(2f * dot, 2f * dot))
    }
}
