package com.jehutyx.apps.trvehero.core.editor

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** To what the notes are brought. @property parts of each beat. 0 for nothing */
enum class Snap(val parts: Int) { FREE(0), BEAT(1), HALF(2), THIRD(3), QUARTER(4) }

/** The beats of a song and their parts. They go on before the first one and after the last one. */
class BeatGrid(private val beats: List<Int>) {
    /** Without beats nothing can be brought to them. */
    val isEmpty: Boolean = beats.size < 2
    private val usualGapMs: Double = if (isEmpty) 0.0 else beats.zipWithNext { one, next -> next - one }.sorted().let { it[it.size / 2] }.coerceAtLeast(1).toDouble()

    /** How many beats there have been, with the part of the one that goes on. */
    private fun placeOf(timeMs: Double): Double {
        if (timeMs <= beats.first()) return (timeMs - beats.first()) / usualGapMs
        if (timeMs >= beats.last()) return beats.lastIndex + (timeMs - beats.last()) / usualGapMs
        val found = beats.binarySearch(floor(timeMs).toInt())
        val index = if (found >= 0) found else -found - 2
        return index + (timeMs - beats[index]) / (beats[index + 1] - beats[index])
    }

    private fun timeAt(place: Double): Double {
        if (place <= 0) return beats.first() + place * usualGapMs
        if (place >= beats.lastIndex) return beats.last() + (place - beats.lastIndex) * usualGapMs
        val index = place.toInt()
        return beats[index] + (place - index) * (beats[index + 1] - beats[index])
    }

    fun snap(timeMs: Int, snap: Snap): Int {
        if (isEmpty || snap == Snap.FREE) return timeMs
        val near = timeAt((placeOf(timeMs.toDouble()) * snap.parts).roundToInt() / snap.parts.toDouble()).roundToInt()
        // Before the beginning there is nothing
        return if (near >= 0) near else timeAt(ceil(placeOf(0.0) * snap.parts) / snap.parts).roundToInt()
    }

    /** The next line, or the one before, for a note that can be a little out of them. */
    fun step(timeMs: Int, snap: Snap, isForward: Boolean): Int {
        if (isEmpty || snap == Snap.FREE) return timeMs + if (isForward) FREE_STEP_MS else -FREE_STEP_MS
        val line = placeOf(timeMs.toDouble()) * snap.parts
        val next = if (isForward) floor(line + ALMOST) + 1 else ceil(line - ALMOST) - 1
        return timeAt(next / snap.parts).roundToInt()
    }

    /** Calls [draw] for each line from [fromMs] to [toMs], with whether it is a whole beat. */
    inline fun lines(fromMs: Float, toMs: Float, snap: Snap, draw: (timeMs: Float, isBeat: Boolean) -> Unit) {
        if (isEmpty) return
        val parts = maxOf(1, snap.parts)
        for (line in lineAfter(fromMs, parts)..lineBefore(toMs, parts)) draw(lineTime(line, parts), line.mod(parts) == 0)
    }

    @PublishedApi internal fun lineAfter(timeMs: Float, parts: Int): Int = ceil(placeOf(timeMs.toDouble()) * parts).toInt()
    @PublishedApi internal fun lineBefore(timeMs: Float, parts: Int): Int = floor(placeOf(timeMs.toDouble()) * parts).toInt()
    @PublishedApi internal fun lineTime(line: Int, parts: Int): Float = timeAt(line / parts.toDouble()).toFloat()

    companion object {
        const val FREE_STEP_MS = 10
        private const val ALMOST = 0.05
    }
}
