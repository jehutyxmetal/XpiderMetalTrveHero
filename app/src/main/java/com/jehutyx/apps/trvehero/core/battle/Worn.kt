package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Post
import kotlin.math.ceil

/** What one of the band has left after the fights of the streets, in hundredths: it is worth the same when it gets stronger. Who is not in a map of them has everything. */
data class Worn(val life: Int, val energy: Int) {
    val isWhole: Boolean get() = life >= WHOLE && energy >= WHOLE

    companion object {
        const val WHOLE = 100

        /** What who fell gets up with. */
        private const val UP = 20

        /** How the band goes out of a fight. */
        fun of(battle: Battle): Map<Post, Worn> = battle.band.associate {
            // Who has some left doesn't have none
            Post.entries[it.id] to Worn(if (it.isDown) UP else ceil(it.life * 100f / it.stats.life).toInt(), it.energy * WHOLE / it.stats.energy)
        }.filterValues { !it.isWhole }

        /** What all the band has together. */
        fun lifeOf(all: Map<Post, Worn>): Int = Post.entries.sumOf { all[it]?.life ?: WHOLE } / Post.entries.size
        fun energyOf(all: Map<Post, Worn>): Int = Post.entries.sumOf { all[it]?.energy ?: WHOLE } / Post.entries.size

        /** To keep them in one line. */
        fun textOf(all: Map<Post, Worn>): String = all.entries.joinToString(",") { (post, left) -> "$post:${left.life}:${left.energy}" }

        /** What can't be read is left out. */
        fun of(text: String): Map<Post, Worn> = text.split(',').mapNotNull { one ->
            val parts = one.split(':')
            val post = Post.entries.find { it.name == parts.first() } ?: return@mapNotNull null
            val (life, energy) = parts.drop(1).mapNotNull(String::toIntOrNull).takeIf { it.size == 2 } ?: return@mapNotNull null
            post to Worn(life.coerceIn(1, WHOLE), energy.coerceIn(0, WHOLE))
        }.toMap()
    }
}
