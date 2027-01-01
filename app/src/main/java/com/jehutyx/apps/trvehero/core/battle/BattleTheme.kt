package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.util.wavOf
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** The music of the battles, in 8 bits. Made here, so that no recording is needed. It goes round without a gap. */
object BattleTheme {
    const val RATE = 24_000
    private const val BARS = 8

    /** A quarter of a beat. */
    private const val STEP = RATE / 8
    private const val STEPS = BARS * 16

    /** As long as its beats, or they would move away from it each time around. */
    const val LENGTH_MS = STEPS * 125

    /** The lowest note of each bar: E, E, G, A, E, E, C, B. */
    private val roots = intArrayOf(40, 40, 43, 45, 40, 40, 36, 35)

    /** A gallop: one long and two short. */
    private val gallop = booleanArrayOf(true, false, true, true)

    /** What is sung over each bar, in eighths. Zero is silence, and a note that is repeated goes on. */
    private val melody = arrayOf(
        intArrayOf(64, 64, 67, 71, 71, 69, 67, 69), intArrayOf(71, 71, 71, 0, 67, 69, 67, 64),
        intArrayOf(67, 67, 71, 74, 74, 72, 71, 72), intArrayOf(76, 76, 74, 72, 71, 71, 69, 0),
        intArrayOf(64, 64, 67, 71, 71, 69, 67, 69), intArrayOf(76, 76, 76, 74, 71, 74, 71, 67),
        intArrayOf(72, 72, 71, 67, 64, 64, 67, 0), intArrayOf(71, 71, 75, 75, 78, 78, 75, 71)
    )

    fun samples(): ShortArray {
        val sound = FloatArray(STEPS * STEP)
        for (bar in 0 until BARS) {
            for (step in 0 until 16) {
                val from = (bar * 16 + step) * STEP
                if (gallop[step % 4]) {
                    val lasts = if (step % 4 == 0) 2 * STEP else STEP
                    sound.add(from, lasts, 0.3f) { time, _ -> triangle(time * pitch(roots[bar])) * 1.3f }
                    // The root and its fifth, like a guitar that is damped
                    sound.add(from, lasts, 0.08f) { time, part -> (square(time * pitch(roots[bar] + 12), 0.5f) + square(time * pitch(roots[bar] + 19), 0.5f)) * (1f - part) }
                }
            }
            var eighth = 0
            while (eighth < 8) {
                val note = melody[bar][eighth]
                var lasts = 1
                while (eighth + lasts < 8 && melody[bar][eighth + lasts] == note) lasts++
                if (note != 0) sound.add((bar * 16 + eighth * 2) * STEP, lasts * 2 * STEP, 0.16f) { time, part -> square(time * pitch(note), 0.25f) * (1f - 0.6f * part) }
                eighth += lasts
            }
        }
        val noise = Random(5).let { random -> FloatArray(RATE / 4) { random.nextFloat() * 2 - 1 } }
        // The drum is what is touched along with, so it is in all the beats
        for (beat in 0 until STEPS / 4) {
            sound.add(beat * 4 * STEP, RATE / 6, 0.75f) { time, _ -> triangle(150f / 30f * (1f - exp(-time * 30f)) + 48f * time) * exp(-time * 16f) }
            if (beat % 2 == 1) sound.add(beat * 4 * STEP, RATE / 6, 0.3f) { time, _ -> noise[(time * RATE).toInt()] * exp(-time * 22f) }
            sound.add(beat * 4 * STEP + 2 * STEP, RATE / 20, 0.1f) { time, _ -> noise[(time * RATE).toInt()] * exp(-time * 70f) }
        }
        val loudest = sound.maxOf { abs(it) }
        return ShortArray(sound.size) { (sound[it] / loudest * 0.6f * Short.MAX_VALUE).roundToInt().toShort() }
    }

    fun wav(): ByteArray = wavOf(samples(), RATE)

    /** @param voice by its time in seconds, and by its part from 0 to 1 */
    private inline fun FloatArray.add(from: Int, count: Int, volume: Float, voice: (Float, Float) -> Float) {
        for (index in 0 until count) {
            // Rises and falls at once, but not from one sample to the next, which would be a click
            val edge = minOf(index / 40f, (count - index) / 120f, 1f)
            this[from + index] += voice(index / RATE.toFloat(), index / count.toFloat()) * volume * edge
        }
    }

    private fun pitch(note: Int) = 440f * 2f.pow((note - 69) / 12f)
    private fun square(turns: Float, width: Float) = if (turns - turns.toInt() < width) 1f else -1f
    private fun triangle(turns: Float) = 4f * abs(turns - turns.toInt() - 0.5f) - 1f
}
