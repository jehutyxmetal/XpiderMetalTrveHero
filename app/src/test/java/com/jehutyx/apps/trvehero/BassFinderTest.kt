package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.BassFinder
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.SoundHit
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BassFinderTest {
    private val rate = 44_100
    private val samples = FloatArray(rate * 14)

    private fun put(at: Float, length: Float, sound: (Float) -> Float) {
        val from = (at * rate).toInt()
        for (index in 0 until (length * rate).toInt()) if (from + index < samples.size) samples[from + index] += sound(index / rate.toFloat())
    }

    private fun note(at: Float, length: Float, hz: Float, loud: Float) = put(at, length) { loud * sin(2 * PI.toFloat() * hz * it) * min(1f, it / 0.004f) * min(1f, (length - it) / 0.02f) }

    private fun kick(at: Float) = put(at, 0.12f) { 0.7f * exp(-it * 38f) * sin(2 * PI.toFloat() * 65f * it) }

    private fun find(kicks: List<Int> = emptyList()) = BassFinder(rate.toFloat()).run {
        add(samples, samples.size)
        finish(kicks.map { SoundHit(it, 1f, 0f, 50) })
    }

    @Test
    fun theBassIsHeardUnderAGuitar() {
        val low = listOf(41f, 55f, 49f, 73f)
        for (beat in 0 until 20) note(1f + beat * 0.6f, 0.5f, low[beat % 4], 0.35f)
        // Much faster, and much higher
        for (beat in 0 until 80) note(1f + beat * 0.15f, 0.13f, if (beat % 2 == 0) 880f else 1_175f, 0.35f)
        val found = find()
        for (beat in 0 until 20) assertTrue("note $beat in $found", found.any { abs(it.timeMs - (1_000 + beat * 600)) <= 45 })
        assertTrue("$found", found.size <= 26)
    }

    @Test
    fun theKickIsNotTheBass() {
        for (beat in 0 until 10) note(1f + beat * 1.2f, 0.5f, 55f, 0.35f)
        val kicks = (0 until 10).map { 1.8f + it * 1.2f }
        kicks.forEach(::kick)
        val times = kicks.map { (it * 1_000).toInt() }
        val all = find()
        val found = find(times)
        fun onKick(hits: List<SoundHit>) = times.count { time -> hits.any { abs(it.timeMs - time) < 60 } }
        println("kicks: ${onKick(all)} of ${times.size} without knowing them, ${onKick(found)} knowing them: $all")
        assertTrue(onKick(found) <= 2)
        assertEquals(10, (0 until 10).count { beat -> found.any { abs(it.timeMs - (1_000 + beat * 1_200)) <= 45 } })
    }

    @Test
    fun theBassIsKeptWithTheSong() {
        val all = List(40) { SoundHit(it * 300, 1f, 0.5f, 200) }
        val bass = List(20) { SoundHit(it * 600, 1f, 0.1f, 500) }
        val song = SongHits(20_000, all, emptyMap(), emptyList(), bass = bass)
        val read = SongHits.read(ByteArrayInputStream(ByteArrayOutputStream().also(song::write).toByteArray()))!!
        assertEquals(bass, read.bass)
        fun times(of: SongHits) = of.notes(Instrument.BASS, GameLevel.EXPERT).map { it.timeMs }.distinct()
        assertEquals(bass.map { it.timeMs }, times(read))
        // Without low notes it is played all the same
        assertEquals(all.map { it.timeMs }, times(SongHits(20_000, all, emptyMap(), emptyList())))
        assertEquals(4, Instrument.BASS.lanes(GameLevel.NORMAL))
    }
}
