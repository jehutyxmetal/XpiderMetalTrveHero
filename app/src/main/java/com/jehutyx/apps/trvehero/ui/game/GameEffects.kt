package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.theme.Signal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** With fewer notes in a row it would come and go all the time. */
internal const val SHOWN_COMBO = 5

private const val HOTTEST_COMBO = 60f

/** Goes from 0 to 1 again and again. Read it only while drawing. */
@Composable
private fun rememberBeat(lastsMs: Int): State<Float> = rememberInfiniteTransition(label = "beat")
    .animateFloat(0f, 1f, infiniteRepeatable(tween(lastsMs, easing = LinearEasing), RepeatMode.Restart), label = "beat")

/** The notes in a row, over a fire made of dots. The more there are, the higher it burns. */
@Composable
internal fun ComboFire(combo: Int, modifier: Modifier = Modifier) {
    val heat = (combo / HOTTEST_COMBO).coerceAtMost(1f)
    val beat = rememberBeat(1_200)
    val pop = remember { Animatable(1f) }
    LaunchedEffect(combo) {
        pop.snapTo(1.12f)
        pop.animateTo(1f, tween(160))
    }
    Column(
        // The score says it too, and this changes with every note
        modifier.clearAndSetSemantics {}.drawBehind { drawFire(beat.value, heat) }.padding(horizontal = 20.dp, vertical = 4.dp).graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(combo.withThousands(), color = Color.White, style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, lineHeight = 48.sp), softWrap = false)
        Text(stringResource(R.string.game_combo_word).uppercase(), color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

/** Columns of dots that go up and down like those of an equalizer, on both sides of the number and under it. */
private fun DrawScope.drawFire(beat: Float, heat: Float) {
    val every = 7.dp.toPx()
    val columns = (size.width / every).toInt()
    val rows = (size.height / every).toInt()
    val turn = beat * 2f * PI.toFloat()
    for (column in 0..columns) {
        // Whole turns, to end where it begins
        val sway = 0.5f + 0.25f * sin(turn * 3f + column * 1.7f) + 0.25f * sin(turn * 5f + column * 0.9f)
        // Lower in the middle, where the number is read
        val side = abs(column / columns.toFloat() - 0.5f) * 2f
        val lit = rows * (0.12f + 0.75f * heat) * sway * (0.35f + 0.65f * side)
        for (row in 0..rows) {
            if (row > lit) break
            drawCircle(Signal, 2.dp.toPx(), Offset(column * every, size.height - row * every), alpha = 1f - 0.75f * row / (lit + 1f))
        }
    }
}

/** The crowd, when a song is left before its end. A touch skips it. */
@Composable
internal fun Boo(onSkip: () -> Unit) {
    val beat = rememberBeat(900)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)).clickable(onClick = onSkip), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.game_boo).uppercase(), color = Signal, style = MaterialTheme.typography.displayLarge, softWrap = false,
                modifier = Modifier.graphicsLayer {
                    val turn = beat.value * 2f * PI.toFloat()
                    translationX = sin(turn * 9f) * 7.dp.toPx()
                    rotationZ = sin(turn * 3f) * 4f
                }
            )
            Text(stringResource(R.string.game_boo_skip), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** A checkered flag goes by and leaves confetti. Nothing once it is over. */
@Composable
internal fun FinishParty(finishedAtNs: Long, modifier: Modifier = Modifier) {
    var now by remember(finishedAtNs) { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(finishedAtNs) { while (now - finishedAtNs < PARTY_NS) withFrameNanos { now = System.nanoTime() } }
    Canvas(modifier) {
        val seconds = (now - finishedAtNs) / 1e9f
        if (seconds > PARTY_NS / 1e9f) return@Canvas
        drawConfetti(seconds)
        drawFlag(seconds)
    }
}

private fun DrawScope.drawFlag(seconds: Float) {
    val gone = seconds / 1.3f
    if (gone > 1f) return
    val side = size.width / 10f
    val top = -side * 4f + (size.height + side * 4f) * gone * gone
    for (row in 0 until 4) for (column in 0 until 10) {
        val wave = sin(column * 0.8f + seconds * 9f) * side * 0.3f
        drawRect(if ((row + column) % 2 == 0) Color.White else Color.Black, Offset(column * side, top + row * side + wave), Size(side + 1f, side + 1f))
    }
}

private val Paper = listOf(Color.White, Color(0xFF999999), Color(0xFF666666))
private val Confetti = Random(3).let { chance -> List(90) { FloatArray(5) { chance.nextFloat() } } }

private fun DrawScope.drawConfetti(seconds: Float) {
    Confetti.forEachIndexed { index, (place, start, speed, sway, turn) ->
        val time = seconds - 0.3f - start * 1.1f
        if (time <= 0f) return@forEachIndexed
        val y = size.height * time * (0.34f + 0.3f * speed) - 20.dp.toPx()
        if (y > size.height) return@forEachIndexed
        val center = Offset(size.width * place + sin(time * (2f + 2f * sway) + turn * 6f) * 22.dp.toPx(), y)
        val left = ((PARTY_NS / 1e9f - seconds) / 0.6f).coerceIn(0f, 1f)
        // Seen from its edge as it turns
        val width = 9.dp.toPx() * (0.25f + 0.75f * abs(sin(time * 5f + turn * 6f)))
        rotate(turn * 360f + time * 140f * (sway - 0.5f), center) {
            drawRect(if (index % 6 == 0) Signal else Paper[index % Paper.size], center - Offset(width / 2, 6.dp.toPx()), Size(width, 12.dp.toPx()), alpha = left)
        }
    }
}

private const val PARTY_NS = 4_500_000_000L
