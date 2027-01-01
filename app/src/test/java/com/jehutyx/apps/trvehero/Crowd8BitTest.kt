package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.CrowdPose
import com.jehutyx.apps.trvehero.core.game.Fight
import com.jehutyx.apps.trvehero.core.game.Passerby
import com.jehutyx.apps.trvehero.core.game.crowdPose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Crowd8BitTest {
    private fun pose(beat: Float = 4.5f, joy: Float = 0f, isFurious: Boolean = false, isAngry: Boolean = false, late: Float = 0.5f) =
        crowdPose(beat, joy, isFurious, isAngry, shy = 0.5f, late = late)

    @Test fun `they step with the beat`() {
        assertEquals(CrowdPose.WALK, pose(beat = 4.5f))
        assertEquals(CrowdPose.RUN, pose(beat = 5.5f))
    }

    @Test fun `arms go up when they like it`() {
        assertEquals(CrowdPose.ARMS_UP, pose(joy = 0.6f))
        assertNotEquals(CrowdPose.ARMS_UP, pose(joy = 0.4f))
    }

    @Test fun `sticks are only for a bad concert`() {
        assertEquals(CrowdPose.STICK, pose(isAngry = true, late = 0.1f))
        for (beat in 0..20) for (late in listOf(0.1f, 0.5f, 0.9f)) for (isFurious in listOf(true, false))
            assertNotEquals(CrowdPose.STICK, pose(beat / 2f, 1f, isFurious, late = late))
    }

    @Test fun `all of them pass by sooner or later, and go the whole way`() {
        val seen = HashSet<Pair<Boolean, Int>>()
        var before: Passerby? = null
        for (timeMs in 0L..9_000_000L step 300) {
            val one = Passerby.at(timeMs)
            if (one != null) {
                assertTrue(one.part in 0f..1f)
                seen += one.isAnimal to one.who
                before?.takeIf { timeMs % 9_000 != 0L }?.let { assertTrue(one.part > it.part) }
            }
            before = one
        }
        assertEquals(Passerby.PEOPLE + Passerby.ANIMALS, seen.size)
    }

    @Test fun `a fight has two different ones, and ends with one on the floor`() {
        for (side in 0..1) {
            var fights = 0
            var before: Fight? = null
            val poses = HashSet<CrowdPose>()
            for (timeMs in 0L..1_300_000L step 20) {
                val fight = Fight.at(timeMs, side)
                assertEquals(fight, Fight.at(timeMs, side))
                if (fight != null) {
                    if (before == null) { fights++; poses.clear() }
                    poses += fight.fighters.map { it.pose }
                    for (one in fight.fighters) assertTrue(one.who in 0 until Passerby.PEOPLE)
                    assertEquals(fight.fighters.size, fight.fighters.map { it.who }.toSet().size)
                    // Nobody jumps from one place to another
                    for (one in fight.fighters) before?.fighters?.find { it.who == one.who }?.let { assertTrue(kotlin.math.abs(it.x - one.x) < 7f) }
                } else if (before != null) assertTrue(CrowdPose.DOWN in poses && CrowdPose.HURT in poses && CrowdPose.ARMS_UP in poses)
                before = fight
            }
            // Of a hundred chances. It is null between one fight and the next one, so none is counted twice
            assertTrue("$fights", fights in 60..90)
        }
    }

    @Test fun `sometimes there are fights at both sides`() {
        val both = (0L..1_300_000L step 500).count { (Fight.at(it, 0)?.fighters?.size ?: 0) + (Fight.at(it, 1)?.fighters?.size ?: 0) == 4 }
        assertTrue(both > 0)
    }
}
