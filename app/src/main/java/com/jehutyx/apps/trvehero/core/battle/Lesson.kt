package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.game.GameLevel
import kotlin.math.roundToInt

/**
 * What the band learns with songs.
 *
 * @property experience for each one. 0 if they were not played well enough
 * @property levels who got to another level, and to which one
 */
data class Lesson(val experience: Int, val levels: Map<Post, Int> = emptyMap()) {
    operator fun plus(other: Lesson) = Lesson(experience + other.experience, levels + other.levels)

    companion object {
        /** The accuracy that is needed, in hundredths, as the player sees it. */
        const val ENOUGH = 70

        /** What a whole song gives to each one. */
        fun of(accuracy: Float, level: GameLevel): Int = if ((accuracy * 100).roundToInt() < ENOUGH) 0 else when (level) {
            GameLevel.EASY -> 20
            GameLevel.NORMAL -> 30
            GameLevel.HARD -> 40
            GameLevel.EXPERT -> 50
        }
    }
}
