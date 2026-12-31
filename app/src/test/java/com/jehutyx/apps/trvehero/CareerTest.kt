package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Genres
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.GigRun
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.MeasuredSong
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.GameResult
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.SoundHit
import com.jehutyx.apps.trvehero.data.career.Preparation
import com.jehutyx.apps.trvehero.data.career.SongPool
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerTest {
    private fun result(perfect: Int, good: Int, missed: Int) = GameResult(perfect * 100L, 0f, 0, perfect, good, missed, null)

    @Test
    fun onlyWhoWaitedIsToldThatTheSongsAreReady() {
        fun pool(count: Int, wanted: Int = 6) = SongPool(List(count) { MeasuredSong(it.toLong(), 1f) }, wanted)
        val none = Preparation.None
        // Without a band nobody waits for them
        assertEquals(none, Preparation.next(none, hasBand = false, pool(2)))
        assertEquals(Preparation.Working(2, 6), Preparation.next(none, hasBand = true, pool(2)))
        assertEquals(Preparation.Ready, Preparation.next(Preparation.Working(5, 6), hasBand = true, pool(6)))
        // It stays while more songs are listened to, until it is seen
        assertEquals(Preparation.Ready, Preparation.next(Preparation.Ready, hasBand = true, pool(7)))
        assertEquals(none, Preparation.next(none, hasBand = true, pool(8)))
        assertEquals(none, Preparation.next(Preparation.Working(0, 1), hasBand = true, pool(0, wanted = 0)))
    }

    @Test
    fun theStarsAreOfTheWholeConcert() {
        assertEquals(0, GigRun.starsOf(emptyList()))
        assertEquals(1, GigRun.starsOf(listOf(result(1, 0, 99))))
        assertEquals(3, GigRun.starsOf(listOf(result(100, 0, 0), result(20, 0, 80))))
        assertEquals(5, GigRun.starsOf(listOf(result(90, 0, 10))))
        // A song that can't be played changes nothing
        val run = GigRun(Gig(Venue.BAR, 0), listOf(1, 2), GameLevel.EASY)
        run.finishSong(result(90, 0, 10))
        run.skipSong()
        assertTrue(run.isOver && run.stars == 5)
    }

    /** With three stars of five everywhere the festival is reached, and nothing is asked that can't be got before. */
    @Test
    fun aUsualPlayerGetsToTheFestival() {
        var stars = 0
        for (venue in Venue.entries) {
            assertTrue("$venue needs ${venue.stars} and there are $stars", stars >= venue.stars)
            stars += 3 * Gig.IN_EACH
        }
        assertFalse(Gig(Venue.FESTIVAL, 0).isOpen(Venue.FESTIVAL.stars - 1))
        assertTrue(Gig.all.all { Gig.of(it.key) == it } && Gig.of("GARAGE-9") == null)
    }

    @Test
    fun aConcertIsPaidByHowItWas() {
        val gig = Gig(Venue.CLUB, 1)
        fun reward(stars: Int, before: Int = 0, timesOut: Int = 0, bonus: Int = 0, level: GameLevel = GameLevel.EASY) = Rewards.of(gig, stars, before, level, timesOut, bonus)
        assertEquals(220, reward(3).money)
        assertEquals(240, reward(3).fans)
        assertTrue(reward(5).money > reward(3).money && reward(3, level = GameLevel.HARD).money == 440)
        // Again it is paid half, and brings only the fans of the new stars
        assertEquals(110, reward(3, before = 3).money)
        assertEquals(0, reward(3, before = 4).fans)
        assertEquals(80, reward(4, before = 3).fans)
        assertEquals(165, reward(3, timesOut = 1).money)
        assertEquals(55, reward(3, timesOut = 20).money)
        assertEquals(264, reward(3, bonus = 10).fans)
        assertEquals(0, reward(0).money)
    }

    @Test
    fun theShopNeverSellsWhatCannotBePaid() {
        val poor = Band("Trve", Logo.samples[0], BandColor.RED, money = 249)
        assertEquals(poor, poor.buy(Gear.CLASSIC))
        assertEquals(poor, poor.use(Gear.CLASSIC))
        val rich = poor.copy(money = 1_000).buy(Gear.CLASSIC)
        assertEquals(750, rich.money)
        assertEquals(Gear.CLASSIC, rich.used[GearKind.GUITAR])
        assertEquals(rich, rich.buy(Gear.CLASSIC))
        assertEquals(5, rich.bonus)
        assertEquals(0, rich.use(Gear.ARROW).bonus)
    }

    @Test
    fun aLogoIsTheSameAtBothSides() {
        for (logo in Logo.samples) {
            assertEquals(Logo.SIDE * Logo.SIDE, logo.text.length)
            for (row in 0 until Logo.SIDE) for (column in 0 until Logo.SIDE) assertEquals(logo.isOn(column, row), logo.isOn(Logo.SIDE - 1 - column, row))
        }
        val changed = Logo("").toggle(2, 3)
        assertTrue(changed.isOn(2, 3) && changed.isOn(8, 3) && changed.text.count { it == '1' } == 2)
        assertTrue(changed.toggle(8, 3).text.none { it == '1' })
        assertTrue(Logo("").toggle(5, 0).isOn(5, 0))
    }

    private val songs = List(40) { MeasuredSong(it.toLong(), it.toFloat()) }

    @Test
    fun theConcertsGetHarder() {
        val used = HashSet<Long>()
        val means = Gig.all.map { gig ->
            val chosen = Setlist.choose(songs, gig, used, Random(1))
            assertEquals(Gig.SONGS, chosen.distinct().size)
            assertEquals(chosen.sorted(), chosen)
            // There are for thirteen concerts, and the others repeat some
            if (gig.venue < Venue.THEATER) assertTrue("$gig $chosen", chosen.none { it in used })
            used += chosen
            chosen.average()
        }
        assertTrue("$means", means.take(3).average() < 12 && means.takeLast(3).average() > 24)
    }

    @Test
    fun aFewSongsAreEnough() {
        assertEquals(emptyList<Long>(), Setlist.choose(emptyList(), Gig(Venue.GARAGE, 0), emptySet(), Random(1)))
        for (gig in Gig.all) {
            assertEquals(listOf(7L), Setlist.choose(listOf(MeasuredSong(7, 1f)), gig, setOf(7L), Random(1)))
            assertEquals(Gig.SONGS, Setlist.choose(songs.take(3), gig, setOf(0L, 1L, 2L), Random(1)).size)
        }
    }

    @Test
    fun theFestivalIsHardAlsoWithFewSongs() {
        for (seed in 1..20) {
            val chosen = Setlist.choose(songs.take(14), Gig(Venue.FESTIVAL, 0), emptySet(), Random(seed))
            assertTrue("$chosen", chosen.all { it >= 8 })
            // Also the last concert, when all the songs were already played
            val used = HashSet<Long>()
            val last = Gig.all.map { gig -> Setlist.choose(songs.take(14), gig, used, Random(seed)).also { used += it } }.takeLast(3)
            assertTrue("$last", last.all { it.average() > 7 })
        }
    }

    @Test
    fun aConcertIsOfOneGenre() {
        val names = listOf("power metal", "thrash metal", "doom metal")
        val some = List(30) { MeasuredSong(it.toLong(), it.toFloat(), setOf(names[it % 3])) } + MeasuredSong(99, 1f, setOf("ska"))
        val genres = (1..30).map { seed ->
            val chosen = Setlist.choose(some, Gig(Venue.CLUB, 0), emptySet(), Random(seed))
            chosen.map { id -> some.first { it.id == id }.genres.single() }.distinct().single()
        }
        assertEquals(names.toSet(), genres.toSet())
        // A genre with a single song is not enough for a concert
        assertEquals(Gig.SONGS, Setlist.choose(some.takeLast(3), Gig(Venue.CLUB, 0), emptySet(), Random(1)).size)
    }

    @Test
    fun theFestivalIsForBlackAndDeathMetal() {
        val extreme = listOf("Post-Black Metal", "Melodic Death Metal", "Deathcore", "grindcore", "Blackened Thrash", "Black", "War Metal", "Blackgaze")
        assertTrue(extreme.all { Genres.of(it).any(Genres::isExtreme) })
        assertTrue(listOf("Power Metal", "Black Gospel", "Rock", "Doom Metal").none { Genres.of(it).any(Genres::isExtreme) })
        assertEquals(setOf("black metal", "doom"), Genres.of(" Black Metal; Doom /"))
        val some = List(20) { MeasuredSong(it.toLong(), it.toFloat(), setOf(if (it % 4 == 0) "death metal" else "power metal")) }
        for (number in 0 until Gig.IN_EACH) for (seed in 1..10) {
            assertTrue(Setlist.choose(some, Gig(Venue.FESTIVAL, number), emptySet(), Random(seed)).all { it % 4 == 0L })
        }
        // All of them take part
        assertEquals(5, (1..40).flatMap { Setlist.choose(some, Gig(Venue.FESTIVAL, 0), emptySet(), Random(it)) }.distinct().size)
        // With too few of them, the others are metal too if they can
        val few = List(12) { MeasuredSong(it.toLong(), it.toFloat(), setOf(if (it == 0) "black metal" else if (it < 5) "power metal" else "pop")) }
        val chosen = Setlist.choose(few, Gig(Venue.FESTIVAL, 0), emptySet(), Random(1))
        assertTrue("$chosen", chosen.size == Gig.SONGS && 0L in chosen && chosen.all { it < 5 })
    }

    @Test
    fun aLongerConcertIsPaidMore() {
        val gig = Gig(Venue.CLUB, 0)
        fun money(songs: Int) = Rewards.of(gig, 3, 0, GameLevel.EASY, 0, 0, songs).money
        assertEquals(listOf(73, 220, 440), listOf(1, 3, 6).map(::money))
    }

    @Test
    fun aBusySongIsHarder() {
        fun song(every: Int) = SongHits(60_000L, (0..60_000 step every).map { SoundHit(it, 0.5f, 0.5f, 0) }, emptyMap(), emptyList())
        val slow = Setlist.difficultyOf(song(800))!!
        val fast = Setlist.difficultyOf(song(150))!!
        assertTrue("$slow $fast", fast > slow * 4)
        assertNull(Setlist.difficultyOf(song(20_000)))
        val all = listOf(MeasuredSong(1, slow), MeasuredSong(2, 3f), MeasuredSong(3, fast))
        assertEquals(listOf(1, 3, 5), all.map { Setlist.rating(it, all) })
    }

    private fun play(demand: Float, hits: (Int) -> Boolean): GameSession {
        val notes = List(200) { GameNote(it * 400, 0) }
        val session = GameSession(notes, 1, demand)
        for ((index, note) in notes.withIndex()) {
            if (hits(index)) session.press(0, note.timeMs.toFloat())
            session.advance(note.timeMs + 390f)
            if (session.isOut) break
        }
        return session
    }

    @Test
    fun theCrowdThrowsOutOnlyWhoPlaysBadly() {
        for (venue in Venue.entries) {
            assertTrue(play(venue.demand) { false }.isOut)
            // Three of each four are enough in any place
            assertFalse(play(venue.demand) { it % 4 != 0 }.isOut)
        }
        // One of each two only in the first one
        assertTrue(play(Venue.FESTIVAL.demand) { it % 2 == 0 }.isOut)
        assertFalse(play(Venue.GARAGE.demand) { it % 2 == 0 }.isOut)
        // Out of the career nobody leaves
        assertFalse(play(0f) { false }.isOut)
    }
}
