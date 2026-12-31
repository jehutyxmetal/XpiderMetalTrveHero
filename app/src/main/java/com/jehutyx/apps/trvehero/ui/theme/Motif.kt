package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The figures that tell a lane from the others, from the left. They are told by their edge alone when they are far away. */
enum class Motif {
    FLOWER, SNAKE, ARROW, CORN, STAR;

    /** In the middle of a square of [side], around 0. */
    fun path(side: Float): Path {
        val half = side / 2
        return when (this) {
            FLOWER -> polar(half, 72) { 0.76f + 0.24f * cos(6f * it) }
            STAR -> polar(half * 1.08f, 16, start = -PI.toFloat() / 2) { step -> if ((step / (PI.toFloat() / 8)).roundToInt() % 2 == 0) 1f else 0.45f }
            ARROW -> Path().apply {
                val right = listOf(0f to 1f, 0.8f to 0.16f, 0.32f to 0.24f, 0.32f to -0.14f, 0.8f to -0.4f, 0.8f to -1f, 0f to -0.62f)
                right.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x * half, y * half) else lineTo(x * half, y * half) }
                right.reversed().forEach { (x, y) -> lineTo(-x * half, y * half) }
                close()
            }
            SNAKE -> {
                // Thin at its tail, and with a head at the other end
                fun thick(part: Float) = half * (0.12f + 0.24f * minOf(1f, part * 2.5f))
                fun middle(part: Float) = Offset((part * 2f - 1f) * half * 0.86f, half * 0.44f * sin(part * SNAKE_BENDS))
                val body = Path()
                val steps = 36
                for (step in 0..steps) middle(step / steps.toFloat()).let { if (step == 0) body.moveTo(it.x, it.y - thick(0f)) else body.lineTo(it.x, it.y - thick(step / steps.toFloat())) }
                for (step in steps downTo 0) middle(step / steps.toFloat()).let { body.lineTo(it.x, it.y + thick(step / steps.toFloat())) }
                body.close()
                val head = Path().apply { addOval(Rect(middle(1f) - Offset(half * 0.3f, half * 0.36f), Size(half * 0.62f, half * 0.72f))) }
                Path.combine(PathOperation.Union, body, head)
            }
            CORN -> {
                val cob = Path().apply { addOval(Rect(-half * 0.44f, -half, half * 0.44f, half * 0.78f)) }
                val leaves = Path().apply {
                    for (way in intArrayOf(-1, 1)) {
                        moveTo(0f, half)
                        quadraticTo(way * half * 0.95f, half * 0.8f, way * half * 0.98f, -half * 0.3f)
                        quadraticTo(way * half * 0.5f, half * 0.05f, 0f, half * 0.55f)
                        close()
                    }
                }
                Path.combine(PathOperation.Union, cob, leaves)
            }
        }
    }

    companion object {
        fun of(lane: Int): Motif = entries[lane % entries.size]
    }
}

/** It ends with the head down, looking at who plays. */
private const val SNAKE_BENDS = 2.5f * PI.toFloat()

/** @param reach from 0 to 1, for an angle that begins in 0 */
private fun polar(radius: Float, steps: Int, start: Float = 0f, reach: (Float) -> Float) = Path().apply {
    for (step in 0 until steps) {
        val turn = step * 2f * PI.toFloat() / steps
        val far = radius * reach(turn)
        val at = Offset(cos(start + turn) * far, sin(start + turn) * far)
        if (step == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
    }
    close()
}

/** What is inside a figure, over it: the middle of a flower, the eye of a snake... */
fun DrawScope.drawMotifDetail(motif: Motif, center: Offset, side: Float, color: Color) {
    val half = side / 2
    when (motif) {
        Motif.FLOWER -> drawCircle(color, half * 0.24f, center)
        Motif.STAR -> drawCircle(color, half * 0.2f, center)
        Motif.SNAKE -> drawCircle(color, half * 0.11f, center + Offset(half * 0.92f, half * 0.34f))
        Motif.ARROW -> drawLine(color, center + Offset(0f, -half * 0.35f), center + Offset(0f, half * 0.5f), half * 0.12f, StrokeCap.Round)
        Motif.CORN -> for (row in 0..3) for (way in intArrayOf(-1, 1)) drawCircle(color, half * 0.1f, center + Offset(way * half * 0.17f, half * (-0.62f + 0.34f * row)))
    }
}
