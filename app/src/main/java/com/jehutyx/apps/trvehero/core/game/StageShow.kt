package com.jehutyx.apps.trvehero.core.game

import kotlin.math.exp

/** What the stage follows of a song: its beats, and how much happens in each moment. */
class StageShow(beats: List<Int>, hits: List<SoundHit>) {
    /** Light that comes and goes more than three times a second can be dangerous for some people, so of fast ones some are left out. */
    private val beats: IntArray = ArrayList<Int>().apply { for (beat in beats) if (isEmpty() || beat - last() >= LEAST_GAP_MS) add(beat) }.toIntArray()
    private val usualGapMs: Float = this.beats.toList().zipWithNext { one, next -> next - one }.sorted().let { it.getOrNull(it.size / 2)?.toFloat() ?: 600f }
    private val energies: FloatArray

    init {
        val steps = FloatArray((hits.lastOrNull()?.timeMs ?: 0) / STEP_MS + 1)
        for (hit in hits) steps[hit.timeMs / STEP_MS] += hit.strength
        val smooth = FloatArray(steps.size) { step ->
            val near = maxOf(0, step - AROUND)..minOf(steps.lastIndex, step + AROUND)
            near.sumOf { steps[it].toDouble() }.toFloat() / (AROUND * 2 + 1)
        }
        // What is loud in this song, for a quiet one to have its show too
        val loud = smooth.sorted()[(smooth.size * 0.9f).toInt().coerceAtMost(smooth.lastIndex)]
        energies = FloatArray(smooth.size) { if (loud <= 0f) 0f else (smooth[it] / loud).coerceAtMost(1f) }
    }

    /** How many beats there have been, with the part of the one that goes on: its whole part changes on each beat. */
    fun beat(timeMs: Float): Float {
        if (beats.isEmpty()) return timeMs / usualGapMs
        val index = last(timeMs)
        if (index < 0) return (timeMs - beats.first()) / usualGapMs
        if (index == beats.lastIndex) return index + (timeMs - beats.last()) / usualGapMs
        return index + (timeMs - beats[index]) / (beats[index + 1] - beats[index])
    }

    /** 1 on a beat, and then less and less until the next one. */
    fun pulse(timeMs: Float): Float {
        val index = last(timeMs)
        return if (index < 0) 0f else exp(-(timeMs - beats[index]) / PULSE_MS)
    }

    /** From 0, when nothing sounds, to 1 in the loudest parts. */
    fun energy(timeMs: Float): Float {
        val place = (timeMs / STEP_MS - 0.5f).coerceIn(0f, energies.lastIndex.toFloat())
        val step = place.toInt()
        val next = minOf(step + 1, energies.lastIndex)
        return energies[step] + (energies[next] - energies[step]) * (place - step)
    }

    private fun last(timeMs: Float): Int {
        val found = beats.binarySearch(timeMs.toInt())
        return if (found >= 0) found else -found - 2
    }

    private companion object {
        const val LEAST_GAP_MS = 340
        const val PULSE_MS = 150f
        const val STEP_MS = 500
        const val AROUND = 2
    }
}
