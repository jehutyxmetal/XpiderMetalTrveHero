package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Those of the streets that look for trouble.
 *
 * @property figure one of the [Cast]
 * @property life and [attack] next to those of a usual one
 * @property weakness the element that hurts them the most
 */
enum class Foe(val figure: Int, private val life: Float, private val attack: Float, private val speed: Int, val weakness: Element) {
    REGGAETONERO(5, 0.9f, 0.9f, 13, Element.AIR),
    CHOLO(4, 1f, 1.1f, 11, Element.WATER),
    HUACHICOLERO(2, 1f, 1f, 12, Element.FIRE),
    HOODED(3, 0.85f, 1.1f, 14, Element.SACRED),
    SCALPER(6, 0.9f, 1f, 13, Element.EARTH),
    BOUNCER(7, 1.25f, 1f, 7, Element.AIR),
    COLLECTOR(8, 1f, 0.9f, 9, Element.FIRE),
    COWBOY(Cast.FOLK + 1, 1.1f, 1f, 10, Element.EARTH),
    CHARRO(Cast.FOLK + 2, 1.15f, 1.1f, 8, Element.SACRED),
    MARIACHI(Cast.FOLK + 6, 1f, 0.95f, 10, Element.WATER),
    GANGSTER(0, 1f, 1.05f, 12, Element.AIR),
    DRUNK(15, 1.15f, 0.9f, 7, Element.FIRE),
    BUTCHER(20, 1.15f, 1.1f, 8, Element.WATER),
    DOG(33, 0.85f, 1.1f, 15, Element.EARTH),
    CAT(44, 0.8f, 1.05f, 16, Element.SACRED);

    /** @param count how many come with it: together they last longer than one alone, and hit a little more */
    fun at(venue: Venue, count: Int): Rival {
        // Who is alone acts twice
        val turns = if (count == 1) 2 else 1
        return Rival(
            name, Stats((LIVES[venue.ordinal] * life * (1f + LONGER * (count - 1)) / count).roundToInt(), (ATTACKS[venue.ordinal] * attack * 2 * (1f + HARDER * (count - 1)) / count / turns).roundToInt(), magic = 0, speed, turns),
            weakness = weakness, foe = this
        )
    }

    companion object {
        const val MOST = 4
        private const val LONGER = 0.12f
        private const val HARDER = 0.06f
        private val LIVES = intArrayOf(110, 130, 155, 180, 205, 230)
        private val ATTACKS = intArrayOf(15, 17, 19, 21, 23, 25)

        /** From one to four, [first] among them. They are all different, to be told apart. */
        fun gang(first: Foe, venue: Venue, chance: Random): List<Rival> {
            val count = chance.nextInt(1, MOST + 1)
            return (listOf(first) + (entries - first).shuffled(chance)).take(count).map { it.at(venue, count) }
        }
    }
}
