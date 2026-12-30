package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.ui.editor.Grab
import com.jehutyx.apps.trvehero.ui.editor.TimelineView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineViewTest {
    private fun view(isWide: Boolean) = TimelineView(if (isWide) Size(800f, 452f) else Size(452f, 800f), isWide, lanes = 4, cursorMs = 5_000f, pxPerMs = 0.2f, unit = 1f)

    @Test
    fun aPlaceIsTheSameOneThereAndBack() {
        for (isWide in listOf(true, false)) for (lane in 0..3) for (timeMs in listOf(4_200f, 5_000f, 7_900f)) {
            val view = view(isWide)
            val point = view.point(timeMs, view.middle(lane))
            assertEquals(timeMs, view.timeAt(point), 0.01f)
            assertEquals(lane, view.laneAt(point))
        }
    }

    @Test
    fun theTimeGoesUpOrToTheRight() {
        assertTrue(view(false).point(6_000f, 0f).y < view(false).point(5_000f, 0f).y)
        assertTrue(view(true).point(6_000f, 0f).x > view(true).point(5_000f, 0f).x)
        // Over the wave there is no lane
        assertNull(view(true).laneAt(Offset(300f, 20f)))
        assertNull(view(false).laneAt(Offset(20f, 300f)))
    }

    @Test
    fun aFingerTakesTheNearestNote() {
        val near = GameNote(6_000, 1)
        val nearer = GameNote(6_120, 1)
        val long = GameNote(5_000, 2, 1_500)
        for (isWide in listOf(true, false)) {
            val view = view(isWide)
            val notes = listOf(long, near, nearer)
            assertEquals(nearer, view.noteAt(view.point(6_090f, view.middle(1)), notes))
            assertNull(view.noteAt(view.point(6_300f, view.middle(1)), notes))
            assertNull(view.noteAt(view.point(6_000f, view.middle(3)), notes))
            // By its tail too
            assertEquals(long, view.noteAt(view.point(6_400f, view.middle(2)), notes))
        }
    }

    @Test
    fun aNoteIsMovedByItsHeadAndStretchedByItsHandle() {
        val note = GameNote(6_000, 1)
        for (isWide in listOf(true, false)) {
            val view = view(isWide)
            assertEquals(Grab.NOTE, view.grab(view.point(6_000f, view.middle(1)), note, hasLength = true))
            assertEquals(Grab.END, view.grab(view.handle(note), note, hasLength = true))
            // Drums have none
            assertNull(view.grab(view.handle(note), note, hasLength = false))
            assertNull(view.grab(view.point(7_000f, view.middle(1)), note, hasLength = true))
            assertNull(view.grab(view.handle(note), null, hasLength = true))
        }
    }
}
