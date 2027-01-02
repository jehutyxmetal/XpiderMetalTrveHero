package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Card
import com.jehutyx.apps.trvehero.core.battle.Meddler
import com.jehutyx.apps.trvehero.core.battle.Roulette
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Reach
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.battle.Threat
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Venue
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
    private val weak = Rival("uno", Stats(life = 1_000, attack = 10, magic = 0, speed = 11))
    private val rival = Battle.BAND
    private fun battle(vararg rivals: Rival) = Battle.begin(rivals.toList())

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
        assertFalse(now.can(Command.Cast(Magic.GALE, rival)))
        // Of another element
        assertFalse(now.can(Command.Cast(Magic.FLARE, rival)))
        assertFalse(now.can(Command.Fifth))
        val tired = now.copy(fighters = now.fighters.map { it.copy(energy = 2) })
        assertNull(tired.play(Command.Cast(Magic.GALE), chance))
    }

    @Test
    fun magicCostsEnergyThatComesBack() {
        val now = battle(weak)
        val cast = now.play(Command.Cast(Magic.GALE), chance)!!.after
        assertEquals(Battle.ENERGY - Magic.GALE.cost + 2, cast[Post.WINDS.ordinal].energy)
        assertEquals(Battle.ENERGY, now.play(Command.Fight(rival), chance)!!.after[Post.WINDS.ordinal].energy)
    }

    @Test
    fun theWindLeavesTheRivalsForTheEnd() {
        val cast = battle(weak, weak).play(Command.Cast(Magic.GALE), chance)!!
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
    fun theEarthLastsTwoMoreRoundsAndTheBlessingOne() {
        val guarded = battle(weak).until(Post.DRUMMER).play(Command.Cast(Magic.WALL), chance)!!.after
        assertEquals(2, guarded.round)
        // Ten, half of it, and the chance
        fun most(now: Battle) = (1..60).maxOf { seed -> now.copy(fighters = now.fighters.map { it.copy(acted = if (it.isOurs) 1 else 0) }).playRival(Random(seed))!!.effects.maxOf { (it as Effect.Hurt).run { if (isCritical) 0 else amount } } }
        assertTrue(most(guarded) <= 6)
        assertTrue(most(guarded.copy(round = 3)) <= 6)
        assertTrue(most(guarded.copy(round = 4)) > 6)
        val calm = battle(weak).until(Post.SINGER).play(Command.Cast(Magic.BLESSING), chance)!!.after
        assertTrue(most(calm) <= 6)
        assertTrue(most(calm.copy(round = 3)) > 6)
    }

    @Test
    fun theWaterHealsNoMoreThanWhatIsMissing() {
        val now = battle(weak).until(Post.BASSIST).change(Post.DRUMMER.ordinal, life = 70)
        assertEquals(listOf(Effect.Healed(Post.DRUMMER.ordinal, 5)), now.play(Command.Cast(Magic.SPRING, Post.DRUMMER.ordinal), chance)!!.effects)
    }

    @Test
    fun theSacredOneRaisesWhoFellBeforeHealingAll() {
        val hurt = battle(weak).until(Post.SINGER)
        assertTrue(hurt.can(Command.Cast(Magic.VIGIL)))
        val fallen = hurt.change(Post.DRUMMER.ordinal, life = 0)
        assertFalse(fallen.can(Command.Cast(Magic.VIGIL)))
        val raised = fallen.play(Command.Cast(Magic.VIGIL, Post.DRUMMER.ordinal), chance)!!.after
        assertEquals(30, raised[Post.DRUMMER.ordinal].life)
        // Its turn comes in the next round
        assertEquals(Post.BASSIST.ordinal, raised.turn!!.id)
        assertEquals(2, raised.play(Command.Fight(rival), chance)!!.after.round)
    }

    private fun Battle.with(post: Post, how: (Fighter) -> Fighter) = copy(fighters = fighters.map { if (it.id == post.ordinal) how(it) else it })

    @Test
    fun eachElementHasFourMagicsAndAllOfThemDoSomething() {
        for (element in Element.entries) {
            val magics = Magic.of(element)
            assertEquals(Magic.EACH, magics.size)
            // Somebody is hurt and tired
            val now = Battle.begin(listOf(weak), elements = Post.entries.associateWith { element }).let { begun -> begun.copy(fighters = begun.fighters.map { if (it.isOurs) it.copy(life = 20, energy = 12) else it }) }
            assertEquals(magics.sortedBy { it.step }, now.magics)
            for (magic in magics) {
                assertTrue(magic.cost in 1..12)
                val played = now.play(Command.Cast(magic, now.targetsOf(magic.reach).firstOrNull()), chance)!!
                assertTrue("$magic", played.effects.isNotEmpty())
                assertTrue("$magic", played.effects.any { (it.who == rival) == (magic.reach == Reach.RIVAL || magic.reach == Reach.RIVALS) })
            }
        }
    }

    private val edges = mapOf(Element.FIRE to Magic.FIRE_EDGE, Element.WATER to Magic.WATER_EDGE, Element.EARTH to Magic.EARTH_EDGE, Element.AIR to Magic.AIR_EDGE, Element.SACRED to Magic.SACRED_EDGE)

    @Test
    fun whatIsFullOfAnElementHitsWithIt() {
        for ((element, magic) in edges) {
            val all = Post.entries.associateWith { element }
            fun hits(weakness: Element?, isEdged: Boolean) = (1..300).map { seed ->
                val begun = Battle.begin(listOf(weak.copy(weakness = weakness)), elements = all).let { it.copy(fighters = it.fighters.map { one -> if (one.isOurs) one.copy(life = 20, edged = if (isEdged) 1 else 0) else one }) }
                begun.play(Command.Fight(rival), Random(seed), Timing.NEAR)!!
            }
            fun List<com.jehutyx.apps.trvehero.core.battle.Played>.mean() = map { turn -> turn.effects.filterIsInstance<Effect.Hurt>().first { !it.isBurn }.amount }.average()
            val usual = hits(null, false)
            val edged = hits(null, true)
            assertTrue("$element", usual.all { it.edge == null } && edged.all { it.edge == element })
            assertTrue("$element", edged.mean() > usual.mean() * 1.2)
            assertTrue("$element", hits(element, true).mean() > edged.mean() * 1.3)
            val who = edged.first().who
            when (element) {
                Element.FIRE -> assertTrue(edged.all { it.after[rival].burn > 0 })
                Element.WATER -> assertTrue(edged.all { it.after[who].life > 20 })
                Element.EARTH -> assertTrue(edged.all { it.after[who].guarded >= 1 })
                Element.AIR -> assertTrue(edged.all { it.after[rival].isLate })
                Element.SACRED -> assertTrue(edged.count { turn -> turn.effects.any { it is Effect.Hurt && it.isCritical } } > usual.count { turn -> turn.effects.any { it is Effect.Hurt && it.isCritical } } + 40)
            }
            // It is cast on oneself, and ends after a while
            val cast = Battle.begin(listOf(weak), elements = all).play(Command.Cast(magic), chance)!!
            assertEquals(listOf(Effect.Edged(cast.who)), cast.effects)
            assertEquals(element, cast.after[cast.who].edge(3))
            assertNull(cast.after[cast.who].edge(4))
        }
    }

    private fun of(element: Element, vararg rivals: Rival) = Battle.begin(rivals.toList(), elements = Post.entries.associateWith { element })

    @Test
    fun theFireGoesOnBurningUntilItEnds() {
        val lit = of(Element.FIRE, weak).play(Command.Cast(Magic.EMBERS, rival), chance)!!.after
        assertEquals(3, lit[rival].burning)
        fun burnt(round: Int) = lit.copy(round = round).threatened().playRival(chance, Threat(Act.Strike, listOf(0)))!!.effects.filterIsInstance<Effect.Hurt>().filter { it.isBurn }
        assertEquals(listOf(rival), burnt(3).map { it.who })
        assertEquals(emptyList<Effect>(), burnt(4))
        // It can end the battle
        assertEquals(Ending.WON, lit.change(rival, life = 1).threatened().playRival(chance, Threat(Act.Prepare, emptyList()))!!.after.ending)
    }

    @Test
    fun fervorMakesTheBlowsStronger() {
        val now = of(Element.FIRE, weak)
        val fervent = now.copy(fighters = now.fighters.map { it.copy(fervent = 3) })
        fun hurt(battle: Battle) = (battle.play(Command.Fight(rival), Random(3))!!.effects.single() as Effect.Hurt).amount
        assertTrue(hurt(fervent) > hurt(now))
        assertEquals(hurt(now), hurt(fervent.copy(round = 4)))
    }

    @Test
    fun theFifthFillsUpWithWhatHurtsAndIsSpent() {
        val now = battle(weak).threatened()
        val hurt = now.playRival(chance, Threat(Act.Strike, listOf(Post.WINDS.ordinal)))!!.after
        assertTrue(hurt[Post.WINDS.ordinal].fifth in 1 until Battle.FULL)
        assertEquals(0, hurt[Post.SINGER.ordinal].fifth)
        assertEquals(0, hurt[rival].fifth)
        // What is stopped doesn't count
        assertEquals(0, now.playRival(chance, Threat(Act.Strike, listOf(Post.WINDS.ordinal)), listOf(Timing.PERFECT))!!.after[Post.WINDS.ordinal].fifth)
        for (element in Element.entries) {
            val full = of(element, weak, weak).with(Post.WINDS) { it.copy(fifth = Battle.FULL) }.change(Post.SINGER.ordinal, life = 0)
            val played = full.play(Command.Fifth, Random(5))!!
            assertEquals(Act.Fifth(element), played.act)
            assertEquals(0, played.after[Post.WINDS.ordinal].fifth)
            val blow = (full.play(Command.Fight(rival), Random(5))!!.effects.single() as Effect.Hurt).amount
            for (hit in played.effects.filterIsInstance<Effect.Hurt>()) assertTrue("$element", hit.amount > blow * 2)
            assertEquals(2, played.effects.count { it is Effect.Hurt })
            // And each element leaves something else
            assertTrue("$element", played.effects.size > 2)
            assertEquals(element == Element.SACRED, played.after[Post.SINGER.ordinal].isUp)
        }
    }

    @Test
    fun aWeaknessMakesItsElementHurtMore() {
        fun hurt(weakness: Element?, element: Element, command: Command): Effect.Hurt =
            of(element, weak.copy(weakness = weakness)).with(Post.WINDS) { it.copy(fifth = Battle.FULL) }.play(command, Random(5))!!.effects.filterIsInstance<Effect.Hurt>().first()
        for ((element, magic) in listOf(Element.FIRE to Magic.FLARE, Element.WATER to Magic.WAVE, Element.EARTH to Magic.QUAKE, Element.AIR to Magic.GALE, Element.SACRED to Magic.LIGHT)) {
            val cast = Command.Cast(magic, rival.takeIf { magic.reach == Reach.RIVAL })
            for (command in listOf(cast, Command.Fifth)) {
                val usual = hurt(null, element, command)
                val more = hurt(element, element, command)
                assertFalse(usual.isWeak)
                assertTrue("$element", more.isWeak && more.amount > usual.amount * 1.3f)
                // Another one is the same as none
                assertEquals(usual, hurt(Element.entries.first { it != element }, element, command))
            }
            // A blow has no element
            assertFalse(hurt(element, element, Command.Fight(rival)).isWeak)
        }
        // The fire that stays
        fun burn(weakness: Element?) = of(Element.FIRE, weak.copy(weakness = weakness)).play(Command.Cast(Magic.EMBERS, rival), chance)!!.after[rival].burn
        assertTrue(burn(Element.FIRE) > burn(null))
    }

    @Test
    fun onlyAFuriousFireCallsTheLadyOfTheTarot() {
        fun of(element: Element, fifth: Int = Battle.FULL) = Battle.begin(listOf(weak), elements = Post.entries.associateWith { element }).let { begun ->
            begun.copy(fighters = begun.fighters.map { if (it.isOurs) it.copy(fifth = fifth) else it })
        }
        fun Battle.fell() = change(Post.SINGER.ordinal, life = 0).change(Post.BASSIST.ordinal, life = 0)
        for (element in Element.entries) assertEquals(element == Element.FIRE, of(element).fell().can(Command.Rise()))
        assertFalse(of(Element.FIRE, fifth = Battle.FULL - 1).fell().can(Command.Rise()))
        // There is nobody to raise
        assertFalse(of(Element.FIRE).can(Command.Rise()))
        val now = of(Element.FIRE).fell()
        val cards = HashSet<Card>()
        repeat(60) { seed ->
            val played = now.play(Command.Rise(), Random(seed))!!
            val card = (played.act as Act.Rise).card
            cards += card
            for (post in listOf(Post.SINGER, Post.BASSIST)) assertEquals(Math.round(now[post.ordinal].stats.life * card.life), played.after[post.ordinal].life)
            // It was this or its fifth
            assertEquals(0, played.after[played.who].fifth)
            assertEquals(now[Post.DRUMMER.ordinal].life, played.after[Post.DRUMMER.ordinal].life)
        }
        assertEquals(Card.entries.toSet(), cards)
        assertEquals(listOf(0.2f, 0.5f, 0.8f, 1f), Card.entries.map { it.life })
    }

    @Test
    fun theCardIsTheOneWhereTheWheelStops() {
        val now = Battle.begin(listOf(weak), elements = Post.entries.associateWith { Element.FIRE }).let { it.copy(fighters = it.fighters.map { one -> one.copy(fifth = Battle.FULL) }) }.change(Post.SINGER.ordinal, life = 0)
        for (card in Card.entries) assertEquals(Act.Rise(card), now.play(Command.Rise(card), chance)!!.act)
        // Each one is there twice, and is as long under the hand
        assertEquals(Card.entries.associateWith { 2 }, Roulette.slots.groupingBy { it }.eachCount())
        assertEquals(0, Roulette.slotAt(-5f))
        assertEquals(Roulette.slots.indices + 0, (0..8).map { Roulette.slotAt(it * Roulette.EACH_MS + 1f) })
    }

    private val boss = Rival("jefe", Stats(life = 1_000, attack = 30, magic = 0, speed = 11, turns = 2), powers = Boss.ATTACKS)

    /** With a boss that has acted some times and has this life, when it is the turn of one of the band. */
    private fun late(life: Int, turns: Int, canMeddle: Boolean = true, rival: Rival = boss) = Battle.begin(listOf(rival), canMeddle = canMeddle).let { begun ->
        begun.copy(fighters = begun.fighters.map { if (it.isOurs) it else it.copy(life = life, turns = turns) })
    }

    @Test
    fun somebodyComesToLookOnlyWhenABossIsAboutToLose() {
        fun Battle.next() = play(Command.Cheer.takeIf { can(it) } ?: Command.Fight(rival), chance)!!.after
        assertNull(late(life = 600, turns = 6).next().watcher)
        assertNull(late(life = 300, turns = 5).next().watcher)
        assertNull(late(life = 300, turns = 6, canMeddle = false).next().watcher)
        assertNull(late(life = 300, turns = 6, rival = boss.copy(powers = 0)).next().watcher)
        // Nobody comes when it is over
        assertNull(late(life = 1, turns = 6).next().watcher)
        val seen = (1..60).map { late(life = 300, turns = 6).play(Command.Fight(rival), Random(it))!!.after }
        assertEquals(Meddler.entries.toSet(), seen.map { it.watcher!!.meddler!! }.toSet())
        for (now in seen) {
            // Only looks: the magic doesn't reach it
            assertEquals(listOf(rival), now.targets)
            assertEquals(1, now.others.size)
            assertEquals(listOf(rival, now.onlooker!!.id), now.strikable)
        }
    }

    @Test
    fun theBossHitsWhoLooksAndBothFight() {
        var now = late(life = 300, turns = 6).play(Command.Fight(rival), chance)!!.after
        val one = now.onlooker!!
        while (now.turn!!.isOurs) now = now.play(Command.Fight(rival), chance)!!.after
        // It may do it or not
        val all = (1..200).map { now.threaten(Random(it))!! }
        assertTrue(all.count { it.act == Act.Recruit } in 60..140)
        // Who was not called goes on looking
        assertEquals(one.id, now.playRival(Random(1), all.first { it.act != Act.Recruit })!!.after.onlooker?.id)
        val threat = all.first { it.act == Act.Recruit }
        assertEquals(Act.Recruit to listOf(one.id), threat.act to threat.targets)
        val before = now.band.map { it.life }
        val played = now.playRival(chance, threat)!!
        val after = played.after
        assertEquals(before, after.band.map { it.life })
        val hurt = played.effects.first() as Effect.Hurt
        // It gets angry, and hits harder
        assertEquals(Effect.Enraged(one.id), played.effects.last())
        assertTrue(after[one.id].fervent >= after.round)
        assertEquals(one.id to one.stats.life - hurt.amount, hurt.who to after[one.id].life)
        assertTrue(after[one.id].life in 1 until one.stats.life)
        assertNull(after.watcher)
        assertEquals(listOf(rival, one.id), after.targets)
        assertEquals(one.stats, after.rival(one.id).stats)
        // And it isn't won until both are down
        assertNull(after.change(rival, life = 0).ending)
        assertEquals(Ending.WON, after.change(rival, life = 0).change(one.id, life = 0).ending)
        // It acts, and nobody else comes
        now = after
        var hasActed = false
        repeat(20) {
            if (now.ending != null) return@repeat
            hasActed = hasActed || now.turn!!.id == one.id
            now = (if (now.turn!!.isOurs) now.play(Command.Cheer.takeIf { c -> now.can(c) } ?: Command.Fight(rival), chance) else now.playRival(chance))!!.after
            assertNull(now.watcher)
        }
        assertTrue(hasActed)
    }

    @Test
    fun aBlowOfTheBandMakesWhoLooksLeave() {
        val now = late(life = 300, turns = 6).play(Command.Fight(rival), chance)!!.after
        val one = now.onlooker!!
        // Also one that was out of the beat
        val played = now.play(Command.Fight(one.id), chance, Timing.MISS)!!
        assertEquals(listOf(Effect.Left(one.id)), played.effects)
        val after = played.after
        assertNull(after.watcher)
        assertEquals(one.id, after.leaver!!.id)
        assertEquals(listOf(rival), after.strikable)
        // It took the turn of who did it, and the boss was not touched
        assertTrue(after.turn!!.id != now.turn!!.id)
        assertEquals(now[rival].life, after[rival].life)
        // Nobody is called, and nobody comes back
        var later = after
        repeat(30) {
            if (later.ending != null) return@repeat
            later = (if (later.turn!!.isOurs) later.play(Command.Fight(rival), chance) else later.playRival(chance))!!.after
            assertNull(later.watcher)
            assertEquals(1, later.others.size)
        }
    }

    @Test
    fun theyOnlyComeToTheFirstThreePlaces() {
        assertEquals(listOf(Venue.GARAGE, Venue.BAR, Venue.CLUB), Venue.entries.filter(Meddler::comesTo))
    }

    @Test
    fun onlyTheEarthCallsTheBonesetterAndOnlyOnceInEachBattle() {
        for (element in Element.entries) assertEquals(element == Element.EARTH, Battle.begin(listOf(weak), elements = Post.entries.associateWith { element }).can(Command.Bones))
        val now = Battle.begin(listOf(weak), elements = Post.entries.associateWith { Element.EARTH })
            .change(Post.SINGER.ordinal, life = 5).change(Post.BASSIST.ordinal, life = 20).change(Post.GUITARIST.ordinal, life = 0)
        val played = now.play(Command.Bones, chance)!!
        // The bone is of who was hurt the most
        assertEquals(Act.Bones(Post.SINGER.ordinal), played.act)
        for (one in now.band) assertEquals(if (one.isDown) 0 else minOf(one.stats.life, one.life + Math.round(one.stats.life * 0.3f)), played.after[one.id].life)
        assertFalse(played.after.can(Command.Bones))
        assertNull(played.after.play(Command.Bones, chance))
    }

    @Test
    fun onlyTheSacredSummonsAndOnlyOnceInEachBattle() {
        val bosses = listOf(Boss.KEKAS, Boss.MADRE)
        fun with(element: Element, summons: List<Boss>, weakness: Element? = null) =
            Battle.begin(listOf(weak.copy(weakness = weakness), weak), elements = Post.entries.associateWith { element }, summons = summons)
        val now = with(Element.SACRED, bosses)
        assertTrue(now.canSummon)
        for (attack in 0 until Boss.ATTACKS) assertTrue(now.can(Command.Summon(Boss.KEKAS, attack)))
        // One that was not beaten, and an attack that there isn't
        assertFalse(now.can(Command.Summon(Boss.MORENO, 0)))
        assertFalse(now.can(Command.Summon(Boss.KEKAS, Boss.ATTACKS)))
        assertFalse(with(Element.SACRED, emptyList()).canSummon)
        for (element in Element.entries - Element.SACRED) assertFalse(with(element, bosses).can(Command.Summon(Boss.KEKAS, 0)))

        val played = now.play(Command.Summon(Boss.KEKAS, 1), Random(5))!!
        assertEquals(Act.Summon(Boss.KEKAS, 1), played.act)
        // All the rivals, and more than any blow
        val blow = (now.play(Command.Fight(rival), Random(5))!!.effects.single() as Effect.Hurt).amount
        assertEquals(listOf(rival, rival + 1), played.effects.map { it.who })
        for (hit in played.effects) assertTrue((hit as Effect.Hurt).amount > blow * 2)
        // Nobody else can in the same battle
        assertEquals(emptyList<Boss>(), played.after.summons)
        assertFalse(played.after.canSummon)
        assertNull(played.after.play(Command.Summon(Boss.MADRE, 0), chance))

        // What it throws has an element too: the second of La kekas is fire
        fun isWeak(weakness: Element, attack: Int) = (with(Element.SACRED, bosses, weakness).play(Command.Summon(Boss.KEKAS, attack), Random(5))!!.effects.first() as Effect.Hurt).isWeak
        assertTrue(isWeak(Element.FIRE, 1))
        assertFalse(isWeak(Element.FIRE, 0))
        assertFalse(isWeak(Element.SACRED, 1))
    }

    @Test
    fun onlyBlowsAreCriticalAndMoreOftenInTheBeat() {
        val now = battle(weak)
        fun count(timing: Timing) = (1..2_000).count { (now.play(Command.Fight(rival), Random(it), timing)!!.effects.single() as Effect.Hurt).isCritical }
        assertTrue(count(Timing.MISS) in 140..260)
        assertTrue(count(Timing.PERFECT) in 420..580)
        val blows = (1..500).map { now.play(Command.Fight(rival), Random(it))!!.effects.single() as Effect.Hurt }
        assertTrue(blows.filter { it.isCritical }.minOf { it.amount } > blows.filter { !it.isCritical }.maxOf { it.amount })
        assertTrue((1..500).none { seed -> now.play(Command.Cast(Magic.GALE), Random(seed))!!.effects.any { it is Effect.Hurt && it.isCritical } })
    }

    @Test
    fun itEndsWhenOneSideHasFallen() {
        val now = battle(weak, weak)
        assertNull(now.change(rival, life = 0).ending)
        assertEquals(Ending.WON, now.change(rival, life = 0).change(rival + 1, life = 0).ending)
        assertEquals(Ending.LOST, now.copy(fighters = now.fighters.map { if (it.isOurs) it.copy(life = 0) else it }).ending)
    }

    private val neighbor = ScriptReader.read(File("src/main/assets/story/es.txt").readText()).script.rivals.getValue("vecino")

    /** @param touch how each blow is touched */
    private fun endings(touch: (Random) -> Timing = { Timing.MISS }, how: Battle.() -> Command): Map<Ending, Int> = (1..2_000).map { seed ->
        val luck = Random(seed)
        var now = Battle.begin(listOf(neighbor))
        while (now.ending == null) {
            assertTrue(now.round < 100)
            now = if (now.turn!!.isOurs) now.play(now.how(), luck, touch(luck)).also { assertNotNull(it) }!!.after
            else now.threaten(luck)!!.let { now.playRival(luck, it, List(it.blows) { touch(luck) })!!.after }
        }
        now.ending!!
    }.groupingBy { it }.eachCount()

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
    fun aBossThatIsHitALotLetsGoAllItsAttacks() {
        val boss = weak.copy(stats = weak.stats.copy(life = 400), powers = Boss.ATTACKS, every = 50)
        fun full(one: Rival): Battle = generateSequence(battle(one)) { now -> if (now.turn!!.isOurs) now.play(Command.Fight(rival), chance)!!.after else if (now[rival].isFull) null else now.playRival(chance)!!.after }.first { it[rival].isFull || it[rival].life < 200 }
        val now = full(boss).threatened()
        assertTrue(now[rival].isFull && now[rival].life in 200..280)
        // What it was getting ready for is less than this
        val threat = now.copy(fighters = now.fighters.map { if (it.id == rival) it.copy(isReady = true) else it }).threaten(chance)!!
        assertEquals(Threat(Act.Wrath, now.targetsOf(Reach.MATE), Boss.ATTACKS), threat)
        fun lost(vararg answers: Timing) = now.playRival(Random(4), threat, answers.toList())!!
        val all = lost(Timing.MISS, Timing.MISS, Timing.MISS, Timing.MISS)
        val half = lost(Timing.PERFECT, Timing.MISS, Timing.PERFECT, Timing.MISS)
        fun Battle.lives() = band.sumOf { it.life }
        assertTrue(all.after.lives() < half.after.lives() && half.after.lives() < now.lives())
        assertEquals(0, all.after[rival].fifth)
        assertFalse(all.after[rival].isReady)
        // It goes back if none gets in
        val back = lost(Timing.PERFECT, Timing.PERFECT, Timing.PERFECT, Timing.PERFECT)
        assertTrue(back.counter != null && back.after[rival].life < now[rival].life && back.after.lives() == now.lives())
        // Somebody who is not a boss doesn't have it
        assertEquals(0, full(boss.copy(powers = 0))[rival].fifth)
    }

    @Test
    fun aBossUsesItsAttacksInTurns() {
        assertEquals(Boss.entries.size, Cast.ALL - Cast.BOSSES)
        assertEquals(Boss.entries.size, Boss.entries.map { it.key }.toSet().size)
        for (boss in Boss.entries) assertEquals(Boss.ATTACKS, boss.blasts.size)
        // So much life that it is never hit enough for its fifth
        var now = battle(weak.copy(stats = weak.stats.copy(life = 100_000), powers = Boss.ATTACKS, every = 1))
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
