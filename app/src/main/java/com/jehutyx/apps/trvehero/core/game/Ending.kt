package com.jehutyx.apps.trvehero.core.game

import kotlin.math.roundToInt

/** What the hero does when a song ends. */
enum class Ending {
    /** Plays the broom as a guitar. */
    ROCK,

    /** Only raises it. */
    RAISE,

    /** Throws it to the floor. */
    THROW;

    companion object {
        private const val GOOD_PERCENT = 70

        /** Of a song that got to its end. Null if nothing of it was played. */
        fun of(result: GameResult): Ending? = when {
            result.perfect + result.good + result.missed == 0 -> null
            // As it is shown, or a 70 % could be under it
            (result.accuracy * 100).roundToInt() >= GOOD_PERCENT -> ROCK
            else -> RAISE
        }
    }
}
