package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.math.roundToInt

/**
 * Somebody that only came to look. In each of its turns the boss may hit them, and then they fight on its side. If the band does
 * it before, they run away. They are strong enough for that to be worth a turn, most of the times.
 *
 * @property figure one of the [Cast]
 * @property life and [attack] what part they are of those of the boss
 * @property weakness the element that hurts them the most
 */
enum class Meddler(val figure: Int, private val life: Float, private val attack: Float, private val speed: Int, val weakness: Element) {
    /** Hits hard. */
    GANGSTER(0, 0.24f, 0.8f, 13, Element.SACRED),

    /** Fast, and the weakest of them. */
    LADY(Cast.FOLK + 12, 0.18f, 0.56f, 15, Element.AIR),

    /** Takes a lot of blows. */
    POLICEMAN(26, 0.3f, 0.64f, 8, Element.FIRE);

    fun beside(boss: Rival): Rival = Rival(
        name, Stats((boss.stats.life * life).roundToInt().coerceAtLeast(2), (boss.stats.attack * attack).roundToInt().coerceAtLeast(1), magic = 0, speed), weakness = weakness, meddler = this
    )

    companion object {
        /** They come when the boss has only this part of its life, */
        const val LIFE = 0.3f

        /** and has already acted this many times. */
        const val TURNS = 6

        /** What part of the life of who came the blow of the boss takes. */
        const val BLOW = 0.35f

        /** How likely it is, in each turn of the boss, that it hits who looks. */
        const val CALLED = 0.5f

        fun comesTo(venue: Venue): Boolean = venue <= Venue.CLUB
    }
}
