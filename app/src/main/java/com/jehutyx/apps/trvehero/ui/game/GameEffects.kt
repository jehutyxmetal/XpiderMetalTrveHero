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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.theme.LocalArt
import com.jehutyx.apps.trvehero.ui.theme.Signal
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import com.jehutyx.apps.trvehero.ui.theme.signal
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
    val isYarn = LocalArt.current == ArtStyle.HUICHOL
    val path = remember { Path() }
    LaunchedEffect(combo) {
        pop.snapTo(1.12f)
        pop.animateTo(1f, tween(160))
    }
    Column(
        // The score says it too, and this changes with every note
        modifier.clearAndSetSemantics {}.drawBehind { if (isYarn) drawYarnFire(path, beat.value, heat) else drawFire(beat.value, heat) }.padding(horizontal = 20.dp, vertical = 4.dp).graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        InkedText(combo.withThousands(), MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, lineHeight = 48.sp), isYarn)
        InkedText(stringResource(R.string.game_combo_word).uppercase(), MaterialTheme.typography.labelMedium, isYarn)
    }
}

/** White, and with an edge of ink where what is behind has light colors. */
@Composable
internal fun InkedText(text: String, style: TextStyle, isInked: Boolean, color: Color = Color.White) = Box {
    if (isInked) {
        val edge = with(LocalDensity.current) { 5.dp.toPx() }
        Text(text, Modifier.clearAndSetSemantics {}, Yarns.Ink, style = style.copy(drawStyle = Stroke(edge, join = StrokeJoin.Round)), softWrap = false, maxLines = 1)
    }
    Text(text, color = color, style = style, softWrap = false, maxLines = 1)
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

/** Flames of yarn, one color inside another. Lower in the middle too. */
private fun DrawScope.drawYarnFire(path: Path, beat: Float, heat: Float) {
    val turn = beat * 2f * PI.toFloat()
    val each = size.width / FLAMES
    // Behind the number, or it would not be read over the light colors
    for ((part, color) in FlameYarns) for (flame in 0 until FLAMES) {
        val sway = 0.8f + 0.12f * sin(turn * 3f + flame * 1.7f) + 0.08f * sin(turn * 5f + flame * 0.9f)
        val side = abs((flame + 0.5f) / FLAMES - 0.5f) * 2f
        val tall = size.height * (0.25f + 0.75f * heat) * sway * (0.3f + 0.7f * side) * part
        val half = each * 0.78f * part
        val middle = each * (flame + 0.5f)
        val tip = middle + each * 0.35f * sin(turn * 2f + flame * 2.3f)
        path.reset()
        path.moveTo(middle - half * 0.6f, size.height)
        path.cubicTo(middle - half * 1.3f, size.height - tall * 0.5f, middle - half * 0.1f, size.height - tall * 0.6f, tip, size.height - tall)
        path.cubicTo(middle + half * 0.3f, size.height - tall * 0.6f, middle + half * 1.3f, size.height - tall * 0.4f, middle + half * 0.6f, size.height)
        path.close()
        drawPath(path, color)
    }
}

/** How big each one is, and its color, from the outside. */
private val FlameYarns = listOf(1f to Yarns.Pink.deep, 0.86f to Yarns.Pink.base, 0.62f to Yarns.Orange.base, 0.36f to Yarns.Yellow.base)
private const val FLAMES = 11

/** The crowd, when a song is left before its end. A touch skips it. */
@Composable
internal fun Boo(onSkip: () -> Unit) {
    val beat = rememberBeat(900)
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)).clickable(onClick = onSkip), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.game_boo).uppercase(), color = signal(), style = MaterialTheme.typography.displayLarge, softWrap = false,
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

/** The axolotl celebrates under the confetti. Nothing once it is over. */
@Composable
internal fun FinishParty(finishedAtNs: Long, isCalm: Boolean, modifier: Modifier = Modifier) {
    val axolotl = picture(R.drawable.axolotl)
    val path = remember { Path() }
    val isYarn = LocalArt.current == ArtStyle.HUICHOL
    var now by remember(finishedAtNs) { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(finishedAtNs) { while (now - finishedAtNs < PARTY_NS) withFrameNanos { now = System.nanoTime() } }
    Canvas(modifier) {
        val seconds = (now - finishedAtNs) / 1e9f
        if (seconds > PARTY_NS / 1e9f) return@Canvas
        drawConfetti(path, seconds, isYarn)
        drawAxolotl(axolotl, path, seconds, isCalm, isYarn)
    }
}

/** It comes in jumping, jumps where it is with a turn in the air, and goes away at the other side. */
private fun DrawScope.drawAxolotl(image: ImageBitmap, path: Path, seconds: Float, isCalm: Boolean, isYarn: Boolean) {
    val isWide = size.width > size.height
    val wide = if (isWide) size.height * 0.6f else size.width * 0.62f
    val tall = wide * image.height / image.width
    val lasts = PARTY_NS / 1e9f
    val place = when {
        isCalm -> 0.5f
        seconds < AXOLOTL_COMES -> -0.4f + 0.9f * seconds / AXOLOTL_COMES
        seconds > lasts - AXOLOTL_COMES -> 0.5f + 0.9f * (seconds - lasts + AXOLOTL_COMES) / AXOLOTL_COMES
        else -> 0.5f
    }
    val hop = (seconds / HOP_SECONDS) % 1f
    val number = (seconds / HOP_SECONDS).toInt()
    val isTurning = number == TURNING_HOP
    val height = if (isCalm) 0f else 4f * hop * (1f - hop)
    // It crouches when it lands
    val squash = if (isCalm) 1f else 0.86f + 0.14f * (height * 4f).coerceAtMost(1f)
    val feet = Offset(size.width * place, size.height * 0.95f - height * tall * if (isTurning) 1f else 0.42f)
    val turn = if (isCalm) 0f else if (isTurning) 360f * hop else (if (number % 2 == 0) -9f else 9f) * height
    withTransform({
        translate(feet.x - wide / 2, feet.y - tall)
        rotate(turn, Offset(wide / 2, tall / 2))
        scale(2f - squash, squash, Offset(wide / 2, tall))
    }) {
        // Its party hat goes behind its head
        val base = Offset(wide * 0.35f, tall * 0.27f)
        val half = wide * 0.085f
        val top = Offset(base.x - wide * 0.03f, base.y - wide * 0.27f)
        path.reset()
        path.moveTo(base.x - half, base.y)
        path.lineTo(top.x, top.y)
        path.lineTo(base.x + half, base.y)
        path.close()
        drawPath(path, if (isYarn) Yarns.Pink.base else Signal)
        for (stripe in 1..2) {
            val part = stripe / 3f
            val middle = base + (top - base) * part
            drawLine(if (isYarn) Yarns.Yellow.base else Color.White, middle - Offset(half * (1f - part), 0f), middle + Offset(half * (1f - part), 0f), wide * 0.022f)
        }
        drawPath(path, Color.Black, style = Stroke(wide * 0.014f, join = StrokeJoin.Round))
        drawCircle(Color.Black, wide * 0.034f, top)
        drawCircle(Color.White, wide * 0.024f, top)
        drawImage(image, dstSize = IntSize(wide.toInt(), tall.toInt()), filterQuality = FilterQuality.Medium)
    }
}

private val Paper = listOf(Color.White, Color(0xFF999999), Color(0xFF666666))
private val Confetti = Random(3).let { chance -> List(90) { FloatArray(5) { chance.nextFloat() } } }

private fun DrawScope.drawConfetti(path: Path, seconds: Float, isYarn: Boolean) {
    Confetti.forEachIndexed { index, (place, start, speed, sway, turn) ->
        val time = seconds - 0.3f - start * 1.1f
        if (time <= 0f) return@forEachIndexed
        val y = size.height * time * (0.34f + 0.3f * speed) - 20.dp.toPx()
        if (y > size.height) return@forEachIndexed
        val center = Offset(size.width * place + sin(time * (2f + 2f * sway) + turn * 6f) * 22.dp.toPx(), y)
        val left = ((PARTY_NS / 1e9f - seconds) / 0.6f).coerceIn(0f, 1f)
        if (isYarn) {
            // Petals, which turn as they fall
            val yarn = Yarns.party[index % Yarns.party.size]
            val long = 9.dp.toPx() * (0.7f + 0.5f * speed)
            val angle = turn * 6f + time * 3f * (sway - 0.5f)
            path.petal(center, long, angle)
            drawPath(path, yarn.base, alpha = left)
            path.petal(center, long * 0.5f, angle)
            drawPath(path, yarn.light, alpha = left)
            return@forEachIndexed
        }
        // Seen from its edge as it turns
        val width = 9.dp.toPx() * (0.25f + 0.75f * abs(sin(time * 5f + turn * 6f)))
        rotate(turn * 360f + time * 140f * (sway - 0.5f), center) {
            drawRect(if (index % 6 == 0) Signal else Paper[index % Paper.size], center - Offset(width / 2, 6.dp.toPx()), Size(width, 12.dp.toPx()), alpha = left)
        }
    }
}

private const val PARTY_NS = 4_500_000_000L
private const val HOP_SECONDS = 0.5f

/** Which of its jumps has a whole turn. */
private const val TURNING_HOP = 4
private const val AXOLOTL_COMES = 0.75f
