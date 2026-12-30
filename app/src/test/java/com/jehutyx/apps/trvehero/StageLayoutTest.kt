package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.TapArea
import com.jehutyx.apps.trvehero.core.game.TapSize
import com.jehutyx.apps.trvehero.ui.game.StageLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageLayoutTest {
    private fun wide(lanes: Int, options: GameOptions = GameOptions(), size: Size = Size(880f, 400f)) = StageLayout(Density(1f), size, Instrument.GUITAR, lanes, options, isWide = true)

    @Test
    fun eachHandHasItsLanesInOrder() {
        assertEquals(listOf(0, 1, 1, 2), wide(3).pads.map { it.lane })
        assertEquals(listOf(0, 1, 2, 3), wide(4).pads.map { it.lane })
        // The one in the middle is of both
        assertEquals(listOf(0, 1, 2, 2, 3, 4), wide(5).pads.map { it.lane })
    }

    @Test
    fun whatIsDrawnIsWhatIsTouched() {
        for (level in GameLevel.entries) for (tapSize in TapSize.entries) for (area in TapArea.entries) {
            val layout = wide(level.lanes, GameOptions(size = tapSize, area = area))
            for (pad in layout.pads) assertEquals(pad.lane, layout.laneAt(pad.area.center.x, pad.area.center.y))
            for (lane in 0 until level.lanes) assertEquals(lane, layout.laneAt(layout.neck.x(lane + 0.5f, 1f), layout.neck.touchY))
        }
    }

    @Test
    fun aThumbFindsNoHolesAndNothingIsOutside() {
        for (size in listOf(Size(640f, 340f), Size(880f, 400f), Size(1_280f, 760f))) {
            val layout = wide(5, size = size)
            for (x in 0 until size.width.toInt()) assertTrue(layout.laneAt(x.toFloat(), size.height - 5f) != null)
            for (pad in layout.pads) {
                // As big as a finger needs, and under the score and the fury
                assertTrue(pad.area.width >= 48f && pad.area.height >= 48f)
                assertTrue(pad.area.top >= 148f && pad.area.right <= size.width + 0.1f)
            }
            assertTrue(layout.neck.touchY + layout.look.button.height / 2 <= size.height)
        }
    }

    @Test
    fun overThePadsThereIsNothingToTouch() {
        assertNull(wide(4).laneAt(20f, 20f))
        assertNull(wide(4).laneAt(860f, 20f))
        // The neck is touched from its far end, unless only the button counts
        assertEquals(2, wide(4).laneAt(480f, 20f))
        assertNull(wide(4, GameOptions(area = TapArea.BUTTON)).laneAt(480f, 20f))
    }

    @Test
    fun uprightTheNeckTakesTheWholeWidth() {
        val layout = StageLayout(Density(1f), Size(400f, 700f), Instrument.GUITAR, 4, GameOptions(), isWide = false)
        assertTrue(layout.pads.isEmpty())
        assertEquals(listOf(0, 1, 2, 3), listOf(50f, 150f, 250f, 350f).map { layout.laneAt(it, 100f) })
    }

    private fun drums(size: Size, tapSize: TapSize, isWide: Boolean) =
        StageLayout(Density(1f), size, Instrument.DRUMS, Drum.entries.size, GameOptions(size = tapSize), isWide)

    @Test
    fun eachDrumIsTouchedWhereItIsDrawn() {
        for (tapSize in TapSize.entries) for (size in listOf(Size(640f, 340f), Size(880f, 400f), Size(360f, 560f), Size(400f, 700f))) {
            val layout = drums(size, tapSize, isWide = size.width > size.height)
            for (pad in layout.pads) {
                assertEquals(pad.lane, layout.laneAt(pad.area.center.x, pad.area.center.y))
                assertTrue("${pad.area}", pad.area.width >= 48f && pad.area.height >= 48f && pad.area.bottom <= size.height + 0.1f)
            }
            for (drum in listOf(Drum.SNARE, Drum.CYMBAL)) {
                assertEquals(drum.ordinal, layout.laneAt(layout.neck.x(layout.neck.middle(drum.ordinal), 1f), layout.neck.touchY))
            }
        }
    }

    @Test
    fun theKickIsForAnyHand() {
        val lying = drums(Size(880f, 400f), TapSize.LARGE, isWide = true)
        assertEquals(listOf(Drum.SNARE, Drum.CYMBAL, Drum.KICK, Drum.KICK), lying.pads.map { Drum.entries[it.lane] })
        val upright = drums(Size(400f, 700f), TapSize.LARGE, isWide = false)
        for (x in listOf(10f, 200f, 390f)) assertEquals(Drum.KICK.ordinal, upright.laneAt(x, 690f))
        // Its button is not over the ones of the neck
        assertTrue(upright.pads.single().area.top >= upright.neck.touchY + upright.look.button.height / 2)
    }
}
