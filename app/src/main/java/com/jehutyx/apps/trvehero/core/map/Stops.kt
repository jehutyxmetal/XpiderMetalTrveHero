package com.jehutyx.apps.trvehero.core.map

import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.random.Random

/** Where each concert is in the town: on a small stage of its quarter, which is somewhere else once it has been played. The main ones are spread all over it. */
object Stops {
    /** In dots: between two of them, from the door of the place and who sells quesadillas, and how far one goes when it moves. */
    private const val APART = 60f
    private const val WIDE = 110f
    private const val FREE = 64f

    /** Between two main ones: more than a third of a quarter. */
    private const val SPREAD = 130f

    /** From one of the street to any other. */
    private const val STREET = 80f
    private const val MOVES = 80f

    /** From who buys in a store, and the least between a main one and one of the street. */
    private const val IN_LINE = 44f

    /** Where one fits: nothing at its sides, and somebody can walk there. */
    private val places: Map<Venue, List<Spot>> by lazy { placesWith(FREE) }

    /** Who waits, and the small concerts of the street, can be nearer to the doors: in some quarters there is not much room. */
    private val corners: Map<Venue, List<Spot>> by lazy { placesWith(FREE * 0.6f) }

    private fun placesWith(free: Float): Map<Venue, List<Spot>> {
        return Venue.entries.associateWith { venue ->
            val door = World.doorOf(venue)
            World.tilesOf(venue).filter { (column, row) -> (-1..1).all { x -> (-1..0).all { y -> World.isFree(column + x, row + y, Venue.entries.size) } } }
                .map { (column, row) -> World.middleOf(column, row) }
                .filter { spot -> World.quarterOf(spot) == venue && spot.farFrom(door) > free && World.stands.values.all { it.farFrom(spot) > free } && World.stores.values.all { it.farFrom(spot) > IN_LINE } && World.way(door, spot, Venue.entries.size).lastOrNull() == spot }
        }
    }

    /** All of them. @param kept those that were already somewhere @param seed of the band, for the others to be always the same */
    fun of(kept: Map<Gig, Spot>, seed: Int): Map<Gig, Spot> {
        val all = kept.toMutableMap()
        for ((index, gig) in (Gig.all + Gig.street).withIndex()) if (gig !in all) all[gig] = find(gig, all, Random(seed * 100 + index))
        return all
    }

    /** With [gig] in another place, and the others where they were. */
    fun moved(all: Map<Gig, Spot>, gig: Gig, chance: Random): Map<Gig, Spot> = all + (gig to find(gig, all, chance))

    /** A place of a quarter for who waits there, far from the concerts and from [others], and always the same. */
    fun waitingAt(venue: Venue, all: Map<Gig, Spot>, others: Collection<Spot>, seed: Int): Spot {
        // Also those of the other quarters, as with the concerts
        val stops = all.values
        val door = World.doorOf(venue)
        // They are big: they need more room between them than a concert
        fun room(spot: Spot) = minOf((stops.minOfOrNull { it.farFrom(spot) } ?: APART) / APART, (others.minOfOrNull { it.farFrom(spot) } ?: WIDE) / WIDE, door.farFrom(spot) / WIDE)
        val mixed = corners.getValue(venue).shuffled(Random(seed))
        return mixed.find { room(it) >= 1f } ?: mixed.maxBy(::room)
    }

    /** The farthest one of some of them if none is good for all. */
    private fun find(gig: Gig, all: Map<Gig, Spot>, chance: Random): Spot {
        // Also those of the other quarters: one can be just at the other side
        val others = all.filterKeys { it != gig }.entries
        val before = all[gig]
        fun isSpread(other: Gig) = gig.isMain && other.isMain && other.venue == gig.venue
        fun room(spot: Spot) = minOf(others.minOfOrNull { (other, at) -> at.farFrom(spot).let { far -> if (isSpread(other)) far / SPREAD else if (far < IN_LINE) far / 1_000f else far / STREET } } ?: 1f, (before?.farFrom(spot) ?: MOVES) / MOVES)
        val mixed = (if (gig.isMain) places else corners).getValue(gig.venue).shuffled(chance)
        return mixed.find { room(it) >= 1f } ?: mixed.maxBy(::room)
    }

    /** To keep them in one line. */
    fun textOf(all: Map<Gig, Spot>): String = all.entries.joinToString(",") { (gig, spot) -> "${gig.key}:${spot.text}" }

    /** What can't be read is left out. */
    fun of(text: String): Map<Gig, Spot> = text.split(',').mapNotNull { one -> Gig.of(one.substringBefore(':'))?.let { gig -> Spot.of(one.substringAfter(':'))?.let { gig to it } } }.toMap()
}
