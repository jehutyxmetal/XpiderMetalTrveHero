package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.story.Ending
import kotlin.math.roundToInt
import kotlin.random.Random

/** @property turns how many times it acts in each round */
data class Stats(val life: Int, val attack: Int, val magic: Int, val speed: Int, val turns: Int = 1) {
    companion object {
        /** Of somebody whose band has just begun. */
        fun of(post: Post): Stats = when (post) {
            Post.GUITARIST -> Stats(life = 55, attack = 12, magic = 14, speed = 12)
            Post.BASSIST -> Stats(life = 62, attack = 11, magic = 12, speed = 9)
            Post.SINGER -> Stats(life = 50, attack = 8, magic = 13, speed = 10)
            Post.DRUMMER -> Stats(life = 75, attack = 14, magic = 8, speed = 7)
            Post.WINDS -> Stats(life = 50, attack = 9, magic = 11, speed = 14)
        }
    }
}

/** What each one of the band can do with its element. @property cost in energy */
enum class Magic(val cost: Int) {
    /** A strong blow to one. */
    FIRE(8),

    /** Heals one. */
    WATER(6),

    /** All the band is hurt less for a while. */
    EARTH(7),

    /** Hurts all the rivals, and leaves them for the end of the round. */
    AIR(9),

    /** Brings back one that fell, or heals all if nobody did. */
    SACRED(10);

    companion object {
        fun of(post: Post): Magic = when (post) {
            Post.GUITARIST -> FIRE
            Post.BASSIST -> WATER
            Post.DRUMMER -> EARTH
            Post.WINDS -> AIR
            Post.SINGER -> SACRED
        }
    }
}

enum class GiftKind { FRIENDLY, CALMING, OFFERING }

/** @property key what it is called in the script @property price in the shop */
enum class Gift(val key: String, val kind: GiftKind, val price: Int) {
    BREAD("pan", GiftKind.FRIENDLY, 30),
    DEMO("demo", GiftKind.FRIENDLY, 40),
    COFFEE("cafe", GiftKind.CALMING, 50),

    /** A spirit heals all the band. */
    CANDLE("vela", GiftKind.OFFERING, 60),

    /** A spirit protects all the band. */
    CORN("maiz", GiftKind.OFFERING, 60),

    /** A spirit hurts all the rivals. */
    COPAL("copal", GiftKind.OFFERING, 80);

    companion object {
        /** How many of each one a band can carry. */
        const val MOST = 9

        /** What every band has when it begins, as it is kept. */
        const val FIRST = "BREAD:2,DEMO:2,COFFEE:1,CANDLE:1,CORN:1,COPAL:1"
        val first: Map<Gift, Int> = of(FIRST)

        /** What can't be read is left out. */
        fun of(text: String): Map<Gift, Int> = text.split(',').mapNotNull { one ->
            val gift = entries.find { it.name == one.substringBefore(':') } ?: return@mapNotNull null
            one.substringAfter(':', "").toIntOrNull()?.takeIf { it > 0 }?.let { gift to it.coerceAtMost(MOST) }
        }.toMap()

        fun textOf(gifts: Map<Gift, Int>): String = gifts.entries.filter { it.value > 0 }.joinToString(",") { "${it.key}:${it.value}" }
    }
}

/**
 * Somebody to fight against.
 *
 * @property id of its Guest
 * @property pride how much has to be won with gifts for it to be a friend
 * @property likes what it likes best
 * @property final what its strongest attack is called. Null if it has none, or if it is a [Boss], whose attacks have their own names
 * @property powers how many final attacks it has. It uses them in turns
 * @property every after how many of its turns it gets ready for it
 * @property prize what it gives to who wins, or makes friends. Null for any gift
 */
data class Rival(val id: String, val stats: Stats, val pride: Int = 100, val likes: Set<Gift> = emptySet(), val final: String? = null, val every: Int = 3, val prize: Gift? = null, val powers: Int = if (final == null) 0 else 1) {
    /** What is learned from it. */
    val worth: Int get() = stats.life / 4 + stats.attack * stats.turns
}

/**
 * One of those that fight: the band, by their place in it, and then the rivals.
 *
 * @property guarded until the end of which round it is hurt less, and [calmed] until when it hurts less
 * @property acted how many times it did, in this round
 * @property isLate whether it waits for all the others
 * @property sympathy for the band
 * @property waited how many turns it had since its final attack, and [isReady] whether that is what comes next
 * @property finals how many of them it did
 */
data class Fighter(
    val id: Int, val stats: Stats, val life: Int = stats.life, val energy: Int = Battle.ENERGY, val guarded: Int = 0, val calmed: Int = 0,
    val acted: Int = 0, val isLate: Boolean = false, val sympathy: Int = 0, val isFriend: Boolean = false,
    val waited: Int = 0, val isReady: Boolean = false, val finals: Int = 0
) {
    val isOurs: Boolean get() = id < Battle.BAND
    val isDown: Boolean get() = life <= 0

    /** Whether it still fights. */
    val isUp: Boolean get() = !isDown && !isFriend
}

sealed interface Command {
    data class Fight(val target: Int) : Command

    /** @property target null for a magic that is for all */
    data class Cast(val target: Int? = null) : Command

    /** @property target null for an offering */
    data class Give(val gift: Gift, val target: Int? = null) : Command

    /** The crowd heals all those that stand. Only once in each battle. */
    data object Cheer : Command
}

/** What somebody does. */
sealed interface Act {
    data object Strike : Act

    /** A rival hits all the band at once. */
    data object Rampage : Act

    /** A rival gets ready for its final attack: there is time to do something. */
    data object Prepare : Act

    /** And then it comes, for all the band. */
    data object Final : Act
    data class Spell(val magic: Magic) : Act
    data class Present(val gift: Gift) : Act

    /** The crowd helps. */
    data object Cheer : Act
}

/** What happens to somebody because of it. */
sealed interface Effect {
    val who: Int

    data class Hurt(override val who: Int, val amount: Int, val falls: Boolean) : Effect
    data class Healed(override val who: Int, val amount: Int) : Effect
    data class Raised(override val who: Int, val amount: Int) : Effect
    data class Guarded(override val who: Int) : Effect
    data class Calmed(override val who: Int) : Effect
    data class Delayed(override val who: Int) : Effect

    /** All of a blow was stopped. */
    data class Parried(override val who: Int) : Effect

    /** @property isFavorite whether it is what it likes best */
    data class Pleased(override val who: Int, val amount: Int, val isFavorite: Boolean, val isFriend: Boolean) : Effect
}

/**
 * What a rival is about to do, when there is still time to stop it.
 *
 * @property blows how many times it hits, one after the other. All of them together are as strong as a single one
 * @property isFeint whether it seems to hit before it does
 * @property power which of its final attacks it is
 */
data class Threat(val act: Act, val targets: List<Int>, val blows: Int = 1, val isFeint: Boolean = false, val power: Int = 0)

/**
 * A turn that was played, and how all is [after] it.
 *
 * @property timing of a blow of the band
 * @property counter who of the band hit back
 * @property power which of the final attacks of a rival it is
 */
data class Played(val who: Int, val act: Act, val effects: List<Effect>, val after: Battle, val timing: Timing = Timing.NONE, val counter: Int? = null, val power: Int = 0)

/** A battle in turns, which waits for the player. Nothing in it changes: each turn makes another one. @property cheer what part of its life the crowd can still give back to each one */
data class Battle(val fighters: List<Fighter>, val rivals: List<Rival>, val gifts: Map<Gift, Int>, val round: Int = 1, val cheer: Float = 0f) {
    val band: List<Fighter> get() = fighters.filter { it.isOurs }
    val others: List<Fighter> get() = fighters.filter { !it.isOurs }

    operator fun get(id: Int): Fighter = fighters[id]

    fun rival(id: Int): Rival = rivals[id - BAND]

    /** Null while it goes on. With a rival that was beaten it is won, and with only friends nobody was. */
    val ending: Ending?
        get() = when {
            band.none { it.isUp } -> Ending.LOST
            others.any { it.isUp } -> null
            others.any { it.isDown } -> Ending.WON
            else -> Ending.FRIENDS
        }

    /** Who acts now. Who acts twice waits for the others to do it once. */
    val turn: Fighter?
        get() = if (ending != null) null else fighters.filter { it.isUp && it.acted < it.stats.turns }.minWithOrNull(compareBy({ it.acted }, { it.isLate }, { -it.stats.speed }, { it.id }))

    /** Of who acts now. Null for a rival. */
    val magic: Magic? get() = turn?.takeIf { it.isOurs }?.let { Magic.of(Post.entries[it.id]) }
    val canCast: Boolean get() = magic.let { it != null && turn!!.energy >= it.cost }

    /** Those who can be hit, or be given something. */
    val targets: List<Int> get() = others.filter { it.isUp }.map { it.id }

    /** Whom the magic can be for. Empty if it is for all. */
    val magicTargets: List<Int>
        get() = when (magic) {
            Magic.FIRE -> targets
            Magic.WATER -> band.filter { it.isUp }.map { it.id }
            Magic.SACRED -> band.filter { it.isDown }.map { it.id }
            else -> emptyList()
        }

    fun giftTargets(gift: Gift): List<Int> = if (gift.kind == GiftKind.OFFERING) emptyList() else targets

    fun can(command: Command): Boolean = turn?.isOurs == true && when (command) {
        is Command.Fight -> command.target in targets
        is Command.Cast -> canCast && command.target.fits(magicTargets)
        is Command.Give -> (gifts[command.gift] ?: 0) > 0 && command.target.fits(giftTargets(command.gift))
        Command.Cheer -> cheer > 0f
    }

    private fun Int?.fits(all: List<Int>) = if (this == null) all.isEmpty() else this in all

    /** What one of the band does. Null if it can't. @param timing only for a blow */
    fun play(command: Command, chance: Random, timing: Timing = Timing.NONE): Played? {
        val who = turn ?: return null
        if (!can(command)) return null
        return when (command) {
            is Command.Fight -> Making(this, who, Act.Strike, timing = timing).apply { hurt(command.target, who.stats.attack * timing.hits, chance) }
            is Command.Cast -> {
                val magic = Magic.of(Post.entries[who.id])
                val power = who.stats.magic
                Making(this, who, Act.Spell(magic), cost = magic.cost).apply {
                    when (magic) {
                        Magic.FIRE -> hurt(command.target!!, power * 2f, chance)
                        Magic.WATER -> heal(command.target!!, (power * 2.4f).roundToInt())
                        Magic.EARTH -> band.filter { it.isUp }.forEach { guard(it.id) }
                        Magic.AIR -> targets.forEach {
                            hurt(it, power.toFloat(), chance)
                            delay(it)
                        }
                        Magic.SACRED -> if (command.target != null) raise(command.target) else band.forEach { heal(it.id, power) }
                    }
                }
            }
            is Command.Give -> Making(this, who, Act.Present(command.gift), gift = command.gift).apply {
                when (command.gift) {
                    Gift.BREAD, Gift.DEMO -> please(command.target!!, command.gift)
                    Gift.COFFEE -> calm(command.target!!)
                    Gift.CANDLE -> band.filter { it.isUp }.forEach { heal(it.id, (it.stats.life * SPIRIT_HEALS).roundToInt()) }
                    Gift.CORN -> band.filter { it.isUp }.forEach { guard(it.id) }
                    Gift.COPAL -> targets.forEach { hurt(it, band.map { one -> one.stats.attack }.average().toFloat() * SPIRIT_HURTS, chance) }
                }
            }
            Command.Cheer -> Making(copy(cheer = 0f), who, Act.Cheer).apply { band.filter { it.isUp }.forEach { heal(it.id, (it.stats.life * cheer).roundToInt()) } }
        }.done()
    }

    /** Which of its final attacks comes next. */
    fun powerOf(id: Int): Int = fighters[id].finals % rival(id).powers.coerceAtLeast(1)

    /** What a rival will do, by chance. Null if it is not its turn. */
    fun threaten(chance: Random): Threat? {
        val who = turn?.takeIf { !it.isOurs } ?: return null
        val standing = band.filter { it.isUp }.map { it.id }
        if (who.isReady) return Threat(Act.Final, standing, power = powerOf(who.id))
        if (rival(who.id).let { it.powers > 0 && who.waited + 1 >= it.every }) return Threat(Act.Prepare, emptyList(), power = powerOf(who.id))
        if (standing.size > 1 && chance.nextFloat() < RAMPAGE) return Threat(Act.Rampage, standing)
        val target = listOf(standing.random(chance))
        val trick = chance.nextFloat()
        return when {
            trick < FEINTS -> Threat(Act.Strike, target, isFeint = true)
            trick < FEINTS + COMBOS -> Threat(Act.Strike, target, blows = chance.nextInt(2, 4))
            else -> Threat(Act.Strike, target)
        }
    }

    /** What a rival does. Null if it is not its turn. @param answers how each of its blows was met */
    fun playRival(chance: Random, threat: Threat? = threaten(chance), answers: List<Timing> = listOf(Timing.MISS)): Played? {
        val who = turn?.takeIf { !it.isOurs } ?: return null
        if (threat == null) return null
        val power = who.stats.attack * when (threat.act) {
            Act.Final -> FINAL_POWER
            Act.Rampage -> RAMPAGE_POWER
            else -> 1f
        }
        val lets = answers.map { it.lets }.average().toFloat()
        return Making(this, who, threat.act, power = threat.power).apply {
            if (threat.act == Act.Prepare) return@apply getReady(true)
            if (threat.act == Act.Final) getReady(false)
            if (lets > 0f) return@apply threat.targets.forEach { hurt(it, power * lets, chance) }
            threat.targets.forEach(::parry)
            // When it was for all, the strongest one answers for the others
            hitBack(threat.targets.maxBy { fighters[it].stats.attack }, chance)
        }.done()
    }

    /** A turn while it is played. */
    private class Making(private val before: Battle, private val who: Fighter, private val act: Act, cost: Int = 0, gift: Gift? = null, private val timing: Timing = Timing.NONE, private val power: Int = 0) {
        private val fighters = before.fighters.toMutableList()
        private val gifts = if (gift == null) before.gifts else before.gifts + (gift to before.gifts.getValue(gift) - 1)
        private val effects = ArrayList<Effect>()
        private var counter: Int? = null

        init {
            // Some energy comes back each turn
            change(who.id) { it.copy(acted = it.acted + 1, isLate = false, waited = it.waited + 1, energy = (it.energy - cost + ENERGY_EACH).coerceAtMost(ENERGY)) }
        }

        private fun change(id: Int, how: (Fighter) -> Fighter) {
            fighters[id] = how(fighters[id])
        }

        fun getReady(isReady: Boolean) = change(who.id) { it.copy(isReady = isReady, waited = 0, finals = it.finals + if (isReady) 0 else 1) }

        fun hurt(id: Int, power: Float, chance: Random) {
            val target = fighters[id]
            val share = (if (target.guarded >= before.round) 0.5f else 1f) * if (who.calmed >= before.round && id != who.id) 0.5f else 1f
            val amount = (power * (0.85f + 0.3f * chance.nextFloat()) * share).roundToInt().coerceAtLeast(1)
            change(id) { it.copy(life = (it.life - amount).coerceAtLeast(0)) }
            effects += Effect.Hurt(id, amount, fighters[id].isDown)
        }

        fun parry(id: Int) {
            effects += Effect.Parried(id)
        }

        fun hitBack(id: Int, chance: Random) {
            counter = id
            hurt(who.id, fighters[id].stats.attack * COUNTER_POWER, chance)
        }

        fun heal(id: Int, amount: Int) {
            val before = fighters[id].life
            if (!fighters[id].isUp) return
            change(id) { it.copy(life = (it.life + amount).coerceAtMost(it.stats.life)) }
            effects += Effect.Healed(id, fighters[id].life - before)
        }

        /** It has to wait for the next round, as it lost its turn. */
        fun raise(id: Int) {
            change(id) { it.copy(life = (it.stats.life * RAISED).roundToInt(), acted = it.stats.turns, guarded = 0) }
            effects += Effect.Raised(id, fighters[id].life)
        }

        fun guard(id: Int) {
            change(id) { it.copy(guarded = before.round + LASTS) }
            effects += Effect.Guarded(id)
        }

        fun calm(id: Int) {
            change(id) { it.copy(calmed = before.round + LASTS) }
            effects += Effect.Calmed(id)
        }

        fun delay(id: Int) {
            if (!fighters[id].isUp) return
            change(id) { it.copy(isLate = true) }
            effects += Effect.Delayed(id)
        }

        fun please(id: Int, gift: Gift) {
            val rival = before.rival(id)
            val isFavorite = gift in rival.likes
            val amount = if (isFavorite) LIKED else PLEASED
            change(id) { (it.sympathy + amount).coerceAtMost(rival.pride).let { all -> it.copy(sympathy = all, isFriend = all >= rival.pride) } }
            effects += Effect.Pleased(id, amount, isFavorite, fighters[id].isFriend)
        }

        fun done(): Played {
            val after = before.copy(fighters = fighters.toList(), gifts = gifts)
            val isRoundOver = after.ending == null && after.turn == null
            return Played(who.id, act, effects, if (isRoundOver) after.copy(round = before.round + 1, fighters = fighters.map { it.copy(acted = 0) }) else after, timing, counter, power)
        }
    }

    companion object {
        val BAND = Post.entries.size
        const val ENERGY = 20
        private const val ENERGY_EACH = 3

        /** What protects and what calms, besides the round when it is done. */
        private const val LASTS = 2
        private const val RAISED = 0.4f
        private const val RAMPAGE = 0.3f
        private const val RAMPAGE_POWER = 0.6f
        private const val FINAL_POWER = 1.1f
        private const val COUNTER_POWER = 0.8f

        /** Of the blows to one: those that seem to come before, and those that are several. */
        private const val FEINTS = 0.2f
        private const val COMBOS = 0.25f
        private const val SPIRIT_HEALS = 0.5f

        /** As many times as a usual blow of the band. */
        private const val SPIRIT_HURTS = 2.8f
        private const val LIKED = 50
        private const val PLEASED = 20

        fun begin(rivals: List<Rival>, gifts: Map<Gift, Int>, strength: Strength = Strength()): Battle =
            Battle(Post.entries.map { Fighter(it.ordinal, strength.of(it)) } + rivals.mapIndexed { index, rival -> Fighter(BAND + index, rival.stats) }, rivals, gifts, cheer = strength.cheer)
    }
}
