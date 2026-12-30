package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.game.GameLevel

/**
 * The places where a band plays, from the first one to the last one.
 *
 * @property stars the ones that the band needs, of all its concerts, to be called from there
 * @property songs how many are played in each concert
 * @property demand how hard the crowd is to please: 1 is usual
 * @property pay for three stars, and [fans] for each star
 * @property crowd the rows of people that fit
 */
enum class Venue(val stars: Int, val songs: Int, val demand: Float, val pay: Int, val fans: Int, val crowd: Int) {
    GARAGE(stars = 0, songs = 1, demand = 0.7f, pay = 60, fans = 5, crowd = 1),
    BAR(stars = 5, songs = 2, demand = 0.85f, pay = 120, fans = 20, crowd = 1),
    CLUB(stars = 13, songs = 2, demand = 1f, pay = 220, fans = 80, crowd = 2),
    THEATER(stars = 22, songs = 3, demand = 1.1f, pay = 380, fans = 300, crowd = 2),
    ARENA(stars = 32, songs = 3, demand = 1.2f, pay = 650, fans = 1_500, crowd = 3),
    FESTIVAL(stars = 43, songs = 4, demand = 1.35f, pay = 1_000, fans = 8_000, crowd = 3)
}

/** One of the concerts of a place. */
data class Gig(val venue: Venue, val number: Int) {
    /** To keep it, and to say which one is played. */
    val key: String get() = "${venue.name}-$number"

    /** From 0 for the first concert to 1 for the last one. */
    val place: Float get() = (venue.ordinal * IN_EACH + number) / (Venue.entries.size * IN_EACH - 1f)

    fun isOpen(stars: Int): Boolean = stars >= venue.stars

    companion object {
        const val IN_EACH = 3
        val all: List<Gig> = Venue.entries.flatMap { venue -> List(IN_EACH) { Gig(venue, it) } }

        fun of(key: String): Gig? = all.find { it.key == key }
    }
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
        }

    /**
     * @param before the stars that the band already had there. The same concert is paid half, and only the better ones bring
     * more fans, so that it is worth going on
     * @param bonus what the gear of the band adds to the fans, in hundredths
     */
    fun of(gig: Gig, stars: Int, before: Int, level: GameLevel, timesOut: Int, bonus: Int): Reward {
        val share = (1f - LOST_EACH_TIME * timesOut).coerceAtLeast(LEAST) * level.worth
        val money = gig.venue.pay * stars / 3f * share * if (before > 0) 0.5f else 1f
        val fans = gig.venue.fans * (stars - before).coerceAtLeast(0) * share * (1f + bonus / 100f)
        return Reward(money.toInt(), fans.toInt())
    }
}
