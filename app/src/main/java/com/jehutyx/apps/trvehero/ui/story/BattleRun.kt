package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Aim
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Played
import com.jehutyx.apps.trvehero.core.battle.Pulse
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Threat
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.game.GameSound
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** How a blow was touched. @property count tells two equal ones apart */
data class Judged(val timing: Timing, val targets: List<Int>, val isParry: Boolean, val count: Int)

/**
 * A battle while it is seen: each turn takes its time, and the rivals act by themselves. Blows land in the beat of the
 * music, unless it is not [isToTheBeat].
 *
 * @param musicMs where the music is heard, or null while it doesn't sound
 */
class BattleRun(
    private val scope: CoroutineScope, begun: Battle, private val isToTheBeat: Boolean = false, private val musicMs: () -> Float? = { null },
    private val onSound: (GameSound) -> Unit = {}, private val chance: Random = Random.Default
) {
    var battle by mutableStateOf(begun)
        private set

    /** The turn that is seen now. Null while the player thinks. What it does is not known until it has landed. */
    var played by mutableStateOf<Played?>(null)
        private set

    /** Whether what it did is already seen, and not only who acts. */
    var hasLanded by mutableStateOf(false)
        private set

    /** Counts the turns, to tell two equal ones apart. */
    var count by mutableIntStateOf(0)
        private set

    /** The blows that can be touched now. */
    var aim by mutableStateOf<Aim?>(null)
        private set

    /** The last blow that was touched, or that nobody touched, in this turn. */
    var judged by mutableStateOf<Judged?>(null)
        private set

    /** What the band gets for it. Null until it is over. */
    var spoils by mutableStateOf<Spoils?>(null)
        private set

    /** The time of the beat. */
    var nowMs by mutableFloatStateOf(0f)
        private set

    /** Who listens to the screen can't touch to the beat. */
    var isListened = false
    private val pulse = Pulse()
    private var job: Job? = null
    private val hasBeat get() = isToTheBeat && !isListened

    val isWaiting: Boolean get() = played == null && aim == null && battle.turn?.isOurs == true

    init {
        job = scope.launch {
            delay(OPENING_MS)
            playRivals()
        }
    }

    /** In each frame that is seen. The battle waits while there are none. */
    fun onFrame(nowNs: Long) {
        nowMs = pulse.update(musicMs(), nowNs)
    }

    /** A touch anywhere. Null if nothing waited for it. */
    fun tap(atNs: Long): Timing? {
        val now = aim ?: return null
        return now.tap(pulse.timeAt(atNs))?.also { judge(now, it) }
    }

    private fun judge(aim: Aim, timing: Timing) {
        judged = Judged(timing, aim.targets, isParry = aim.who >= Battle.BAND, count = (judged?.count ?: 0) + 1)
    }

    fun choose(command: Command) {
        if (!isWaiting || !battle.can(command)) return
        val beat = hasBeat && command is Command.Fight
        // What can't be touched is played at once
        val first = battle.play(command, chance) ?: return
        job = scope.launch {
            if (beat) {
                val target = (command as Command.Fight).target
                strike(Aim(battle.turn!!.id, listOf(target), listOf(Pulse.beatFrom(nowMs + LEAD_MS))), Act.Strike) { battle.play(command, chance, it.single())!! }
            } else show(first)
            playRivals()
        }
    }

    fun stop() {
        job?.cancel()
    }

    private suspend fun playRivals() {
        while (true) {
            val threat = battle.threaten(chance) ?: return
            if (threat.act == Act.Prepare || !hasBeat) show(battle.playRival(chance, threat, listOf(Timing.NONE))!!)
            else strike(aimOf(battle.turn!!.id, threat), threat.act, threat.power) { battle.playRival(chance, threat, it)!! }
        }
    }

    private fun aimOf(who: Int, threat: Threat): Aim {
        val seems = Pulse.beatFrom(nowMs + if (threat.act == Act.Final) FINAL_LEAD_MS else LEAD_MS)
        val first = if (threat.isFeint) seems + 2 * Pulse.EVERY_MS else seems
        return Aim(who, threat.targets, List(threat.blows) { first + it * Pulse.EVERY_MS }, seems.takeIf { threat.isFeint })
    }

    /** Waits for the blows of [aim], and then plays what came of them. */
    private suspend fun strike(aim: Aim, act: Act, power: Int = 0, play: (List<Timing>) -> Played) {
        judged = null
        this.aim = aim
        reach(aim.blows.first() - act.actMs)
        count++
        hasLanded = false
        // Only who goes to whom: the rest is not known yet
        played = Played(aim.who, act, aim.targets.map { Effect.Parried(it) }, battle, power = power)
        for ((index, blow) in aim.blows.withIndex()) {
            reach(blow)
            // Somebody may still touch a little late
            if (!aim.isAnswered(index)) snapshotFlow { nowMs >= blow + Timing.NEAR_MS || aim.isAnswered(index) && judged != null }.first { it }
            if (!aim.isAnswered(index)) judge(aim, Timing.MISS)
            val isStopped = aim.who >= Battle.BAND && aim.timings[index] == Timing.PERFECT
            onSound(if (isStopped) GameSound.PARRY else GameSound.BLOW)
        }
        this.aim = null
        land(play(aim.timings))
    }

    private suspend fun reach(timeMs: Float) {
        snapshotFlow { nowMs >= timeMs }.first { it }
    }

    private suspend fun show(turn: Played) {
        count++
        judged = null
        hasLanded = false
        played = turn
        delay(turn.act.actMs)
        if (turn.act == Act.Cheer) onSound(GameSound.CHEER) else if (turn.effects.any { it is Effect.Hurt }) onSound(GameSound.BLOW)
        land(turn)
    }

    private suspend fun land(turn: Played) {
        played = turn
        battle = turn.after
        if (spoils == null) spoils = Spoils.of(battle, chance)
        hasLanded = true
        delay(turn.act.landMs)
        played = null
        judged = null
    }

    private companion object {
        const val OPENING_MS = 900L

        /** The least that a blow is seen before it lands. */
        const val LEAD_MS = 800f
        const val FINAL_LEAD_MS = 1_200f
    }
}

/** How long it is seen who acts, and then what it did. */
internal val Act.actMs: Long get() = if (this == Act.Final) 1_000 else if (this == Act.Prepare) 300 else 450
internal val Act.landMs: Long get() = if (this == Act.Final) 2_400 else if (this == Act.Prepare) 1_400 else 1_150
