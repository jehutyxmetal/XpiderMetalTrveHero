package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.battle.Lesson
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Known
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Meddler
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.battle.Strength
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.StageLook
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.story.Chapter
import com.jehutyx.apps.trvehero.core.story.Encounter
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.Script
import com.jehutyx.apps.trvehero.core.story.ScriptReader
import com.jehutyx.apps.trvehero.core.story.Step
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthTest {
    private val rival = Rival("uno", Stats(life = 100, attack = 10, magic = 0, speed = 1))
    private val band = Band("Uno", Logo.samples.first(), BandColor.RED, money = 100)

    @Test
    fun eachLevelTakesMore() {
        assertEquals(1, Level.of(0))
        assertEquals(1, Level.of(59))
        assertEquals(2, Level.of(60))
        assertEquals(Level.LAST, Level.of(1_000_000))
        val steps = (1 until Level.LAST).map { Level.from(it + 1) - Level.from(it) }
        assertEquals(steps.sorted().distinct(), steps)
        assertEquals(0.5f, Level.progress(110), 0.01f)
        assertEquals(1f, Level.progress(Level.from(Level.LAST)))
    }

    @Test
    fun allThatTheBandWinsMakesItStronger() {
        val usual = Strength()
        for (post in Post.entries) {
            assertEquals(Stats.of(post), usual.of(post))
            assertTrue(Strength(stars = 5).of(post).life > usual.of(post).life)
            assertEquals(usual.of(post).attack, Strength(stars = 90).of(post).attack)
            assertTrue(Strength(evolutions = mapOf(post to Evolution.NORDIC)).of(post).run { attack > usual.of(post).attack && magic > usual.of(post).magic })
            assertTrue(Strength(experience = mapOf(post to Level.from(5))).of(post).run { life > usual.of(post).life && attack > usual.of(post).attack })
        }
        // It is of each post
        assertEquals(Stats.of(Post.SINGER), Strength(experience = mapOf(Post.DRUMMER to 5_000)).of(Post.SINGER))
    }

    @Test
    fun theCrowdHelpsOnce() {
        assertFalse(Battle.begin(listOf(rival), Strength(fans = 9)).can(Command.Cheer))
        val now = Battle.begin(listOf(rival), Strength(fans = 1_000)).let { it.copy(fighters = it.fighters.map { one -> if (one.id == 1) one.copy(life = 0) else if (one.isOurs) one.copy(life = 10) else one }) }
        val played = now.play(Command.Cheer, Random(1))!!
        assertEquals(Act.Cheer, played.act)
        assertEquals(4, played.effects.count { it is Effect.Healed })
        // Three tenths of its life
        assertEquals(10 + 23, played.after[Post.DRUMMER.ordinal].life)
        assertTrue(played.after[1].isDown)
        assertFalse(played.after.can(Command.Cheer))
        assertTrue(Strength(fans = 10_000_000).cheer <= 0.5f)
    }

    @Test
    fun whoFallsOrLosesLearnsLess() {
        val begun = Battle.begin(listOf(rival))
        assertNull(Spoils.of(begun))
        fun end(how: (Fighter) -> Fighter) = Spoils.of(begun.copy(fighters = begun.fighters.map(how)))!!
        val won = end { if (it.isOurs) it else it.copy(life = 0) }
        assertEquals(emptySet<Post>() to 2, won.fallen to won.beers)
        val one = end { if (it.isOurs && it.id != 0) it else it.copy(life = 0) }
        assertTrue(one.experience.getValue(Post.GUITARIST) < one.experience.getValue(Post.SINGER))
        val lost = end { if (it.isOurs) it.copy(life = 0) else it }
        assertEquals(setOf(Post.GUITARIST), one.fallen)
        assertEquals(Post.entries.toSet() to 1, lost.fallen to lost.beers)
        assertTrue(lost.experience.values.all { it in 1 until won.experience.values.max() })
    }

    @Test
    fun whoFellMissesTheConcertUntilABeer() {
        val hurt = band.after(Spoils(mapOf(Post.SINGER to 70), setOf(Post.DRUMMER, Post.BASSIST), beers = 2))
        assertEquals(70, hurt.experience[Post.SINGER])
        assertEquals(Band.FIRST_BEERS + 2, hurt.beers)
        val gig = Gig.all.first()
        assertEquals(setOf(Post.DRUMMER, Post.BASSIST), StageLook(hurt, gig).absent)
        // A song that is not in a concert has them all
        assertEquals(emptySet<Post>(), StageLook(hurt).absent)
        val one = hurt.raise(Post.DRUMMER)
        assertEquals(setOf(Post.BASSIST) to Band.FIRST_BEERS + 1, one.fallen to one.beers)
        // None is lost with who stands, and nothing can be done without them
        assertEquals(one, one.raise(Post.DRUMMER))
        assertEquals(setOf(Post.BASSIST), one.copy(beers = 0).raise(Post.BASSIST).fallen)
    }

    @Test
    fun thereIsAlwaysSomebodyOnTheStage() {
        val lost = band.after(Spoils(emptyMap(), Post.entries.toSet(), beers = 1))
        assertEquals(Post.entries.toSet() - lost.lineup.leader, lost.fallen)
        assertEquals(lost.fallen, lost.after(Spoils(emptyMap(), setOf(lost.lineup.leader), beers = 1)).fallen)
        // The band in full color has nobody in the winds
        val classic = band.copy(isClassic = true, fallen = Post.entries.toSet() - Post.WINDS)
        assertTrue(Post.SINGER !in StageLook(classic, Gig.all.first()).absent)
    }

    @Test
    fun beersAreBoughtWhileTheyFit() {
        val rich = (1..20).fold(band.copy(money = 10_000)) { now, _ -> now.buyBeer() }
        assertEquals(Band.MOST_BEERS, rich.beers)
        assertEquals(10_000L - (Band.MOST_BEERS - Band.FIRST_BEERS) * Band.BEER, rich.money)
        val poor = band.copy(money = Band.BEER - 1L)
        assertEquals(poor, poor.buyBeer())
    }

    @Test
    fun theInstrumentOfWhoIsMissingBringsNobody() {
        val tuned = Lineup().let { it.copy(members = it.members + (Post.BASSIST to it.of(Post.BASSIST).copy(evolution = Evolution.BONE))) }
        assertEquals(tuned.bonus - Evolution.BONE.bonus, tuned.bonusWithout(setOf(Post.BASSIST)))
    }


    // What is told to who writes the story, in docs/historia/LEEME.md
    private val usual = mapOf(
        Venue.GARAGE to Stats(230, 24, 0, 11, 2), Venue.BAR to Stats(265, 26, 0, 11, 2), Venue.CLUB to Stats(310, 28, 0, 11, 2),
        Venue.THEATER to Stats(350, 30, 0, 11, 2), Venue.ARENA to Stats(395, 32, 0, 11, 2), Venue.FESTIVAL to Stats(440, 34, 0, 11, 2)
    )

    private val bosses = mapOf(
        Venue.GARAGE to (400 to 32), Venue.BAR to (500 to 38), Venue.CLUB to (600 to 43),
        Venue.THEATER to (720 to 49), Venue.ARENA to (850 to 55), Venue.FESTIVAL to (900 to 60)
    ).mapValues { (_, numbers) -> Rival("", Stats(numbers.first, numbers.second, 0, 11, 2), powers = Boss.ATTACKS) }

    /** One that only does what is needed to get there, and fights once before each concert. */
    private fun strengthAt(venue: Venue): Strength {
        val learned = usual.filterKeys { it < venue }.values.sumOf { 3 * Rival("", it).worth }
        val fans = Venue.entries.filter { it < venue }.sumOf { it.fans * 9L }
        return Strength(venue.stars, Post.entries.associateWith { Evolution.of(venue.stars) }, Post.entries.associateWith { learned }, fans)
    }

    private val story by lazy { ScriptReader.read(File("src/main/assets/story/es.txt").readText()).script }

    /** What is known by who has played all before that place, and beaten all its bosses, or none. */
    private fun knownAt(gig: Gig, hasWon: Boolean = true): Known {
        val order = Gig.all.indexOf(gig)
        val bosses = if (hasWon) story.chapters.filter { Gig.all.indexOf(it.gig) < order }.flatMap { chapter -> story.encounters.filter { it in story.encountersOf(chapter) }.map { it.boss } } else emptyList()
        return Known.of(bosses, Gig.all.take(order).associateWith { 1 }, Lineup())
    }

    private fun Script.encountersOf(chapter: Chapter): List<Encounter> = generateSequence(begin(chapter)) { next(it) }.mapNotNull { place -> encounters.find { it.scene == place.scene } }.distinct().toList()

    private fun wins(rival: Rival, strength: Strength, isWise: Boolean, times: Int = 500, elements: Map<Post, Element> = Post.entries.associateWith { it.element }, canMeddle: Boolean = false, chases: Boolean = true, known: Known = Known(), touch: (Random) -> Timing): Float {
        return (1..times).count { seed ->
            val luck = Random(seed)
            var now = Battle.begin(listOf(rival), strength, elements, canMeddle = canMeddle, known = known)
            while (now.ending == null) now = if (now.turn!!.isOurs) now.play(if (isWise) now.wisely(chases) else Command.Fight(now.targets.first()), luck, touch(luck))!!.after
            else now.threaten(luck)!!.let { now.playRival(luck, it, List(it.blows) { touch(luck) })!!.after }
            now.ending == Ending.WON
        } / times.toFloat()
    }

    private val off: (Random) -> Timing = { Timing.MISS }
    private val learning: (Random) -> Timing = { it.nextInt(5).let { part -> if (part == 0) Timing.PERFECT else if (part < 3) Timing.NEAR else Timing.MISS } }

    @Test
    fun noPlaceIsImpossibleNorAGift() {
        // All of them are told before the first one that is wrong
        val checks = ArrayList<() -> Unit>()
        for ((venue, stats) in usual) {
            val strength = strengthAt(venue)
            val rival = Rival("", stats)
            val boss = bosses.getValue(venue)
            val known = knownAt(Gig(venue, 0))
            val careless = wins(rival, strength, known = known, isWise = false, touch = off)
            val wise = wins(rival, strength, known = known, isWise = true, touch = learning)
            val bossCareless = wins(boss, strength, known = known, canMeddle = Meddler.comesTo(venue), isWise = false, touch = off)
            val bossLearning = wins(boss, strength, known = known, canMeddle = Meddler.comesTo(venue), isWise = false, touch = learning)
            val bossWise = wins(boss, strength, known = known, canMeddle = Meddler.comesTo(venue), isWise = true, touch = learning)
            val bossWiseOff = wins(boss, strength, known = known, canMeddle = Meddler.comesTo(venue), isWise = true, touch = off)
            val bossUntouched = wins(boss, strength, known = known, canMeddle = Meddler.comesTo(venue), isWise = true) { Timing.NONE }
            val usually = (1..300).count { seed ->
                val luck = Random(seed)
                var now = Battle.begin(listOf(boss), strength, canMeddle = Meddler.comesTo(venue), known = known)
                while (now.ending == null) now = if (now.turn!!.isOurs) now.play(now.anyhow(luck), luck, learning(luck))!!.after else now.threaten(luck)!!.let { now.playRival(luck, it, List(it.blows) { learning(luck) })!!.after }
                now.ending == Ending.WON
            } / 300f
            println("anyhow $venue: $usually")
            println("$venue level ${strength.level(Post.SINGER)}: careless $careless wise $wise, boss: careless $bossCareless learning $bossLearning wise $bossWise, wise off the beat $bossWiseOff, wise without touches $bossUntouched")
            checks += {
                assertTrue("$venue", careless in 0.05f..0.75f && wise > 0.95f)
                assertTrue("$venue boss", bossCareless < 0.1f && bossLearning < 0.5f && bossWise > 0.9f && bossUntouched > 0.6f)
                // Somebody who tries a bit of everything wins more often than not, in all the places
                assertTrue("$venue $usually", usually in 0.45f..0.9f)
            }
        }
        checks.forEach { it() }
    }

    @Test
    fun makingWhoLooksLeaveIsWorthATurn() {
        val one = { element: Element -> Post.entries.associateWith { element } }
        val usually = Post.entries.associateWith { it.element }
        val chances = listOf(Triple("fire", one(Element.FIRE), learning), Triple("sacred", one(Element.SACRED), learning), Triple("usual, off the beat", usually, off)).map { (name, elements, touch) ->
            fun rate(chases: Boolean) = wins(bosses.getValue(Venue.CLUB), strengthAt(Venue.CLUB), isWise = true, times = 1_500, elements = elements, canMeddle = true, chases = chases, touch = touch)
            Triple(name, rate(chases = true), rate(chases = false))
        }
        println("leaves or stays: $chances")
        assertEquals(emptyList<Any>(), chances.filter { (_, leaves, stays) -> leaves <= stays })
    }

    @Test
    fun aSongIsLearnedWithSeventyOfEachHundred() {
        assertEquals(0, Lesson.of(0.69f, GameLevel.EXPERT))
        assertTrue(GameLevel.entries.map { Lesson.of(0.70f, it) }.let { it.first() > 0 && it == it.sorted().distinct() })
        // As it is seen
        assertTrue(Lesson.of(0.696f, GameLevel.EASY) > 0)
    }

    @Test
    fun theSameBattleIsEasierAfterWinningStars() {
        val first = Rival("", usual.getValue(Venue.GARAGE))
        val chances = listOf(0, 5, 15).map { wins(first, Strength(stars = it), isWise = false, touch = off) }
        assertEquals(chances.sorted().distinct(), chances)
    }

    /** The battles of the story, each one with what the band has when it gets there. */
    @Test
    fun theStoryIsNeitherImpossibleNorAGift() {
        val script = story
        val wrong = ArrayList<String>()
        // Who wins all of them learns more than who loses them all
        for ((share, sung) in listOf(1f to 0, 0.3f to 0, 1f to Lesson.of(0.8f, GameLevel.NORMAL))) {
            var learned = 0f
            for (chapter in script.chapters) {
                val fight = generateSequence(script.begin(chapter)) { script.next(it) }.map(script::stepAt).firstOrNull { it is Step.Battle } as? Step.Battle ?: continue
                val rival = script.rivals.getValue(fight.rivals.single())
                val venue = chapter.gig.venue
                val stars = maxOf(venue.stars, chapter.gig.number)
                val fans = Venue.entries.filter { it < venue }.sumOf { it.fans * 9L }
                val strength = Strength(stars, Post.entries.associateWith { Evolution.of(stars) }, Post.entries.associateWith { learned.toInt() }, fans)
                val known = knownAt(chapter.gig, hasWon = share == 1f)
                val careless = wins(rival, strength, isWise = false, known = known, canMeddle = Meddler.comesTo(venue), touch = off, times = 200)
                val wise = wins(rival, strength, isWise = true, known = known, canMeddle = Meddler.comesTo(venue), touch = learning, times = 200)
                println("$share $sung ${chapter.key} ${rival.id} level ${strength.level(Post.SINGER)}: careless $careless wise $wise, ${known.steps} ${known.hasFifth} ${known.skills.values.sumOf { it.size }}")
                // Who also learns with all the songs has earned an easy one
                if (wise < LEAST_WISE || careless > if (sung > 0) 0.97f else 0.75f) wrong += "${rival.id} $share: careless $careless, wise $wise"
                learned += rival.worth * share + sung * chapter.gig.songs
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    /** Whatever the player chooses, the bosses can be beaten, also without gifts. Without somebody who heals it is hard at the end. */
    @Test
    fun aBandOfASingleElementCanAlsoWin() {
        val chances = listOf(Venue.GARAGE, Venue.FESTIVAL).flatMap { venue ->
            val boss = bosses.getValue(venue)
            Element.entries.map { element ->
                // With the best of both ways: for who hits with little, making who looks leave isn't always worth it
                "$venue $element" to listOf(true, false).maxOf { wins(boss, strengthAt(venue), isWise = true, known = knownAt(Gig(venue, 0)), canMeddle = Meddler.comesTo(venue), chases = it, times = 1_000, elements = Post.entries.associateWith { element }, touch = learning) }
            }
        }
        println(chances)
        assertEquals(emptyList<Any>(), chances.filter { it.second < if ("GARAGE" in it.first) 0.3f else 0.05f })
    }

    private companion object {
        /** Also who lost all the battles before has to be able to win, although nobody taught it anything. */
        const val LEAST_WISE = 0.85f
    }
}
