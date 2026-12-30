package com.jehutyx.apps.trvehero.core.game

import kotlin.math.abs
import kotlin.math.roundToInt

/** Measures how loud each moment of a song is, to draw it. @param firstMs when the first sample sounds */
class WaveFinder(private val rate: Float, private val firstMs: Float) {
    private var steps = ByteArray(30_000)
    private var size = 0
    private var samples = 0L

    fun add(mono: FloatArray, count: Int) {
        for (index in 0 until count) {
            val step = ((firstMs + samples++ * 1_000.0 / rate) / STEP_MS).toInt()
            if (step < 0) continue
            if (step >= steps.size) steps = steps.copyOf(maxOf(step + 1, steps.size * 2))
            size = maxOf(size, step + 1)
            val loud = (abs(mono[index]) * Byte.MAX_VALUE).roundToInt().coerceAtMost(Byte.MAX_VALUE.toInt())
            if (loud > steps[step]) steps[step] = loud.toByte()
        }
    }

    /** One number from 0 to 127 for every [STEP_MS]. */
    fun finish(): ByteArray = steps.copyOf(size)

    companion object {
        const val STEP_MS = 10
    }
}
