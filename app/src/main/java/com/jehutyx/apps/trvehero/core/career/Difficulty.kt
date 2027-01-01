package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.SoundHit
import kotlin.math.abs
import kotlin.math.max

/**
 * How hard a song is, from 0 to 1. What is heard in it leads, and its genre only corrects it.
 *
 * The numbers were chosen with 24 songs of power metal, melodic death metal, post-black metal and black metal, which come out
 * in about the order that their listeners would say.
 */
object Difficulty {
    /** Raise it when [heard] gives other numbers: the songs are measured again, with the hits that are already kept. */
    const val VERSION = 1

    private const val PIECE_MS = 10_000

    /** Two hits that are nearer are one for a hand. */
    private const val APART_MS = 90

    /** Two hits of a drum that are nearer are fast. */
    private const val FAST_MS = 240
    private const val GENRE = 0.25f

    /** Where each star after the first one begins. */
    private val STARS = floatArrayOf(0.30f, 0.47f, 0.60f, 0.71f)

    /** Only by its sound. Null if it has almost no hits. */
    fun heard(song: SongHits): Float? {
        var last = -APART_MS
        val hits = song.hits.filter { hit -> (hit.timeMs - last >= APART_MS).also { if (it) last = hit.timeMs } }
        if (hits.size < 10) return null
        val pieces = IntArray(hits.last().timeMs / PIECE_MS + 1)
        for (hit in hits) pieces[hit.timeMs / PIECE_MS]++
        val busy = pieces.sorted()[(pieces.size * 0.9f).toInt().coerceAtMost(pieces.lastIndex)] * 1000f / PIECE_MS
        val lastsMs = max(hits.last().timeMs - hits.first().timeMs, 1_000)
        val mean = hits.size * 1000f / lastsMs
        val blasts = (fast(song.drums[Drum.SNARE]) + fast(song.drums[Drum.KICK])) * 1000f / lastsMs
        val gaps = song.beats.zipWithNext { one, next -> next - one }.sorted()
        val beatsPerMinute = if (gaps.isEmpty()) 0f else 60_000f / gaps[gaps.size / 2].coerceAtLeast(1)
        val moves = song.hits.zipWithNext { one, next -> abs(next.height - one.height) }.average().toFloat()
        return 0.45f * part((busy + mean) / 2, 1f, 6.5f) + 0.35f * part(blasts, 0f, 6f) + 0.1f * part(beatsPerMinute, 60f, 180f) + 0.1f * part(moves, 0f, 0.2f)
    }

    private fun fast(hits: List<SoundHit>?): Int = hits.orEmpty().zipWithNext().count { (one, next) -> next.timeMs - one.timeMs < FAST_MS }

    private fun part(value: Float, from: Float, to: Float) = ((value - from) / (to - from)).coerceIn(0f, 1f)

    /** Without a genre that is known, only what is [heard] counts. */
    fun of(heard: Float, genres: Set<String>): Float = Genres.levelOf(genres)?.let { heard + (it - heard) * GENRE } ?: heard

    /** From 1 to 5, the same in any phone. */
    fun stars(difficulty: Float): Int = 1 + STARS.count { difficulty >= it }
}
