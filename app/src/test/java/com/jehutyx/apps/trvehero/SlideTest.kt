package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.NoteChart
import com.jehutyx.apps.trvehero.core.game.NoteState
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.game.SlideChart
import com.jehutyx.apps.trvehero.core.game.SlidePath
import com.jehutyx.apps.trvehero.core.game.SoundHit
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.ui.game.StageLayout
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideTest {
    private val notes = listOf(GameNote(1_000, 0), GameNote(1_500, 2), GameNote(2_000, 1, 1_000), GameNote(3_500, 2))
    private val path = SlidePath.of(notes)!!

    private fun session(chart: SlideChart) = GameSession(chart.notes, 5, slides = chart)
    private fun session(path: SlidePath = this.path) = session(SlideChart.of(path.notes, PlayStyle.PATH, GameLevel.NORMAL)!!)

    /** Plays as a phone does: a frame each 16 ms, and the finger tells where it is a little before. Null while it is lifted. */
    private fun GameSession.play(from: Int = 0, to: Int = 4_000, finger: (Float) -> Float?): Int {
        var lost = 0
        for (timeMs in from..to step 16) {
            follow(finger(timeMs - 5f), timeMs - 5f)
            lost += advance(timeMs.toFloat())
        }
        return lost
    }

    @Test
    fun theRibbonIsInTheMiddleWhenTheNotesCome() {
        for (note in notes) assertEquals(note.lane + 0.5f, path.at(note.timeMs.toFloat()), 0.001f)
        // It waits before the first one, on the long one and after the last one, and is half way at half the time
        assertEquals(0.5f, path.at(-500f), 0f)
        assertEquals(1.5f, path.at(2_999f), 0f)
        assertEquals(2.5f, path.at(9_000f), 0f)
        assertEquals(1.5f, path.at(1_250f), 0.001f)
    }

    private val hits = Random(7).let { chance ->
        List(900) { SoundHit(timeMs = 1_000 + it * 70 + chance.nextInt(30) + it / 40 * 900, strength = chance.nextFloat(), height = chance.nextFloat(), sustainMs = if (chance.nextInt(9) == 0) 900 else 0) }
    }

    @Test
    fun oneFingerCanFollowAnySong() {
        for (level in GameLevel.entries) {
            val chart = NoteChart.of(hits, level)
            val path = SlidePath.of(chart)!!
            // One for each time, and none is lost
            assertEquals(chart.map { it.timeMs }.distinct(), path.notes.map { it.timeMs })
            for ((one, next) in path.notes.zipWithNext()) {
                assertTrue("$one $next", one.endMs < next.timeMs)
                assertTrue("$level $one $next", abs(next.lane - one.lane) * SlidePath.LANE_MS <= next.timeMs - one.endMs)
            }
            val session = session(path)
            assertEquals(0, session.play(to = path.endMs + 500) { path.at(it) })
            assertEquals(level.name, 1f, session.result().accuracy, 0f)
            // A hand that is late still keeps most of them
            val late = session(path)
            late.play(to = path.endMs + 500) { path.at(it - 50f) }
            assertTrue("$level ${late.result()}", late.result().accuracy > 0.8f)
        }
        assertNull(SlidePath.of(emptyList()))
    }

    @Test
    fun ofAChordTheNearestNoteIsLeft() {
        val chords = SlidePath.of(listOf(GameNote(1_000, 3), GameNote(2_000, 0), GameNote(2_000, 2), GameNote(3_000, 0), GameNote(3_000, 2), GameNote(3_200, 4)))!!
        assertEquals(listOf(3, 2, 2, 4), chords.notes.map { it.lane })
        // Too soon for so far, and a long one leaves time for the next
        val quick = SlidePath.of(listOf(GameNote(1_000, 0, 900), GameNote(1_600, 4), GameNote(1_650, 0)))!!
        assertEquals(listOf(GameNote(1_000, 0, 470), GameNote(1_600, 1), GameNote(1_650, 1)), quick.notes)
    }

    @Test
    fun theNearerToTheMiddleTheBetter() {
        fun touches(off: Float) = session().apply { play { path.at(it) + off } }.result()
        assertEquals(4, touches(0.2f).perfect)
        assertEquals(4, touches(0.45f).good)
        assertEquals(4, touches(-0.45f).good)
        assertEquals(4, touches(0.9f).missed)
        assertNull(touches(0f).latenessMs)
    }

    @Test
    fun liftingTheFingerLosesOnlyWhatComesMeanwhile() {
        val session = session()
        val lost = session.play { if (it in 1_200f..1_700f) null else path.at(it) }
        assertEquals(1, lost)
        assertEquals(listOf(NoteState.HIT, NoteState.MISSED, NoteState.HIT, NoteState.HIT), path.notes.indices.map(session::stateOf))
        // Without any finger everything goes by
        assertEquals(4, session().play { null })
    }

    @Test
    fun aLongNoteIsPaidWhileTheFingerIsThere() {
        val whole = session().apply { play { path.at(it) } }
        assertEquals(500.0, whole.score.toDouble(), 2.0)
        // It is left for half of it, and then it goes on
        val half = session()
        half.play(to = 2_240) { path.at(it) }
        assertTrue(half.isHeld(1))
        half.play(from = 2_256, to = 2_736) { null }
        assertFalse(half.isHeld(1))
        half.play(from = 2_752) { path.at(it) }
        assertEquals(450.0, half.score.toDouble(), 4.0)
        assertEquals(0, half.result().missed)
    }

    @Test
    fun aQuickFingerIsSeenBetweenTwoFrames() {
        val session = session()
        session.follow(4.5f, 950f)
        session.advance(955f)
        // It went over the note from one side to the other
        session.follow(0f, 1_030f)
        session.advance(1_035f)
        assertEquals(1, session.result().perfect)
        assertEquals(listOf(Touch.PERFECT), session.takeSlid().map { it.touch })
        assertTrue(session.takeSlid().isEmpty())
    }

    @Test
    fun theFingerCanBeThereBeforeTheSong() {
        val session = session()
        session.follow(0.5f, -2_000f)
        for (timeMs in 0..1_010 step 16) session.advance(timeMs.toFloat())
        assertEquals(1, session.combo)
    }

    @Test
    fun theFingerIsWhereItIsDrawn() {
        val options = GameOptions()
        val tall = StageLayout(Density(1f), Size(400f, 700f), Instrument.GUITAR, 5, options, isWide = false, isSlide = true)
        assertEquals(0.5f, tall.trackAt(40f, 600f)!!.at(40f), 0.01f)
        assertEquals(5f, tall.trackAt(40f, 600f)!!.at(900f), 0f)
        val wide = StageLayout(Density(1f), Size(880f, 400f), Instrument.GUITAR, 5, options, isWide = true, isSlide = true)
        // Lying down each thumb has all the lanes
        assertEquals(listOf(0, 1, 2, 3, 4, 0, 1, 2, 3, 4), wide.pads.map { it.lane })
        for (pad in wide.pads) assertEquals(pad.lane + 0.5f, wide.trackAt(pad.area.center.x, pad.area.center.y)!!.at(pad.area.center.x), 0.01f)
        assertEquals(2.5f, wide.trackAt(440f, 300f)!!.at(440f), 0.01f)
        // The score and the fury are there
        assertNull(wide.trackAt(20f, 20f))
        assertNotNull(wide.trackAt(20f, 390f))
    }

    @Test
    fun theTapsKeepTheirRecords() {
        assertEquals("", PlayStyle.TAPS.suffix)
        assertEquals(listOf("", "_PATH", "_STRETCHES", "_MIXED"), PlayStyle.entries.map { it.suffix })
        assertEquals(PlayStyle.TAPS, PlayStyle.PATH.on(Instrument.DRUMS))
        assertEquals(PlayStyle.TAPS, GameOptions().style)
    }

    /** Touches what has to be touched, and slides through the rest. With [lifts] the finger goes up at the end of each path. */
    private fun GameSession.playWell(chart: SlideChart, lifts: Boolean = true, slides: Boolean = true) {
        val touched = chart.notes.withIndex().filterNot { chart.isSlid(it.index) }.map { it.value }
        var next = 0
        for (timeMs in 0..chart.notes.last().endMs + 500 step 10) {
            val now = timeMs.toFloat()
            while (next < touched.size && touched[next].timeMs <= timeMs) {
                val note = touched[next++]
                assertTrue("$note", press(note.lane, now) == Touch.PERFECT)
                follow(note.lane + 0.5f, now)
            }
            val path = chart.pathAt(now)
            if (path != null && slides) follow(path.at(now), now) else if (lifts) follow(null, now)
            advance(now)
        }
    }

    @Test
    fun everySongIsWholeInTheThreeStyles() {
        for (level in GameLevel.entries) for (style in PlayStyle.entries - PlayStyle.TAPS) {
            val notes = NoteChart.of(hits, level)
            val chart = SlideChart.of(notes, style, level)!!
            assertEquals(notes.map { it.timeMs }.distinct(), chart.notes.map { it.timeMs }.distinct())
            // What is touched in the mixed one has all its notes, also in chords
            if (style == PlayStyle.MIXED) assertEquals(notes.filter { note -> chart.paths.none { note.timeMs in it.startMs..it.endMs } }, chart.notes.filterIndexed { index, _ -> chart.pathOf(index) == null })
            for (path in chart.paths) assertEquals(path.notes, chart.notes.subList(path.first, path.first + path.notes.size))
            for ((one, next) in chart.paths.zipWithNext()) assertTrue(one.endMs < next.startMs)
            val session = session(chart)
            session.playWell(chart)
            assertEquals("$level $style", 1f, session.result().accuracy, 0f)
            assertEquals(chart.notes.size, session.result().bestCombo)
        }
        assertNull(SlideChart.of(NoteChart.of(hits, GameLevel.EASY), PlayStyle.TAPS, GameLevel.EASY))
        assertNull(SlideChart.of(emptyList(), PlayStyle.MIXED, GameLevel.EASY))
    }

    @Test
    fun aRestBeginsAnotherStretch() {
        val times = listOf(1_000, 1_500, 2_000, 2_601, 3_000, 5_000)
        val chart = SlideChart.of(times.map { GameNote(it, 1) }, PlayStyle.STRETCHES, GameLevel.NORMAL)!!
        assertEquals(listOf(1_000..2_000, 2_601..3_000), chart.paths.map { it.startMs..it.endMs })
        // The first of each one is touched, and so is the one that is alone
        assertEquals(listOf(false, true, true, false, true, false), times.indices.map(chart::isSlid))
        // What never stops has its rests where there is most room
        val long = SlideChart.of(List(40) { GameNote(1_000 + it * 240 + if (it >= 18) 100 else 0, 1) }, PlayStyle.STRETCHES, GameLevel.NORMAL)!!
        assertEquals(1_000 + 18 * 240 + 100, long.paths[1].startMs)
        assertTrue(long.paths.all { it.endMs - it.startMs <= SlideChart.LONG_STRETCH_MS })
    }

    @Test
    fun onlyQuickPassagesAreSlidInTheMixedOne() {
        fun row(from: Int, count: Int, everyMs: Int) = List(count) { GameNote(from + it * everyMs, it % 3) }
        val notes = row(1_000, 3, 200) + row(3_000, 5, 200) + row(6_000, 4, 900) + listOf(GameNote(10_000, 0), GameNote(10_000, 2)) + row(12_000, 4, 200) + GameNote(12_800, 1, 1_000) + GameNote(13_930, 1)
        val chart = SlideChart.of(notes, PlayStyle.MIXED, GameLevel.NORMAL)!!
        // Three are too few, and a long note is the end
        assertEquals(listOf(3_000..3_800, 12_000..13_800), chart.paths.map { it.startMs..it.endMs })
        assertEquals(notes.size, chart.notes.size)
    }

    @Test
    fun aStretchNeedsItsTouch() {
        val chart = SlideChart.of(List(5) { GameNote(1_000 + it * 400, 1) } + List(5) { GameNote(4_000 + it * 400, 1) }, PlayStyle.STRETCHES, GameLevel.NORMAL)!!
        // A finger that never goes up loses only the first of each one
        val lazy = session(chart)
        lazy.play(to = 6_500) { 1.5f }
        assertEquals(8, lazy.result().perfect)
        assertEquals(2, lazy.result().missed)
        // Touches without sliding have only the first ones
        val still = session(chart)
        still.playWell(chart, slides = false)
        assertEquals(2, still.result().perfect)
        assertEquals(8, still.result().missed)
    }

    @Test
    fun aPathCanBeTakenLate() {
        val chart = SlideChart.of(List(5) { GameNote(1_000 + it * 400, 1) }, PlayStyle.STRETCHES, GameLevel.NORMAL)!!
        val session = session(chart)
        // Too early, where there is no path yet, is a mistake
        assertEquals(Touch.MISS, session.press(1, 500f))
        session.advance(1_200f)
        // It has begun: neither a mistake nor a note
        assertNull(session.press(1, 1_200f))
        session.follow(1.5f, 1_200f)
        for (timeMs in 1_200..3_000 step 16) session.advance(timeMs.toFloat())
        assertEquals(4, session.combo)
        assertEquals(1, session.result().missed)
    }

    @Test
    fun aLongNoteThatIsTouchedEndsWithItsFinger() {
        val chart = SlideChart.of(listOf(GameNote(1_000, 0, 1_000), GameNote(4_000, 2)), PlayStyle.MIXED, GameLevel.NORMAL)!!
        val session = session(chart)
        session.press(0, 1_000f)
        session.follow(0.5f, 1_000f)
        // It can go out of its lane, as with the touches
        session.follow(3.5f, 1_200f)
        session.advance(1_500f)
        assertTrue(session.isHeld(0))
        session.release(0, 1_500f)
        assertEquals(NoteState.LET_GO, session.stateOf(0))
        assertEquals(150L, session.score)
    }
}
