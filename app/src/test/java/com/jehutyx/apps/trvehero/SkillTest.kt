package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Fan
import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Known
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Skill
import com.jehutyx.apps.trvehero.core.battle.Stats
import com.jehutyx.apps.trvehero.core.battle.Teaching
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillTest {
    private val strong = Rival("uno", Stats(life = 2_000, attack = 20, magic = 0, speed = 1))
    private val boss = strong.copy(powers = Boss.ATTACKS)

    /** Who plays [tool] has the turn, and knows all of it. */
    private fun with(tool: Tool, vararg rivals: Rival) = Battle.begin(rivals.toList(), known = Known(skills = mapOf(tool.post to Skill.of(tool)))).let { begun ->
        begun.copy(fighters = begun.fighters.map { if (it.isOurs) it.copy(life = it.stats.life / 2, energy = 5, acted = if (it.id == tool.post.ordinal) 0 else 1) else it })
    }

    private fun Battle.perform(skill: Skill, seed: Int = 1) = play(Command.Perform(skill, targetsOf(skill.reach).firstOrNull()), Random(seed))!!

    @Test
    fun eachInstrumentHasThreeAndAllOfThemDoSomething() {
        for (tool in Tool.entries) {
            val skills = Skill.of(tool)
            assertEquals("$tool", Skill.EACH, skills.size)
            assertEquals(listOf(0, 1, 2), skills.map { it.step })
            for (skill in skills) for (rivals in listOf(arrayOf(strong), arrayOf(strong, strong, strong), arrayOf(boss))) {
                val now = with(tool, *rivals)
                assertEquals(skills, now.skills)
                val played = now.perform(skill)
                assertTrue("$skill", played.effects.isNotEmpty())
                assertEquals("$skill", skill.isBlow, played.effects.any { it is Effect.Hurt && it.who >= Battle.BAND } && skill != Skill.HYPNOSIS)
                // It costs nothing
                assertTrue(played.after[tool.post.ordinal].energy >= 5)
            }
        }
    }

    @Test
    fun eachOneRestsForAWhile() {
        for (master in listOf(false, true)) {
            val now = with(Tool.GUITAR, strong).let { it.copy(known = it.known.copy(isMaster = master)) }
            val after = now.perform(Skill.RIFF).after
            fun at(round: Int) = after.copy(round = round, fighters = after.fighters.map { it.copy(acted = if (it.id == 0) 0 else 1) })
            val first = now.round + if (master) 2 else 3
            assertFalse(at(first - 1).can(Command.Perform(Skill.RIFF, 5)))
            assertEquals(1, at(first - 1).restOf(Skill.RIFF))
            assertTrue(at(first).can(Command.Perform(Skill.RIFF, 5)) && at(now.round + 1).can(Command.Perform(Skill.SOLO, 5)))
        }
        assertFalse(Battle.begin(listOf(strong)).can(Command.Perform(Skill.RIFF, 5)))
    }

    @Test
    fun whoSleepsLosesATurnButNotABoss() {
        val asleep = with(Tool.HARP, strong, strong).perform(Skill.LULLABY)
        assertTrue(asleep.effects.single() is Effect.Stunned)
        // The other one acts, and then another round begins
        assertEquals(6, asleep.after.turn!!.id)
        val alone = with(Tool.HARP, strong).perform(Skill.LULLABY).after
        assertEquals(2 to true, alone.round to alone.turn!!.isOurs)
        assertTrue(with(Tool.HARP, boss).perform(Skill.LULLABY).run { effects.single() is Effect.Calmed && after.turn!!.id == 5 })
    }

    @Test
    fun theyDoWhatTheySay() {
        fun Battle.hurt(skill: Skill) = (1..200).map { seed -> perform(skill, seed).effects.filterIsInstance<Effect.Hurt>().sumOf { it.amount } }.average()
        val guitar = with(Tool.GUITAR, strong)
        assertTrue(guitar.hurt(Skill.SOLO) > guitar.hurt(Skill.RIFF) && guitar.hurt(Skill.RIFF) > guitar.hurt(Skill.MUTE))
        // What is exposed is hurt more
        val slapped = with(Tool.BASS, strong).perform(Skill.SLAP).after
        fun hit(now: Battle) = (1..200).map { now.copy(fighters = now.fighters.map { one -> one.copy(acted = if (one.id == 0) 0 else 1) }).play(Command.Fight(5), Random(it))!!.effects.filterIsInstance<Effect.Hurt>().first().amount }.average()
        assertTrue(hit(slapped) > hit(guitar) * 1.15)
        // The one who makes noise is the one they hit
        val loud = with(Tool.CANS, strong).perform(Skill.RACKET).after
        for (seed in 1..60) loud.threaten(Random(seed))!!.let { if (it.targets.size == 1) assertEquals(Post.DRUMMER.ordinal, it.targets.single()) }
        // One hits another
        val confused = with(Tool.FLUTE, strong, strong).perform(Skill.HYPNOSIS)
        assertEquals(6, confused.effects.filterIsInstance<Effect.Hurt>().single().who)
        // The next one of each is critical, once
        val rolled = with(Tool.DRUMS, strong).perform(Skill.ROLL).after.let { it.copy(fighters = it.fighters.map { one -> one.copy(acted = if (one.id == 0) 0 else 1) }) }
        val blow = rolled.play(Command.Fight(5), Random(1))!!
        assertTrue((blow.effects.single() as Effect.Hurt).isCritical && !blow.after[0].isSharp && blow.after[1].isSharp)
        // All before the rivals, although they are faster
        val fast = with(Tool.ACCORDION, strong).perform(Skill.REDOVA).after.let { it.copy(fighters = it.fighters.map { one -> if (one.isOurs) one else one.copy(stats = one.stats.copy(speed = 99)) }) }
        assertTrue(fast.copy(round = 2, fighters = fast.fighters.map { it.copy(acted = 0) }).turn!!.isOurs)
        assertFalse(fast.copy(round = 3, fighters = fast.fighters.map { it.copy(acted = 0) }).turn!!.isOurs)
        // All of them rest no more
        val rested = with(Tool.XYLOPHONE, strong).let { it.copy(fighters = it.fighters.map { one -> one.copy(rests = mapOf(Skill.SOLO to 9)) }) }.perform(Skill.BELLS).after
        assertTrue(rested[0].rests.isEmpty() && Skill.SOLO in rested[Post.DRUMMER.ordinal].rests)
        // Little by little
        val mended = with(Tool.ORGAN, strong).perform(Skill.CHORALE).after
        assertTrue(mended.copy(fighters = mended.fighters.map { one -> one.copy(acted = if (one.id == 0) 0 else 1) }).play(Command.Fight(5), Random(1))!!.effects.any { it is Effect.Healed })
    }

    @Test
    fun eachPlaceTeachesSomething() {
        fun stars(vararg venues: Venue) = Gig.all.filter { it.venue in venues }.associateWith { 1 }
        val lineup = Lineup()
        var before = 0
        for (count in 1..5) {
            val known = Known.of(emptyList(), stars(*Venue.entries.take(count).toTypedArray()), lineup)
            val all = known.skills.values.sumOf { it.size }
            assertEquals("$count", before + 3, all)
            before = all
        }
        assertEquals(15, before)
        assertTrue(Known.of(emptyList(), stars(Venue.FESTIVAL), lineup).isMaster)
        // One of its concerts is missing
        assertTrue(Known.of(emptyList(), stars(Venue.GARAGE) - Gig(Venue.GARAGE, 1), lineup).skills.values.all { it.isEmpty() })
        // With another instrument there are others, as many as before
        val other = Skill.learned(Venue.entries.toSet() - Venue.THEATER, Post.DRUMMER, Tool.CANS)
        assertEquals(listOf(Skill.BUCKET, Skill.RACKET), other)
    }

    @Test
    fun theBossesTeachTheMagicsAndTheFifth() {
        val first = Known.of(emptyList(), emptyMap(), Lineup())
        for (element in Element.entries) {
            assertEquals(1, Magic.of(element).count(first::has))
            assertEquals((0 until Magic.EACH).toList(), Magic.of(element).map { it.step }.sorted())
        }
        val now = Battle.begin(listOf(strong), known = first, bag = mapOf(Item.PICK to 1))
        assertFalse(now.canUse(Item.PICK))
        // The fury doesn't grow
        fun hurt(battle: Battle) = battle.copy(fighters = battle.fighters.map { it.copy(acted = if (it.isOurs) 1 else 0) }).playRival(Random(1))!!.after.band.sumOf { it.fifth }
        assertEquals(0, hurt(now))
        assertTrue(hurt(now.copy(known = Known.of(listOf(Boss.IKER), emptyMap(), Lineup()))) > 0)
        // Each one teaches its own, also when another one was lost
        val third = Known.of(listOf(Boss.BRYAN), emptyMap(), Lineup())
        assertEquals(setOf(0, 2), third.steps)
        assertEquals(Magic.EACH, Known.of(Teaching.entries.map { it.boss }, emptyMap(), Lineup()).steps.size)
    }

    @Test
    fun aFanHitsOnceInEachRound() {
        var now = Battle.begin(listOf(strong), fan = Fan(60))
        val luck = Random(3)
        var hits = 0
        while (now.round < 6) {
            now.playFan(luck)?.let {
                hits++
                assertEquals(Fan.ID, it.who)
                assertNull(it.after.playFan(luck))
                now = it.after
            }
            now = if (now.turn!!.isOurs) now.play(Command.Fight(5), luck)!!.after else now.playRival(luck)!!.after
        }
        assertEquals(5, hits)
        assertEquals(1_500, Battle.begin(listOf(strong), hurt = 0.25f)[5].life)
    }
}
