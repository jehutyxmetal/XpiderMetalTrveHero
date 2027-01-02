package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** How long the curtain takes to close, and to open. */
internal const val CLOSES_MS = 620
internal const val OPENS_MS = 560

private val Beads = listOf(Neon.Peyote, Neon.Solar, Neon.Turquoise, Neon.Marigold, Neon.Green)

/** Diamonds that grow from the middle until they hide all. @param cover from 0, when nothing is hidden, to 1 @param flashes whether there is a light first, as when a fight begins */
@Composable
internal fun Curtain(cover: () -> Float, modifier: Modifier = Modifier, flashes: () -> Boolean = { false }) = Canvas(modifier) {
    val now = cover()
    if (now <= 0f) return@Canvas
    // Two lights, and then it closes
    val light = if (flashes() && now < FLASH) 1f - (now / FLASH * 2f % 1f) else 0f
    if (light > 0f) drawRect(Color.White, alpha = light * 0.7f)
    val closed = if (flashes()) ((now - FLASH / 2) / (1f - FLASH / 2)).coerceAtLeast(0f) else now
    val step = size.minDimension / 7f
    val middle = Offset(size.width / 2, size.height / 2)
    val farthest = hypot(middle.x, middle.y)
    for (row in -1..(size.height / step * 2).toInt() + 2) for (column in -1..(size.width / step).toInt() + 1) {
        val at = Offset((column + if (row % 2 == 0) 0f else 0.5f) * step, row * step / 2)
        // Those of the middle are the first ones
        val own = ((closed * 1.7f - (at - middle).getDistance() / farthest * 0.7f)).coerceIn(0f, 1f)
        if (own <= 0f) continue
        // All of them together leave no hole
        val reach = own * step * 0.54f
        if (own < 1f) drawDiamond(at, reach + 3.dp.toPx(), Beads[Math.floorMod(row + column * 2, Beads.size)])
        drawDiamond(at, reach, Neon.Obsidian)
    }
    if (closed >= 1f) drawRect(Neon.Obsidian)
}

private fun DrawScope.drawDiamond(at: Offset, reach: Float, color: Color) = drawPath(Path().apply {
    moveTo(at.x, at.y - reach)
    lineTo(at.x + reach, at.y)
    lineTo(at.x, at.y + reach)
    lineTo(at.x - reach, at.y)
    close()
}, color)

/** Beads that rain over who won. */
@Composable
internal fun Confetti(modifier: Modifier) {
    if (!LocalMoves.current) return
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { now = it - start }
    }
    val beads = remember { Random(5).let { chance -> List(54) { Bead(chance.nextFloat(), chance.nextFloat(), 0.6f + chance.nextFloat() * 0.8f, Beads.random(chance)) } } }
    Canvas(modifier) {
        val dot = 3.dp.toPx().roundToInt().toFloat()
        for (bead in beads) {
            val way = now / 2_600f * bead.speed - bead.late * 0.8f
            if (way < 0f) continue
            val at = Offset(bead.x * size.width + sin(way * 9f + bead.late * 7f) * 5 * dot, way % 1.1f * size.height)
            drawRect(bead.color, at, Size(dot * 2, dot * if ((way * 24).toInt() % 2 == 0) 2f else 1f))
        }
    }
}

private class Bead(val x: Float, val late: Float, val speed: Float, val color: Color)

private const val FLASH = 0.35f
