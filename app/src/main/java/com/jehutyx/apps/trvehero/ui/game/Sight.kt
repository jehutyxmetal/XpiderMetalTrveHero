package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.ui.components.Beads
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What somebody hung over the stage for the party, or lit behind it. */
internal enum class Dress { NONE, PAPERS, BULBS, PENNANTS, LANTERNS, SEARCHLIGHTS }

/**
 * How a place is seen one time: the same picture never looks twice the same.
 *
 * @property isMirrored from the other side. Only where nothing is written
 * @property near how much bigger than usual
 * @property aside what else is in the middle, as a part of the picture
 */
internal data class Sight(val atmosphere: Atmosphere, val isMirrored: Boolean, val near: Float, val aside: Float, val dress: Dress) {
    companion object {
        /** @param seed the same one is always the same sight */
        fun of(gig: Gig, seed: Int): Sight {
            val chance = Random(seed * 31 + gig.order)
            return Sight(
                Atmosphere.of(gig, chance.nextInt(Atmosphere.TIMES)),
                isMirrored = Backdrop.of(gig.venue)?.isWritten == false && chance.nextBoolean(),
                near = 1f + 0.05f * chance.nextInt(4), aside = 0.04f * (chance.nextInt(3) - 1), dress = Dress.entries.random(chance)
            )
        }
    }
}

/** Which sight a concert has: another one each time that it goes somewhere else, which is after it was played. */
internal fun Band.sightOf(gig: Gig): Int = stops[gig]?.hashCode() ?: id

/**
 * Draws what was hung. It makes nothing while drawing.
 *
 * @param area the sky over the stage
 */
internal class Hung(private val dress: Dress, private val area: Rect) {
    private val piece = minOf(area.width / 14f, area.height / 6f)
    private val path = Path()
    private val light = Brush.radialGradient(listOf(Color(0xA0FFE0A0), Color.Transparent), Offset.Zero, GLOW)
    private val beam = Brush.verticalGradient(listOf(Color.Transparent, Color(0x66BFD8FF)), area.top, area.bottom)

    fun DrawScope.drawHung(timeMs: Float, pulse: Float, isCalm: Boolean) {
        val time = if (isCalm) 0f else timeMs
        when (dress) {
            Dress.NONE -> Unit
            Dress.SEARCHLIGHTS -> for (one in 0 until 4) {
                val from = Offset(area.left + area.width * (0.08f + 0.28f * one), area.bottom)
                val angle = (if (one % 2 == 0) 0.35f else -0.35f) + 0.4f * sin(time / 2_600f + one * 1.7f)
                val far = area.height * 1.3f
                val end = from + Offset(sin(angle) * far, -cos(angle) * far)
                path.reset()
                path.moveTo(from.x - piece * 0.15f, from.y)
                path.lineTo(from.x + piece * 0.15f, from.y)
                path.lineTo(end.x + piece * 1.1f, end.y)
                path.lineTo(end.x - piece * 1.1f, end.y)
                path.close()
                drawPath(path, beam, alpha = 0.55f + 0.25f * pulse)
            }
            else -> for (row in 0 until 2) {
                // One goes down to the left and the other one to the right
                val high = area.top + area.height * (0.14f + 0.26f * row)
                val lean = area.height * if (row == 0) 0.10f else -0.10f
                val count = (area.width / (piece * if (dress == Dress.LANTERNS) 2.2f else 1.25f)).toInt().coerceAtLeast(1)
                fun at(part: Float) = Offset(area.left + area.width * part, high + lean * (part - 0.5f) + area.height * 0.34f * part * (1f - part))
                for (one in 0 until count) drawLine(Neon.Obsidian, at(one / count.toFloat()), at((one + 1f) / count), piece * 0.07f)
                for (one in 0 until count) {
                    val knot = at((one + 0.5f) / count)
                    val sway = if (isCalm) 0f else sin(time / 700f + one * 0.9f + row) * piece * 0.12f
                    hang(knot, sway, Beads[(one + row * 3) % Beads.size], isLit = (one + (time / 560f).toInt()) % 2 == 0, pulse)
                }
            }
        }
    }

    private fun DrawScope.hang(knot: Offset, sway: Float, color: Color, isLit: Boolean, pulse: Float) {
        val half = piece * 0.5f
        when (dress) {
            Dress.PAPERS -> {
                val low = knot.y + piece * 1.05f
                path.reset()
                path.moveTo(knot.x - half, knot.y)
                path.lineTo(knot.x + half, knot.y)
                path.lineTo(knot.x + half + sway, low)
                // Its edge is cut in points
                for (point in 1..4) path.lineTo(knot.x + half + sway - piece * point / 4f, if (point % 2 == 1) low - piece * 0.16f else low)
                path.close()
                drawPath(path, color, alpha = 0.92f)
                // And it has holes
                for (x in -1..1) drawCircle(Neon.Obsidian, piece * 0.09f, Offset(knot.x + x * piece * 0.27f + sway * 0.3f, knot.y + piece * 0.3f), alpha = 0.7f)
                drawCircle(Neon.Obsidian, piece * 0.17f, Offset(knot.x + sway * 0.6f, knot.y + piece * 0.62f), alpha = 0.7f)
            }
            Dress.PENNANTS -> {
                path.reset()
                path.moveTo(knot.x - half, knot.y)
                path.lineTo(knot.x + half, knot.y)
                path.lineTo(knot.x + sway, knot.y + piece * 1.1f)
                path.close()
                drawPath(path, color, alpha = 0.92f)
            }
            Dress.BULBS -> {
                val middle = knot + Offset(sway * 0.4f, piece * 0.3f)
                glow(middle, piece * 0.95f, if (isLit) 0.7f + 0.3f * pulse else 0.35f)
                drawCircle(if (isLit) Color(0xFFFFF0C0) else Color(0xFFE0A850), piece * 0.17f, middle)
            }
            Dress.LANTERNS -> {
                val middle = knot + Offset(sway, piece * 0.75f)
                drawLine(Neon.Obsidian, knot, middle, piece * 0.06f)
                glow(middle, piece * 1.3f, 0.55f + 0.35f * pulse)
                drawCircle(color, piece * 0.5f, middle)
                drawCircle(Color.White, piece * 0.26f, middle, alpha = 0.45f)
                drawRect(Neon.Obsidian, Offset(middle.x - piece * 0.18f, middle.y - piece * 0.56f), Size(piece * 0.36f, piece * 0.12f))
                drawRect(Neon.Obsidian, Offset(middle.x - piece * 0.18f, middle.y + piece * 0.44f), Size(piece * 0.36f, piece * 0.12f))
            }
            else -> Unit
        }
    }

    private fun DrawScope.glow(at: Offset, radius: Float, alpha: Float) {
        drawContext.canvas.save()
        drawContext.transform.translate(at.x, at.y)
        drawContext.transform.scale(radius / GLOW, radius / GLOW, Offset.Zero)
        drawCircle(light, GLOW, Offset.Zero, alpha = alpha)
        drawContext.canvas.restore()
    }

    private companion object {
        const val GLOW = 100f
    }
}
