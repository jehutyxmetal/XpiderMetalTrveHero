package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameResult

/** A concert that is being played: some songs, one after another. */
class GigRun(val gig: Gig, val songs: List<Long>, val level: GameLevel) {
    /** By the place of its song. */
    private val results = LinkedHashMap<Int, GameResult>()

    /** The song that is played, or that comes next. */
    var index = 0
        private set

    /** How many times the crowd threw the band out. */
    var timesOut = 0
        private set

    val isOver: Boolean get() = index >= songs.size
    val score: Long get() = results.values.sumOf { it.score }

    fun finishSong(result: GameResult) {
        results[index] = result
        index++
    }

    /** For a song that can't be played: it doesn't count. */
    fun skipSong() {
        index++
    }

    fun throwOut() {
        timesOut++
    }

    /** Of all the notes of the concert together. 0 if nothing was played. */
    val stars: Int get() = starsOf(results.values)

    /** Of one of its songs. Null if it was not played. */
    fun starsOf(place: Int): Int? = results[place]?.let { starsOf(listOf(it)) }

    companion object {
        /** The accuracy for each star after the first one. A note that is only good is worth half of a perfect one. */
        private val STEPS = floatArrayOf(0.42f, 0.58f, 0.72f, 0.85f)

        fun starsOf(results: Collection<GameResult>): Int {
            val notes = results.sumOf { it.perfect + it.good + it.missed }
            if (notes == 0) return 0
            val accuracy = results.sumOf { it.perfect + it.good * 0.5 } / notes
            return 1 + STEPS.count { accuracy >= it }
        }
    }
}
