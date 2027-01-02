package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Venue

/** What beating a boss teaches to all the band. @property step which of the magics of each element. Null for the fifth */
enum class Teaching(val boss: Boss, val step: Int?) {
    SECOND(Boss.CHILAQUIL, 1), FIFTH(Boss.IKER, null), THIRD(Boss.BRYAN, 2), EDGE(Boss.MOTOSIMIO, 3);

    companion object {
        fun of(boss: Boss?): Teaching? = entries.find { it.boss == boss }
    }
}

/**
 * What the band knows how to do. It is never kept: it comes from the bosses that it has beaten and the places where it has played.
 *
 * @property steps which of the magics of each element
 * @property skills of each one, with what it plays now
 * @property isMaster whether the skills rest one round less
 */
data class Known(val steps: Set<Int> = (0 until Magic.EACH).toSet(), val hasFifth: Boolean = true, val skills: Map<Post, List<Skill>> = emptyMap(), val isMaster: Boolean = false) {
    fun has(magic: Magic): Boolean = magic.step in steps

    companion object {
        fun of(beaten: Collection<Boss>, stars: Map<Gig, Int>, lineup: Lineup): Known {
            val taught = Teaching.entries.filter { it.boss in beaten }
            val played = Skill.placesPlayed(stars)
            return Known(
                setOf(0) + taught.mapNotNull { it.step }, Teaching.FIFTH in taught,
                Post.entries.associateWith { Skill.learned(played, it, lineup.of(it).tool) }, Venue.FESTIVAL in played
            )
        }
    }
}
