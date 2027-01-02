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
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Played
import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Prize
import com.jehutyx.apps.trvehero.core.battle.Pulse
import com.jehutyx.apps.trvehero.core.battle.Roulette
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Threat
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.game.BattleSounds
import com.jehutyx.apps.trvehero.core.game.GameSound
import com.jehutyx.apps.trvehero.core.story.Ending
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.jehutyx.apps.trvehero.core.battle.Reach
import com.jehutyx.apps.trvehero.core.battle.Skill
import com.jehutyx.apps.trvehero.core.career.Tool

/** How a blow was touched. @property count tells two equal ones apart */
data class Judged(val timing: Timing, val targets: List<Int>, val isParry: Boolean, val count: Int)

/**
 * A battle while it is seen: each turn takes its time, and the rivals act by themselves. Blows land in the beat of the
 * music, unless it is not [isToTheBeat].
 *
 * @param prize what is won with it
 * @param isHigher whether somebody gets to another level with it
 * @param onWon when the band celebrates it, for the music to leave room for its tune
 * @param musicMs where the music is heard, or null while it doesn't sound
 */
class BattleRun(
    private val scope: CoroutineScope, begun: Battle, private val isToTheBeat: Boolean = false, private val musicMs: () -> Float? = { null },
    private val onSound: (GameSound) -> Unit = {}, private val chance: Random = Random.Default, private val prize: Prize = Prize(), private val isHigher: (Spoils) -> Boolean = { false }, private val onWon: () -> Unit = {}
) {
    var battle by mutableStateOf(begun)
        private set

    /** The turn that is seen now. Null while the player thinks. What it does is not known until it has landed. */
    var played by mutableStateOf<Played?>(null)
        private set

    /** Whether what it did is already seen, and not only who acts. */
    var hasLanded by mutableStateOf(false)
        private set

    /** Who stopped a blow and is about to give it back: all waits a moment for it to be seen. Null the rest of the time. */
    var mirror by mutableStateOf<Int?>(null)
        private set

    /** Since when the wheel of the tarot turns, waiting for a touch. Null if it doesn't. */
    var spinningMs by mutableStateOf<Float?>(null)
        private set

    /** Where the wheel stopped. */
    var slot by mutableIntStateOf(0)
        private set

    /** Whether it is being told that somebody came to look. */
    var isNoticing by mutableStateOf(false)
        private set

    /** Whether who was looking is running away. */
    val isLeaving: Boolean get() = hasLanded && played?.effects.orEmpty().any { it is Effect.Left }

    /** How many of the attacks of an [Act.Wrath] have arrived. */
    var hits by mutableIntStateOf(0)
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

    /** Whether somebody had already hit the rivals when it began. */
    val isAmbush = begun.others.any { it.life < it.stats.life }

    /** What the band gets for it. Null until it is over. */
    var spoils by mutableStateOf<Spoils?>(null)
        private set

    /** Whether the band has won, and celebrates it. */
    var isCelebrating by mutableStateOf(false)
        private set

    /** The time of the beat. */
    var nowMs by mutableFloatStateOf(0f)
        private set

    /** Who listens to the screen can't touch to the beat. */
    var isListened = false
    private val pulse = Pulse()
    private var job: Job? = null
    private val hasBeat get() = isToTheBeat && !isListened

    val isWaiting: Boolean get() = played == null && aim == null && !isNoticing && spinningMs == null && battle.turn?.isOurs == true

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

    /** Whether a touch anywhere is for it. */
    val needsTouch: Boolean get() = aim != null || spinningMs != null

    /** A touch anywhere. Null if no blow waited for it. */
    fun tap(atNs: Long): Timing? {
        spinningMs?.let {
            slot = Roulette.slotAt(pulse.timeAt(atNs) - it)
            spinningMs = null
            draw()
            return null
        }
        val now = aim ?: return null
        return now.tap(pulse.timeAt(atNs))?.also { judge(now, it) }
    }

    private fun judge(aim: Aim, timing: Timing) {
        judged = Judged(timing, aim.targets, isParry = aim.who >= Battle.BAND, count = (judged?.count ?: 0) + 1)
    }

    fun choose(command: Command) {
        if (!isWaiting || !battle.can(command)) return
        if (command is Command.Rise) return spin()
        val beat = hasBeat && (command is Command.Fight || command is Command.Perform && command.skill.isBlow)
        // What can't be touched is played at once
        val first = battle.play(command, chance) ?: return
        job = scope.launch {
            if (beat) {
                val target = (command as? Command.Fight)?.target ?: (command as? Command.Perform)?.target
                strike(Aim(battle.turn!!.id, target?.let(::listOf) ?: battle.targets, listOf(Pulse.beatFrom(nowMs + LEAD_MS))), first.act) { battle.play(command, chance, it.single())!! }
            } else show(first)
            playRivals()
        }
    }

    /** The player stops the wheel. For who listens to the screen it stops by itself. */
    private fun spin() {
        if (isListened) {
            slot = Roulette.slots.indices.random(chance)
            return draw()
        }
        spinningMs = nowMs
        job = scope.launch {
            while (true) {
                onSound(GameSound.ROULETTE)
                delay((BattleSounds.ROULETTE_S * 1_000).toLong())
            }
        }
    }

    /** The card where the wheel stopped comes out. */
    private fun draw() {
        job?.cancel()
        job = scope.launch {
            show(battle.play(Command.Rise(Roulette.slots[slot]), chance)!!)
            playRivals()
        }
    }

    fun stop() {
        job?.cancel()
    }

    private suspend fun playRivals() {
        while (true) {
            // Who helps the band doesn't wait to be told
            battle.playFan(chance)?.let { show(it) }
            val threat = battle.threaten(chance) ?: return
            if (threat.act == Act.Prepare || threat.act == Act.Recruit || !hasBeat) show(battle.playRival(chance, threat, listOf(Timing.NONE))!!)
            else strike(aimOf(battle.turn!!.id, threat), threat.act, threat.power) { battle.playRival(chance, threat, it)!! }
        }
    }

    private fun aimOf(who: Int, threat: Threat): Aim {
        val seems = Pulse.beatFrom(nowMs + if (threat.act == Act.Wrath) WRATH_LEAD_MS else if (threat.act == Act.Final) FINAL_LEAD_MS else LEAD_MS)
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
        hits = 0
        if (act == Act.Wrath) onSound(GameSound.WRATH)
        if (act is Act.Performance) onSound(act.skill.sound)
        // Only who goes to whom: the rest is not known yet
        played = Played(aim.who, act, aim.targets.map { Effect.Parried(it) }, battle, power = power)
        for ((index, blow) in aim.blows.withIndex()) {
            reach(blow)
            // Somebody may still touch a little late
            if (!aim.isAnswered(index)) snapshotFlow { nowMs >= blow + Timing.NEAR_MS || aim.isAnswered(index) && judged != null }.first { it }
            if (!aim.isAnswered(index)) judge(aim, Timing.MISS)
            if (act == Act.Wrath) hits = index + 1
            val isStopped = aim.who >= Battle.BAND && aim.timings[index] == Timing.PERFECT
            // The great one is only for when nothing of it got in. How strong the last one was is not known yet
            val isLast = index == aim.blows.lastIndex
            if (isStopped) onSound(if (isLast && aim.timings.all { it == Timing.PERFECT }) GameSound.PARRY else GameSound.CLANG) else if (act == Act.Wrath) onSound(GameSound.CRITICAL) else if (!isLast) onSound(GameSound.BLOW)
        }
        // The last one has to be seen before all of them burst
        if (act == Act.Wrath) delay(WRATH_EACH_MS)
        this.aim = null
        val turn = play(aim.timings)
        if (turn.counter != null) {
            mirror = turn.counter
            delay(MIRROR_MS)
            mirror = null
            onSound(if (act == Act.Wrath) GameSound.DOOM else GameSound.CRITICAL)
            turn.edge?.let { onSound(it.sound) }
        } else if (aim.who < Battle.BAND || act == Act.Wrath || aim.timings.last() != Timing.PERFECT) sound(turn)
        land(turn)
    }

    private suspend fun reach(timeMs: Float) {
        snapshotFlow { nowMs >= timeMs }.first { it }
    }

    private suspend fun show(turn: Played) {
        count++
        judged = null
        hasLanded = false
        played = turn
        hits = 0
        if (turn.act is Act.Summon) onSound(GameSound.SUMMON)
        if (turn.act is Act.Bones) onSound(GameSound.BONES)
        if (turn.act is Act.Performance) onSound(turn.act.skill.sound)
        if (turn.act is Act.Rise) onSound(GameSound.TAROT)
        if (turn.act == Act.Wrath) onSound(GameSound.WRATH)
        delay(turn.act.actMs)
        if (turn.act == Act.Wrath) repeat(Boss.ATTACKS) {
            hits = it + 1
            onSound(GameSound.CRITICAL)
            delay(WRATH_EACH_MS)
        }
        sound(turn)
        land(turn)
    }

    /** What is heard when it lands. */
    private fun sound(turn: Played) {
        val act = turn.act
        if (act == Act.Cheer) return onSound(GameSound.CHEER)
        if (act == Act.Wrath) return onSound(GameSound.DOOM)
        // They feel much better
        if (act is Act.Bones || act is Act.Rise) return onSound(GameSound.SACRED)
        if (act is Act.Use && act.item != Item.FIREWORK) return onSound(if (act.item == Item.PICK) GameSound.FIRE else GameSound.SACRED)
        // What it plays is already heard
        if (act is Act.Performance && !act.skill.isBlow && turn.effects.none { it is Effect.Hurt }) return if (turn.effects.any { it is Effect.Healed }) onSound(GameSound.SACRED) else Unit
        val element = when (act) {
            is Act.Summon -> act.blast.element
            else -> turn.element()
        }
        (element ?: turn.edge)?.let { onSound(it.sound) }
        val isGreat = act is Act.Fifth || act is Act.Summon || act == Act.Final || turn.effects.any { it is Effect.Hurt && it.isCritical }
        if (isGreat) onSound(GameSound.CRITICAL) else if (element == null && turn.effects.any { it is Effect.Hurt || it is Effect.Left }) onSound(GameSound.BLOW)
    }

    private val Skill.sound: GameSound
        get() = if (this == Skill.CHOIR) GameSound.CHEER else when (tool) {
            Tool.GUITAR, Tool.VIOLIN -> GameSound.SHRED
            Tool.BASS, Tool.ORGAN -> GameSound.RUMBLE
            Tool.TRUMPET, Tool.ACCORDION -> GameSound.BRASS
            Tool.DRUMS, Tool.CANS -> GameSound.DRUMS
            Tool.MICROPHONE -> GameSound.GROWL
            Tool.FLUTE -> GameSound.AIR
            Tool.HARP -> GameSound.SACRED
            Tool.XYLOPHONE -> GameSound.CLANG
        }

    private val Element.sound: GameSound
        get() = when (this) {
            Element.FIRE -> GameSound.FIRE
            Element.WATER -> GameSound.WATER
            Element.EARTH -> GameSound.EARTH
            Element.AIR -> GameSound.AIR
            Element.SACRED -> GameSound.SACRED
        }

    private suspend fun land(turn: Played) {
        val comes = battle.watcher == null && turn.after.watcher != null
        // At once, or the player could choose before it is told
        if (comes) isNoticing = true
        played = turn
        battle = turn.after
        if (spoils == null) spoils = Spoils.of(battle, prize)
        hasLanded = true
        delay(turn.act.landMs)
        played = null
        judged = null
        if (turn.after.ending == Ending.WON && !isCelebrating) {
            isCelebrating = true
            onWon()
            onSound(GameSound.VICTORY)
            // After the tune
            if (spoils?.let(isHigher) == true) scope.launch {
                delay(LEVEL_MS)
                onSound(GameSound.SACRED)
            }
        }
        if (comes) {
            onSound(GameSound.GOSSIP)
            delay(NOTICE_MS)
            isNoticing = false
        }
    }

    private companion object {
        const val OPENING_MS = 1_350L
        private const val LEVEL_MS = 3_450L

        /** How long it is told that somebody came to look. */
        const val NOTICE_MS = 2_600L

        /** The least that a blow is seen before it lands. */
        const val LEAD_MS = 800f
        const val FINAL_LEAD_MS = 1_200f
        const val WRATH_LEAD_MS = 2_900f

        /** How long each attack of an [Act.Wrath] is seen without a beat, and the last one always. */
        const val WRATH_EACH_MS = 480L
    }
}

/** Whether who does it runs to who it hits. */
internal val Act.isRun: Boolean get() = this == Act.Strike || this == Act.Rampage || this == Act.Recruit || this is Act.Performance && skill.isBlow && skill.reach == Reach.RIVAL

/** How long a parry is seen before the blow goes back. */
internal const val MIRROR_MS = 950L

/** How long it is seen who acts, and then what it did. */
internal val Act.actMs: Long get() = if (this is Act.Performance) (if (isRun) 450 else 700) else if (this is Act.Rise) 2_500 else if (this is Act.Summon || this is Act.Bones || this == Act.Wrath) 2_600 else if (this == Act.Final || this is Act.Fifth) 1_000 else if (this == Act.Prepare) 300 else 450
internal val Act.landMs: Long get() = if (this is Act.Performance) 1_500 else if (this == Act.Wrath) 3_000 else if (this == Act.Final || this is Act.Summon) 2_400 else if (this is Act.Fifth) 2_100 else if (this is Act.Bones) 1_600 else if (this is Act.Rise || this == Act.Recruit) 1_900 else if (this == Act.Prepare) 1_400 else 1_150
