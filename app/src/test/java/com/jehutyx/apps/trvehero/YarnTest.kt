package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.ui.game.StageLayout
import com.jehutyx.apps.trvehero.ui.theme.HuicholScheme
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YarnTest {
    private fun contrast(one: Color, other: Color): Float {
        val (dark, light) = listOf(one.luminance(), other.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun theFigureOfEachNoteIsReadOverIt() {
        for (yarn in Yarns.lanes + Yarns.drums) assertTrue(contrast(Yarns.Ink, yarn.light) >= 4.5f)
    }

    @Test
    fun theTextsOfTheMenusAreRead() = with(HuicholScheme) {
        for (back in listOf(background, surfaceContainerLow, surfaceContainer, surfaceVariant)) for (text in listOf(onSurface, onSurfaceVariant, primary, error)) assertTrue(contrast(back, text) >= 4.5f)
        assertTrue(contrast(primary, onPrimary) >= 4.5f)
        // The edge of what is touched
        assertTrue(contrast(background, outline) >= 3f)
    }

    @Test
    fun eachLaneIsSeenOverTheNeck() {
        for (yarn in Yarns.lanes) assertTrue(contrast(Yarns.Ink, yarn.base) >= 3f)
    }

    @Test
    fun eachLaneHasItsColorAndItsFigure() {
        val most = GameLevel.entries.maxOf { it.lanes }
        assertEquals(most, Yarns.lanes.take(most).map { it.base }.distinct().size)
        assertEquals(most, List(most) { Motif.of(it) }.distinct().size)
        assertEquals(Drum.entries.size, Yarns.drums.distinct().size)
    }

    @Test
    fun theStyleDoesNotChangeWhatIsTouched() {
        for (instrument in Instrument.entries) for ((size, isWide) in listOf(Size(400f, 700f) to false, Size(880f, 400f) to true)) {
            val (yarn, plain) = listOf(ArtStyle.HUICHOL, ArtStyle.NOTHING).map {
                StageLayout(Density(1f), size, instrument, if (instrument == Instrument.DRUMS) Drum.entries.size else 5, GameOptions(art = it), isWide)
            }
            for (x in 0 until size.width.toInt() step 7) for (y in 0 until size.height.toInt() step 7) {
                assertEquals(plain.laneAt(x.toFloat(), y.toFloat()), yarn.laneAt(x.toFloat(), y.toFloat()))
            }
        }
    }
}
