package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.map.Stops
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.map.Person
import com.jehutyx.apps.trvehero.core.map.Spot
import com.jehutyx.apps.trvehero.core.map.Thing
import com.jehutyx.apps.trvehero.core.map.Walk
import com.jehutyx.apps.trvehero.core.map.World
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapTest {
    private fun drawn(): String = (0 until World.ROWS).joinToString("\n") { row ->
        (0 until World.COLUMNS).joinToString("") { column -> if (World.isRoad(column, row)) (if (World.isFree(column, row, 1)) "." else "=") else if (World.isFree(column, row, 6)) " " else "#" }
    }

    @Test
    fun eachStarOpensTheWayToTheNextPlace() {
        println(drawn())
        val start = World.doorOf(Venue.GARAGE)
        for (open in 1..Venue.entries.size) for (venue in Venue.entries) {
            val end = World.way(start, World.doorOf(venue), open).lastOrNull() ?: start
            assertEquals("$venue with $open open", venue.ordinal < open, end.farFrom(World.doorOf(venue)) < World.TILE)
        }
    }

    @Test
    fun whoWalksReachesTheDoors() {
        for (venue in Venue.entries) {
            val walk = Walk(null, Venue.entries.size, hasFoes = false, Random(3))
            walk.goTo(World.doorOf(venue))
            repeat(4_000) { walk.pass(16f) }
            assertEquals(venue, walk.door)
            assertTrue(World.isFree(walk.spot, Venue.entries.size))
        }
        // It is pushed against all, and never goes through anything
        val walk = Walk(null, 1, hasFoes = true, Random(4))
        val chance = Random(5)
        repeat(400) {
            walk.push(chance.nextFloat() * 2 - 1, chance.nextFloat() * 2 - 1)
            repeat(40) { walk.pass(16f) }
            assertTrue("${walk.spot}", World.isFree(walk.spot, 1) && World.quarterOf(walk.spot) == Venue.GARAGE)
        }
    }

    @Test
    fun whoWantsToFightComesAndTheOthersDoNot() {
        val walk = Walk(null, 1, hasFoes = true, Random(1))
        val foe = walk.people.first { it.foe != null && it.quarter == Venue.GARAGE }
        fun meet(seconds: Int): Person? = generateSequence { walk.pass(16f) ?: 0 }.take(seconds * 60).firstNotNullOfOrNull { it as? Person }
        // Nobody fights in front of the place
        assertNull(meet(30))
        walk.goTo(foe.home)
        val met = meet(30)
        assertNotNull(met?.foe)
        walk.stop()
        walk.finish(met, isWon = true)
        assertFalse(met!!.isHere)
        assertNull(meet(2))
        // Who loses wakes up in front of the place
        walk.finish(met, isWon = false)
        assertEquals(World.doorOf(Venue.GARAGE), walk.spot)
        assertTrue(Walk(null, 6, hasFoes = false, Random(1)).people.none { it.foe != null })
    }

    @Test
    fun eachQuarterHasItsQuesadillas() {
        assertEquals(Venue.entries.toSet(), World.stands.keys)
        for ((venue, stand) in World.stands) {
            println("stand $venue $stand")
            val walk = Walk(World.doorOf(venue), Venue.entries.size, hasFoes = false, Random(3))
            assertFalse("$venue", walk.isAtStand)
            walk.goTo(stand)
            repeat(1_500) { walk.pass(16f) }
            assertTrue("$venue", walk.isAtStand)
        }
    }

    @Test
    fun aConcertGoesSomewhereElseAndTheOthersStay() {
        for (seed in 1..12) {
            var all = Stops.of(emptyMap(), seed)
            assertEquals((Gig.all + Gig.street).toSet(), all.keys)
            assertEquals(all, Stops.of(emptyMap(), seed))
            assertEquals(all, Stops.of(Stops.textOf(all)))
            for (gig in Gig.all + Gig.street) {
                val now = Stops.moved(all, gig, Random(seed))
                assertEquals(all - gig, now - gig)
                assertTrue("$gig", now.getValue(gig).farFrom(all.getValue(gig)) > 60f)
                assertTrue("$gig", World.quarterOf(now.getValue(gig)) == gig.venue)
                assertTrue("$gig", now.filterKeys { it != gig }.values.all { it.farFrom(now.getValue(gig)) > 40f })
                all = now
            }
            // And the band can walk to all of them
            val walk = Walk(null, Venue.entries.size, hasFoes = false, Random(seed)).also { it.stops = all }
            for (gig in (Gig.all + Gig.street).shuffled(Random(seed)).take(5)) {
                walk.goTo(all.getValue(gig))
                repeat(3_000) { walk.pass(16f) }
                assertEquals(gig, walk.stop)
            }
        }
    }

    /** Each one is in another part of the quarter, also after many of them have moved. */
    @Test
    fun theMainConcertsAreAllOverThePlace() {
        val near = ArrayList<Pair<Float, Venue>>()
        for (seed in 1..40) {
            var all = Stops.of(emptyMap(), seed)
            repeat(12) { time ->
                for (venue in Venue.entries) {
                    val spots = List(Gig.IN_EACH) { all.getValue(Gig(venue, it)) }
                    near += minOf(spots[0].farFrom(spots[1]), spots[1].farFrom(spots[2]), spots[0].farFrom(spots[2])) to venue
                    for (spot in spots) assertTrue(all.filter { !it.key.isMain && it.key.venue == venue }.values.all { it.farFrom(spot) > 40f })
                }
                all = Stops.moved(all, (Gig.all + Gig.street).random(Random(seed * 50 + time)), Random(seed + time))
            }
        }
        assertTrue("${near.minBy { it.first }}", near.all { it.first > 90f })
    }

    /** Nothing in between stops them. */
    @Test
    fun whoIsSeenAndWaitsIsReached() {
        val reached = (1..120).count { seed ->
            val walk = Walk(null, 1, hasFoes = true, Random(seed))
            repeat(200) { walk.pass(16f) }
            walk.goTo(walk.people.first { it.foe != null && it.quarter == Venue.GARAGE }.home)
            var times = 0
            while (walk.people.none { it.isChasing } && times++ < 4_000) walk.pass(16f)
            walk.stop()
            (1..600).any { walk.pass(16f) != null }
        }
        println("reached: $reached of 120")
        assertTrue("$reached", reached >= 118)
    }

    /** Unless they are in the way. */
    @Test
    fun whoRunsCanGetAway() {
        val away = (1..40).count { seed ->
            val walk = Walk(null, 1, hasFoes = true, Random(seed))
            // Nobody sees the band at first
            repeat(200) { walk.pass(16f) }
            walk.goTo(walk.people.first { it.foe != null && it.quarter == Venue.GARAGE }.home)
            var times = 0
            while (walk.people.none { it.isChasing } && times++ < 4_000) walk.pass(16f)
            walk.goTo(World.doorOf(Venue.GARAGE))
            (1..1_500).all { walk.pass(16f) == null } && walk.door == Venue.GARAGE
        }
        println("away: $away of 40")
        assertTrue("$away", away >= 30)
    }

    @Test
    fun whereItWasIsKept() {
        val there = World.middleOf(5, 53)
        assertEquals(there, Spot.of(there.text))
        assertEquals(there, Walk(Spot.of(there.text), 1, false, Random(1)).spot)
        // Inside something, in a place that is closed, or what can't be read
        val house = World.things.first { it.thing == Thing.HOUSE }
        for (bad in listOf(Spot(house.middle, house.floor - 8), World.doorOf(Venue.FESTIVAL), Spot.of("x:1"), Spot.of(""))) assertEquals(World.doorOf(Venue.GARAGE), Walk(bad, 1, false, Random(1)).spot)
    }
}
