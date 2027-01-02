package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Reach
import com.jehutyx.apps.trvehero.core.battle.Skill

/** Somebody who tries a bit of everything, and looks after the others only when it is almost late. */
internal fun Battle.anyhow(chance: kotlin.random.Random): Command {
    val rival = targets.first()
    val weakest = band.filter { it.isUp }.minBy { it.life.toFloat() / it.stats.life }
    if (can(Command.Fifth)) return Command.Fifth
    val all = listOf(Command.Fight(rival)) + skills.map { Command.Perform(it, targetsOf(it.reach).let { whom -> if (whom.isEmpty()) null else rival }) } +
        magics.map { Command.Cast(it, targetsOf(it.reach).let { whom -> if (whom.isEmpty()) null else if (weakest.id in whom) weakest.id else whom.first() }) }
    return all.filter { can(it) }.random(chance)
}

/** Heals who needs it, raises who fell, protects, and hits with the best that there is, whatever the elements are. @param chases whether it makes who looks leave */
internal fun Battle.wisely(chases: Boolean = true): Command {
    val turn = turn!!
    // The boss before who helps it: it is about to fall
    val rival = targets.first()
    val weakest = band.filter { it.isUp }.minBy { it.life.toFloat() / it.stats.life }
    val isWeak = weakest.life < weakest.stats.life * 0.6f
    val hurt = band.count { it.isUp && it.life < it.stats.life * 0.6f }
    val fallen = band.filter { it.isDown }
    if (can(Command.Rise()) && fallen.size >= 2) return Command.Rise()
    if (can(Command.Fifth)) return Command.Fifth
    if (can(Command.Cheer) && hurt >= 3) return Command.Cheer
    if (can(Command.Bones) && hurt >= 3) return Command.Bones
    skilled(rival, weakest, isWeak, hurt)?.let { return it }
    val best = wanted(turn, rival, weakest, isWeak, hurt, fallen)
    // Worth a turn, if the boss isn't about to fall and there is nothing more urgent than to hit
    val isHit = best is Command.Fight || best is Command.Cast && best.magic.reach == Reach.RIVAL
    val isAlmostOver = this[rival].life < band.filter { it.isUp }.sumOf { it.stats.attack }
    return if (chases && isHit && !isAlmostOver && this[rival].isUp) onlooker?.let { Command.Fight(it.id) } ?: best else best
}

/** With what it plays: for the band when it needs it, and else to hit as soon as it has rested. */
private fun Battle.skilled(rival: Int, weakest: Fighter, isWeak: Boolean, hurt: Int): Command? {
    val ready = skills.filter { restOf(it) == 0 }
    if (hurt >= 2) ready.find { it in setOf(Skill.ARPEGGIO, Skill.CHORALE, Skill.SONG, Skill.CHOIR) }?.let { return Command.Perform(it) }
    // There is something better to do with its turn
    if (isWeak && can(Command.Cast(Magic.SPRING, weakest.id)) || band.any { it.isDown } && magics.contains(Magic.VIGIL)) return null
    ready.find { it == Skill.LINE }?.let { if (band.all { one -> one.guarded <= round }) return Command.Perform(it) }
    return ready.filter { it.isBlow }.maxByOrNull { it.step }?.let { Command.Perform(it, rival.takeIf { _ -> it.reach == Reach.RIVAL }) }
}

private fun Battle.wanted(turn: Fighter, rival: Int, weakest: Fighter, isWeak: Boolean, hurt: Int, fallen: List<Fighter>): Command {
    val wanted = listOfNotNull(
        if (fallen.isNotEmpty()) Command.Cast(Magic.VIGIL, fallen.first().id) else null,
        if (hurt >= 3) Command.Cast(Magic.RAIN) else null,
        if (isWeak) Command.Cast(Magic.SPRING, weakest.id) else null,
        if (turn.guarded <= round) Command.Cast(Magic.WALL) else null,
        if (this[rival].calmed <= round && (this[rival].isReady || this[rival].isFull)) Command.Cast(Magic.BLESSING) else null,
        Command.Cast(Magic.FLARE, rival), if (turn.energy >= 2 * Magic.LIGHT.cost || round % 2 == 0) Command.Cast(Magic.LIGHT, rival) else null, if (round % 2 == 0) Command.Cast(Magic.BLADES, rival) else null, Command.Cast(Magic.GALE)
    )
    return wanted.firstOrNull { can(it) } ?: Command.Fight(rival)
}
