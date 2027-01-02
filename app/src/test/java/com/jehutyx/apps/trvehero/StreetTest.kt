package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Worn
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Foe
import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Prize
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.battle.Strength
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.story.Ending
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreetTest {
    private val band = Band("Uno", Logo.samples.first(), BandColor.RED, money = 100)
    private val rival = Rival("uno", Stats(life = 100, attack = 10, magic = 0, speed = 1))

    private fun Battle.hurt() = copy(fighters = fighters.map { if (it.id == 1) it.copy(life = 0) else if (it.isOurs) it.copy(life = 10, energy = 3) else it })

    @Test
    fun fromOneToFourComeAndAllAreDifferent() {
        val gangs = (1..400).map { Foe.gang(Foe.CHOLO, Venue.BAR, Random(it)) }
        assertEquals(setOf(1, 2, 3, 4), gangs.map { it.size }.toSet())
        assertTrue(gangs.all { gang -> gang.first().foe == Foe.CHOLO && gang.distinctBy { it.foe }.size == gang.size })
    }

    /** What is found in the way is easier than the story, and with four it is not a wall. */
    @Test
    fun theStreetsCanBeWalked() {
        val wrong = ArrayList<String>()
        for (venue in Venue.entries) {
            // Who only did what was needed, without learning anything in the streets
            val learned = Venue.entries.filter { it < venue }.size * 300
            val strength = Strength(venue.stars, Post.entries.associateWith { Evolution.of(venue.stars) }, Post.entries.associateWith { learned }, 0L)
            for (count in 1..Foe.MOST) {
                fun run(isWise: Boolean): Pair<Float, Float> {
                    var turns = 0
                    val won = (1..200).count { seed ->
                        val luck = Random(seed)
                        fun touch() = if (!isWise) Timing.MISS else luck.nextInt(5).let { if (it == 0) Timing.PERFECT else if (it < 3) Timing.NEAR else Timing.MISS }
                        var now = Battle.begin(Foe.entries.shuffled(luck).take(count).map { it.at(venue, count) }, strength)
                        while (now.ending == null) {
                            turns++
                            now = if (now.turn!!.isOurs) now.play(if (isWise) now.wisely() else Command.Fight(now.targets.first()), luck, touch())!!.after
                            else now.threaten(luck)!!.let { now.playRival(luck, it, List(it.blows) { touch() })!!.after }
                        }
                        now.ending == Ending.WON
                    }
                    return won / 200f to turns / 200f
                }
                val careless = run(false)
                val wise = run(true)
                println("$venue $count: careless $careless wise $wise")
                if (wise.first < 0.97f || careless.first < 0.9f || wise.second > 45) wrong += "$venue $count: careless $careless, wise $wise"
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun eachItemDoesItsThingAndIsGone() {
        val bag = Item.entries.associateWith { 1 }
        val now = Battle.begin(listOf(rival, rival), bag = bag).hurt()
        fun use(item: Item, target: Int? = null) = now.play(Command.Use(item, target), Random(1))!!.also {
            assertEquals(Act.Use(item), it.act)
            assertFalse(item in it.after.items)
            assertFalse(it.after.canUse(item))
        }.after
        val who = now.turn!!.id
        assertTrue(use(Item.TAMALE, 0)[0].life > 30)
        assertTrue(use(Item.COFFEE).band.filter { it.isUp }.all { it.energy == Battle.ENERGY })
        assertTrue(use(Item.MEZCAL, 1)[1].isUp)
        assertTrue(use(Item.FIREWORK).others.all { it.life < 100 })
        assertTrue(use(Item.PICK)[who].isFull)
        // Nothing is wasted
        val whole = Battle.begin(listOf(rival), bag = bag)
        assertEquals(setOf(Item.FIREWORK, Item.PICK), Item.entries.filter(whole::canUse).toSet())
        assertFalse(Battle.begin(listOf(rival)).can(Command.Use(Item.PICK)))
    }

    @Test
    fun onlyWhoWinsIsPaid() {
        val begun = Battle.begin(listOf(rival), bag = mapOf(Item.PICK to 2)).let { it.play(Command.Use(Item.PICK), Random(1))!!.after }
        fun end(isWon: Boolean, prize: Prize) = Spoils.of(begun.copy(fighters = begun.fighters.map { if (it.isOurs == isWon) it else it.copy(life = 0) }), prize)!!
        val prize = Prize(90, Item.MEZCAL)
        val rich = band.copy(items = mapOf(Item.PICK to 2)).after(end(true, prize))
        assertEquals(190L, rich.money)
        assertEquals(mapOf(Item.PICK to 1, Item.MEZCAL to 1), rich.items)
        // What was used is gone, and nothing else is lost
        val lost = band.copy(items = mapOf(Item.PICK to 2)).after(end(false, prize))
        assertEquals(100L to mapOf(Item.PICK to 1), lost.money to lost.items)
        val street = end(false, prize.copy(isStreet = true))
        assertEquals(emptySet<Post>() to 0, street.fallen to street.beers)
        assertEquals(Item.MOST, band.copy(items = mapOf(Item.MEZCAL to Item.MOST)).after(end(true, prize)).items[Item.MEZCAL])
    }

    @Test
    fun bossesAlwaysLeaveSomethingSpecial() {
        for (venue in Venue.entries) for (seed in 1..40) Prize.ofBoss(venue, Random(seed)).let { assertTrue(it.item!!.isSpecial && it.money > venue.pay) }
        val street = (1..2_000).map { Prize.ofStreet(Venue.BAR, 1 + it % 4, Random(it)) }
        assertTrue(street.all { it.money > 0 })
        assertTrue(street.count { it.item != null } / 2_000f in 0.2f..0.35f)
        assertTrue(Prize.ofStreet(Venue.BAR, 4, Random(1)).money > Prize.ofStreet(Venue.BAR, 1, Random(1)).money)
    }

    @Test
    fun theBagIsKept() {
        val items = mapOf(Item.COFFEE to 3, Item.PICK to 1)
        assertEquals(items, Item.of(Item.textOf(items)))
        assertEquals(mapOf(Item.COFFEE to 2), Item.of("COFFEE:2,NOTHING:4,PICK:x,,MEZCAL:0"))
        assertEquals(emptyMap<Item, Int>(), Item.of(""))
    }

    /** Three stars in each concert of the tour, once, pay for all that there is in the shop. */
    @Test
    fun theTourPaysForTheShop() {
        assertTrue(Gear.entries.sumOf { it.price } < Venue.entries.sumOf { it.pay * 3 } * 0.6f)
        // And the first concerts are enough for something
        assertTrue(Gear.entries.filter { it.price > 0 }.minOf { it.price } <= Venue.GARAGE.pay * 3)
    }

    @Test
    fun whatAFightTakesIsMissedInTheNextOne() {
        val begun = Battle.begin(listOf(Foe.entries.first().at(Venue.GARAGE, 1)))
        val drummer = Post.DRUMMER.ordinal
        val singer = Post.SINGER.ordinal
        val won = begun.copy(fighters = begun.fighters.map { if (!it.isOurs || it.id == singer) it.copy(life = 0) else if (it.id == drummer) it.copy(life = it.stats.life / 2, energy = 5) else it })
        val street = Prize(10, null, isStreet = true)
        val worn = Spoils.of(won, street)!!.worn!!
        assertEquals(setOf(Post.DRUMMER, Post.SINGER), worn.keys)
        assertEquals(25, worn.getValue(Post.DRUMMER).energy)
        assertEquals(20, worn.getValue(Post.SINGER).life)
        assertEquals(worn, Worn.of(Worn.textOf(worn)))
        val next = Battle.begin(listOf(Foe.entries.first().at(Venue.GARAGE, 1)), worn = worn)
        assertEquals(5, next[drummer].energy)
        assertTrue(next[drummer].life in next[drummer].stats.life * 45 / 100..next[drummer].stats.life * 55 / 100)
        assertTrue(next[singer].isUp && next[Post.GUITARIST.ordinal].life == next[Post.GUITARIST.ordinal].stats.life)
        // Who loses wakes up rested, and the story has nothing to do with it
        val lost = begun.copy(fighters = begun.fighters.map { if (it.isOurs) it.copy(life = 0) else it })
        assertEquals(emptyMap<Post, Worn>(), Spoils.of(lost, street)!!.worn)
        assertEquals(null, Spoils.of(won, Prize(10))!!.worn)
        assertEquals(emptyMap<Post, Worn>(), Worn.of(""))
    }

    @Test
    fun aLevelMakesAllStrongerAndHealsWhoGetsIt() {
        val tired = band.copy(worn = Post.entries.associateWith { Worn(30, 30) })
        val spoils = Spoils(mapOf(Post.SINGER to 60, Post.DRUMMER to 20), worn = tired.worn)
        assertEquals(mapOf(Post.SINGER to 2), tired.levelsUp(spoils))
        val after = tired.after(spoils)
        assertEquals(Post.entries.toSet() - Post.SINGER, after.worn.keys)
        val usual = Strength().of(Post.SINGER)
        val higher = Strength(experience = after.experience).of(Post.SINGER)
        assertTrue(higher.life > usual.life && higher.energy == usual.energy + 1)
        // A few fights of the first streets are enough for the first level
        assertTrue(Foe.entries.all { it.at(Venue.GARAGE, 1).worth * 3 >= Level.from(2) })
        // And a concert gives all of it back
        val gig = Gig(Venue.GARAGE, 1)
        val rested = tired.rested(gig, Random(2))
        assertTrue(rested.worn.isEmpty() && rested.stops.size == Gig.all.size + Gig.street.size)
    }
}
