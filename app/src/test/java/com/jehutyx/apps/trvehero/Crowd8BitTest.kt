package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.CrowdPose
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
}
