package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.game.GameClock
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** How near the beat a touch was. @property hits how strong it makes a blow, [criticals] how often it is a critical one, and [lets] how much of one goes through it */
enum class Timing(val hits: Float, val lets: Float, val criticals: Float) {
    PERFECT(1.5f, 0f, 0.25f),
    NEAR(1.2f, 0.5f, 0.15f),
    MISS(1f, 1f, 0.1f),

    /** For who plays without touching to the beat: part of each blow is always stopped. */
    NONE(1f, 0.75f, 0.15f);

    companion object {
        const val PERFECT_MS = 50f
        const val NEAR_MS = 120f

        /** What is touched before this is not for the blow, and after it the blow is lost. */
        const val EARLY_MS = 250f

        fun of(offMs: Float): Timing = if (abs(offMs) <= PERFECT_MS) PERFECT else if (abs(offMs) <= NEAR_MS) NEAR else MISS
    }
}

/**
 * The beat of a battle, as it is heard. It follows the music, and goes on alone without it. It never goes back: when the
 * music begins again only the beat is the same.
 */
class Pulse {
    private val clock = GameClock()
    private var atNs = 0L
    private var isFollowing = false

    var nowMs = 0f
        private set

    /** @param musicMs where the music is heard. Null while it doesn't sound */
    fun update(musicMs: Float?, nowNs: Long): Float {
        // While the phone did something else nobody could play
        val elapsed = if (atNs == 0L) 0f else ((nowNs - atNs) / 1e6f).coerceIn(0f, LONGEST_FRAME_MS)
        atNs = nowNs
        val expected = nowMs + elapsed
        if (musicMs == null) {
            isFollowing = false
            nowMs = expected
            return nowMs
        }
        if (!isFollowing) clock.start(musicMs - 1f, nowNs)
        isFollowing = true
        val heard = clock.update(musicMs, nowNs)
        nowMs = maxOf(nowMs, heard + ((expected - heard) / EVERY_MS).roundToInt() * EVERY_MS)
        return nowMs
    }

    /** For a touch, which happens between two frames. */
    fun timeAt(ns: Long): Float = nowMs + ((ns - atNs) / 1e6f).coerceIn(-50f, 50f)

    companion object {
        /** 120 in a minute. */
        const val EVERY_MS = 500f
        private const val LONGEST_FRAME_MS = 100f

        fun beatFrom(timeMs: Float): Float = ceil(timeMs / EVERY_MS) * EVERY_MS
    }
}

/**
 * The blows that are waited for, each in its beat.
 *
 * @property blows when each one lands
 * @property feintMs when it seemed to land, for one that is not what it seems
 */
class Aim(val who: Int, val targets: List<Int>, val blows: List<Float>, val feintMs: Float? = null) {
    private val given = arrayOfNulls<Timing>(blows.size)

    val timings: List<Timing> get() = given.map { it ?: Timing.MISS }

    /** Only the first touch for each blow counts, so touching all the time doesn't help. Null if it was for none. */
    fun tap(timeMs: Float): Timing? {
        val index = blows.indices.firstOrNull { given[it] == null && timeMs - blows[it] in -Timing.EARLY_MS..Timing.NEAR_MS } ?: return null
        return Timing.of(timeMs - blows[index]).also { given[index] = it }
    }

    fun isAnswered(index: Int): Boolean = given[index] != null

    /** The one that the ring closes on, which for a feint is another one until it is almost there. Null after the last one. */
    fun nextMs(nowMs: Float): Float? {
        if (feintMs != null && nowMs < feintMs - FEINT_SHOWS_MS) return feintMs
        return blows.firstOrNull { nowMs < it + Timing.NEAR_MS / 2 }
    }

    companion object {
        /** How long before it would land it is seen that it was a feint. */
        const val FEINT_SHOWS_MS = 300f
    }
}
