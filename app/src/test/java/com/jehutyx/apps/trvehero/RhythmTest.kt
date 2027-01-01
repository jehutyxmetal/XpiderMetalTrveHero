package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Aim
import com.jehutyx.apps.trvehero.core.battle.BattleTheme
import com.jehutyx.apps.trvehero.core.battle.Pulse
import com.jehutyx.apps.trvehero.core.battle.Timing
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RhythmTest {
    private val frame = 16_000_000L

    @Test
    fun howNearATouchIs() {
        assertEquals(Timing.PERFECT, Timing.of(-50f))
        assertEquals(Timing.NEAR, Timing.of(51f))
        assertEquals(Timing.NEAR, Timing.of(-120f))
        assertEquals(Timing.MISS, Timing.of(121f))
    }

    @Test
    fun onlyTheFirstTouchForEachBlowCounts() {
        val aim = Aim(5, listOf(0), listOf(1_000f, 1_500f))
        assertNull(aim.tap(700f))
        assertEquals(Timing.MISS, aim.tap(800f))
        assertNull(aim.tap(1_000f))
        assertEquals(Timing.PERFECT, aim.tap(1_510f))
        assertEquals(listOf(Timing.MISS, Timing.PERFECT), aim.timings)
    }

    @Test
    fun aFeintShowsItselfInTime() {
        val aim = Aim(5, listOf(0), listOf(2_000f), feintMs = 1_000f)
        assertEquals(1_000f, aim.nextMs(600f))
        assertEquals(2_000f, aim.nextMs(701f))
        // Who believed it can still touch the one that is true
        assertNull(aim.tap(1_000f))
        assertEquals(Timing.PERFECT, aim.tap(2_000f))
        assertNull(aim.nextMs(2_100f))
    }

    @Test
    fun theBeatGoesOnWithoutMusic() {
        val pulse = Pulse()
        for (index in 0..100L) pulse.update(null, 1 + index * frame)
        assertEquals(1_600f, pulse.nowMs, 1f)
        // The phone stopped for ten seconds
        assertTrue(pulse.update(null, 1 + 100 * frame + 10_000_000_000L) < 1_750f)
    }

    /** Through its end and its beginning, and after a while without it. */
    @Test
    fun theBeatIsThatOfTheMusicAndNeverGoesBack() {
        val pulse = Pulse()
        var last = 0f
        for (index in 1..3_000L) {
            val ms = index * 16f
            val music = if (ms in 20_000f..23_333f) null else (ms + 180f) % BattleTheme.LENGTH_MS
            // The player tells it in jumps
            val now = pulse.update(music?.let { it - it % 20f }, index * frame)
            assertTrue("$last to $now", now >= last && now - last < 320f)
            last = now
            if (music == null || ms < 2_000f || ms in 23_000f..26_000f || ms % BattleTheme.LENGTH_MS in 15_700f..15_999f || ms % BattleTheme.LENGTH_MS < 400f) continue
            val off = (now - music + 250f).mod(Pulse.EVERY_MS) - 250f
            assertTrue("$off at $ms", abs(off) < 25f)
        }
        assertEquals(48_000f, last, 600f)
    }

    @Test
    fun theThemeIsAsLongAsItsBeatsAndHasThemAll() {
        val samples = BattleTheme.samples()
        assertEquals(BattleTheme.LENGTH_MS * BattleTheme.RATE / 1_000, samples.size)
        assertEquals(0f, BattleTheme.LENGTH_MS % (4 * Pulse.EVERY_MS))
        val beat = (Pulse.EVERY_MS * BattleTheme.RATE / 1_000).toInt()
        fun loud(from: Int) = (from until from + BattleTheme.RATE / 20).maxOf { abs(samples[it].toInt()) }
        for (from in samples.indices step beat) assertTrue("${from / beat}", loud(from) > 9_000)
        // Nothing jumps where it begins again
        assertTrue(abs(samples.first() - samples.last()) < 800)
    }
}
