package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import kotlin.math.abs
import kotlin.math.roundToInt

/** A glove with a wristband of studs, which points to the right. */
private val Hand = listOf(
    "....kkkk........",
    "..kkWWWWkkkkkkk.",
    ".rkWWWWWWWWWWWWk",
    "rykWWWWWWWWWWgk.",
    "rrkWWWWWkkkkkk..",
    "rykWWWWWWWk.....",
    "rrkWgWWWkk......",
    "rykWWWWWWk......",
    "rrkWgWWkk.......",
    ".rkgWWWWk.......",
    "...kkkkk........"
)
private val colors = mapOf('k' to Color(0xFF14101E), 'W' to Color(0xFFFDFBF2), 'g' to Color(0xFFB9B4C8), 'r' to Color(0xFFB3162E), 'y' to Color(0xFFFFD84A))

/** It points to who has the turn, from its side, and comes and goes. */
@Composable
internal fun TurnHand(isBoss: Boolean, bandDot: () -> Int, modifier: Modifier) {
    val sway = if (LocalMoves.current) rememberInfiniteTransition(label = "hand").animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing)), label = "sway") else null
    Canvas(modifier) {
        val body = if (isBoss) bossDot(size) else bandDot()
        val dot = (size.height / 64f).roundToInt().coerceIn(3, 6)
        // The finger ends where the body begins
        val step = ((1f - abs(1f - 2f * (sway?.value ?: 0f))) * 3f).roundToInt()
        val x = (size.width / 2 - body * (if (isBoss) 34 else 17) - (16 + step) * dot).roundToInt().toFloat()
        val y = (size.height - body * (if (isBoss) 54 else 30) - 5 * dot).roundToInt().toFloat()
        for ((row, line) in Hand.withIndex()) for ((column, what) in line.withIndex()) colors[what]?.let { drawRect(it, Offset(x + column * dot, y + row * dot), Size(dot.toFloat(), dot.toFloat())) }
    }
}
