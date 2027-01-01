package com.jehutyx.apps.trvehero.core.game

import kotlin.random.Random

/** What one of the crowd does, in the order of the columns of their drawing. */
enum class CrowdPose { WALK, RUN, ARMS_UP, PUNCH, STICK }

/**
 * What each one of the crowd does with the music: they step with the beat, lift their arms when they like it, push with the
 * fury, and when the band plays badly they bring out the sticks.
 *
 * @param beat counts them
 * @param joy how much the crowd likes it, from 0 to 1
 * @param shy from 0 to 1, how much it takes for this one to lift its arms
 * @param late from 0 to 1, how far behind the beat this one goes
 */
fun crowdPose(beat: Float, joy: Float, isFurious: Boolean, isAngry: Boolean, shy: Float, late: Float): CrowdPose {
    val isOdd = (beat - 0.18f * late).toInt() % 2 != 0
    return when {
        isAngry -> if (late < 0.4f) CrowdPose.STICK else if (isOdd) CrowdPose.PUNCH else CrowdPose.WALK
        isFurious && late > 0.6f -> if (isOdd) CrowdPose.PUNCH else CrowdPose.ARMS_UP
        joy >= shy -> CrowdPose.ARMS_UP
        else -> if (isOdd) CrowdPose.RUN else CrowdPose.WALK
    }
}

/**
 * Somebody that passes by: a person, a dog, a cat or the turtle.
 *
 * @property who its row in the drawing
 * @property part how much of its way it has done, from 0 to 1
 */
data class Passerby(val who: Int, val isAnimal: Boolean, val goesRight: Boolean, val isFast: Boolean, val part: Float) {
    companion object {
        const val PEOPLE = 30
        const val ANIMALS = 16
        private const val TURTLE = ANIMALS - 1

        /** Who passes at an instant, or nobody. The same instant always has the same one. In each lane they come at other times. */
        fun at(timeMs: Long, lane: Int = 0, everyMs: Long = 9_000): Passerby? {
            val time = timeMs + lane * everyMs * 2 / 5
            val chance = Random(time / everyMs * 31 + lane)
            val isAnimal = chance.nextFloat() < 0.5f
            val who = chance.nextInt(if (isAnimal) ANIMALS else PEOPLE)
            val isFast = !(isAnimal && who == TURTLE) && chance.nextFloat() < 0.4f
            val part = (time % everyMs) / (everyMs * if (isFast) 0.55f else 0.95f)
            return if (part > 1f) null else Passerby(who, isAnimal, chance.nextBoolean(), isFast, part)
        }
    }
}
