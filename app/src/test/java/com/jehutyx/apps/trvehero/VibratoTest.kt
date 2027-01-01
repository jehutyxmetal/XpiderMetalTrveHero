package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.Vibrato
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VibratoTest {
    private val rate = 48_000

    /** A note of 440 Hz, and the same an octave higher at the other side. */
    private fun note(at: Int, channel: Int) = 10_000f * sin(2 * PI * 440 * (channel + 1) * at / rate).toFloat()

    private fun play(seconds: Float, depth: (Int) -> Float): List<FloatArray> {
        val vibrato = Vibrato(rate, 2)
        return List((seconds * rate).toInt()) { at -> floatArrayOf(note(at, 0), note(at, 1)).also { vibrato.next(it, depth(at)) } }
    }

    /** The pitch of each turn of the note, by where it goes up through the middle. */
    private fun pitches(sound: List<FloatArray>): List<Double> {
        val ups = (1 until sound.size).filter { sound[it - 1][0] < 0f && sound[it][0] >= 0f }.map { it - sound[it][0] / (sound[it][0] - sound[it - 1][0]).toDouble() }
        return ups.zipWithNext { one, next -> rate / (next - one) }
    }

    @Test
    fun withoutAFingerTheSongIsTheSame() {
        val behind = Vibrato(rate, 2).behindFrames
        assertTrue("$behind", behind <= rate / 400)
        play(0.5f) { 0f }.forEachIndexed { at, frame -> if (at >= behind) for (channel in 0..1) assertEquals(note(at - behind, channel), frame[channel], 0f) }
    }

    @Test
    fun theFingerBendsThePitchUpAndDown() {
        val steady = pitches(play(1f) { 1f }.drop(rate / 4))
        assertTrue("${steady.min()} ${steady.max()}", steady.max() in 455.0..470.0 && steady.min() in 412.0..427.0)
        // It goes back to the same pitch, and to the same place: the notes stay in their time
        val behind = Vibrato(rate, 2).behindFrames
        val after = play(2f) { if (it < rate) 1f else 0f }
        for (at in rate * 3 / 2 until rate * 2) assertEquals(note(at - behind, 0), after[at][0], 0f)
    }

    @Test
    fun itNeverClicks() {
        val usual = (1 until rate).maxOf { abs(note(it, 1) - note(it - 1, 1)) }
        val sound = play(2f) { if (it / 6_000 % 2 == 0) 1f else 0f }.drop(200)
        assertTrue(sound.zipWithNext().all { (one, next) -> abs(next[1] - one[1]) < usual * 1.15f && abs(next[1]) < 11_000f })
    }
}
