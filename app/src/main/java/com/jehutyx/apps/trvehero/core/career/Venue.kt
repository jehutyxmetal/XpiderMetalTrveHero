package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.game.GameLevel

/**
 * The places where a band plays, from the first one to the last one.
 *
 * @property stars the ones that the band needs, of all its concerts, to be called from there
 * @property demand how hard the crowd is to please: 1 is usual
 * @property pay for three stars, and [fans] for each star
 * @property crowd the rows of people that fit
 * @property songs how many are played in each concert, unless the player wants others
 */
enum class Venue(val stars: Int, val demand: Float, val pay: Int, val fans: Int, val crowd: Int, val songs: Int) {
    GARAGE(stars = 0, demand = 0.7f, pay = 60, fans = 5, crowd = 1, songs = 3),
    BAR(stars = 5, demand = 0.85f, pay = 120, fans = 20, crowd = 1, songs = 3),
    CLUB(stars = 13, demand = 1f, pay = 220, fans = 80, crowd = 2, songs = 4),
    THEATER(stars = 22, demand = 1.1f, pay = 380, fans = 300, crowd = 2, songs = 4),
    ARENA(stars = 32, demand = 1.2f, pay = 650, fans = 1_500, crowd = 3, songs = 5),
    FESTIVAL(stars = 43, demand = 1.35f, pay = 1_000, fans = 8_000, crowd = 3, songs = 6)
}

/** One of the concerts of a place. Those that are not main are of a single song in the street: they take the band nowhere, but it learns with them. */
data class Gig(val venue: Venue, val number: Int) {
    /** To keep it, and to say which one is played. */
    val key: String get() = "${venue.name}-$number"

    /** From 0 for the first concert to 1 for the last one. */
    val place: Float get() = order / (Venue.entries.size * IN_EACH - 1f)

    /** From 0, in the order of the tour. One of the street is in the middle of its place. */
    val order: Int get() = venue.ordinal * IN_EACH + if (isMain) number else 1

    val isMain: Boolean get() = number < IN_EACH

    val songs: Int get() = if (isMain) venue.songs else 1

    companion object {
        const val IN_EACH = 3

        /** How many of the street there are in each place. */
        const val IN_STREET = 2

        /** The songs of the shortest ones, which is what [Venue.pay] is for. */
        const val SONGS = 3
        val all: List<Gig> = Venue.entries.flatMap { venue -> List(IN_EACH) { Gig(venue, it) } }

        val street: List<Gig> = Venue.entries.flatMap { venue -> List(IN_STREET) { Gig(venue, IN_EACH + it) } }

        fun of(key: String): Gig? = (all + street).find { it.key == key }
    }
}

/** How far the band can go. */
object Tour {
    /**
     * How many places are open, from the first one.
     *
     * @param stars the ones of each concert
     * @param isStory whether the three concerts of each place open the next one, and not the stars. Where the band has already played stays open
     */
    fun open(stars: Map<Gig, Int>, isStory: Boolean): Int {
        if (!isStory) return stars.values.sum().let { all -> Venue.entries.count { it.stars <= all } }
        val played = stars.filterValues { it > 0 }.keys
        return 1 + Venue.entries.drop(1).indexOfLast { venue -> played.any { it.venue >= venue } || Gig.all.filter { it.venue.ordinal == venue.ordinal - 1 }.all(played::contains) } + 1
    }

    /** How many of its concerts are left to open the next place. */
    fun left(stars: Map<Gig, Int>, venue: Venue): Int = Gig.all.count { it.venue == venue && (stars[it] ?: 0) == 0 }
}

/** What a band gets for a concert. */
data class Reward(val money: Int, val fans: Int)

object Rewards {
    /** What is paid less for each time that the crowd threw them out, and the least that is paid. */
    private const val LOST_EACH_TIME = 0.25f
    private const val LEAST = 0.25f

    private val GameLevel.worth: Float
        get() = when (this) {
            GameLevel.EASY -> 1f
            GameLevel.NORMAL -> 1.5f
            GameLevel.HARD -> 2f
            GameLevel.EXPERT -> 2.5f
        }

    /**
     * @param before the stars that the band already had there. The same concert is paid half, and only the better ones bring
     * more fans, so that it is worth going on
     * @param bonus what the gear of the band adds to the fans, in hundredths
     * @param songs how many are played: a longer concert is paid more
     */
    fun of(gig: Gig, stars: Int, before: Int, level: GameLevel, timesOut: Int, bonus: Int, songs: Int = Gig.SONGS): Reward {
        val share = (1f - LOST_EACH_TIME * timesOut).coerceAtLeast(LEAST) * level.worth
        val money = gig.venue.pay * stars / 3f * share * songs / Gig.SONGS * if (before > 0) 0.5f else 1f
        val fans = gig.venue.fans * (stars - before).coerceAtLeast(0) * share * (1f + bonus / 100f)
        return Reward(money.toInt(), fans.toInt())
    }
}
