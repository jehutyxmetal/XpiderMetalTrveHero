package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Gift
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.battle.Threat
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.ScriptReader
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleTest {
    private val chance = Random(7)
    private val weak = Rival("uno", Stats(life = 1_000, attack = 10, magic = 0, speed = 11), likes = setOf(Gift.DEMO))
    private val rival = Battle.BAND
    private fun battle(vararg rivals: Rival) = Battle.begin(rivals.toList(), Gift.first)

    /** Goes on until it is the turn of one of the band, who only hit. */
    private fun Battle.until(post: Post): Battle {
        var now = this
        while (now.turn!!.id != post.ordinal) now = (if (now.turn!!.isOurs) now.play(Command.Fight(now.targets.first()), chance) else now.playRival(chance))!!.after
        return now
    }

    private fun Battle.change(id: Int, life: Int) = copy(fighters = fighters.map { if (it.id == id) it.copy(life = life) else it })

    @Test
    fun theFasterOnesActFirstAndWhoActsTwiceWaits() {
        var now = battle(weak.copy(stats = weak.stats.copy(turns = 2)))
        val order = ArrayList<Int>()
        while (now.round == 1) {
            order += now.turn!!.id
            now = (if (now.turn!!.isOurs) now.play(Command.Fight(rival), chance) else now.playRival(chance))!!.after
        }
        assertEquals(listOf(Post.WINDS.ordinal, Post.GUITARIST.ordinal, rival, Post.SINGER.ordinal, Post.BASSIST.ordinal, Post.DRUMMER.ordinal, rival), order)
        assertEquals(Post.WINDS.ordinal, now.turn!!.id)
    }

    @Test
    fun onlyWhatCanBeDoneIsDone() {
        val now = battle(weak)
        assertNull(now.playRival(chance))
        assertFalse(now.can(Command.Fight(Post.SINGER.ordinal)))
        assertFalse(now.can(Command.Cast(rival)))
        assertFalse(now.can(Command.Give(Gift.BREAD)))
        assertNull(now.copy(gifts = emptyMap()).play(Command.Give(Gift.BREAD, rival), chance))
        val tired = now.copy(fighters = now.fighters.map { it.copy(energy = 2) })
        assertNull(tired.play(Command.Cast(), chance))
    }

    @Test
    fun magicCostsEnergyThatComesBack() {
        val now = battle(weak)
        val cast = now.play(Command.Cast(), chance)!!.after
        assertEquals(Battle.ENERGY - Magic.AIR.cost + 3, cast[Post.WINDS.ordinal].energy)
        assertEquals(Battle.ENERGY, now.play(Command.Fight(rival), chance)!!.after[Post.WINDS.ordinal].energy)
    }

    @Test
    fun theWindLeavesTheRivalsForTheEnd() {
        val cast = battle(weak, weak).play(Command.Cast(), chance)!!
        assertEquals(2, cast.effects.filterIsInstance<Effect.Hurt>().size)
        var now = cast.after
        repeat(4) {
            assertTrue(now.turn!!.isOurs)
            now = now.play(Command.Fight(rival), chance)!!.after
        }
        assertEquals(rival, now.turn!!.id)
        assertFalse(now.playRival(chance)!!.after[rival].isLate)
    }

    @Test
    fun theEarthAndTheCoffeeLastTwoMoreRounds() {
        val guarded = battle(weak).until(Post.DRUMMER).play(Command.Cast(), chance)!!.after
        assertEquals(2, guarded.round)
        // Ten, half of it, and the chance
        fun most(now: Battle) = (1..60).maxOf { seed -> now.copy(fighters = now.fighters.map { it.copy(acted = if (it.isOurs) 1 else 0) }).playRival(Random(seed))!!.effects.maxOf { (it as Effect.Hurt).amount } }
        assertTrue(most(guarded) <= 6)
        assertTrue(most(guarded.copy(round = 3)) <= 6)
        assertTrue(most(guarded.copy(round = 4)) > 6)
        val calm = battle(weak).play(Command.Give(Gift.COFFEE, rival), chance)!!.after
        assertTrue(most(calm) <= 6)
        assertTrue(most(calm.copy(round = 4)) > 6)
    }

    @Test
    fun theWaterHealsNoMoreThanWhatIsMissing() {
        val now = battle(weak).until(Post.BASSIST).change(Post.DRUMMER.ordinal, life = 70)
        assertEquals(listOf(Effect.Healed(Post.DRUMMER.ordinal, 5)), now.play(Command.Cast(Post.DRUMMER.ordinal), chance)!!.effects)
    }

    @Test
    fun theSacredOneRaisesWhoFellBeforeHealingAll() {
        val hurt = battle(weak).until(Post.SINGER)
        assertTrue(hurt.can(Command.Cast()))
        val fallen = hurt.change(Post.DRUMMER.ordinal, life = 0)
        assertFalse(fallen.can(Command.Cast()))
        val raised = fallen.play(Command.Cast(Post.DRUMMER.ordinal), chance)!!.after
        assertEquals(30, raised[Post.DRUMMER.ordinal].life)
        // Its turn comes in the next round
        assertEquals(Post.BASSIST.ordinal, raised.turn!!.id)
        assertEquals(2, raised.play(Command.Fight(rival), chance)!!.after.round)
    }

    @Test
    fun aGiftThatItLikesMakesAFriend() {
        var now = battle(weak)
        now = now.play(Command.Give(Gift.BREAD, rival), chance)!!.after
        assertEquals(20, now[rival].sympathy)
        assertEquals(1, now.gifts[Gift.BREAD])
        now = now.play(Command.Give(Gift.DEMO, rival), chance)!!.after.until(Post.SINGER)
        val last = now.play(Command.Give(Gift.DEMO, rival), chance)!!
        assertEquals(Effect.Pleased(rival, 50, isFavorite = true, isFriend = true), last.effects.single())
        assertEquals(Ending.FRIENDS, last.after.ending)
        assertNull(last.after.turn)
    }

    @Test
    fun theSpiritsHealProtectAndHurt() {
        val now = battle(weak, weak).change(Post.SINGER.ordinal, 10)
        assertEquals(35, now.play(Command.Give(Gift.CANDLE), chance)!!.after[Post.SINGER.ordinal].life)
        assertEquals(Battle.BAND, now.play(Command.Give(Gift.CORN), chance)!!.effects.count { it is Effect.Guarded })
        assertEquals(2, now.play(Command.Give(Gift.COPAL), chance)!!.effects.count { it is Effect.Hurt && it.amount in 25..35 })
    }

    @Test
    fun aFriendAndOneThatWasBeatenIsToWin() {
        val now = battle(weak, weak)
        val mixed = now.copy(fighters = now.fighters.map { if (it.id == rival) it.copy(isFriend = true) else if (it.id == rival + 1) it.copy(life = 0) else it })
        assertEquals(Ending.WON, mixed.ending)
        assertEquals(Ending.LOST, now.copy(fighters = now.fighters.map { if (it.isOurs) it.copy(life = 0) else it }).ending)
    }

    private val neighbor = ScriptReader.read(File("src/main/assets/story/es.txt").readText()).script.rivals.getValue("vecino")

    /** @param touch how each blow is touched */
    private fun endings(touch: (Random) -> Timing = { Timing.MISS }, how: Battle.() -> Command): Map<Ending, Int> = (1..2_000).map { seed ->
        val luck = Random(seed)
        var now = Battle.begin(listOf(neighbor), Gift.first)
        while (now.ending == null) {
            assertTrue(now.round < 100)
            now = if (now.turn!!.isOurs) now.play(now.how(), luck, touch(luck)).also { assertNotNull(it) }!!.after
            else now.threaten(luck)!!.let { now.playRival(luck, it, List(it.blows) { touch(luck) })!!.after }
        }
        now.ending!!
    }.groupingBy { it }.eachCount()

    /** Heals who needs it, raises who fell, and hits with the best that there is. */
    private fun Battle.wisely(): Command {
        val weakest = band.filter { it.isUp }.minBy { it.life.toFloat() / it.stats.life }
        return when {
            !canCast -> Command.Fight(targets.first())
            magic == Magic.FIRE -> Command.Cast(targets.first())
            magic == Magic.WATER && weakest.life < weakest.stats.life * 0.6f -> Command.Cast(weakest.id)
            magic == Magic.EARTH && turn!!.guarded <= round -> Command.Cast()
            magic == Magic.AIR -> Command.Cast()
            magic == Magic.SACRED && magicTargets.isNotEmpty() -> Command.Cast(magicTargets.first())
            else -> Command.Fight(targets.first())
        }
    }

    @Test
    fun theNeighborIsNeitherImpossibleNorAGift() {
        val onlyHits = endings { Command.Fight(targets.first()) }
        val wise = endings { wisely() }
        // Somebody who is learning: one of each five just in time, and two near
        val learning = endings({ it.nextInt(5).let { part -> if (part == 0) Timing.PERFECT else if (part < 3) Timing.NEAR else Timing.MISS } }) { Command.Fight(targets.first()) }
        val untouched = endings({ Timing.NONE }) { Command.Fight(targets.first()) }
        println("only hits $onlyHits, wise $wise, learning $learning, untouched $untouched")
        // Without a single touch to the beat it is hard, and who begins to learn it notices
        assertTrue("$onlyHits", (onlyHits[Ending.WON] ?: 0) in 200..1_200)
        assertTrue("$learning", (learning[Ending.WON] ?: 0) in 1_700..1_995)
        assertTrue("$untouched", (untouched[Ending.WON] ?: 0) in 1_200..1_900)
        assertTrue("$wise", (wise[Ending.WON] ?: 0) > 1_850)
        // Who listened to what it said makes a friend
        assertEquals(2_000, endings { if ((gifts[Gift.DEMO] ?: 0) > 0) Command.Give(Gift.DEMO, rival) else Command.Fight(rival) }[Ending.FRIENDS])
    }

    @Test
    fun aRivalAlsoHitsAll() {
        val now = battle(weak).copy(fighters = battle(weak).fighters.map { it.copy(acted = if (it.isOurs) 1 else 0) })
        val acts = (1..50).map { now.playRival(Random(it))!! }
        assertTrue(acts.any { it.act == Act.Rampage && it.effects.size == Battle.BAND })
        assertTrue(acts.any { it.act == Act.Strike && it.effects.size == 1 })
    }

    @Test
    fun aBossGetsReadyAndThenHitsAll() {
        var now = battle(weak.copy(final = "Rabia", every = 2, powers = 1))
        val acts = ArrayList<Act>()
        while (acts.size < 6) {
            if (now.turn!!.isOurs) now = now.play(Command.Fight(rival), chance)!!.after
            else now.playRival(chance)!!.let {
                acts += if (it.act == Act.Rampage) Act.Strike else it.act
                if (it.act == Act.Prepare) assertTrue(it.effects.isEmpty() && it.after[rival].isReady)
                if (it.act == Act.Final) assertEquals(now.band.count { one -> one.isUp }, it.effects.size)
                now = it.after
            }
        }
        assertEquals(listOf(Act.Strike, Act.Prepare, Act.Final, Act.Strike, Act.Prepare, Act.Final), acts)
    }

    @Test
    fun aBossUsesItsAttacksInTurns() {
        assertEquals(Boss.entries.size, Cast.ALL - Cast.BOSSES)
        assertEquals(Boss.entries.size, Boss.entries.map { it.key }.toSet().size)
        for (boss in Boss.entries) assertEquals(Boss.ATTACKS, boss.blasts.size)
        var now = battle(weak.copy(powers = Boss.ATTACKS, every = 1))
        val powers = ArrayList<Int>()
        while (powers.size < 10) {
            if (now.turn!!.isOurs) now = now.play(Command.Fight(rival), chance)!!.after
            else now.playRival(chance)!!.let {
                // What is announced is what comes
                powers += it.power
                now = it.after
            }
        }
        assertEquals(listOf(0, 0, 1, 1, 2, 2, 3, 3, 0, 0), powers)
    }

    @Test
    fun theScriptKnowsTheBosses() {
        fun read(more: String) = ScriptReader.read("personaje: x | nombre: El Moreno | figura: ${Cast.ALL}\nrival: x | vida: 9 | ataque: 9 | velocidad: 9$more")
        assertEquals(Boss.MORENO, Boss.of(read("").script.guests.getValue("x").figure))
        assertEquals(Boss.ATTACKS, read("").script.rivals.getValue("x").powers)
        assertTrue(read(" | final: Otro").problems.any { "ya trae sus ataques" in it })
        assertNull(Boss.of(Cast.BOSSES - 1))
    }

    /** When only the rival is left to act. */
    private fun Battle.threatened() = copy(fighters = fighters.map { it.copy(acted = if (it.isOurs) 1 else 0) })

    @Test
    fun aBlowInTheBeatIsStronger() {
        val now = battle(weak)
        fun hurt(timing: Timing) = (now.play(Command.Fight(rival), Random(3), timing)!!.effects.single() as Effect.Hurt).amount
        assertEquals(hurt(Timing.NONE), hurt(Timing.MISS))
        assertTrue(hurt(Timing.PERFECT) > hurt(Timing.NEAR) && hurt(Timing.NEAR) > hurt(Timing.MISS))
    }

    @Test
    fun aParryStopsAllAndHitsBack() {
        val now = battle(weak).threatened()
        val one = Threat(Act.Strike, listOf(Post.SINGER.ordinal), blows = 2)
        fun answer(threat: Threat, vararg answers: Timing) = now.playRival(Random(3), threat, answers.toList())!!
        val parried = answer(one, Timing.PERFECT, Timing.PERFECT)
        assertEquals(Post.SINGER.ordinal, parried.counter)
        assertEquals(now[Post.SINGER.ordinal].life, parried.after[Post.SINGER.ordinal].life)
        assertTrue(parried.after[rival].life < now[rival].life)
        fun hurt(vararg answers: Timing) = answer(one, *answers).let { played ->
            assertNull(played.counter)
            (played.effects.single() as Effect.Hurt).amount
        }
        // Each one of its blows counts
        assertTrue(hurt(Timing.PERFECT, Timing.MISS) < hurt(Timing.MISS, Timing.MISS))
        assertTrue(hurt(Timing.NEAR, Timing.NEAR) < hurt(Timing.NONE, Timing.NONE))
        assertTrue(hurt(Timing.NONE, Timing.NONE) < hurt(Timing.MISS, Timing.MISS))
        val all = answer(Threat(Act.Final, now.band.map { it.id }), Timing.PERFECT)
        assertEquals(Battle.BAND, all.effects.count { it is Effect.Parried })
        assertEquals(Post.DRUMMER.ordinal, all.counter)
    }

    @Test
    fun aCounterCanEndTheBattle() {
        val now = battle(weak).threatened().change(rival, life = 1)
        assertEquals(Ending.WON, now.playRival(chance, Threat(Act.Strike, listOf(0)), listOf(Timing.PERFECT))!!.after.ending)
    }
}
