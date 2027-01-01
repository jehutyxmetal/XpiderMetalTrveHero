package com.jehutyx.apps.trvehero.core.game

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Makes a whole song tremble, as the string of a guitar under a finger that moves. It reads the sound a little behind, now
 * nearer and now farther, which bends its pitch. What comes out lasts exactly the same, so the notes stay in their time.
 */
class Vibrato(private val sampleRate: Int, private val channels: Int) {
    private val middle = (MIDDLE_SECONDS * sampleRate).toInt()
    private val reach = (REACH_SECONDS * sampleRate).coerceAtMost(middle - 2f)
    private val length = middle * 2 + 4
    private val line = FloatArray(length * channels)
    private var place = 0
    private var phase = 0.0
    private var depth = 0f

    /** How fast it gets to what is wanted, without a click. */
    private val step = 1f - exp(-1f / (SOFT_SECONDS * sampleRate))

    /** What it is always behind, to have room at both sides. */
    val behindFrames: Int get() = middle

    /** Changes one frame, with a sample for each channel. @param wanted how strong it has to be, from 0 to 1 */
    fun next(frame: FloatArray, wanted: Float) {
        for (channel in 0 until channels) line[place * channels + channel] = frame[channel]
        depth += (wanted - depth) * step
        if (wanted == 0f && depth < STILL) depth = 0f
        if (depth == 0f) {
            // As it came, and the next one begins from the middle
            phase = 0.0
            val from = (place - middle + length) % length
            for (channel in 0 until channels) frame[channel] = line[from * channels + channel]
        } else {
            phase = (phase + 2 * PI * TURNS / sampleRate) % (2 * PI)
            val behind = middle + reach * depth * sin(phase).toFloat()
            val whole = behind.toInt()
            val part = behind - whole
            fun at(back: Int, channel: Int) = line[(place - back + length) % length * channels + channel]
            for (channel in 0 until channels) {
                // A curve through four of them: a straight line would take the brightness away
                val before = at(whole - 1, channel)
                val one = at(whole, channel)
                val two = at(whole + 1, channel)
                val after = at(whole + 2, channel)
                val slope = (two - before) / 2
                val bend = before - 2.5f * one + 2 * two - after / 2
                val turn = (after - before) / 2 + 1.5f * (one - two)
                frame[channel] = ((turn * part + bend) * part + slope) * part + one
            }
        }
        place = (place + 1) % length
    }

    fun clear() {
        line.fill(0f)
        place = 0
        phase = 0.0
        depth = 0f
    }

    private companion object {
        /** Turns in a second. */
        const val TURNS = 6.0
        const val MIDDLE_SECONDS = 0.002f

        /** Almost a semitone up and down. */
        const val REACH_SECONDS = 0.0015f
        const val SOFT_SECONDS = 0.03f
        const val STILL = 0.002f
    }
}
