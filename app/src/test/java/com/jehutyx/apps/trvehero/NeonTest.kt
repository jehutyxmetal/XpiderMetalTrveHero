package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.NoteStyle
import com.jehutyx.apps.trvehero.ui.game.StageLayout
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Neon
import com.jehutyx.apps.trvehero.ui.theme.NeonDrums
import com.jehutyx.apps.trvehero.ui.theme.NeonLanes
import com.jehutyx.apps.trvehero.ui.theme.NeonLost
import com.jehutyx.apps.trvehero.ui.theme.NeonScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeonTest {
    private fun contrast(one: Color, other: Color): Float {
        val (dark, light) = listOf(one.luminance(), other.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun theTextsOfTheButtonsAreRead() {
        for (color in listOf(Neon.Green, Neon.Turquoise)) assertTrue(contrast(color, Neon.Obsidian) >= 4.5f)
        // The most colored end of the ones that are not the main one
        for (color in listOf(Neon.Turquoise, Neon.Crimson, Neon.Solar, Neon.Marigold, Neon.Green)) assertTrue(contrast(lerp(Neon.Obsidian, color, 0.3f), Neon.Text) >= 4.5f)
    }

    @Test
    fun theRoundButtonsAreSeen() {
        for (color in listOf(Neon.Turquoise, Neon.Crimson, Neon.Solar, Neon.Marigold)) {
            assertTrue(contrast(color, Neon.Obsidian) >= 3f)
            assertTrue(contrast(color.copy(alpha = 0.2f).compositeOver(Neon.Obsidian), Neon.Text) >= 4.5f)
        }
    }

    @Test
    fun theTitlesAreReadInAllTheirColors() {
        for (color in listOf(Neon.Solar, Neon.Marigold, Neon.Peyote, Neon.Turquoise)) assertTrue(contrast(color, Neon.Obsidian) >= 4.5f)
    }

    @Test
    fun whatIsChosenAndWhatIsWrittenAreRead() {
        assertTrue(contrast(Neon.Solar.copy(alpha = 0.2f).compositeOver(Neon.Obsidian), Neon.Solar) >= 4.5f)
        assertTrue(contrast(Color.White.copy(alpha = 0.05f).compositeOver(Neon.Obsidian), Neon.QuietText) >= 4.5f)
        assertTrue(contrast(Neon.Hint.compositeOver(Neon.Obsidian), Neon.Obsidian) >= 4.5f)
    }

    @Test
    fun theFigureOfEachNoteIsReadOverIt() {
        for (bead in NeonLanes + NeonDrums) assertTrue(contrast(bead.light, Neon.Obsidian) >= 4.5f)
    }

    @Test
    fun eachLaneHasItsColor() {
        assertEquals(NeonLanes.size, NeonLanes.map { it.base }.distinct().size)
        assertEquals(Drum.entries.size, NeonDrums.distinct().size)
        assertTrue(GameLevel.entries.maxOf { it.lanes } <= NeonLanes.size)
    }

    @Test
    fun eachLaneIsSeenOverTheNeck() {
        for (bead in NeonLanes + NeonLost) assertTrue(contrast(bead.base, Neon.Obsidian) >= 3f)
    }

    @Test
    fun theFuryThatIsReadyIsRead() {
        for (back in listOf(Neon.Marigold, Neon.Solar)) assertTrue(contrast(back, Neon.Obsidian) >= 4.5f)
    }

    @Test
    fun theTextsOfTheMenusAreRead() = with(NeonScheme) {
        for (back in listOf(background, surfaceContainerLow, surfaceContainer, surfaceVariant)) for (text in listOf(onSurface, onSurfaceVariant, primary, error)) assertTrue(contrast(back, text) >= 4.5f)
        assertTrue(contrast(primary, onPrimary) >= 4.5f)
        // The edge of what is touched
        assertTrue(contrast(background, outline) >= 3f)
    }

    @Test
    fun eachLaneHasItsFigure() {
        val most = GameLevel.entries.maxOf { it.lanes }
        assertEquals(most, List(most) { Motif.of(it) }.distinct().size)
    }

    @Test
    fun theStyleOfTheNotesDoesNotChangeWhatIsTouched() {
        for (instrument in Instrument.entries) for ((size, isWide) in listOf(Size(400f, 700f) to false, Size(880f, 400f) to true)) {
            val (outlined, figures) = NoteStyle.entries.map {
                StageLayout(Density(1f), size, instrument, if (instrument == Instrument.DRUMS) Drum.entries.size else 5, GameOptions(notes = it), isWide)
            }
            for (x in 0 until size.width.toInt() step 7) for (y in 0 until size.height.toInt() step 7) {
                assertEquals(outlined.laneAt(x.toFloat(), y.toFloat()), figures.laneAt(x.toFloat(), y.toFloat()))
            }
        }
    }
}
