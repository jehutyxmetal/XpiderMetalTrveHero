package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Member
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.StageNames
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineupTest {
    private val usual = Lineup()

    @Test
    fun everyPostHasSomethingToPlayFromTheBeginning() {
        for (post in Post.entries) {
            assertEquals(1, Tool.of(post).count { it.isOpen(0) })
            // The one that sings, only sings
            if (post == Post.SINGER) assertEquals(listOf(Tool.MICROPHONE), Tool.of(post)) else assertTrue(Tool.of(post).size >= 2)
            assertEquals(Tool.of(post).first(), usual.of(post).tool)
        }
        assertEquals(Cast.SIZE, Cast.order.toSet().size)
    }

    @Test
    fun allCanBeOpenedBeforeTheLastPlace() {
        // Without needing all the stars of the places before
        for (tool in Tool.entries) assertTrue(tool.from.stars <= tool.from.ordinal * Gig.IN_EACH * 5)
        assertTrue(Tool.entries.all { it.from < Venue.FESTIVAL })
    }

    @Test
    fun anInstrumentEvolvesWithTheStarsWonWithIt() {
        var lineup = usual
        val seen = mutableListOf(lineup.of(Post.GUITARIST).evolution)
        repeat(10) {
            lineup = lineup.after(5)
            seen += lineup.of(Post.GUITARIST).evolution
        }
        assertEquals(Evolution.entries, seen.distinct())
        assertEquals(Evolution.CELESTIAL, lineup.best(Tool.DRUMS))
        assertEquals(Evolution.COMMON, lineup.best(Tool.VIOLIN))
    }

    @Test
    fun whoPrefersAnOldOneKeepsIt() {
        val lineup = usual.after(5).after(5).play(Post.BASSIST, Tool.BASS, Evolution.COMMON, stars = 10).after(5).after(5)
        assertEquals(Evolution.COMMON, lineup.of(Post.BASSIST).evolution)
        assertEquals(Evolution.NORDIC, lineup.best(Tool.BASS))
        assertEquals(Evolution.NORDIC, lineup.of(Post.DRUMMER).evolution)
    }

    @Test
    fun onlyWhatIsOpenAndOfThePostIsPlayed() {
        assertEquals(usual, usual.play(Post.GUITARIST, Tool.VIOLIN, Evolution.COMMON, stars = 4))
        assertEquals(usual, usual.play(Post.SINGER, Tool.VIOLIN, Evolution.COMMON, stars = 90))
        assertEquals(usual, usual.play(Post.GUITARIST, Tool.GUITAR, Evolution.HUICHOL, stars = 90))
        assertEquals(Tool.VIOLIN, usual.play(Post.GUITARIST, Tool.VIOLIN, Evolution.COMMON, stars = 5).of(Post.GUITARIST).tool)
    }

    @Test
    fun nobodyIsTwiceInTheBand() {
        val lineup = usual.cast(Post.SINGER, 20).cast(Post.DRUMMER, 20)
        assertEquals(20, lineup.of(Post.DRUMMER).who)
        assertEquals(usual.of(Post.DRUMMER).who, lineup.of(Post.SINGER).who)
        assertEquals(5, Post.entries.map { lineup.of(it).who }.toSet().size)
    }

    @Test
    fun itIsReadAsItWasKept() {
        val lineup = usual.cast(Post.SINGER, 3).after(5).after(4).copy(leader = Post.DRUMMER)
        assertEquals(lineup, Lineup.of(lineup.membersText, lineup.wonText))
        assertEquals(usual, Lineup.of("", ""))
        // One kept when they were four
        assertEquals(usual, Lineup.of("49:GUITAR:COMMON,50:BASS:COMMON,51:MICROPHONE:COMMON,52:DRUMS:COMMON", ""))
        // Something broken is not lost for all
        val half = Lineup.of("2:GUITAR:COMMON,x:BASS:COMMON,900:FLUTE:COMMON,4:GUITAR:COMMON", "GUITAR:7,WHAT:3,BASS")
        assertEquals(Member(2, Tool.GUITAR), half.of(Post.GUITARIST))
        assertEquals(usual.of(Post.DRUMMER), half.of(Post.DRUMMER))
        assertEquals(mapOf(Tool.GUITAR to 7), half.won)
    }

    @Test
    fun aNameIsKeptWhateverIsInIt() {
        val lineup = usual.call(Post.SINGER, "Ñ:a,b %+ 🤘").call(Post.DRUMMER, "x".repeat(60))
        assertEquals(StageNames.LONGEST, lineup.of(Post.DRUMMER).name.length)
        assertEquals(lineup, Lineup.of(lineup.membersText, lineup.wonText))
        // One kept before there were names
        assertEquals("", Lineup.of("2:GUITAR:COMMON", "").of(Post.GUITARIST).name)
    }

    @Test
    fun whoHasNoNameGetsOneOfTheirOwn() {
        repeat(200) { seed ->
            val lineup = usual.call(Post.SINGER, "  Lupe ").named(Random(seed))
            assertEquals("Lupe", lineup.of(Post.SINGER).name)
            val names = Post.entries.map { lineup.of(it).name }
            assertEquals(5, names.toSet().size)
            assertTrue(names.all { it.isNotBlank() && it.length <= StageNames.LONGEST })
            assertEquals(lineup, usual.call(Post.SINGER, "Lupe").named(Random(seed)))
        }
    }

    @Test
    fun theNameGoesWithWhoChangesPlaces() {
        val lineup = usual.call(Post.SINGER, "A").call(Post.DRUMMER, "B")
        val changed = lineup.cast(Post.SINGER, lineup.of(Post.DRUMMER).who)
        assertEquals("B" to "A", changed.of(Post.SINGER).name to changed.of(Post.DRUMMER).name)
        // But another drawing is not another person
        assertEquals("A", lineup.cast(Post.SINGER, 20).of(Post.SINGER).name)
        val shuffled = lineup.shuffled(Random(1))
        assertEquals("A" to "B", shuffled.of(Post.SINGER).name to shuffled.of(Post.DRUMMER).name)
        assertEquals(5, Post.entries.map { shuffled.of(it).who }.toSet().size)
    }

    @Test
    fun theLeaderBringsTwiceTheFans() {
        val lineup = usual.after(5).after(1).play(Post.BASSIST, Tool.BASS, Evolution.COMMON, stars = 6)
        assertEquals(4 * 3 + 3, lineup.copy(leader = Post.DRUMMER).bonus)
        assertEquals(4 * 3, lineup.copy(leader = Post.BASSIST).bonus)
    }

    @Test
    fun anElementIsChosenKeptAndGoesWithWhoHasIt() {
        val lineup = usual.give(Post.SINGER, Element.FIRE)
        // Two can have the same one
        assertEquals(Element.FIRE to Element.FIRE, lineup.of(Post.SINGER).element to lineup.of(Post.GUITARIST).element)
        assertEquals(lineup, Lineup.of(lineup.membersText, lineup.wonText))
        assertEquals(Element.FIRE, lineup.cast(Post.DRUMMER, lineup.of(Post.SINGER).who).elements[Post.DRUMMER])
        assertEquals(Element.FIRE, lineup.cast(Post.SINGER, 20).after(5).elements[Post.SINGER])
        // One kept before they could be chosen, and one that can't be read
        for (text in listOf("2:GUITAR:COMMON:Ana", "2:GUITAR:COMMON:Ana:LAVA")) assertEquals(Element.FIRE, Lineup.of(text, "").of(Post.GUITARIST).element)
    }

    @Test
    fun eachOneHasItsElementAndTheSingerTheSacredOne() {
        assertEquals(Element.entries.toSet(), Post.entries.map { it.element }.toSet())
        assertEquals(Element.SACRED, Post.SINGER.element)
    }
}
