package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.HitFinder
import com.jehutyx.apps.trvehero.core.game.SoundHit
import com.jehutyx.apps.trvehero.core.game.StageShow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageShowTest {
    private fun hits(times: IntProgression, strength: Float) = times.map { SoundHit(it, strength, 0.5f, 0) }

    @Test
    fun itFollowsTheBeats() {
        val show = StageShow(listOf(1_000, 1_500, 2_000), emptyList())
        assertEquals(1f, show.beat(1_500f), 0.01f)
        assertEquals(1.5f, show.beat(1_750f), 0.01f)
        // It goes on before the first one and after the last one
        assertEquals(-1f, show.beat(500f), 0.01f)
        assertEquals(4f, show.beat(3_000f), 0.01f)
        assertEquals(1f, show.pulse(1_500f), 0.01f)
        assertTrue(show.pulse(1_900f) < 0.1f && show.pulse(500f) == 0f)
    }

    @Test
    fun theLightsNeverBeatMoreThanThreeTimesASecond() {
        val show = StageShow((0..20_000 step 286).toList(), emptyList())
        val lit = (0 until 20_000).filter { show.pulse(it.toFloat()) > 0.9f && show.pulse(it - 1f) < 0.9f }
        assertTrue("$lit", lit.size > 20 && lit.windowed(4).all { it.last() - it.first() >= 1_000 })
    }

    @Test
    fun aLoudPartHasMoreEnergy() {
        val show = StageShow(emptyList(), hits(0..19_900 step 400, 0.2f) + hits(20_000..40_000 step 200, 0.8f))
        assertTrue(show.energy(10_000f) < 0.3f && show.energy(30_000f) > 0.9f)
        assertTrue(show.energy(-3_000f) in 0f..1f && show.energy(900_000f) in 0f..1f)
    }

    @Test
    fun aSongWithNothingHasAStageToo() {
        val show = StageShow(emptyList(), emptyList())
        assertEquals(0f, show.energy(500f), 0f)
        assertEquals(0f, show.pulse(500f), 0f)
        assertTrue(show.beat(1_200f) > show.beat(600f))
    }

    @Test
    fun theBeatsOfASongAreFound() {
        val rate = 44_100
        val sound = FloatArray(rate * 20) { val since = it / rate.toFloat() % 0.5f; 0.6f * sin(2 * PI.toFloat() * 90f * since) * exp(-since * 30f) }
        val finder = HitFinder(rate.toFloat())
        finder.add(sound, sound.size)
        finder.finish()
        val beats = finder.beats.filter { it in 2_000..18_000 }
        assertTrue("$beats", beats.size in 30..34 && beats.all { val off = it % 500; minOf(off, abs(500 - off)) <= 35 })
    }
}
