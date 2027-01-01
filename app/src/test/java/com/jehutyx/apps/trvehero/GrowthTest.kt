package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Gift
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.battle.Strength
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Rewards
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.story.Ending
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
    private val rival = Rival("uno", Stats(life = 100, attack = 10, magic = 0, speed = 1), prize = Gift.CANDLE)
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
        assertFalse(Battle.begin(listOf(rival), Gift.first, Strength(fans = 9)).can(Command.Cheer))
        val now = Battle.begin(listOf(rival), Gift.first, Strength(fans = 1_000)).let { it.copy(fighters = it.fighters.map { one -> if (one.id == 1) one.copy(life = 0) else if (one.isOurs) one.copy(life = 10) else one }) }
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
    fun friendsAreWorthAsMuchAsAVictory() {
        val begun = Battle.begin(listOf(rival), Gift.first)
        assertNull(Spoils.of(begun, Random(1)))
        fun end(how: (Fighter) -> Fighter) = Spoils.of(begun.copy(fighters = begun.fighters.map(how)), Random(1))!!
        val won = end { if (it.isOurs) it else it.copy(life = 0) }
        assertEquals(won, end { if (it.isOurs) it else it.copy(isFriend = true) })
        assertEquals(Gift.CANDLE, won.gift)
        val one = end { if (it.isOurs && it.id != 0) it else it.copy(life = 0) }
        assertTrue(one.experience.getValue(Post.GUITARIST) < one.experience.getValue(Post.SINGER))
        val lost = end { if (it.isOurs) it.copy(life = 0) else it }
        assertNull(lost.gift)
        assertTrue(lost.experience.values.all { it in 1 until won.experience.values.max() })
    }

    @Test
    fun giftsAreBoughtWonAndSpent() {
        val bought = band.buy(Gift.COPAL)
        assertEquals(20L, bought.money)
        assertEquals(2, bought.gifts[Gift.COPAL])
        assertEquals(bought, bought.buy(Gift.BREAD))
        val full = (1..20).fold(band.copy(money = 10_000)) { now, _ -> now.buy(Gift.BREAD) }
        assertEquals(Gift.MOST, full.gifts[Gift.BREAD])
        assertEquals(10_000L - 7 * Gift.BREAD.price, full.money)
        val later = band.after(Spoils(mapOf(Post.SINGER to 70), Gift.CORN), left = mapOf(Gift.DEMO to 1, Gift.BREAD to 0))
        assertEquals(mapOf(Gift.DEMO to 1, Gift.CORN to 1), later.gifts.filterValues { it > 0 })
        assertEquals(70, later.experience[Post.SINGER])
        assertEquals(mapOf(Gift.DEMO to 1, Gift.CORN to 1), Gift.of(Gift.textOf(later.gifts)))
        assertEquals(emptyMap<Gift, Int>(), Gift.of(""))
        assertEquals(mapOf(Gift.BREAD to 2), Gift.of("BREAD:2,NADA:3,DEMO:x"))
    }

    @Test
    fun theSameConcertBringsNoMoreGifts() {
        assertEquals(listOf(0, 1, 2, 0, 1), listOf(Rewards.gifts(2, 0), Rewards.gifts(3, 0), Rewards.gifts(5, 3), Rewards.gifts(5, 5), Rewards.gifts(4, 3)))
    }

    // What is told to who writes the story, in docs/historia/LEEME.md
    private val usual = mapOf(
        Venue.GARAGE to Stats(230, 24, 0, 11, 2), Venue.BAR to Stats(265, 26, 0, 11, 2), Venue.CLUB to Stats(310, 28, 0, 11, 2),
        Venue.THEATER to Stats(350, 30, 0, 11, 2), Venue.ARENA to Stats(395, 32, 0, 11, 2), Venue.FESTIVAL to Stats(440, 34, 0, 11, 2)
    )

    /** One that only does what is needed to get there, and fights once before each concert. */
    private fun strengthAt(venue: Venue): Strength {
        val learned = usual.filterKeys { it < venue }.values.sumOf { 3 * Rival("", it).worth }
        val fans = Venue.entries.filter { it < venue }.sumOf { it.fans * 9L }
        return Strength(venue.stars, Post.entries.associateWith { Evolution.of(venue.stars) }, Post.entries.associateWith { learned }, fans)
    }

    private fun wins(rival: Rival, strength: Strength, isWise: Boolean, times: Int = 500, touch: (Random) -> Timing): Float {
        return (1..times).count { seed ->
            val luck = Random(seed)
            var now = Battle.begin(listOf(rival), emptyMap(), strength)
            while (now.ending == null) now = if (now.turn!!.isOurs) now.play(if (isWise) now.wisely() else Command.Fight(now.targets.first()), luck, touch(luck))!!.after
            else now.threaten(luck)!!.let { now.playRival(luck, it, List(it.blows) { touch(luck) })!!.after }
            now.ending == Ending.WON
        } / times.toFloat()
    }

    private fun Battle.wisely(): Command {
        val weakest = band.filter { it.isUp }.minBy { it.life.toFloat() / it.stats.life }
        return when {
            can(Command.Cheer) && band.count { it.isUp && it.life < it.stats.life * 0.6f } >= 3 -> Command.Cheer
            !canCast -> Command.Fight(targets.first())
            magic == Magic.FIRE -> Command.Cast(targets.first())
            magic == Magic.WATER && weakest.life < weakest.stats.life * 0.6f -> Command.Cast(weakest.id)
            magic == Magic.EARTH && turn!!.guarded <= round -> Command.Cast()
            magic == Magic.AIR -> Command.Cast()
            magic == Magic.SACRED && magicTargets.isNotEmpty() -> Command.Cast(magicTargets.first())
            else -> Command.Fight(targets.first())
        }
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
            val boss = Rival("", stats.copy(life = stats.life * 17 / 10, attack = stats.attack * 13 / 10), final = "x")
            val careless = wins(rival, strength, isWise = false, touch = off)
            val wise = wins(rival, strength, isWise = true, touch = learning)
            val bossCareless = wins(boss, strength, isWise = false, touch = off)
            val bossLearning = wins(boss, strength, isWise = false, touch = learning)
            val bossWise = wins(boss, strength, isWise = true, touch = learning)
            val bossWiseOff = wins(boss, strength, isWise = true, touch = off)
            val bossUntouched = wins(boss, strength, isWise = true) { Timing.NONE }
            println("$venue level ${strength.level(Post.SINGER)}: careless $careless wise $wise, boss: careless $bossCareless learning $bossLearning wise $bossWise, wise off the beat $bossWiseOff, wise without touches $bossUntouched")
            checks += {
                assertTrue("$venue", careless in 0.05f..0.75f && wise > 0.95f)
                assertTrue("$venue boss", bossCareless < 0.1f && bossLearning < 0.5f && bossWise > 0.9f && bossUntouched > 0.6f)
            }
        }
        checks.forEach { it() }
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
        val script = ScriptReader.read(File("src/main/assets/story/es.txt").readText()).script
        val wrong = ArrayList<String>()
        // Who wins all of them learns more than who loses them all
        for (share in listOf(1f, 0.3f)) {
            var learned = 0f
            for (chapter in script.chapters) {
                val fight = generateSequence(script.begin(chapter)) { script.next(it) }.map(script::stepAt).firstOrNull { it is Step.Battle } as? Step.Battle ?: continue
                val rival = script.rivals.getValue(fight.rivals.single())
                val venue = chapter.gig.venue
                val stars = maxOf(venue.stars, chapter.gig.number)
                val fans = Venue.entries.filter { it < venue }.sumOf { it.fans * 9L }
                val strength = Strength(stars, Post.entries.associateWith { Evolution.of(stars) }, Post.entries.associateWith { learned.toInt() }, fans)
                val careless = wins(rival, strength, isWise = false, touch = off, times = 200)
                val wise = wins(rival, strength, isWise = true, touch = learning, times = 200)
                println("$share ${chapter.key} ${rival.id} level ${strength.level(Post.SINGER)}: careless $careless wise $wise")
                if (wise < LEAST_WISE || careless > 0.75f) wrong += "${rival.id} $share: careless $careless, wise $wise"
                learned += rival.worth * share
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    private companion object {
        /** Also who lost all the battles before has to be able to win. */
        const val LEAST_WISE = 0.9f
    }
}
