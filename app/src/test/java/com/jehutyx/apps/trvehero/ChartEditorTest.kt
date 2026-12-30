package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.editor.BeatGrid
import com.jehutyx.apps.trvehero.core.editor.ChartEditor
import com.jehutyx.apps.trvehero.core.editor.EditHistory
import com.jehutyx.apps.trvehero.core.editor.SavedNotes
import com.jehutyx.apps.trvehero.core.editor.Snap
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.WaveFinder
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartEditorTest {
    private val songMs = 60_000
    private val notes = listOf(GameNote(1_000, 0, 1_500), GameNote(2_000, 1), GameNote(4_000, 0))

    @Test
    fun aNoteGoesToItsPlace() {
        val placed = ChartEditor.put(notes, GameNote(3_000, 2), songMs)!!
        assertEquals(listOf(1_000, 2_000, 3_000, 4_000), placed.notes.map { it.timeMs })
        assertEquals(3, notes.size)
    }

    @Test
    fun twoNotesOfALaneAreNeverTogether() {
        assertNull(ChartEditor.put(notes, GameNote(4_050, 0), songMs))
        // In another lane they are a chord
        assertEquals(4, ChartEditor.put(notes, GameNote(4_000, 1), songMs)!!.notes.size)
        // A note is not in its own way
        assertEquals(4_050, ChartEditor.put(notes, GameNote(4_050, 0), songMs, instead = notes[2])!!.note.timeMs)
    }

    @Test
    fun aLongNoteLeavesRoomForTheNextOne() {
        val inside = ChartEditor.put(notes, GameNote(2_000, 0), songMs)!!
        assertEquals(GameNote(1_000, 0, 900), inside.notes.first())
        // Too little is left
        assertEquals(GameNote(1_000, 0), ChartEditor.put(notes, GameNote(1_300, 0), songMs)!!.notes.first())
        assertEquals(2_900, ChartEditor.put(notes, notes[0].copy(lengthMs = 9_000), songMs, instead = notes[0])!!.note.lengthMs)
        assertEquals(songMs, ChartEditor.put(notes, notes[2].copy(lengthMs = 90_000), songMs, instead = notes[2])!!.note.endMs)
    }

    @Test
    fun notesStayInTheSong() {
        assertEquals(0, ChartEditor.put(notes, GameNote(-500, 2), songMs)!!.note.timeMs)
        assertEquals(songMs - ChartEditor.LAST_TOUCH_MS, ChartEditor.put(notes, GameNote(99_000, 2), songMs)!!.note.timeMs)
    }

    @Test
    fun changesAreUndoneAndDoneAgain() {
        val history = EditHistory(1)
        history.add(2)
        history.add(2)
        history.add(3)
        history.undo()
        history.undo()
        assertEquals(1, history.current)
        assertFalse(history.canUndo)
        history.redo()
        assertEquals(2, history.current)
        history.add(4)
        assertFalse(history.canRedo)
        history.undo()
        assertEquals(2, history.current)
    }

    @Test
    fun theyAreKeptAsText() {
        assertEquals(notes, SavedNotes.read(SavedNotes.write(notes), lanes = 3))
        assertTrue(SavedNotes.read("", lanes = 3).isEmpty())
        // Damaged, or of a lane that is not there
        assertEquals(listOf(GameNote(5, 1)), SavedNotes.read("9,7,0;x;5,1,0;-3,0,0;4,1", lanes = 3))
    }

    @Test
    fun theyAreBroughtToTheBeat() {
        // It gets slower in the middle
        val grid = BeatGrid(listOf(1_000, 1_500, 2_000, 3_000))
        assertEquals(1_500, grid.snap(1_600, Snap.BEAT))
        assertEquals(1_750, grid.snap(1_700, Snap.HALF))
        assertEquals(2_250, grid.snap(2_200, Snap.QUARTER))
        assertEquals(2_333, grid.snap(2_300, Snap.THIRD))
        assertEquals(1_612, grid.snap(1_612, Snap.FREE))
        // Before the first one and after the last one too, but never before the song
        assertEquals(500, grid.snap(480, Snap.BEAT))
        assertEquals(3_500, grid.snap(3_600, Snap.BEAT))
        assertEquals(400, BeatGrid(listOf(400, 1_400)).snap(-90, Snap.BEAT))
    }

    @Test
    fun aStepGoesToTheNextLine() {
        val grid = BeatGrid(listOf(1_000, 1_500, 2_000))
        assertEquals(1_500, grid.step(1_000, Snap.BEAT, isForward = true))
        // Almost on the line is on it
        assertEquals(2_000, grid.step(1_490, Snap.BEAT, isForward = true))
        assertEquals(1_250, grid.step(1_500, Snap.HALF, isForward = false))
        assertEquals(1_010, grid.step(1_000, Snap.FREE, isForward = true))
        val lines = ArrayList<Pair<Float, Boolean>>()
        grid.lines(1_100f, 1_800f, Snap.HALF) { time, isBeat -> lines += time to isBeat }
        assertEquals(listOf(1_250f to false, 1_500f to true, 1_750f to false), lines)
    }

    @Test
    fun aSongWithoutBeatsIsFree() {
        val grid = BeatGrid(listOf(700))
        assertTrue(grid.isEmpty)
        assertEquals(1_234, grid.snap(1_234, Snap.BEAT))
        assertEquals(1_224, grid.step(1_234, Snap.BEAT, isForward = false))
    }

    @Test
    fun theWaveIsLoudWhereTheSongIs() {
        val finder = WaveFinder(rate = 48_000f, firstMs = 20f)
        val sound = FloatArray(48_000) { if (it < 24_000) 0f else sin(2 * PI * 440 * it / 48_000).toFloat() * 0.5f }
        finder.add(sound, 30_000)
        finder.add(sound.copyOfRange(30_000, 48_000), 18_000)
        val wave = finder.finish()
        assertEquals(102, wave.size)
        assertEquals(0, wave[51].toInt())
        assertTrue(wave.drop(52).all { it in 50..65 })
        val bytes = ByteArrayOutputStream().also { SongHits(1_000L, emptyList(), emptyMap(), listOf(3), wave).write(it) }.toByteArray()
        assertArrayEquals(wave, SongHits.read(bytes.inputStream())!!.wave)
        assertNull(SongHits.read(bytes.copyOf(bytes.size - 5).inputStream()))
    }
}
