package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.PI
import kotlin.math.abs

/** A ring of beads that closes on each one that will be hit. When it is on the other ring, it is the moment. */
@Composable
internal fun BeatRings(run: BattleRun, spots: Map<Int, Offset>, modifier: Modifier) {
    val aim = run.aim ?: return
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val now = run.nowMs
        val next = aim.nextMs(now) ?: return@Canvas
        val left = next - now
        if (left > SEEN_MS) return@Canvas
        val color = if (aim.who < Battle.BAND) Neon.Solar else Neon.Crimson
        val isNow = abs(left) <= Timing.PERFECT_MS
        val still = 24.dp.toPx()
        val coming = still * (1f + 2f * (left / SEEN_MS).coerceAtLeast(0f))
        // As many as fit, for the last one not to be over the first
        val beads = PathEffect.dashPathEffect(floatArrayOf(0f, (2 * PI.toFloat() * coming) / BEADS))
        for (id in aim.targets) {
            val middle = (spots[id] ?: continue) - corner - Offset(0f, (if (id < Battle.BAND) 30.dp else 52.dp).toPx())
            drawCircle(Neon.Obsidian, still, middle, 0.35f)
            drawCircle(if (isNow) Neon.Green else Neon.Text, still, middle, style = Stroke((if (isNow) 5.dp else 2.5.dp).toPx()))
            drawCircle(if (isNow) Neon.Green else color, coming, middle, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, pathEffect = beads))
        }
    }
}

private const val SEEN_MS = 1_000f
private const val BEADS = 28
