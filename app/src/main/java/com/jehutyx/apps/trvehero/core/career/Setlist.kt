package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.game.SongHits
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/** A song whose difficulty was measured. It only means something next to the one of other songs. */
data class MeasuredSong(val id: Long, val difficulty: Float, val genres: Set<String> = emptySet()) {
    val isExtreme: Boolean get() = genres.any(Genres::isExtreme)
}

object Setlist {
    private const val PIECE_MS = 10_000

    /** How far in difficulty a new song can be, for not repeating one. 1 is from the easiest to the hardest. */
    private const val REPEATED = 0.35f
    private const val SHARE = 0.4f

    /** Two hits that are nearer are one for a hand. */
    private const val APART_MS = 90

    /** How many hits there are in a second, both in all the song and in its busiest parts. Null if it has almost none. */
    fun difficultyOf(song: SongHits): Float? {
        var last = -APART_MS
        val times = song.hits.map { it.timeMs }.filter { time -> (time - last >= APART_MS).also { if (it) last = time } }
        if (times.size < 10) return null
        val pieces = IntArray(times.last() / PIECE_MS + 1)
        for (time in times) pieces[time / PIECE_MS]++
        val busy = pieces.sorted()[(pieces.size * 0.9f).toInt().coerceAtMost(pieces.lastIndex)] * 1000f / PIECE_MS
        val mean = times.size * 1000f / max(times.last() - times.first(), 1_000)
        return (busy + mean) / 2
    }

    /** From 1 to 5, next to the other songs of the phone. */
    fun rating(song: MeasuredSong, all: List<MeasuredSong>): Int {
        if (all.size < 2) return 3
        return 1 + (all.count { it.difficulty < song.difficulty } * 4f / (all.size - 1)).roundToInt()
    }

    /**
     * The songs for a concert by chance, the easiest one first. All of them are of the same genre if there are enough, and the
     * festival is only for black metal, death metal and what came from them. The first concerts have the easiest songs, and
     * the last ones the hardest.
     *
     * @param avoid the ones of other concerts, which are chosen only if there are too few
     */
    fun choose(all: List<MeasuredSong>, gig: Gig, avoid: Set<Long>, chance: Random, count: Int = Gig.SONGS): List<Long> {
        val group = group(all, gig, avoid, chance, count)
        // Any of black or death metal is hard enough for the festival
        val chosen = pick(group, gig, avoid, chance, count, share = if (gig.venue == Venue.FESTIVAL) 1f else SHARE)
        val left = all - group.toSet()
        // The nearest ones that there are
        val metal = left.filter { song -> song.genres.any(Genres::isMetal) }.takeIf { gig.venue == Venue.FESTIVAL }.orEmpty()
        val more = pick(metal, gig, avoid, chance, count - chosen.size)
        val rest = pick(left - metal.toSet(), gig, avoid, chance, count - chosen.size - more.size)
        return (chosen + more + rest).sortedWith(compareBy({ it.difficulty }, { it.id })).map { it.id }
    }

    /** The songs of a genre with enough of them, better if they are not in other concerts. */
    private fun group(all: List<MeasuredSong>, gig: Gig, avoid: Set<Long>, chance: Random, count: Int): List<MeasuredSong> {
        if (gig.venue == Venue.FESTIVAL) return all.filter { it.isExtreme }
        val genres = all.flatMap { song -> song.genres.map { it to song } }.groupBy({ it.first }, { it.second }).filterValues { it.size >= count }
        val fresh = genres.filterValues { songs -> songs.count { it.id !in avoid } >= count }
        // In the same order always, for the chance to be the only thing that changes it
        return fresh.ifEmpty { genres }.toSortedMap().values.randomOrNull(chance) ?: all
    }

    /** @param share how many of the nearest ones are for the chance to choose */
    private fun pick(all: List<MeasuredSong>, gig: Gig, avoid: Set<Long>, chance: Random, wanted: Int, share: Float = SHARE): List<MeasuredSong> {
        val count = minOf(wanted, all.size)
        if (count <= 0) return emptyList()
        val sorted = all.sortedWith(compareBy({ it.difficulty }, { it.id }))
        val middle = gig.place * sorted.lastIndex
        val near = sorted.indices.sortedBy { abs(it - middle) + if (sorted[it].id in avoid) all.size * REPEATED else 0f }
        // A few more than needed, for two bands not to play always the same. With few songs they would be too different
        return near.take(max(count, if (share == 1f) all.size else minOf(count * 3, (all.size * share).toInt()))).filterIndexed { index, it -> index < count || sorted[it].id !in avoid }
            .shuffled(chance).take(count).map { sorted[it] }
    }
}
