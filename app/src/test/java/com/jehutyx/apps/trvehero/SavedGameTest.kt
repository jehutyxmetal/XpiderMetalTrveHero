package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.SavedCareer
import com.jehutyx.apps.trvehero.core.game.SavedGame
import com.jehutyx.apps.trvehero.core.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedGameTest {
    private fun track(id: Long, title: String, artist: String = "A", durationMs: Long = 200_000) = Track(id, title, artist, "", durationMs, "", "")

    private val before = listOf(track(1, "Uno"), track(2, "Dos"), track(3, "Tres", "Unknown artist"), track(4, "Cuatro"))
    private val career = SavedCareer(
        mapOf("id" to "2", "name" to "Hielo", "money" to "50", "openedAtMs" to "9", "image" to "1.png"),
        listOf(mapOf("bandId" to "2", "gig" to "GARAGE-0", "songs" to "1,4,2", "stars" to "3", "score" to "70"), mapOf("bandId" to "2", "gig" to "BAR-0", "songs" to "", "stars" to "0", "score" to "0")),
        mapOf("bandId" to "2", "endings" to "a:WON")
    )
    private val game = SavedGame(
        mapOf("recent_songs" to "3,4", "hold" to "TAP"), listOf(career), listOf(mapOf("trackId" to "2", "level" to "HARD"), mapOf("trackId" to "4", "level" to "HARD")), before.map(SavedGame::songOf)
    )

    @Test
    fun theSongsAreFoundInAnotherPhone() {
        assertEquals(setOf(1L, 2L, 3L, 4L), game.named)
        // Other ids, one of them of another song, another language, and one that is not here
        val moved = game.on(listOf(track(2, "Uno"), track(9, "Dos", durationMs = 200_400), track(5, "Tres", "Artista desconocido"), track(6, "Cuatro", durationMs = 90_000)))
        assertEquals("2,9", moved.careers.single().gigs.first()["songs"])
        assertEquals(listOf("9"), moved.records.map { it["trackId"] })
        assertEquals(mapOf("recent_songs" to "5", "hold" to "TAP"), moved.settings)
        assertEquals(3, game.idsOn(before.take(3)).size)
        assertEquals(game, game.on(before))
    }

    @Test
    fun theOnesThatSoundTheSameAreToldApart() {
        val one = SavedGame(emptyMap(), emptyList(), emptyList(), listOf(SavedGame.songOf(track(1, "Intro", "B"))))
        assertEquals(mapOf(1L to 8L), one.idsOn(listOf(track(7, "Intro", "A"), track(8, "Intro", "B"))))
        // Nobody knows which one it is
        assertTrue(one.idsOn(listOf(track(7, "Intro", "A"), track(8, "Intro", "C"))).isEmpty())
    }

    @Test
    fun aCareerIsAddedOnlyOnce() {
        val here = career.withId(7)
        assertEquals(setOf("7"), (here.gigs + here.story!!).map { it["bandId"] }.toSet())
        assertTrue(career.isSameAs(here))
        // The chance gave it other songs, and a later version knows more of it
        assertTrue(career.isSameAs(here.copy(band = here.band + ("new" to "1") + ("image" to ""), gigs = here.gigs.map { it + ("songs" to "5") })))
        assertFalse(career.isSameAs(here.copy(band = here.band + ("money" to "51"))))
        assertFalse(career.isSameAs(here.copy(gigs = here.gigs.map { it + ("stars" to "4") })))
        assertFalse(career.isSameAs(here.copy(story = null)))
        assertFalse(career.isSameAs(here.copy(story = mapOf("bandId" to "7", "endings" to "a:LOST"))))
    }
}
