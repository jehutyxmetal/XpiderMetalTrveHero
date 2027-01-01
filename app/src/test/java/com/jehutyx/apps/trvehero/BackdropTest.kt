package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Size
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.ui.game.Backdrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackdropTest {
    private val pictures = mapOf(
        Backdrop.GARAGE to Size(2000f, 1125f), Backdrop.BAR to Size(2000f, 1125f), Backdrop.CLUB to Size(2000f, 1125f), Backdrop.THEATER to Size(2000f, 1500f), Backdrop.ARENA to Size(1600f, 2000f),
        Backdrop.FESTIVAL to Size(2000f, 1125f)
    )

    @Test
    fun eachPlaceHasItsPicture() {
        assertEquals(listOf(Backdrop.GARAGE, Backdrop.BAR, Backdrop.CLUB, Backdrop.THEATER, Backdrop.ARENA, Backdrop.FESTIVAL), Venue.entries.map { Backdrop.of(it) })
        assertNull(Backdrop.of(null))
    }

    @Test
    fun thePictureLeavesNoHoleAndKeepsItsShape() {
        for ((backdrop, picture) in pictures) for (screen in listOf(Size(1080f, 2400f), Size(1080f, 1920f), Size(1600f, 2560f), Size(2400f, 1080f), Size(2560f, 1600f))) {
            val isWide = screen.width > screen.height
            val floor = screen.height * if (isWide) 0.44f else 0.335f
            val area = backdrop.place(picture, screen, floor)
            assertTrue(area.left < 0f && area.right > screen.width && area.top <= 0f)
            // Under it all is dark already
            assertTrue("$backdrop $screen", area.bottom >= screen.height * if (isWide) 0.62f else 0.405f)
            assertEquals(picture.width / picture.height, area.width / area.height, 0.001f)
            if (!isWide) assertEquals(floor, area.top + area.height * backdrop.ground, 0.5f)
        }
    }
}
