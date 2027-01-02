package com.jehutyx.apps.trvehero.core.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Finds what the bass plays: what begins among the low sounds of a song, without the blows of the kick. Both sound as low, but the
 * kick is over at once. It is as sure as it can be with all the instruments together: in metal many basses go with the guitar.
 *
 * @param startMs the moment of the song of the first sample
 */
class BassFinder(sampleRate: Float, startMs: Float = 0f) {
    private val finder = HitFinder(sampleRate, startMs)

    // Two in a row, for nothing of the guitar to be left
    private val filters = List(2) { LowPass(sampleRate) }
    private var low = FloatArray(0)

    /** Mono samples, from -1 to 1. */
    fun add(samples: FloatArray, count: Int) {
        if (low.size < count) low = FloatArray(count)
        for (index in 0 until count) low[index] = filters.fold(samples[index]) { sample, filter -> filter.next(sample) }
        finder.add(low, count)
    }

    /** @param kicks those of the same song */
    fun finish(kicks: List<SoundHit>): List<SoundHit> {
        val times = IntArray(kicks.size) { kicks[it].timeMs }
        fun isKick(hit: SoundHit): Boolean {
            val at = times.binarySearch(hit.timeMs).let { if (it >= 0) it else -it - 1 }
            return hit.sustainMs < SHORT_MS && listOf(at - 1, at).any { it in times.indices && abs(times[it] - hit.timeMs) <= NEAR_MS }
        }
        return finder.finish().filterNot(::isKick)
    }

    /** A filter of second order, without a peak. */
    private class LowPass(sampleRate: Float) {
        private val angle = (2 * PI * CUT_HZ / sampleRate).toFloat()
        private val width = sin(angle) / sqrt(2f)
        private val whole = 1 + width
        private val b = (1 - cos(angle)) / 2 / whole
        private val a1 = -2 * cos(angle) / whole
        private val a2 = (1 - width) / whole
        private var x1 = 0f
        private var x2 = 0f
        private var y1 = 0f
        private var y2 = 0f

        fun next(x: Float): Float {
            val y = b * (x + 2 * x1 + x2) - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x
            y2 = y1
            y1 = y
            return y
        }
    }

    private companion object {
        /** The highest note that a bass usually plays. */
        const val CUT_HZ = 240f
        const val SHORT_MS = 130
        const val NEAR_MS = 35
    }
}
