package com.jehutyx.apps.trvehero.core.game

import kotlin.random.Random

/** What one of the crowd does, in the order of the columns of their drawing. */
enum class CrowdPose { WALK, RUN, ARMS_UP, PUNCH, STICK, HURT, DOWN }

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

/**
 * One of the two that fight.
 *
 * @property x in dots from the middle of the fight, less than 0 to the border of the screen
 * @property looksInward to the middle of the screen
 * @property lift how many dots over the floor
 */
data class Fighter(val who: Int, val pose: CrowdPose, val x: Float, val looksInward: Boolean, val lift: Int = 0)

/**
 * Two people that get on the stage to fight: one comes running after the other, they hit each other, one falls, and the other
 * celebrates it before leaving.
 *
 * @property hitX where a blow has just landed
 */
data class Fight(val fighters: List<Fighter>, val hitX: Float?) {
    companion object {
        private const val EVERY_MS = 13_000L
        private const val COME_MS = 1_500L
        private const val BLOW_MS = 460L
        private const val HIT_MS = 240L
        private const val CHEER_MS = 1_400L
        private const val LEAVE_MS = 1_200L
        private const val LIMP_MS = 2_200L

        /** Out of the screen. */
        private const val AWAY = -62f

        /** How far each one is from the middle. */
        private const val NEAR = 13f

        /** The fight of an instant, or none. The same instant always has the same one, and each side of the stage its own ones. */
        fun at(timeMs: Long, side: Int = 0): Fight? {
            // They don't begin together at both sides
            val time = timeMs + side * EVERY_MS * 2 / 5
            val chance = Random(time / EVERY_MS * 37 + side * 7919 + 5)
            if (chance.nextFloat() > 0.75f) return null
            val inner = chance.nextInt(Passerby.PEOPLE)
            val outer = (inner + 1 + chance.nextInt(Passerby.PEOPLE - 1)) % Passerby.PEOPLE
            val innerWins = chance.nextBoolean()
            val hasStick = chance.nextFloat() < 0.35f
            // Who gives each blow. The last one is of who wins
            val blows = List(5 + chance.nextInt(4)) { chance.nextBoolean() } + innerWins
            var now = time % EVERY_MS
            fun step(everyMs: Long) = if (now / everyMs % 2 == 0L) CrowdPose.WALK else CrowdPose.RUN

            if (now < COME_MS) {
                val left = 1f - now.toFloat() / COME_MS
                return Fight(listOf(Fighter(outer, step(110), -NEAR + (AWAY + NEAR - 24) * left, true), Fighter(inner, step(110), NEAR + (AWAY - NEAR) * left, true)), null)
            }
            now -= COME_MS
            if (now < blows.size * BLOW_MS) {
                val isInner = blows[(now / BLOW_MS).toInt()]
                val isHit = now % BLOW_MS < HIT_MS
                fun fighter(who: Int, isIt: Boolean): Fighter {
                    val place = if (isIt) NEAR else -NEAR
                    return when {
                        !isHit -> Fighter(who, CrowdPose.WALK, place, !isIt)
                        isIt == isInner -> Fighter(who, if (hasStick && isIt == innerWins) CrowdPose.STICK else CrowdPose.PUNCH, place * 0.85f, !isIt)
                        else -> Fighter(who, CrowdPose.HURT, place * 1.2f, !isIt, lift = 2)
                    }
                }
                return Fight(listOf(fighter(outer, false), fighter(inner, true)), if (isHit) (if (isInner) -NEAR else NEAR) * 0.7f else null)
            }
            now -= blows.size * BLOW_MS
            val winner = if (innerWins) inner else outer
            val loser = if (innerWins) outer else inner
            val winnerAt = if (innerWins) NEAR else -NEAR
            val fallen = Fighter(loser, CrowdPose.DOWN, -winnerAt * 1.3f, innerWins)
            if (now < CHEER_MS) return Fight(listOf(fallen, Fighter(winner, CrowdPose.ARMS_UP, winnerAt, !innerWins, lift = if (now / 180 % 2 == 0L) 0 else 4)), null)
            now -= CHEER_MS
            if (now < LEAVE_MS) return Fight(listOf(fallen, Fighter(winner, step(110), winnerAt + (AWAY - winnerAt) * now / LEAVE_MS, false)), null)
            now -= LEAVE_MS
            // It gets up, and leaves slowly
            if (now < LIMP_MS) return Fight(listOf(Fighter(loser, if (now / 260 % 2 == 0L) CrowdPose.HURT else CrowdPose.WALK, fallen.x + (AWAY - fallen.x) * now / LIMP_MS, false)), null)
            return null
        }
    }
}
