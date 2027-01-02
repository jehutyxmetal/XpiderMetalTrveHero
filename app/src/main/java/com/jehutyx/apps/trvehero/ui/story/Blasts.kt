package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.jehutyx.apps.trvehero.core.battle.Blast
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val BITS = 64
private const val TURN = 2f * PI.toFloat()

/** A small drawing of something that flies. Each number is one of the colors of its blast. */
private class Bit(vararg val rows: String)

private val Crumb = Bit("0")
private val Star = Bit("..0..", "..1..", "01110", "..1..", "..0..")
private val Note = Bit("..00.", "..0.0", "..0..", "000..", "000..")
private val Drop = Bit(".0.", "010", "111", ".1.")
private val Sheet = Bit("0000", "0220", "0000", "0220", "0000")
private val Bill = Bit("111111", "120021", "120021", "111111")
private val Coin = Bit(".33.", "3003", "3003", ".33.")
private val Puff = Bit("..00..", ".0000.", "000001", "000011", ".0011.", "..11..")
private val Stone = Bit(".33.", "3222", "2221", ".11.")
private val Leaf = Bit("0..", ".00", "..1")

/** What a blast is made of. @property weight how fast it falls, or goes up when it is less than 0 */
private class Matter(val colors: List<Color>, val weight: Float, vararg val bits: Bit)

private fun colors(vararg all: Long) = all.map { Color(it) }

private fun matterOf(blast: Blast): Matter = when (blast) {
    Blast.SPARKS -> Sparks
    Blast.SLASH -> Slash
    Blast.SOUND -> Sound
    Blast.FIRE -> Fire
    Blast.SMOKE -> Smoke
    Blast.WATER -> Water
    Blast.PAPERS -> Papers
    Blast.MONEY -> Money
    Blast.LIGHT -> Light
    Blast.LIGHTNING -> Lightning
    Blast.WIND -> Wind
    Blast.STONES -> Stones
}

private val Sparks = Matter(colors(0xFFFFFFFF, 0xFFFFE46B, 0xFFFF9A1F, 0xFFE0401C), 0.5f, Crumb, Star, Crumb)
private val Slash = Matter(colors(0xFFFFFFFF, 0xFFDDE9F5, 0xFF9FB8D0, 0xFFE8434F), 0.4f, Crumb, Leaf)
private val Sound = Matter(colors(0xFFFFFFFF, 0xFF7DF2FF, 0xFFFF5FC8, 0xFFFFD84A), -0.1f, Note, Crumb)
private val Fire = Matter(colors(0xFFFFF3A0, 0xFFFFC21A, 0xFFFF6A00, 0xFFD41818), -0.55f, Crumb, Drop, Crumb)
private val Smoke = Matter(colors(0xFFD5D3DE, 0xFF8E8A9C, 0xFF5C586B, 0xFFFFC21A), -0.3f, Puff, Puff, Crumb)
private val Water = Matter(colors(0xFFE2FBFF, 0xFF5FD8FF, 0xFF1E8CFF, 0xFFFFFFFF), 1.1f, Drop, Crumb)
private val Papers = Matter(colors(0xFFFFFFFF, 0xFFE0402E, 0xFF8C93A8, 0xFFFFE46B), 0.35f, Sheet, Sheet, Star)
private val Money = Matter(colors(0xFFFFF0A8, 0xFF2E9B4F, 0xFFA8EBA0, 0xFFF2A61C), 0.6f, Bill, Coin)
private val Light = Matter(colors(0xFFFFFFFF, 0xFFFFF4B8, 0xFFFFD84A, 0xFFF2A61C), -0.35f, Star, Crumb)
private val Lightning = Matter(colors(0xFFFFFFFF, 0xFFFFB3E8, 0xFFFF4FB0, 0xFF9E6BFF), 0.2f, Crumb, Star)
private val Wind = Matter(colors(0xFFFFFFFF, 0xFFD9F4FF, 0xFFA6D4F0, 0xFFC9B48C), -0.1f, Leaf, Crumb)

private val Stones = Matter(colors(0xFFE8D2A6, 0xFF6E4526, 0xFFB07A45, 0xFF8FD14F), 1.2f, Stone, Crumb, Stone)

/** The effects of the magic and of the attacks of the bosses, in the same dots as they are. All of them only need to know the time, in seconds. */
internal object Blasts {
    private val chance = Random(21)
    private val first = FloatArray(BITS) { chance.nextFloat() }
    private val second = FloatArray(BITS) { chance.nextFloat() }

    /** It gathers around who gets ready. @param strength from 0 to 1 */
    fun DrawScope.drawCharge(blast: Blast, at: Offset, reach: Float, dot: Int, time: Float, strength: Float) {
        val matter = matterOf(blast)
        glow(matter, at, reach * (0.95f + 0.08f * sin(time * 6f)), 0.8f * strength)
        val count = (48 * strength).toInt()
        for (i in 0 until count) {
            // Each one comes from afar, and begins again
            val part = (time * (0.55f + 0.5f * second[i]) + first[i]).mod(1f)
            val angle = first[i] * TURN + part * 1.6f
            // They go out before they cover its face
            val far = reach * (1.4f - 0.75f * part)
            bit(matter, i, at + Offset(cos(angle) * far, sin(angle) * far * 0.9f), dot, if (part > 0.8f) 0 else 1 + i % 3)
        }
        // A ring that closes
        val part = (time * 0.8f).mod(1f)
        ring(at, reach * 1.2f * (1f - part), reach * 1.1f * (1f - part), dot, matter.colors[2], part * strength, each = 1.6f)
    }

    /** It goes from who attacks to the others. @param part from 0 when it begins to 1 when it lands */
    fun DrawScope.drawStream(blast: Blast, from: Offset, to: Offset, reach: Float, dot: Int, time: Float, part: Float) {
        val matter = matterOf(blast)
        glow(matter, from, reach, 0.8f)
        val way = to - from
        val length = hypot(way.x, way.y).coerceAtLeast(1f)
        val side = Offset(-way.y / length, way.x / length)
        val head = (part * 1.5f).coerceIn(0f, 1f)
        for (i in 0 until BITS) {
            val along = (time * (1.1f + 0.8f * second[i]) + first[i]).mod(1f)
            if (along > head) continue
            // It opens as it goes, to reach all of them
            val wave = if (blast == Blast.WIND || blast == Blast.SOUND) sin(along * 9f + time * 9f + i) * 0.35f else 0f
            val off = ((second[i] - 0.5f) * 2f * (0.2f + 0.8f * along) + wave) * reach * 0.8f
            bit(matter, i, from + way * along + side * off, dot, i % 4)
        }
        if (blast == Blast.SOUND || blast == Blast.LIGHT) for (k in 0 until 3) {
            val along = (time * 1.3f + k / 3f).mod(1f)
            if (along <= head) ring(from + way * along, reach * (0.2f + 0.35f * along), reach * (0.4f + 0.7f * along), dot, matter.colors[1], 0.9f)
        }
        if (blast == Blast.LIGHTNING) bolt(from, from + way * head, dot * 2, time, matter)
    }

    /** It bursts where they are. @param time since it landed @param whole how long it lasts */
    fun DrawScope.drawBurst(blast: Blast, at: Offset, reach: Float, dot: Int, time: Float, whole: Float, isBig: Boolean = true) {
        if (time !in 0f..whole) return
        val matter = matterOf(blast)
        val part = time / whole
        glow(matter, at, reach * 1.4f, 0.9f * (1f - part))
        // The first blow of air
        for (k in 0 until if (isBig) 2 else 1) ((time - k * 0.13f) / 0.5f).let { if (it in 0f..1f) ring(at, reach * 1.5f * it, reach * 1.2f * it, dot * if (it < 0.5f) 2 else 1, matter.colors[k], 1f - it) }
        when (blast) {
            Blast.SOUND -> for (k in 0 until 4) ((time - k * 0.24f) / 0.95f).let { if (it in 0f..1f) ring(at, reach * 1.45f * it, reach * 1.15f * it, dot * 2, matter.colors[k % 3], 1f - it) }
            Blast.LIGHT -> rays(at, reach * 1.4f, dot, time, matter, 1f - part)
            Blast.LIGHTNING -> if (part < 0.6f) for (k in 0 until if (isBig) 4 else 1) {
                // They change, but slowly enough not to hurt the eyes
                val x = at.x + (first[(k * 7 + (time / 0.3f).toInt() * 5) % BITS] - 0.5f) * reach * 2.2f
                bolt(Offset(x + reach * 0.3f, at.y - reach * 1.5f), Offset(x, at.y + reach * (second[k] - 0.2f)), dot * 2, time, matter)
            }
            Blast.SLASH -> for (k in 0 until 3) slash(at + Offset((k - 1) * reach * 0.38f, 0f), reach, dot, (time - k * 0.12f) / 0.55f, matter, isBack = k == 1)
            Blast.WATER -> ((time - 0.05f) / 0.9f).let { if (it in 0f..1f) for (k in 0 until 2) ring(at + Offset(0f, reach * 0.75f), reach * (1.5f - 0.4f * k) * it, reach * 0.3f * it, dot * 2, matter.colors[k], 1f - it) }
            else -> Unit
        }
        for (i in 0 until if (isBig) BITS else BITS / 4) {
            val life = whole * (0.55f + 0.45f * second[i])
            if (time > life) continue
            val age = time / life
            val out = 1f - exp(-4.5f * time / whole)
            val place = when (blast) {
                // Around a column that is wider above
                Blast.WIND -> {
                    val up = (first[i] + time * 0.35f).mod(1f)
                    val angle = time * (7f - 2f * up) + second[i] * TURN
                    Offset(cos(angle) * reach * (0.2f + 0.85f * up), reach * (0.9f - 1.9f * up) + sin(angle) * reach * 0.14f)
                }
                // They rain over them
                Blast.PAPERS, Blast.MONEY -> if (i % 3 != 0) Offset((first[i] - 0.5f) * 2.4f * reach + sin(time * 5f + i) * reach * 0.07f, reach * (-1.3f - 1.1f * second[i] + 3.6f * time / whole)) else thrown(i, reach, out, time, whole, matter)
                else -> thrown(i, reach, out, time, whole, matter)
            }
            if (place.y > reach * 1.35f || place.y < -reach * 1.5f) continue
            // The hottest at first
            val color = if (blast == Blast.FIRE || blast == Blast.SPARKS) (age * 4f).toInt().coerceAtMost(3) else i % 4
            bit(matter, i, at + place, if (age > 0.75f || !isBig) dot else dot + dot / 2, color, alpha = if (age > 0.85f) 0.5f else 1f)
        }
    }

    private fun thrown(i: Int, reach: Float, out: Float, time: Float, whole: Float, matter: Matter): Offset {
        val angle = first[i] * TURN
        // From around the blow, for it to be seen
        val far = reach * (0.45f + (0.1f + 0.95f * second[i]) * out)
        val fall = matter.weight * (time / whole) * (time / whole) * reach * 1.5f
        return Offset(cos(angle) * far, sin(angle) * far * 0.8f + fall)
    }

    private fun DrawScope.square(x: Float, y: Float, dot: Int, color: Color, alpha: Float = 1f) =
        drawRect(color, Offset(floor(x / dot) * dot, floor(y / dot) * dot), Size(dot.toFloat(), dot.toFloat()), alpha.coerceIn(0f, 1f))

    /** @param color of the ones that have no drawing, and how light or dark the others are */
    private fun DrawScope.bit(matter: Matter, i: Int, at: Offset, dot: Int, color: Int, alpha: Float = 1f) {
        val bit = matter.bits[i % matter.bits.size]
        if (bit === Crumb) return square(at.x, at.y, dot * (1 + i % 2), matter.colors[color], alpha)
        val x = floor(at.x / dot) * dot
        val y = floor(at.y / dot) * dot
        for ((row, line) in bit.rows.withIndex()) for ((column, what) in line.withIndex()) {
            if (what != '.') drawRect(matter.colors[what - '0'], Offset(x + (column - line.length / 2) * dot, y + (row - bit.rows.size / 2) * dot), Size(dot.toFloat(), dot.toFloat()), alpha)
        }
    }

    private fun DrawScope.glow(matter: Matter, at: Offset, radius: Float, alpha: Float) {
        if (radius < 1f || alpha <= 0.01f) return
        val color = matter.colors[2]
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.7f), color.copy(alpha = 0.25f), Color.Transparent), at, radius), radius, at, alpha.coerceAtMost(1f))
    }

    private fun DrawScope.ring(at: Offset, wide: Float, tall: Float, dot: Int, color: Color, alpha: Float, each: Float = 1.3f) {
        if (wide < dot || alpha <= 0.02f) return
        val count = (TURN * maxOf(wide, tall) / (dot * each)).toInt().coerceIn(8, 130)
        for (k in 0 until count) square(at.x + cos(k * TURN / count) * wide, at.y + sin(k * TURN / count) * tall, dot, color, alpha)
    }

    private fun DrawScope.rays(at: Offset, reach: Float, dot: Int, time: Float, matter: Matter, alpha: Float) {
        for (k in 0 until 14) {
            val angle = k * TURN / 14 + time * 0.35f
            val long = reach * (if (k % 2 == 0) 1f else 0.7f) * (time / 0.25f).coerceAtMost(1f)
            var far = reach * 0.25f
            while (far < long) {
                square(at.x + cos(angle) * far, at.y + sin(angle) * far, if (far < long * 0.6f) dot * 2 else dot, matter.colors[k % 3], alpha)
                far += dot * 2.4f
            }
        }
    }

    /** It goes this way and that one until it arrives. */
    private fun DrawScope.bolt(from: Offset, to: Offset, dot: Int, time: Float, matter: Matter) {
        val way = to - from
        val length = hypot(way.x, way.y)
        if (length < dot) return
        val side = Offset(-way.y / length, way.x / length)
        val seed = (time / 0.15f).toInt()
        fun off(joint: Int) = if (joint == 0 || joint == 8) 0f else (first[(joint * 11 + seed * 7).mod(BITS)] - 0.5f) * length * 0.16f
        val steps = (length / dot).toInt().coerceAtMost(160)
        for (k in 0..steps) {
            val part = k * 8f / steps
            val joint = part.toInt().coerceAtMost(7)
            val at = from + way * (k.toFloat() / steps) + side * (off(joint) + (off(joint + 1) - off(joint)) * (part - joint))
            square(at.x + dot, at.y, dot, matter.colors[2], 0.8f)
            square(at.x, at.y, dot, matter.colors[0])
        }
    }

    /** A cut through the air, wider in its middle. */
    private fun DrawScope.slash(at: Offset, reach: Float, dot: Int, part: Float, matter: Matter, isBack: Boolean) {
        if (part !in 0f..1f) return
        val from = ((part - 0.4f) / 0.6f).coerceAtLeast(0f)
        val until = (part / 0.4f).coerceAtMost(1f)
        val steps = (reach * 2.4f / dot).toInt().coerceIn(8, 120)
        for (k in 0..steps) {
            val along = k.toFloat() / steps
            if (along !in from..until) continue
            val x = (0.75f - 1.5f * along) * reach * if (isBack) -1 else 1
            val y = (-1.05f + 2.1f * along) * reach + sin(along * PI.toFloat()) * reach * 0.2f
            val wide = (4f * (1f - abs(along * 2f - 1f))).toInt()
            for (w in -wide..wide) square(at.x + x + w * dot, at.y + y, dot, matter.colors[if (abs(w) < wide) 0 else 2])
        }
    }
}
