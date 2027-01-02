package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.math.roundToInt
import kotlin.random.Random

/** What is won in the battles, and used in later ones. Each one is gone once it is used. @property isSpecial whether the bosses leave it */
enum class Item(val reach: Reach, val isSpecial: Boolean) {
    /** Heals one. */
    TAMALE(Reach.MATE, false),

    /** Gives back all its energy to everybody. */
    COFFEE(Reach.BAND, false),

    /** Raises one that fell. */
    MEZCAL(Reach.FALLEN, true),

    /** Hurts all the rivals. */
    FIREWORK(Reach.RIVALS, true),

    /** Who uses it has its fifth ready. */
    PICK(Reach.BAND, true);

    companion object {
        /** Of each one. */
        const val MOST = 9

        /** To keep them in one line. */
        fun textOf(items: Map<Item, Int>): String = items.filterValues { it > 0 }.entries.joinToString(",") { "${it.key}:${it.value}" }

        /** What can't be read is left out. */
        fun of(text: String): Map<Item, Int> = text.split(',').mapNotNull { one ->
            entries.find { it.name == one.substringBefore(':') }?.let { item -> one.substringAfter(':').toIntOrNull()?.takeIf { it > 0 }?.let { item to it.coerceAtMost(MOST) } }
        }.toMap()
    }
}

/**
 * What the band gets if it wins a battle.
 *
 * @property isStreet whether it is one of those of the map: nobody misses a concert because of it, and less is learned
 * @property isRematch whether it is with a boss that was not beaten before: nobody misses a concert because of it either
 */
data class Prize(val money: Int = 0, val item: Item? = null, val isStreet: Boolean = false, val isRematch: Boolean = false) {
    companion object {
        /** What is paid in the place where it is, and always something special. */
        fun ofBoss(venue: Venue, chance: Random) = Prize(venue.pay * 3 / 2, Item.entries.filter { it.isSpecial }.random(chance))

        /** Of the story, without being a boss. */
        fun ofRival(venue: Venue, chance: Random) = Prize(venue.pay, if (chance.nextFloat() < 0.5f) any(chance) else null)

        /** More for each one that there was, and only now and then something else. */
        fun ofStreet(venue: Venue, count: Int, chance: Random) =
            Prize((venue.pay * (0.15f + 0.15f * count)).roundToInt(), if (chance.nextFloat() < 0.15f + 0.05f * count) any(chance) else null, isStreet = true)

        /** What somebody who likes the band gives to it. */
        fun gift(chance: Random): Item = (chance.nextFloat() < 0.1f).let { isSpecial -> Item.entries.filter { it.isSpecial == isSpecial }.random(chance) }

        /** The special ones are rare. */
        private fun any(chance: Random): Item = (chance.nextFloat() < 0.2f).let { isSpecial -> Item.entries.filter { it.isSpecial == isSpecial }.random(chance) }
    }
}
