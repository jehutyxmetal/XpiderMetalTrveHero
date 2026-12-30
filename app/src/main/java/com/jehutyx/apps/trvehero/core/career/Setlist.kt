package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.game.SongHits
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/** A song whose difficulty was measured. It only means something next to the one of other songs. */
data class MeasuredSong(val id: Long, val difficulty: Float)

object Setlist {
    private const val PIECE_MS = 10_000

    /** How far in difficulty a new song can be, for not repeating one. 1 is from the easiest to the hardest. */
    private const val REPEATED = 0.35f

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
     * The songs for a concert, the easiest one first. The first concerts have the easiest songs, and the last ones the
     * hardest.
     *
     * @param avoid the ones of other concerts, which are chosen only if the others are much easier or harder
     */
    fun choose(all: List<MeasuredSong>, gig: Gig, avoid: Set<Long>, chance: Random): List<Long> {
        if (all.isEmpty()) return emptyList()
        val count = minOf(gig.venue.songs, all.size)
        val sorted = all.sortedWith(compareBy({ it.difficulty }, { it.id }))
        val middle = gig.place * sorted.lastIndex
        val near = sorted.indices.sortedBy { abs(it - middle) + if (sorted[it].id in avoid) all.size * REPEATED else 0f }
        // A few more than needed, for two bands not to play always the same. With few songs they would be too different
        return near.take(max(count, minOf(count * 2, all.size / 3))).filterIndexed { index, it -> index < count || sorted[it].id !in avoid }
            .shuffled(chance).take(count).sorted().map { sorted[it].id }
    }
}
