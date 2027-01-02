package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.story.Ending
import kotlin.math.log10
import kotlin.math.roundToInt

/** What is learned in the battles. It is of the post and not of who is in it, not to lose it when somebody else comes. */
object Level {
    const val LAST = 20

    /** What has to be learned, from the beginning, to be in [level]. Each one takes a little more than the one before. */
    fun from(level: Int): Int = (level - 1) * (60 + 20 * (level - 2))

    fun of(experience: Int): Int = (LAST downTo 1).first { experience >= from(it) }

    /** From 0 to 1, how near the next one is. */
    fun progress(experience: Int): Float {
        val level = of(experience)
        return if (level == LAST) 1f else (experience - from(level)) / (from(level + 1) - from(level)).toFloat()
    }
}

/**
 * How strong a band is because of its career.
 *
 * @property stars of all its concerts, which give life to everybody
 * @property evolutions of the instrument that each one plays, which makes the attack and the magic stronger
 * @property experience of each post
 */
data class Strength(val stars: Int = 0, val evolutions: Map<Post, Evolution> = emptyMap(), val experience: Map<Post, Int> = emptyMap(), val fans: Long = 0L) {
    constructor(stars: Int, lineup: Lineup, experience: Map<Post, Int>, fans: Long) : this(stars, Post.entries.associateWith { lineup.of(it).evolution }, experience, fans)

    fun level(post: Post): Int = Level.of(experience[post] ?: 0)

    fun of(post: Post): Stats {
        val learned = level(post) - 1
        val blow = (1f + 0.03f * learned) * (1f + TOOLS[(evolutions[post] ?: Evolution.COMMON).ordinal])
        return Stats.of(post).run {
            copy(life = (life * (1f + 0.01f * stars) * (1f + 0.02f * learned)).roundToInt(), attack = (attack * blow).roundToInt(), magic = (magic * blow).roundToInt())
        }
    }

    /** What part of its life the crowd gives back to each one. 0 if there are too few people to be heard. */
    val cheer: Float get() = if (fans < FEWEST_FANS) 0f else (log10(fans.toFloat()) * 0.1f).coerceAtMost(0.5f)

    companion object {
        const val FEWEST_FANS = 10L

        /** What each evolution adds. */
        private val TOOLS = floatArrayOf(0f, 0.08f, 0.16f, 0.25f, 0.35f)
    }
}

/** What is left of a battle. @property fallen those who were down at the end @property beers that somebody gives to the band, to raise them */
data class Spoils(val experience: Map<Post, Int>, val fallen: Set<Post> = emptySet(), val beers: Int = 0) {
    companion object {
        private const val LOST = 0.3f
        private const val FALLEN = 0.5f
        private const val BEERS_WON = 2
        private const val BEERS_LOST = 1

        /** Who fell learns half, and when it is lost, all learn only a part. */
        fun of(battle: Battle): Spoils? {
            val ending = battle.ending ?: return null
            val isLost = ending == Ending.LOST
            val worth = battle.rivals.sumOf { it.worth } * if (isLost) LOST else 1f
            return Spoils(
                battle.band.associate { Post.entries[it.id] to (worth * if (it.isDown && !isLost) FALLEN else 1f).roundToInt() },
                battle.band.filter { it.isDown }.mapTo(HashSet()) { Post.entries[it.id] }, if (isLost) BEERS_LOST else BEERS_WON
            )
        }
    }
}
