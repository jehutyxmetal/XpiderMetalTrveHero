package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.Ending
import com.jehutyx.apps.trvehero.core.game.GameResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EndingTest {
    private fun result(accuracy: Float, missed: Int = 1) = GameResult(0L, accuracy, 0, 0, 0, missed, null)

    @Test
    fun seventyPercentIsEnoughToRock() {
        assertEquals(Ending.ROCK, Ending.of(result(1f)))
        assertEquals(Ending.ROCK, Ending.of(result(0.7f)))
        // It is shown as 70 %
        assertEquals(Ending.ROCK, Ending.of(result(0.696f)))
        assertEquals(Ending.RAISE, Ending.of(result(0.694f)))
        assertEquals(Ending.RAISE, Ending.of(result(0f)))
    }

    @Test
    fun nothingPlayedHasNoEnding() = assertNull(Ending.of(result(0f, missed = 0)))
}
