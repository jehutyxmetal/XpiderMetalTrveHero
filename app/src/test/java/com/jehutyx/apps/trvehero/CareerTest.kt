package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Difficulty
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Genres
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.GigRun
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.MeasuredSong
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Setlist
import com.jehutyx.apps.trvehero.core.career.SongLength
import com.jehutyx.apps.trvehero.core.career.Tour
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.Drum
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.GameResult
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.SoundHit
import com.jehutyx.apps.trvehero.core.model.Track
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
    fun noSongByChanceIsLongerThanThePlayerWants() {
        fun tracks(vararg seconds: Int) = seconds.mapIndexed { id, it -> Track(id.toLong(), "", "", "", it * 1_000L + 400, "", "") }
        fun lengths(of: List<Track>) = of.map { (it.durationMs / 1_000).toInt() }
        val many = tracks(20, 90, 100, 110, 120, 130, 240, 241, 600, 3_000)
        assertEquals(listOf(90, 100, 110, 120, 130, 240), lengths(Setlist.candidates(many, SongLength.FOUR)))
        assertEquals(listOf(90, 100, 110, 120, 130, 240, 241, 600), lengths(Setlist.candidates(many, SongLength.ANY)))
        // With few, the very short ones too, but never a longer one
        assertEquals(listOf(20, 90, 100, 110, 120, 130), lengths(Setlist.candidates(many, SongLength.THREE)))
        assertEquals(emptyList<Int>(), lengths(Setlist.candidates(tracks(300, 400), SongLength.FOUR)))
        for (length in SongLength.entries) assertEquals(length, SongLength.of(length.minutes))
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
        assertEquals(5, Tour.open(mapOf(Gig.all.first() to Venue.FESTIVAL.stars - 1), isStory = false))
        assertEquals(6, Tour.open(mapOf(Gig.all.first() to Venue.FESTIVAL.stars), isStory = false))
        assertTrue(Gig.all.all { Gig.of(it.key) == it } && Gig.of("GARAGE-9") == null)
    }

    @Test
    fun inTheStoryThreeConcertsOpenTheNextPlace() {
        fun open(vararg gigs: Gig, stars: Int = 1) = Tour.open(gigs.associateWith { stars }, isStory = true)
        val (one, two, three) = Gig.all
        assertEquals(1, open())
        // Many stars are not enough
        assertEquals(1, open(one, two, stars = 5))
        assertEquals(2, open(one, two, three))
        assertEquals(1, Tour.open(mapOf(one to 5, two to 5, three to 0), isStory = true))
        for (count in 0..Gig.all.size) assertEquals((1 + count / Gig.IN_EACH).coerceAtMost(Venue.entries.size), open(*Gig.all.take(count).toTypedArray()))
        // Who was already farther doesn't go back
        assertEquals(3, open(one, Gig(Venue.CLUB, 1)))
        assertEquals(1, Tour.left(mapOf(one to 1, three to 2), Venue.GARAGE))
    }

    @Test
    fun oneOfTheStreetIsASingleSong() {
        assertEquals(Venue.entries.size * Gig.IN_STREET, Gig.street.size)
        assertTrue(Gig.street.all { !it.isMain && it.songs == 1 && Gig.of(it.key) == it } && Gig.all.all { it.isMain })
        val songs = List(40) { MeasuredSong(it.toLong(), it / 40f) }
        val played = mapOf(Gig.all.first() to listOf(1L, 2L, 3L))
        for (gig in Gig.street) {
            val chosen = (1..60).map { Setlist.choose(songs, gig, "", played, Random(it)).single() }.toSet()
            assertTrue("$gig $chosen", chosen.size > 8 && chosen.none { it in 1L..3L })
        }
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
        val poor = Band("Trve", Logo.samples[0], BandColor.RED, money = Gear.CLASSIC.price - 1L)
        assertEquals(poor, poor.buy(Gear.CLASSIC))
        assertEquals(poor, poor.use(Gear.CLASSIC))
        val rich = poor.copy(money = 1_000).buy(Gear.CLASSIC)
        assertEquals(1_000L - Gear.CLASSIC.price, rich.money)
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

    private val bar = Gig(Venue.BAR, 0)

    /** As many songs of each genre as said, of all the difficulties. */
    private fun library(vararg genres: Pair<String, Int>): List<MeasuredSong> {
        var id = 0L
        return genres.flatMap { (genre, count) -> List(count) { MeasuredSong(id++, (it + 0.5f) / count, setOf(genre)) } }
    }

    /** All the concerts of a career, one after another. */
    private fun career(all: List<MeasuredSong>, seed: Int): Pair<Map<Gig, String>, Map<Gig, List<Long>>> {
        val chance = Random(seed)
        val themes = Setlist.themes(all.map { it.genres }, Gig.all, emptyMap(), chance)
        val played = LinkedHashMap<Gig, List<Long>>()
        for (gig in Gig.all) {
            val reserved = Gig.all.filter { it != gig && it !in played }.mapTo(HashSet()) { themes.getValue(it) } - ""
            played[gig] = Setlist.choose(all, gig, themes.getValue(gig), played, chance, reserved = reserved)
        }
        return themes to played
    }

    @Test
    fun noSongIsRepeatedWhileThereAreOthers() {
        assertEquals(75, Gig.all.sumOf { it.songs })
        val all = library("power metal" to 30, "thrash metal" to 25, "death metal" to 30, "doom metal" to 15)
        for (seed in 1..20) {
            val (_, played) = career(all, seed)
            assertTrue(played.all { (gig, songs) -> songs.size == gig.songs })
            assertEquals(75, played.values.flatten().distinct().size)
        }
    }

    @Test
    fun withFewSongsTheFarOnesAreRepeated() {
        val all = library("rock" to 12)
        for (seed in 1..20) {
            val played = career(all, seed).second.values.toList()
            // Four concerts of three have all of them
            assertEquals(12, played.take(4).flatten().distinct().size)
            assertTrue(played.all { it.distinct().size == it.size })
        }
        // Also in the festival, which has less to choose from
        val some = library("melodic death metal" to 7, "post-black metal" to 5, "power metal" to 12)
        for (seed in 1..20) {
            val festival = career(some, seed).second.filterKeys { it.venue == Venue.FESTIVAL }.values.toList()
            assertTrue("$festival", festival.zipWithNext().all { (one, next) -> one.intersect(next.toSet()).size <= 3 })
        }
        // The one of the concert beside this is the last choice
        val far = mapOf(Gig(Venue.GARAGE, 0) to listOf(1L, 2L, 3L), Gig(Venue.BAR, 1) to listOf(4L, 5L, 6L))
        assertEquals(listOf(1L, 2L, 3L), Setlist.choose(List(6) { MeasuredSong(it + 1L, 0.4f) }, Gig(Venue.BAR, 2), "", far, Random(1)))
    }

    @Test
    fun aFewSongsAreEnough() {
        assertEquals(emptyList<Long>(), Setlist.choose(emptyList(), bar, "", emptyMap(), Random(1)))
        for (gig in Gig.all) assertEquals(listOf(7L), Setlist.choose(listOf(MeasuredSong(7, 0.5f)), gig, "", mapOf(bar to listOf(7L)), Random(1)))
    }

    @Test
    fun theConcertsGetHarder() {
        val all = library("rock" to 120)
        for (seed in 1..10) {
            val difficulty = all.associate { it.id to it.difficulty }
            val means = career(all, seed).second.values.map { songs -> songs.map(difficulty::getValue).also { assertEquals(it.sorted(), it) }.average() }
            assertTrue("$means", means.take(3).average() < 0.4 && means.takeLast(3).average() > 0.65)
        }
    }

    @Test
    fun eachConcertIsAboutAGenreOfThePhone() {
        val all = library("power metal" to 40, "thrash metal" to 40, "death metal" to 40, "ska" to 2)
        val byId = all.associateBy { it.id }
        for (seed in 1..20) {
            val (themes, played) = career(all, seed)
            assertTrue("$themes", themes.values.none { it.isEmpty() || it == "ska" })
            for ((gig, songs) in played) assertTrue("$gig", songs.all { themes[gig] in byId.getValue(it).genres })
            assertTrue(themes.filterKeys { it.venue == Venue.FESTIVAL }.values.all(Genres::isExtreme))
        }
        // Without genres there are concerts anyway
        assertTrue(career(List(30) { MeasuredSong(it.toLong(), 0.5f) }, 1).first.values.all { it.isEmpty() })
        // What the others already are stays free of it
        val near = Setlist.themes(all.map { it.genres }, listOf(Gig(Venue.CLUB, 1)), mapOf(Gig(Venue.CLUB, 0) to "power metal"), Random(1))
        assertTrue(near.keys == setOf(Gig(Venue.CLUB, 1)) && near.values.single() != "power metal")
        assertEquals("doom", Setlist.themeOf(listOf(setOf("doom"), setOf("doom", "sludge"), setOf("pop"))))
        assertEquals("", Setlist.themeOf(listOf(setOf("doom"), setOf("pop"))))
    }

    @Test
    fun theFestivalIsForBlackAndDeathMetal() {
        val extreme = listOf("Post-Black Metal", "Melodic Death Metal", "Deathcore", "grindcore", "Blackened Thrash", "Black", "War Metal", "Blackgaze")
        assertTrue(extreme.all { Genres.of(it).any(Genres::isExtreme) })
        assertTrue(listOf("Power Metal", "Black Gospel", "Rock", "Doom Metal").none { Genres.of(it).any(Genres::isExtreme) })
        assertEquals(setOf("black metal", "doom"), Genres.of(" Black Metal; Doom /"))
        assertEquals(emptySet<String>(), Genres.of("genre"))
        // With too few of them, the others are metal too if they can
        val few = library("black metal" to 1, "power metal" to 6, "pop" to 9)
        val chosen = Setlist.choose(few, Gig(Venue.FESTIVAL, 0), "", emptyMap(), Random(1))
        assertTrue("$chosen", chosen.size == Venue.FESTIVAL.songs && 0L in chosen && chosen.all { it < 7 })
    }

    @Test
    fun theFirstConcertsAreListenedToFirst() {
        val left = library("doom" to 20, "thrash metal" to 20).associate { it.id to it.genres }
        val concerts = listOf(Gig(Venue.GARAGE, 0) to "thrash metal", Gig(Venue.GARAGE, 1) to "doom")
        val order = Setlist.listeningOrder(left, emptyList(), concerts, most = 12, Random(1))
        assertEquals(12, order.distinct().size)
        assertTrue("$order", order.take(3).all { "thrash metal" in left.getValue(it) } && order.drop(3).take(3).all { "doom" in left.getValue(it) })
        // What is ready isn't asked for again
        val ready = List(5) { setOf("thrash metal") }
        assertTrue(Setlist.listeningOrder(left, ready, concerts, most = 0, Random(1)).all { "doom" in left.getValue(it) })
    }

    @Test
    fun aLongerConcertIsPaidMore() {
        val gig = Gig(Venue.CLUB, 0)
        fun money(songs: Int) = Rewards.of(gig, 3, 0, GameLevel.EASY, 0, 0, songs).money
        assertEquals(listOf(73, 220, 440), listOf(1, 3, 6).map(::money))
    }

    @Test
    fun aBusySongIsHarder() {
        fun hits(every: Int) = (0..60_000 step every).map { SoundHit(it, 0.5f, 0.5f, 0) }
        fun song(every: Int, drums: Map<Drum, List<SoundHit>> = emptyMap()) = SongHits(60_000L, hits(every), drums, emptyList())
        val slow = Difficulty.heard(song(800))!!
        val fast = Difficulty.heard(song(150))!!
        assertTrue("$slow $fast", fast > slow * 4 && fast <= 1f)
        assertTrue(Difficulty.heard(song(300, mapOf(Drum.KICK to hits(120))))!! > Difficulty.heard(song(300))!! + 0.2f)
        assertNull(Difficulty.heard(song(20_000)))
    }

    @Test
    fun theGenreOnlyCorrectsWhatIsHeard() {
        assertEquals(0.5f, Difficulty.of(0.5f, emptySet()))
        assertEquals(0.5f, Difficulty.of(0.5f, setOf("something else")))
        val levels = listOf("Ballad", "Funeral Doom", "Heavy Metal", "Thrash Metal", "Technical Death Metal").map { Difficulty.of(0.5f, Genres.of(it)) }
        assertEquals(levels, levels.sorted())
        assertTrue(levels.all { it in 0.35f..0.65f })
        // Whole words: neither is trap rap, nor poppunk pop
        assertNull(Genres.levelOf("trap"))
        assertEquals(Genres.levelOf("post-black metal"), Genres.levelOf("post black  metal"))
        assertEquals(listOf(1, 1, 2, 3, 4, 5, 5), listOf(0f, 0.29f, 0.3f, 0.5f, 0.6f, 0.71f, 1f).map(Difficulty::stars))
    }

    @Test
    fun aSkippedSongHasNoStars() {
        val run = GigRun(bar, listOf(1, 2, 3), GameLevel.EASY)
        run.skipSong()
        run.finishSong(result(90, 0, 10))
        assertEquals(listOf(null, 5, null), List(3, run::starsOf))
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
