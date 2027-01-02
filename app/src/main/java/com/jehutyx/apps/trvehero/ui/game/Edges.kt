package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.jehutyx.apps.trvehero.core.career.Element
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** An element that what somebody plays is full of. @property timeMs for it to move */
internal class Edge(val element: Element, val timeMs: Float)

/** What is seen on an instrument that is also an element: its outline shines, and the element comes out of it. */
internal object Edges {
    private const val TURN = 2f * PI.toFloat()
    private const val BITS = 22
    private val chance = Random(17)
    private val first = FloatArray(BITS) { chance.nextFloat() }
    private val second = FloatArray(BITS) { chance.nextFloat() }

    private val colors = Auras.palettes
    private val outlines = colors.mapValues { (_, all) -> all.map { ColorFilter.tint(it, BlendMode.SrcIn) } }

    /** Over its own colors, for it to be the same one. */
    private val washes = colors.mapValues { (_, all) -> ColorFilter.tint(all[2].copy(alpha = 0.38f), BlendMode.SrcAtop) }

    fun washOf(edge: Edge): ColorFilter = washes.getValue(edge.element)

    /** Its shape, bigger and in two colors, drawn before it. @param draw it moved by this, with this filter */
    fun DrawScope.drawOutline(edge: Edge, middle: Offset, wide: Float, tall: Float, dot: Int, draw: (Int, Int, ColorFilter) -> Unit) {
        val time = edge.timeMs / 1000f
        val light = colors.getValue(edge.element)[2]
        val radius = maxOf(wide, tall) * (0.62f + 0.05f * sin(time * 5f))
        drawCircle(Brush.radialGradient(listOf(light.copy(alpha = 0.55f), light.copy(alpha = 0.18f), Color.Transparent), middle, radius), radius, middle)
        val all = outlines.getValue(edge.element)
        // The outer one comes and goes
        val outer = if ((time * 5f).toInt() % 2 == 0) 2 else 3
        for (way in 0 until 8) draw((cos(way * TURN / 8) * outer * dot).roundToInt(), (sin(way * TURN / 8) * outer * dot).roundToInt(), all[if (way % 2 == 0) 2 else 3])
        for (way in 0 until 4) draw(Nearest[way].first * dot, Nearest[way].second * dot, all[if (edge.element == Element.EARTH) 0 else 1])
    }

    /** What comes out of it, drawn after it. */
    fun DrawScope.drawBits(edge: Edge, middle: Offset, wide: Float, tall: Float, dot: Int) {
        val time = edge.timeMs / 1000f
        val all = colors.getValue(edge.element)
        for (at in 0 until BITS) {
            val part = (first[at] + time * (0.5f + 0.5f * second[at])).mod(1f)
            val across = (second[at] - 0.5f) * wide
            val fade = if (part > 0.75f) (1f - part) * 4f else 1f
            when (edge.element) {
                // Flames that go up and get colder
                Element.FIRE -> square(middle + Offset(across * (1f - part * 0.4f) + sin(time * 7f + at) * dot, tall * (0.35f - 0.95f * part)), dot * if (part < 0.45f) 3 else 2, dot * if (part < 0.45f) 4 else 2, dot, all[(part * 4).toInt().coerceAtMost(3)], fade)
                // Drops that fall faster and faster
                Element.WATER -> {
                    val place = middle + Offset(across, tall * (-0.25f + 0.95f * part * part))
                    square(place, dot * 2, dot * 3, dot, all[1 + at % 2], fade)
                    square(place - Offset(0f, dot * 2f), dot, dot, dot, all[0], fade)
                }
                // Stones that go round it, with a bit of grass
                Element.EARTH -> if (at % 2 == 0) {
                    val angle = first[at] * TURN + time * 2.4f
                    val place = middle + Offset(cos(angle) * wide * 0.56f, sin(angle) * tall * 0.36f + (second[at] - 0.5f) * tall * 0.3f)
                    square(place, dot * 4, dot * 3, dot, all[3], 1f)
                    square(place, dot * 3, dot * 2, dot, all[2], 1f)
                    square(place - Offset(0f, dot * 2f), dot * 3, dot, dot, all[0], 1f)
                }
                // Lines that turn around it
                Element.AIR -> for (tail in 0..3) {
                    val angle = first[at] * TURN + time * 6f - tail * 0.16f
                    square(middle + Offset(cos(angle) * wide * (0.35f + 0.25f * second[at]), (second[at] - 0.5f) * tall * 0.9f + sin(angle) * tall * 0.12f), dot * 2, dot, dot, all[tail % 3], 1f - tail * 0.22f)
                }
                // Crosses of light that open and close
                Element.SACRED -> if (at % 2 == 0) {
                    val place = middle + Offset(across * 1.1f, (first[at] - 0.5f) * tall - part * tall * 0.25f)
                    val open = sin(part * PI.toFloat())
                    val long = 1 + (open * 3).roundToInt() * 2
                    square(place, dot * long, dot, dot, all[2], open)
                    square(place, dot, dot * long, dot, all[2], open)
                    square(place, dot, dot, dot, all[0], 1f)
                }
            }
        }
    }

    private fun DrawScope.square(at: Offset, wide: Int, tall: Int, dot: Int, color: Color, alpha: Float) =
        drawRect(color, Offset(((at.x - wide / 2f) / dot).roundToInt() * dot.toFloat(), ((at.y - tall / 2f) / dot).roundToInt() * dot.toFloat()), Size(wide.toFloat(), tall.toFloat()), alpha = alpha.coerceIn(0f, 1f))

    private val Nearest = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
}
