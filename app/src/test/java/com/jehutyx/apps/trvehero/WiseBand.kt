package com.jehutyx.apps.trvehero

import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Reach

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
    val best = wanted(turn, rival, weakest, isWeak, hurt, fallen)
    // Worth a turn, if the boss isn't about to fall and there is nothing more urgent than to hit
    val isHit = best is Command.Fight || best is Command.Cast && best.magic.reach == Reach.RIVAL
    val isAlmostOver = this[rival].life < band.filter { it.isUp }.sumOf { it.stats.attack }
    return if (chases && isHit && !isAlmostOver && this[rival].isUp) onlooker?.let { Command.Fight(it.id) } ?: best else best
}

private fun Battle.wanted(turn: Fighter, rival: Int, weakest: Fighter, isWeak: Boolean, hurt: Int, fallen: List<Fighter>): Command {
    val wanted = listOfNotNull(
        if (fallen.isNotEmpty()) Command.Cast(Magic.VIGIL, fallen.first().id) else null,
        if (hurt >= 3) Command.Cast(Magic.RAIN) else null,
        if (isWeak) Command.Cast(Magic.SPRING, weakest.id) else null,
        if (turn.guarded <= round) Command.Cast(Magic.WALL) else null,
        if (this[rival].calmed <= round && (this[rival].isReady || this[rival].isFull)) Command.Cast(Magic.BLESSING) else null,
        Command.Cast(Magic.FLARE, rival), if (round % 2 == 0) Command.Cast(Magic.BLADES, rival) else null, Command.Cast(Magic.GALE)
    )
    return wanted.firstOrNull { can(it) } ?: Command.Fight(rival)
}
