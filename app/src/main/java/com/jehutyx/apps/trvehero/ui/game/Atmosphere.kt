package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.ui.components.Beads
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What is in the air of a concert. */
internal enum class Weather { FIREFLIES, RAIN, STORM, FOG, EMBERS, CONFETTI, LEAVES, SNOW, FIREWORKS }

/**
 * What tells apart the concerts of a place: the same picture at another time and with another weather.
 *
 * @property tint what the colors of the picture are multiplied by
 * @property lamps how strong its windows, lamps and stars shine: more by night
 */
internal class Atmosphere(val tint: Color, val weather: Weather, val lamps: Float) {
    val filter: ColorFilter? = if (tint == Color.White) null else ColorFilter.tint(tint, BlendMode.Modulate)

    companion object {
        private val Asis = Color.White
        private val Dusk = Color(0xFFFFB08A)
        private val Gray = Color(0xFFA9B4CC)
        private val Dark = Color(0xFF6478C8)
        private val Red = Color(0xFFFF8088)
        private val Dawn = Color(0xFFFFC8D8)
        private val Gold = Color(0xFFFFD890)
        private val Violet = Color(0xFFC49CFF)
        private val Teal = Color(0xFF8CDCD4)

        /** How many times and weathers each concert has. */
        const val TIMES = 3

        /** @param time under [TIMES]. Two concerts of a place are never the same, whatever theirs are */
        fun of(gig: Gig, time: Int = 0): Atmosphere = All.getValue(gig.venue)[gig.number % Gig.IN_EACH + time * Gig.IN_EACH]

        private val All = mapOf(
            Venue.GARAGE to listOf(Atmosphere(Asis, Weather.FIREFLIES, 0.8f), Atmosphere(Gray, Weather.STORM, 1f), Atmosphere(Dawn, Weather.FOG, 0.5f),
                Atmosphere(Dusk, Weather.LEAVES, 0.7f), Atmosphere(Dark, Weather.FIREFLIES, 1f), Atmosphere(Violet, Weather.FIREWORKS, 1f), Atmosphere(Gold, Weather.EMBERS, 0.6f), Atmosphere(Teal, Weather.RAIN, 0.9f), Atmosphere(Red, Weather.CONFETTI, 0.8f)),
            Venue.BAR to listOf(Atmosphere(Asis, Weather.EMBERS, 0.9f), Atmosphere(Gray, Weather.RAIN, 1f), Atmosphere(Red, Weather.CONFETTI, 0.7f),
                Atmosphere(Violet, Weather.FIREFLIES, 1f), Atmosphere(Dark, Weather.STORM, 1f), Atmosphere(Dawn, Weather.FOG, 0.6f), Atmosphere(Gold, Weather.CONFETTI, 0.8f), Atmosphere(Teal, Weather.FOG, 0.9f), Atmosphere(Dusk, Weather.LEAVES, 0.7f)),
            Venue.CLUB to listOf(Atmosphere(Asis, Weather.LEAVES, 0.2f), Atmosphere(Dusk, Weather.CONFETTI, 0.6f), Atmosphere(Dark, Weather.FIREFLIES, 1f),
                Atmosphere(Gold, Weather.FIREFLIES, 0.5f), Atmosphere(Gray, Weather.RAIN, 0.7f), Atmosphere(Violet, Weather.FIREWORKS, 1f), Atmosphere(Dawn, Weather.FOG, 0.3f), Atmosphere(Teal, Weather.STORM, 0.8f), Atmosphere(Red, Weather.EMBERS, 0.7f)),
            Venue.THEATER to listOf(Atmosphere(Asis, Weather.CONFETTI, 0.2f), Atmosphere(Gray, Weather.RAIN, 0.7f), Atmosphere(Dark, Weather.FOG, 1f),
                Atmosphere(Gold, Weather.LEAVES, 0.4f), Atmosphere(Dark, Weather.FIREWORKS, 1f), Atmosphere(Dusk, Weather.EMBERS, 0.7f), Atmosphere(Dawn, Weather.CONFETTI, 0.3f), Atmosphere(Teal, Weather.STORM, 0.8f), Atmosphere(Violet, Weather.FIREFLIES, 1f)),
            Venue.ARENA to listOf(Atmosphere(Asis, Weather.SNOW, 0.8f), Atmosphere(Gray, Weather.STORM, 1f), Atmosphere(Red, Weather.EMBERS, 0.9f),
                Atmosphere(Violet, Weather.FIREWORKS, 1f), Atmosphere(Teal, Weather.RAIN, 0.9f), Atmosphere(Dusk, Weather.LEAVES, 0.8f), Atmosphere(Gold, Weather.CONFETTI, 0.8f), Atmosphere(Dark, Weather.FOG, 1f), Atmosphere(Dawn, Weather.FIREFLIES, 0.7f)),
            Venue.FESTIVAL to listOf(Atmosphere(Dusk, Weather.CONFETTI, 0.6f), Atmosphere(Gray, Weather.RAIN, 1f), Atmosphere(Asis, Weather.FIREWORKS, 1f),
                Atmosphere(Violet, Weather.FIREFLIES, 1f), Atmosphere(Dark, Weather.STORM, 1f), Atmosphere(Gold, Weather.CONFETTI, 0.8f), Atmosphere(Red, Weather.EMBERS, 1f), Atmosphere(Teal, Weather.FOG, 0.9f), Atmosphere(Dawn, Weather.LEAVES, 0.6f))
        )
    }
}

/** Where the picture has its windows, lamps, screens, and its moon or sun: parts of it, from its corner. */
internal val Backdrop.lamps: List<Offset>
    get() = when (this) {
        Backdrop.GARAGE -> GarageLamps
        Backdrop.BAR -> BarLamps
        Backdrop.CLUB -> ClubLamps
        Backdrop.THEATER -> TheaterLamps
        Backdrop.ARENA -> ArenaLamps
        Backdrop.FESTIVAL -> FestivalLamps
    }

private val GarageLamps = listOf(Offset(0.557f, 0.23f), Offset(0.16f, 0.435f), Offset(0.23f, 0.435f), Offset(0.13f, 0.60f), Offset(0.73f, 0.52f), Offset(0.86f, 0.51f), Offset(0.93f, 0.53f))
private val BarLamps = listOf(Offset(0.68f, 0.085f), Offset(0.288f, 0.39f), Offset(0.71f, 0.39f), Offset(0.932f, 0.48f), Offset(0.50f, 0.40f))
private val ClubLamps = listOf(Offset(0.27f, 0.13f), Offset(0.03f, 0.61f), Offset(0.54f, 0.66f), Offset(0.73f, 0.59f))
private val TheaterLamps = listOf(Offset(0.395f, 0.07f), Offset(0.83f, 0.36f), Offset(0.795f, 0.41f), Offset(0.865f, 0.40f), Offset(0.67f, 0.635f))
private val ArenaLamps = listOf(Offset(0.205f, 0.12f), Offset(0.81f, 0.20f), Offset(0.49f, 0.28f), Offset(0.585f, 0.28f), Offset(0.55f, 0.48f), Offset(0.64f, 0.445f))
private val FestivalLamps = listOf(
    Offset(0.13f, 0.17f), Offset(0.60f, 0.16f), Offset(0.885f, 0.155f), Offset(0.62f, 0.21f), Offset(0.73f, 0.21f), Offset(0.84f, 0.21f), Offset(0.215f, 0.285f), Offset(0.83f, 0.42f)
)

private const val TURN = 2f * PI.toFloat()
private const val GLOW = 100f

/**
 * Draws what moves over a picture. It makes nothing while drawing, and the same instant is always the same.
 *
 * @param count how many things there are in the air
 */
internal class Air(private val atmosphere: Atmosphere, count: Int, private val unit: Float) {
    private val chance = Random(atmosphere.weather.ordinal + 5)
    private val x = FloatArray(count) { chance.nextFloat() }
    private val y = FloatArray(count) { chance.nextFloat() }
    private val fast = FloatArray(count) { 0.6f + 0.8f * chance.nextFloat() }
    private val lamp = Brush.radialGradient(listOf(Color(0xB0FFE0A0), Color(0x40FFB84A), Color.Transparent), Offset.Zero, GLOW)
    private val fog = Brush.radialGradient(listOf(Color(0x38D8E0FF), Color.Transparent), Offset.Zero, GLOW)

    /** The lights of the place beat with the music, each one in its turn. */
    fun DrawScope.drawLamps(backdrop: Backdrop, area: Rect, beat: Float, pulse: Float, energy: Float, isMirrored: Boolean = false) {
        backdrop.lamps.forEachIndexed { index, at ->
            val turn = if (((beat.toInt() + index) % 2) == 0) pulse else 0f
            val light = atmosphere.lamps * (0.45f + 0.25f * energy + 0.3f * turn)
            glow(lamp, area.left + area.width * if (isMirrored) 1f - at.x else at.x, area.top + area.height * at.y, area.width * (0.045f + 0.012f * turn), light)
        }
    }

    /** @param area where it falls */
    fun DrawScope.drawWeather(area: Rect, timeMs: Float, energy: Float, isCalm: Boolean) {
        val time = if (isCalm) 3_000f else timeMs
        when (atmosphere.weather) {
            Weather.RAIN, Weather.STORM -> {
                fall(area, time, fallMs = 900f, sway = 0f) { at, px, py ->
                    drawLine(Rain, Offset(px, py), Offset(px - 3f * unit, py + (12f + 8f * fast[at]) * unit), 1.3f * unit)
                }
                // At most one each six seconds, and soft: it is only the sky
                val since = time % 6_200f
                if (atmosphere.weather == Weather.STORM && !isCalm && since < 420f) drawRect(Color(0xFFDCE6FF), area.topLeft, Size(area.width, area.height), alpha = 0.20f * (1f - since / 420f))
            }
            Weather.SNOW -> fall(area, time, fallMs = 9_000f, sway = 14f) { at, px, py -> drawCircle(Color.White, (0.9f + fast[at]) * unit, Offset(px, py), alpha = 0.8f) }
            Weather.LEAVES -> fall(area, time, fallMs = 8_000f, sway = 26f) { at, px, py -> tumbling(at, px, py, time, LeafColors[at % LeafColors.size], 6f) }
            Weather.CONFETTI -> fall(area, time, fallMs = 6_500f, sway = 16f) { at, px, py -> tumbling(at, px, py, time, Beads[at % Beads.size], 4.5f) }
            Weather.EMBERS -> fall(area, -time + 9_000_000f, fallMs = 5_500f, sway = 12f) { at, px, py ->
                drawCircle(if (at % 3 == 0) Neon.Solar else Neon.Marigold, (1f + fast[at]) * unit, Offset(px, py), alpha = 0.35f + 0.55f * ((py - area.top) / area.height).coerceIn(0f, 1f))
            }
            Weather.FIREFLIES -> for (at in x.indices) {
                val turn = time / 1000f * fast[at]
                val light = (0.5f + 0.5f * sin(turn * 1.7f + at)).let { it * it }
                val px = area.left + area.width * x[at] + sin(turn * 0.5f + at) * 30f * unit
                // Near the ground
                val py = area.top + area.height * (0.45f + 0.55f * y[at]) + cos(turn * 0.7f + at * 2) * 16f * unit
                glow(lamp, px, py, 9f * unit, light)
                drawCircle(Firefly, 1.5f * unit, Offset(px, py), alpha = light)
            }
            Weather.FOG -> for (at in 0 until minOf(x.size, 9)) {
                val part = (x[at] + time / 1000f * 0.012f * fast[at]).mod(1f)
                glow(fog, area.left + area.width * (part * 1.6f - 0.3f), area.top + area.height * (0.45f + 0.5f * y[at]), area.width * 0.34f, 0.7f + 0.3f * sin(part * PI.toFloat()), flat = 0.4f)
            }
            Weather.FIREWORKS -> for (rocket in 0 until 3) {
                val every = 3_300f
                val moment = time + rocket * every / 3
                val part = (moment % every) / every
                val which = (moment / every).toInt() * 3 + rocket
                val middle = Offset(area.left + area.width * (0.12f + 0.76f * x[which % x.size]), area.top + area.height * (0.06f + 0.26f * y[which % y.size]))
                val open = ((part - 0.2f) / 0.8f).coerceIn(0f, 1f)
                if (open == 0f) drawCircle(Color.White, 1.6f * unit, Offset(middle.x, area.top + area.height * 0.6f + (middle.y - area.top - area.height * 0.6f) * (part / 0.2f)))
                else for (ray in 0 until 16) {
                    val far = (1f - (1f - open) * (1f - open)) * (34f + 26f * energy) * unit
                    drawCircle(Beads[(which + ray % 2) % Beads.size], 2.1f * unit * (1f - 0.5f * open), middle + Offset(cos(ray * TURN / 16) * far, sin(ray * TURN / 16) * far + 18f * unit * open * open), alpha = 1f - open)
                }
            }
        }
    }

    private inline fun fall(area: Rect, time: Float, fallMs: Float, sway: Float, draw: (Int, Float, Float) -> Unit) {
        for (at in x.indices) {
            val part = (y[at] + time / fallMs * fast[at]).mod(1f)
            draw(at, area.left + area.width * x[at] + if (sway == 0f) 0f else sin(part * TURN + at) * sway * unit, area.top + area.height * part)
        }
    }

    /** As it turns it looks thinner. */
    private fun DrawScope.tumbling(at: Int, px: Float, py: Float, time: Float, color: Color, side: Float) {
        val turned = 0.25f + 0.75f * ((cos(time / 260f * fast[at] + at) + 1f) / 2f)
        drawRect(color, Offset(px, py), Size(side * unit, side * unit * turned), alpha = 0.9f)
    }

    private fun DrawScope.glow(brush: Brush, px: Float, py: Float, radius: Float, alpha: Float, flat: Float = 1f) = withTransform({
        translate(px, py)
        scale(radius / GLOW, radius / GLOW * flat, Offset.Zero)
    }) { drawCircle(brush, GLOW, Offset.Zero, alpha = alpha.coerceIn(0f, 1f)) }

    companion object {
        fun countOf(quality: StageQuality): Int = when (quality) {
            StageQuality.LOW -> 14
            StageQuality.MEDIUM -> 40
            StageQuality.HIGH -> 80
        }

        private val Rain = Color(0x80BFD4FF)
        private val Firefly = Color(0xFFF4FF9A)
        private val LeafColors = listOf(Color(0xFF6FA83A), Color(0xFFB8862E), Color(0xFFD9602E), Color(0xFF3F7A34))
    }
}
