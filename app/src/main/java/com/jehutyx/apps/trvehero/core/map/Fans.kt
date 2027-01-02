package com.jehutyx.apps.trvehero.core.map

import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.random.Random

/** What somebody that likes the band does for it in the map. @property fans how many the band needs for it */
enum class Help(val fans: Long) {
    /** They only say something nice. */
    GREET(1),

    /** They give something for the battles. */
    GIFT(25),

    /** All the band learns something. */
    LESSON(150),

    /** They stop who runs to the band. */
    DISTRACT(150),

    /** They hit first: the rivals begin with less life. */
    AMBUSH(600),

    /** They fight with the band. */
    JOIN(2_500),

    /** Who runs to the band goes away. */
    SCARE(6_000)
}

/** Those who like the band, who wear its shirt. Each one helps once, until the next concert. */
object Fans {
    /** In each quarter, at the most. */
    const val MOST = 4

    /** Those who can be one of them, of those who walk in the town. */
    val figures = listOf(0, 3, 4, 5, 7, 8, 9, 10, 11, 14, 15, 16, 17, 18, 19).map { Cast.FOLK + it }

    /** How many of them wear the shirt in each quarter. */
    fun inEach(fans: Long): Int = when {
        fans < Help.GREET.fans -> 0
        fans < Help.GIFT.fans -> 1
        fans < Help.LESSON.fans -> 2
        fans < Help.JOIN.fans -> 3
        else -> MOST
    }

    /** @param index of somebody in its quarter */
    fun slot(venue: Venue, index: Int): Int = venue.ordinal * 10 + index

    /**
     * What each one brings.
     *
     * @param seed the same until the next concert
     * @param hasFights without them nothing else would be of use
     */
    fun of(fans: Long, seed: Int, hasFights: Boolean): Map<Int, Help> = buildMap {
        val open = if (hasFights) Help.entries.filter { it != Help.GREET && fans >= it.fans } else emptyList()
        for (venue in Venue.entries) {
            val mixed = open.shuffled(Random(seed * 31 + venue.ordinal))
            for (index in 0 until inEach(fans)) put(slot(venue, index), if (mixed.isEmpty()) Help.GREET else mixed[index % mixed.size])
        }
    }

    /** What is learned from one of them: less than in a fight. */
    fun lessonAt(venue: Venue): Int = 15 + 5 * venue.ordinal

    /** What the rivals lose before they begin. */
    const val AMBUSH = 0.25f
}
