package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Teaching
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.map.Fans
import com.jehutyx.apps.trvehero.core.map.Help
import com.jehutyx.apps.trvehero.core.map.Person
import com.jehutyx.apps.trvehero.core.map.Spot
import com.jehutyx.apps.trvehero.core.map.Stops
import com.jehutyx.apps.trvehero.core.map.Walk
import com.jehutyx.apps.trvehero.core.map.World
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.ScriptReader
import com.jehutyx.apps.trvehero.core.story.StoryProgress
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Those who like the band, and the bosses that wait for it. */
class FansTest {
    private val scripts = listOf("es", "en").map { ScriptReader.read(File("src/main/assets/story/$it.txt").readText()).script }

    @Test
    fun eachPlaceBringsANewHelp() {
        assertTrue(Fans.of(0, 1, hasFights = true).isEmpty())
        assertEquals(setOf(Help.GREET), Fans.of(5, 1, hasFights = true).values.toSet())
        assertEquals(setOf(Help.GREET), Fans.of(50_000, 1, hasFights = false).values.toSet())
        for (help in Help.entries.drop(1)) {
            val before = (1..40).flatMap { Fans.of(help.fans - 1, it, hasFights = true).values }.toSet()
            val after = (1..40).flatMap { Fans.of(help.fans, it, hasFights = true).values }.toSet()
            assertTrue("$help", help !in before && help in after)
        }
        // The same until the next concert
        assertEquals(Fans.of(700, 9, hasFights = true), Fans.of(700, 9, hasFights = true))
        assertTrue(Fans.figures.size >= Fans.MOST && Fans.figures.distinct() == Fans.figures)
    }

    private fun Walk.only(help: Help, slot: Int = Fans.slot(Venue.GARAGE, 0)) = like(mapOf(slot to help), emptySet())
    private fun Walk.fan(): Person = people.first { it.slot == Fans.slot(Venue.GARAGE, 0) }

    @Test
    fun aGiftIsGivenOnceUntilTheNextConcert() {
        val walk = Walk(null, 1, hasFoes = false, Random(2))
        fun meet(): Int {
            walk.jumpTo(walk.fan().spot)
            repeat(20) { walk.pass(16f) }
            return generateSequence { walk.takeThanks() }.count()
        }
        walk.only(Help.GREET)
        assertEquals(0, meet())
        walk.only(Help.GIFT)
        assertEquals(1, meet())
        assertEquals(0, meet())
        walk.renew()
        assertEquals(1, meet())
        // It was already kept
        walk.renew()
        walk.like(mapOf(Fans.slot(Venue.GARAGE, 0) to Help.GIFT), setOf(Fans.slot(Venue.GARAGE, 0)))
        assertEquals(0, meet())
    }

    /** Somebody who runs to the band passes near who can stop it. */
    @Test
    fun theyStopWhoRunsToTheBand() {
        for (help in listOf(Help.DISTRACT, Help.SCARE)) {
            val stopped = (1..40).count { seed ->
                val walk = Walk(null, 1, hasFoes = true, Random(seed))
                // All of them, for one to be near
                walk.like((0 until Fans.MOST).associate { Fans.slot(Venue.GARAGE, it) to help }, emptySet())
                repeat(200) { walk.pass(16f) }
                walk.goTo(walk.people.first { it.foe != null && it.quarter == Venue.GARAGE }.home)
                var thanks: Person? = null
                for (step in 1..3_000) {
                    if (walk.pass(16f) != null) break
                    thanks = walk.takeThanks() ?: continue
                    break
                }
                if (thanks != null) {
                    assertEquals(help, thanks.help)
                    val foe = walk.people.first { it.isHeld && it.foe != null }
                    assertFalse(foe.isChasing)
                    walk.stop()
                    val far = foe.spot.farFrom(walk.spot)
                    repeat(60) { walk.pass(16f) }
                    // It goes away, or it stays there
                    if (help == Help.SCARE) assertTrue(foe.spot.farFrom(walk.spot) >= far - 1f || !foe.isHere) else assertTrue(foe.isHeld)
                }
                thanks != null
            }
            println("$help: $stopped of 40")
            assertTrue("$help $stopped", stopped >= 8)
        }
    }

    @Test
    fun whoIsNearFightsForTheBand() {
        val walk = Walk(null, 1, hasFoes = true, Random(3))
        walk.like(mapOf(Fans.slot(Venue.GARAGE, 0) to Help.AMBUSH, Fans.slot(Venue.GARAGE, 1) to Help.JOIN), emptySet())
        walk.jumpTo(walk.fan().spot)
        assertTrue(Help.AMBUSH in walk.backers())
        assertFalse(Help.AMBUSH in walk.backers())
        assertNotNull(walk.takeThanks())
    }

    @Test
    fun whatTheyGiveIsKept() {
        val band = Band("Uno", Logo.samples.first(), BandColor.RED, money = 100)
        val helped = band.helpedBy(listOf(3), Spoils(emptyMap(), item = Item.PICK))
        assertEquals(setOf(3) to 1, helped.helped to helped.items[Item.PICK])
        assertEquals(setOf(3, 11), helped.helpedBy(listOf(11)).helped)
        assertEquals(emptySet<Int>(), helped.rested(Gig.all.first(), Random(1)).helped)
    }

    @Test
    fun theBossesThatWereNotBeatenWait() {
        for (script in scripts) {
            println(script.encounters.map { "${it.scene} ${it.boss} ${it.venue}" })
            assertEquals(Boss.entries.toSet(), script.encounters.mapTo(HashSet()) { it.boss })
            // All that is taught can be learned later
            for (teaching in Teaching.entries) assertTrue("$teaching", script.encounters.any { it.boss == teaching.boss })
            for (one in script.encounters) {
                assertTrue(StoryProgress(endings = mapOf(one.scene to Ending.WON)).waiting(script).isEmpty())
                for (ending in listOf(Ending.LOST, Ending.SKIPPED)) {
                    val now = StoryProgress(endings = mapOf(one.scene to ending))
                    assertEquals(listOf(one), now.waiting(script))
                    assertTrue(now.beaten(script).isEmpty())
                    val later = now.avenge(one.scene)
                    assertTrue(later.waiting(script).isEmpty() && one.boss in later.beaten(script))
                }
            }
            assertTrue(StoryProgress().waiting(script).isEmpty() && StoryProgress().avenge("nada") == StoryProgress())
        }
    }

    @Test
    fun theyWaitWhereTheBandCanGo() {
        for (seed in 1..8) {
            val stops = Stops.of(emptyMap(), seed)
            val all = ArrayList<Spot>()
            for (one in scripts.first().encounters) {
                val spot = Stops.waitingAt(one.venue, stops, all, seed * 31 + one.boss.ordinal)
                assertEquals(one.venue, World.quarterOf(spot))
                val near = (stops.values + all).minOf { it.farFrom(spot) }
                println("${one.boss} $near")
                assertTrue("${one.boss} $spot", stops.values.all { it.farFrom(spot) > 30f } && all.all { it.farFrom(spot) > 30f })
                all += spot
                val walk = Walk(World.doorOf(one.venue), Venue.entries.size, hasFoes = false, Random(seed))
                walk.goTo(spot)
                repeat(2_500) { walk.pass(16f) }
                assertTrue("${one.boss}", walk.spot.farFrom(spot) < 20f)
            }
        }
    }
}
