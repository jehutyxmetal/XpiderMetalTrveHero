package com.jehutyx.apps.trvehero

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.ui.game.Atmosphere
import com.jehutyx.apps.trvehero.ui.game.Backdrop
import com.jehutyx.apps.trvehero.ui.game.FAR_NECK
import com.jehutyx.apps.trvehero.ui.game.lamps
import com.jehutyx.apps.trvehero.ui.theme.Neon
import com.jehutyx.apps.trvehero.ui.theme.NeonLanes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeckContrastTest {
    /** Even over pure white, the light edge of each note has the 3 to 1 that is asked for what isn't text. */
    @Test
    fun theNotesAreSeenOverEachPlace() {
        for (backdrop in Backdrop.entries) for (number in 0 until Gig.IN_EACH) {
            val venue = Venue.entries.first { Backdrop.of(it) == backdrop }
            val tint = Atmosphere.of(Gig(venue, number)).tint
            val place = Neon.Obsidian.copy(alpha = backdrop.dim).compositeOver(tint)
            val neck = Neon.Obsidian.copy(alpha = FAR_NECK).compositeOver(place)
            for (glass in NeonLanes) {
                val contrast = (glass.light.luminance() + 0.05f) / (neck.luminance() + 0.05f)
                assertTrue("$backdrop $number ${glass.base}: $contrast", contrast >= 3f)
            }
        }
    }

    @Test
    fun noTwoConcertsOfAPlaceAreAlike() {
        for (venue in Venue.entries) {
            val all = (0 until Gig.IN_EACH).map { Atmosphere.of(Gig(venue, it)) }
            assertEquals(Gig.IN_EACH, all.map { it.weather }.toSet().size)
            assertEquals(Gig.IN_EACH, all.map { it.tint }.toSet().size)
        }
    }

    @Test
    fun theLampsAreInThePicture() {
        for (lamp in Backdrop.entries.flatMap { it.lamps }) assertTrue("$lamp", lamp.x in 0f..1f && lamp.y in 0f..1f && lamp != Offset.Zero)
    }
}
