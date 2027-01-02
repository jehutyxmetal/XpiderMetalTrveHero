package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.jehutyx.apps.trvehero.core.career.Element
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val TURN = 2f * PI.toFloat()
private const val GLOW = 100f
private const val BITS = 30
private const val RAYS = 20

/** The middle of the sacred sun: behind the head. */
private const val SUN = -38f

/** What surrounds each one of the band while the fury lasts: an element of nature or the sacred one, made of dots as they are. */
internal object Auras {
    private val chance = Random(8)
    private val first = FloatArray(BITS) { chance.nextFloat() }
    private val second = FloatArray(BITS) { chance.nextFloat() }

    private val Fire = listOf(Color(0xFFFFF3A0), Color(0xFFFFC21A), Color(0xFFFF6A00), Color(0xFFD41818))
    private val Water = listOf(Color(0xFFE2FBFF), Color(0xFF5FD8FF), Color(0xFF1E8CFF), Color(0xFF0B4FD6))
    private val Earth = listOf(Color(0xFF8FD14F), Color(0xFF4E8F2F), Color(0xFFB07A45), Color(0xFF6E4526))
    private val Sacred = listOf(Color(0xFFFFFFFF), Color(0xFFFFF4B8), Color(0xFFFFD84A), Color(0xFFF2A61C))
    private val Air = listOf(Color(0xFFFFFFFF), Color(0xFFD9FFF4), Color(0xFFA6F0E6), Color(0xFFBFD0FF))

    /** From the lightest one to the darkest one. */
    val palettes: Map<Element, List<Color>> = Element.entries.associateWith(::colorsOf)

    private val lights = Element.entries.associateWith { element ->
        val color = colorsOf(element)[2]
        Brush.radialGradient(listOf(color.copy(alpha = 0.6f), color.copy(alpha = 0.25f), Color.Transparent), Offset.Zero, GLOW)
    }

    private fun colorsOf(element: Element) = when (element) {
        Element.FIRE -> Fire
        Element.WATER -> Water
        Element.EARTH -> Earth
        Element.AIR -> Air
        Element.SACRED -> Sacred
    }

    /**
     * Around the origin, which is between the feet.
     *
     * @param half the side of a half dot, in pixels
     * @param isFront only what goes before the body. What goes behind is drawn first, with the light
     * @param strength from 0 to 1, as the fury comes and goes
     */
    fun DrawScope.drawAura(element: Element, half: Int, timeMs: Float, strength: Float, isFront: Boolean) {
        if (strength < 0.02f) return
        val time = timeMs / 1000f
        if (!isFront) withTransform({
            translate(0f, -22f * half)
            scale(half * 44f / GLOW, half * 40f / GLOW, Offset.Zero)
        }) { drawCircle(lights.getValue(element), GLOW, Offset.Zero, alpha = strength) }
        val colors = colorsOf(element)
        when (element) {
            Element.FIRE -> {
                // One flame inside another: red, orange and yellow. Before the body only low ones, for it to be seen
                for (layer in 0..2) for (column in -15..15) {
                    val round = 1f - (column / 16f) * (column / 16f)
                    val lick = 0.72f + 0.18f * sin(column * 0.9f + time * 8f + layer) + 0.1f * sin(column * 1.7f - time * 11f)
                    val tall = (if (isFront) 11f else 66f) * round * lick * (1f - layer * 0.24f)
                    column(column * 2f, 2f, tall, half, colors[3 - layer], strength * if (isFront) 0.9f else 0.8f)
                }
                if (!isFront) for (at in 0 until BITS step 3) {
                    val up = (first[at] + time * (0.5f + 0.4f * second[at])).mod(1f)
                    dot((second[at] * 2f - 1f) * 26f + sin(time * 5f + at) * 2f, -30f - up * 40f, 2f, half, colors[1], strength * (1f - up))
                }
            }
            Element.WATER -> {
                // Two belts that turn, each one with its foam, and the waves at the feet. The high one never goes before the face
                for (belt in 0..1) if (belt == 0 || !isFront) ring(33f - belt * 5f, isFront) { angle ->
                    val wave = sin(angle * 4f + time * if (belt == 0) 7f else -7f)
                    val x = cos(angle) * (33f - belt * 5f)
                    val y = (if (belt == 0) -9f else -36f) + sin(angle + 0.5f) * 6f + wave * 2f
                    dot(x, y + 1f, 2f, half, colors[3], strength * 0.9f, tall = 2f)
                    dot(x, y - 1f, 2f, half, colors[2], strength * 0.9f, tall = 2f)
                    dot(x, y - 3f, 2f, half, if (wave > 0.3f) colors[0] else colors[1], strength, tall = 2f)
                }
                for (column in -17..17) {
                    val tall = (if (isFront) 2f else 12f) + 3f * sin(column * 0.7f + time * 5f) + 2f * sin(column * 1.9f - time * 6f)
                    column(column * 2f, 3f, tall, half, colors[2], strength * 0.85f)
                    dot(column * 2f, 3f - tall, 2f, half, colors[0], strength)
                }
            }
            Element.EARTH -> {
                // Peaks that come out of the ground behind, and stones that float at both sides
                if (!isFront) for (column in -17..17) {
                    val side = if (column < 0) -column else column
                    val peak = (1f - abs(side % 7 - 3) / 4f) * (if (side > 9) 30f else 50f) + 6f
                    val tall = peak * (0.9f + 0.1f * sin(time * 3f + side / 7))
                    column(column * 2f, 3f, tall, half, colors[if (side % 7 < 3) 2 else 3], strength)
                    dot(column * 2f, 3f - tall, 2f, half, colors[0], strength, tall = 4f)
                }
                for (stone in 0 until 7) {
                    if ((stone % 3 == 0) != isFront) continue
                    val x = (if (stone % 2 == 0) -1 else 1) * (27f + 7f * second[stone])
                    val y = -8f - stone * 8f + sin(time * 2.2f + stone * 2f) * 4f
                    dot(x, y, 8f, half, colors[3], strength, tall = 6f)
                    dot(x, y - 1f, 6f, half, colors[2], strength, tall = 6f)
                    dot(x, y - 4f, 6f, half, colors[0], strength, tall = 2f)
                }
            }
            Element.SACRED -> if (!isFront) {
                // A sun behind, as big as the feathers, with long and short rays that turn slowly
                for (ray in 0 until RAYS) {
                    val angle = ray * TURN / RAYS + time * 0.35f
                    val far = (if (ray % 2 == 0) 50f else 40f) + 3f * sin(time * 4f + ray * 2f)
                    var at = 12f
                    while (at < far) {
                        // Each one ends in a point
                        dot(cos(angle) * at, SUN + sin(angle) * at, if (at > far - 8f) 2f else 4f, half, colors[if (at > far - 8f) 0 else 2 + ray % 2], strength)
                        at += 2f
                    }
                }
                for (step in 0 until 90) {
                    val angle = step * TURN / 90
                    dot(cos(angle) * 36f, SUN + sin(angle) * 36f, 2f, half, colors[1], strength)
                }
            } else {
                // Lights that go up, as small crosses, and a ring on the ground
                for (spark in 0 until 8) {
                    val up = (first[spark] + time * (0.25f + 0.2f * second[spark])).mod(1f)
                    val x = (if (spark % 2 == 0) -1 else 1) * (22f + 16f * second[spark])
                    val light = strength * sin(up * PI.toFloat())
                    dot(x, -up * 62f, 6f, half, colors[2], light, tall = 2f)
                    dot(x, -up * 62f, 2f, half, colors[2], light, tall = 6f)
                    dot(x, -up * 62f, 2f, half, colors[0], light)
                }
                for (step in 0 until 60) {
                    val angle = (step + 0.5f) * TURN / 120
                    dot(cos(angle) * 30f, 1f + sin(angle) * 5f, 2f, half, colors[if ((step + (time * 12f).toInt()) % 6 < 3) 0 else 2], strength)
                }
            }
            // A whirlwind, wider the higher it is
            Element.AIR -> for (turn in 0..4) {
                val radius = 16f + turn * 4f
                val y = 1f - turn * 11.5f
                ring(radius, isFront) { angle ->
                    // Each one is open, and its opening turns
                    val part = ((angle + time * (7f - turn * 0.6f) + turn * 1.9f) / TURN).mod(1f)
                    if (part < 0.72f) dot(cos(angle) * radius + sin(time * 3f + turn) * 2f, y + sin(angle) * 4f, 2f, half, colors[turn % 4], strength * (0.25f + part) * if (isFront && turn in 1..3) 0.55f else 1f, tall = if (part > 0.4f) 3f else 2f)
                }
            }
        }
    }

    /** Only its half that is before the body, or the one behind. */
    private inline fun ring(radius: Float, isFront: Boolean, draw: (Float) -> Unit) {
        val steps = (radius * 2.2f).toInt()
        for (step in 0 until steps) draw((step + 0.5f) / steps * TURN / 2 + if (isFront) 0f else TURN / 2)
    }

    /** From [floor] up, two half dots wide. */
    private fun DrawScope.column(x: Float, floor: Float, tall: Float, half: Int, color: Color, alpha: Float) {
        val height = (tall / 2f).roundToInt() * 2
        if (height > 0) drawRect(color, Offset((x - 1f) * half, (floor - height) * half), Size(2f * half, height * half.toFloat()), alpha = alpha.coerceIn(0f, 1f))
    }

    /** In half dots, and always on one of them. */
    private fun DrawScope.dot(x: Float, y: Float, side: Float, half: Int, color: Color, alpha: Float, tall: Float = side) {
        val width = side.roundToInt().coerceAtLeast(1)
        drawRect(color, Offset((x - width / 2f).roundToInt() * half.toFloat(), (y - tall / 2f).roundToInt() * half.toFloat()), Size(width * half.toFloat(), tall.roundToInt().coerceAtLeast(1) * half.toFloat()), alpha = alpha.coerceIn(0f, 1f))
    }
}
