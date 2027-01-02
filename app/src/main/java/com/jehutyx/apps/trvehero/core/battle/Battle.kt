package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Element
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

/** For whom something is. */
enum class Reach {
    RIVAL, RIVALS, MATE, BAND,

    /** One that fell. If nobody did, all the band. */
    FALLEN
}

/** What can be done with each element: three for each one. @property cost in energy */
enum class Magic(val element: Element, val cost: Int, val reach: Reach) {
    /** A strong blow. */
    FLARE(Element.FIRE, 8, Reach.RIVAL),

    /** It goes on burning for a while. */
    EMBERS(Element.FIRE, 7, Reach.RIVAL),

    /** The blows of all the band are stronger for a while. */
    FERVOR(Element.FIRE, 9, Reach.BAND),

    /** Heals one. */
    SPRING(Element.WATER, 6, Reach.MATE),

    /** Heals all. */
    RAIN(Element.WATER, 12, Reach.BAND),
    WAVE(Element.WATER, 8, Reach.RIVALS),

    /** All the band is hurt less for a while. */
    WALL(Element.EARTH, 7, Reach.BAND),

    /** Heals one, who is also hurt less for a while. */
    ROOTS(Element.EARTH, 7, Reach.MATE),
    QUAKE(Element.EARTH, 8, Reach.RIVALS),

    /** It leaves them for the end of the round. */
    GALE(Element.AIR, 9, Reach.RIVALS),

    /** Three cuts. */
    BLADES(Element.AIR, 8, Reach.RIVAL),

    /** Energy for the others. */
    BREATH(Element.AIR, 6, Reach.BAND),

    /** Brings back one that fell, or heals all if nobody did. */
    VIGIL(Element.SACRED, 10, Reach.FALLEN),
    LIGHT(Element.SACRED, 8, Reach.RIVAL),

    /** The rivals hurt less for a while. */
    BLESSING(Element.SACRED, 10, Reach.RIVALS);

    companion object {
        const val EACH = 3

        fun of(element: Element): List<Magic> = entries.filter { it.element == element }
    }
}

/**
 * Somebody to fight against.
 *
 * @property id of its Guest
 * @property final what its strongest attack is called. Null if it has none, or if it is a [Boss], whose attacks have their own names
 * @property powers how many final attacks it has. It uses them in turns
 * @property every after how many of its turns it gets ready for it
 * @property weakness the element that hurts it more, with a magic or with the fifth. Null if all are the same to it
 * @property meddler who it is, when it only came to look. Null for those of the story
 */
data class Rival(val id: String, val stats: Stats, val final: String? = null, val every: Int = 3, val powers: Int = if (final == null) 0 else 1, val weakness: Element? = null, val meddler: Meddler? = null) {
    /** Only a boss, which has several attacks to let go at once. */
    val hasFifth: Boolean get() = powers >= Boss.ATTACKS

    /** What is learned from it. */
    val worth: Int get() = stats.life / 4 + stats.attack * stats.turns
}

/**
 * One of those that fight: the band, by their place in it, and then the rivals.
 *
 * @property guarded until the end of which round it is hurt less, and [calmed] until when it hurts less
 * @property acted how many times it did, in this round
 * @property isLate whether it waits for all the others
 * @property burning until when it burns, and [burn] how much it hurts each time that it acts
 * @property fervent until when its blows are stronger
 * @property fifth from 0 to [Battle.FULL], what it has been hurt. Full, it can use its fifth. Of the rivals, only the bosses
 * @property waited how many turns it had since its final attack, and [isReady] whether that is what comes next
 * @property finals how many of them it did
 * @property turns how many times it has acted, in all the battle
 */
data class Fighter(
    val id: Int, val stats: Stats, val element: Element? = null, val life: Int = stats.life, val energy: Int = Battle.ENERGY, val guarded: Int = 0, val calmed: Int = 0,
    val acted: Int = 0, val isLate: Boolean = false, val burning: Int = 0, val burn: Int = 0, val fervent: Int = 0, val fifth: Int = 0,
    val waited: Int = 0, val isReady: Boolean = false, val finals: Int = 0, val turns: Int = 0
) {
    val isOurs: Boolean get() = id < Battle.BAND
    val isDown: Boolean get() = life <= 0

    /** Whether it can use its fifth. */
    val isFull: Boolean get() = fifth >= Battle.FULL

    /** Whether it still fights. */
    val isUp: Boolean get() = !isDown
}

sealed interface Command {
    data class Fight(val target: Int) : Command

    /** @property target null for a magic that is for all */
    data class Cast(val magic: Magic, val target: Int? = null) : Command

    /** What only who was hurt a lot can do, with its element, against all the rivals. */
    data object Fifth : Command

    /** The crowd heals all those that stand. Only once in each battle. */
    data object Cheer : Command

    /** A boss that was beaten comes to help, and does one of its final attacks. Only who is sacred can call it, once in each battle. */
    data class Summon(val boss: Boss, val attack: Int) : Command

    /** A bonesetter comes, and heals all those that stand. Only who is of the earth can call him, once in each battle. */
    data object Bones : Command

    /** A lady comes to read the tarot, and raises all those that fell with what the card says. Only who is of the fire can call her, and it takes its fifth. @property card where the player stopped the wheel. Null for any of them */
    data class Rise(val card: Card? = null) : Command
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

    /** The fifth of a boss that was hit a lot: all its final attacks, one after the other. */
    data object Wrath : Act
    data class Spell(val magic: Magic) : Act
    data class Fifth(val element: Element) : Act

    /** The crowd helps. */
    data object Cheer : Act
    data class Summon(val boss: Boss, val attack: Int) : Act {
        val blast: Blast get() = boss.blasts[attack]
    }

    /** @property patient who has a bone put in its place: the one that was hurt the most */
    data class Bones(val patient: Int) : Act

    data class Rise(val card: Card) : Act

    /** A boss hits who was looking, who has to fight on its side. */
    data object Recruit : Act
}

/** What happens to somebody because of it. */
sealed interface Effect {
    val who: Int

    /** @property isCritical only for a blow @property isBurn whether it was the fire that was already on it @property isWeak whether it was with its weakness */
    data class Hurt(override val who: Int, val amount: Int, val falls: Boolean, val isCritical: Boolean = false, val isBurn: Boolean = false, val isWeak: Boolean = false) : Effect
    data class Healed(override val who: Int, val amount: Int) : Effect
    data class Raised(override val who: Int, val amount: Int) : Effect
    data class Guarded(override val who: Int) : Effect
    data class Calmed(override val who: Int) : Effect
    data class Delayed(override val who: Int) : Effect
    data class Burning(override val who: Int) : Effect
    data class Fervent(override val who: Int) : Effect
    data class Energized(override val who: Int, val amount: Int) : Effect

    /** All of a blow was stopped. */
    data class Parried(override val who: Int) : Effect

    /** Who was looking was hit by the boss, and its blows are stronger for a while. */
    data class Enraged(override val who: Int) : Effect

    /** Who was looking is afraid, and runs away. */
    data class Left(override val who: Int) : Effect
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

/** A battle in turns, which waits for the player. Nothing in it changes: each turn makes another one. @property cheer what part of its life the crowd can still give back to each one @property summons the bosses that can come to help. None once one did @property hasBonesetter whether he has not come yet @property canMeddle whether somebody may still come to look @property watcher who is looking, and does not fight yet @property gone who was looking, until the band made them leave */
data class Battle(val fighters: List<Fighter>, val rivals: List<Rival>, val round: Int = 1, val cheer: Float = 0f, val summons: List<Boss> = emptyList(), val hasBonesetter: Boolean = true, val canMeddle: Boolean = false, val watcher: Rival? = null, val gone: Rival? = null) {
    val band: List<Fighter> get() = fighters.filter { it.isOurs }
    val others: List<Fighter> get() = fighters.filter { !it.isOurs }

    operator fun get(id: Int): Fighter = fighters[id]

    /** Also who is only looking has one, and who just left. */
    fun rival(id: Int): Rival = rivals.getOrNull(id - BAND) ?: watcher ?: gone!!

    /** Who is looking, as it will fight. The magic doesn't reach it, and a blow makes it leave. */
    val onlooker: Fighter? get() = watcher?.let { Fighter(fighters.size, it.stats) }

    /** Somebody hears the noise when a boss is about to lose and it has been long. */
    private fun watched(chance: Random): Battle {
        if (!canMeddle || ending != null) return this
        val boss = others.find { it.isUp && rival(it.id).hasFifth && it.turns >= Meddler.TURNS && it.life <= it.stats.life * Meddler.LIFE } ?: return this
        return copy(canMeddle = false, watcher = Meddler.entries.random(chance).beside(rival(boss.id)))
    }

    /** Null while it goes on. */
    val ending: Ending?
        get() = when {
            band.none { it.isUp } -> Ending.LOST
            others.any { it.isUp } -> null
            else -> Ending.WON
        }

    /** Who acts now. Who acts twice waits for the others to do it once. */
    val turn: Fighter?
        get() = if (ending != null) null else fighters.filter { it.isUp && it.acted < it.stats.turns }.minWithOrNull(compareBy({ it.acted }, { it.isLate }, { -it.stats.speed }, { it.id }))

    /** Of who acts now. None for a rival. */
    val magics: List<Magic> get() = turn?.element?.let(Magic::of).orEmpty()

    fun hasEnergyFor(magic: Magic): Boolean = turn.let { it != null && it.energy >= magic.cost }

    /** Who was looking and runs away. */
    val leaver: Fighter? get() = gone?.let { Fighter(fighters.size, it.stats) }

    /** Those who can be given a blow: also who is looking. */
    val strikable: List<Int> get() = targets + listOfNotNull(onlooker?.id)

    /** Those who can be hit. */
    val targets: List<Int> get() = others.filter { it.isUp }.map { it.id }

    /** Who has to be chosen among. Empty if it is for all. */
    fun targetsOf(reach: Reach): List<Int> = when (reach) {
        Reach.RIVAL -> targets
        Reach.MATE -> band.filter { it.isUp }.map { it.id }
        Reach.FALLEN -> band.filter { it.isDown }.map { it.id }
        Reach.RIVALS, Reach.BAND -> emptyList()
    }

    fun can(command: Command): Boolean = turn?.isOurs == true && when (command) {
        is Command.Fight -> command.target in strikable
        is Command.Cast -> command.magic in magics && hasEnergyFor(command.magic) && command.target.fits(targetsOf(command.magic.reach))
        Command.Fifth -> turn!!.isFull
        Command.Cheer -> cheer > 0f
        Command.Bones -> turn?.element == Element.EARTH && hasBonesetter
        is Command.Rise -> turn!!.element == Element.FIRE && turn!!.isFull && band.any { it.isDown }
        is Command.Summon -> canSummon && command.boss in summons && command.attack in 0 until Boss.ATTACKS
    }

    val canSummon: Boolean get() = turn?.element == Element.SACRED && summons.isNotEmpty()

    private fun Int?.fits(all: List<Int>) = if (this == null) all.isEmpty() else this in all

    /** What one of the band does. Null if it can't. @param timing only for a blow */
    fun play(command: Command, chance: Random, timing: Timing = Timing.NONE): Played? {
        val who = turn ?: return null
        if (!can(command)) return null
        return when (command) {
            is Command.Fight -> Making(this, who, Act.Strike, timing = timing).apply { if (command.target == onlooker?.id) scare(command.target) else strike(command.target, who.stats.attack * timing.hits, chance, timing.criticals) }
            is Command.Cast -> Making(this, who, Act.Spell(command.magic), cost = command.magic.cost).apply { cast(command.magic, command.target, who.stats.magic.toFloat(), chance) }
            Command.Fifth -> Making(this, who, Act.Fifth(who.element!!)).apply { fifth(who.element, maxOf(who.stats.attack, who.stats.magic).toFloat(), chance) }
            Command.Cheer -> Making(copy(cheer = 0f), who, Act.Cheer).apply { band.filter { it.isUp }.forEach { heal(it.id, (it.stats.life * cheer).roundToInt()) } }
            Command.Bones -> band.filter { it.isUp }.let { standing ->
                Making(copy(hasBonesetter = false), who, Act.Bones(standing.minBy { it.life.toFloat() / it.stats.life }.id)).apply { standing.forEach { heal(it.id, (it.stats.life * BONES).roundToInt()) } }
            }
            is Command.Rise -> (command.card ?: Card.entries.random(chance)).let { card -> Making(this, who, Act.Rise(card)).apply { rise(card.life) } }
            is Command.Summon -> Making(copy(summons = emptyList()), who, Act.Summon(command.boss, command.attack)).apply { targets.forEach { hurt(it, maxOf(who.stats.attack, who.stats.magic) * SUMMON, chance) } }
        }.done(chance)
    }

    /** Which of its final attacks comes next. */
    fun powerOf(id: Int): Int = fighters[id].finals % rival(id).powers.coerceAtLeast(1)

    /** What a rival will do, by chance. Null if it is not its turn. */
    fun threaten(chance: Random): Threat? {
        val who = turn?.takeIf { !it.isOurs } ?: return null
        val standing = band.filter { it.isUp }.map { it.id }
        if (watcher != null && rival(who.id).hasFifth && chance.nextFloat() < Meddler.CALLED) return Threat(Act.Recruit, listOf(fighters.size))
        if (who.isFull) return Threat(Act.Wrath, standing, blows = rival(who.id).powers, power = powerOf(who.id))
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
        if (threat == null || threat.act == Act.Recruit && watcher == null) return null
        val power = who.stats.attack * when (threat.act) {
            Act.Final -> FINAL_POWER
            Act.Wrath -> WRATH_POWER
            Act.Rampage -> RAMPAGE_POWER
            else -> 1f
        }
        val lets = answers.map { it.lets }.average().toFloat()
        return Making(this, who, threat.act, power = threat.power).apply {
            if (threat.act == Act.Prepare) return@apply getReady(true)
            if (threat.act == Act.Recruit) return@apply recruit()
            if (threat.act == Act.Final) getReady(false)
            if (threat.act == Act.Wrath) calmDown()
            if (lets > 0f) return@apply threat.targets.forEach {
                if (threat.act == Act.Strike) strike(it, power * lets, chance, RIVAL_CRITICALS) else hurt(it, power * lets, chance)
            }
            threat.targets.forEach(::parry)
            // When it was for all, the strongest one answers for the others
            hitBack(threat.targets.maxBy { fighters[it].stats.attack }, chance)
        }.done(chance)
    }

    /** A turn while it is played. */
    private class Making(private val before: Battle, private val who: Fighter, private val act: Act, cost: Int = 0, private val timing: Timing = Timing.NONE, private val power: Int = 0) {
        private val fighters = before.fighters.toMutableList()
        private val effects = ArrayList<Effect>()
        private var counter: Int? = null
        private var isGone = false

        /** What it is done with. None for a blow. */
        private val element: Element? = when (act) {
            is Act.Spell -> act.magic.element
            is Act.Fifth -> act.element
            is Act.Summon -> act.blast.element
            else -> null
        }

        private fun isWeak(id: Int) = element != null && id >= BAND && before.rival(id).weakness == element

        init {
            // Some energy comes back each turn
            change(who.id) { it.copy(acted = it.acted + 1, turns = it.turns + 1, isLate = false, waited = it.waited + 1, energy = (it.energy - cost + ENERGY_EACH).coerceAtMost(ENERGY)) }
        }

        private fun change(id: Int, how: (Fighter) -> Fighter) {
            fighters[id] = how(fighters[id])
        }

        fun getReady(isReady: Boolean) = change(who.id) { it.copy(isReady = isReady, waited = 0, finals = it.finals + if (isReady) 0 else 1) }

        /** What it was getting ready for is also gone. */
        fun calmDown() = change(who.id) { it.copy(fifth = 0, isReady = false, waited = 0) }

        /** A blow, which now and then is a critical one. */
        fun strike(id: Int, power: Float, chance: Random, criticals: Float) {
            val isCritical = chance.nextFloat() < criticals
            val fervor = if (who.fervent >= before.round) FERVENT else 1f
            hurt(id, power * fervor * if (isCritical) CRITICAL else 1f, chance, isCritical)
        }

        fun cast(magic: Magic, target: Int?, power: Float, chance: Random) {
            val standing = before.band.filter { it.isUp }.map { it.id }
            when (magic) {
                Magic.FLARE -> hurt(target!!, power * 2f, chance)
                Magic.EMBERS -> {
                    hurt(target!!, power * 1.1f, chance)
                    burn(target, power * 0.4f)
                }
                Magic.FERVOR -> standing.forEach(::inspire)
                Magic.SPRING -> heal(target!!, (power * 2.4f).roundToInt())
                Magic.RAIN -> standing.forEach { heal(it, (power * 0.8f).roundToInt()) }
                Magic.WAVE -> before.targets.forEach { hurt(it, power * 1.7f, chance) }
                Magic.WALL -> standing.forEach(::guard)
                Magic.ROOTS -> {
                    heal(target!!, (power * 1.6f).roundToInt())
                    guard(target)
                }
                Magic.QUAKE -> before.targets.forEach { hurt(it, power * 1.9f, chance) }
                Magic.GALE -> before.targets.forEach {
                    hurt(it, power, chance)
                    delay(it)
                }
                Magic.BLADES -> repeat(3) { if (fighters[target!!].isUp) hurt(target, power * 0.8f, chance) }
                Magic.BREATH -> standing.forEach { if (it != who.id) energize(it, BREATH) }
                Magic.VIGIL -> if (target != null) raise(target) else standing.forEach { heal(it, power.roundToInt()) }
                Magic.LIGHT -> hurt(target!!, power * 1.9f, chance)
                Magic.BLESSING -> before.targets.forEach { calm(it, lasts = 1) }
            }
        }

        /** Nothing hurts as much, and each element leaves something more. */
        fun fifth(element: Element, power: Float, chance: Random) {
            change(who.id) { it.copy(fifth = 0) }
            before.targets.forEach { hurt(it, power * if (element == Element.FIRE) FIFTH_FIRE else FIFTH, chance) }
            val standing = before.band.filter { it.isUp }.map { it.id }
            when (element) {
                Element.FIRE -> before.targets.forEach { burn(it, power * 0.5f) }
                Element.WATER -> standing.forEach { heal(it, (fighters[it].stats.life * 0.3f).roundToInt()) }
                Element.EARTH -> standing.forEach(::guard)
                Element.AIR -> {
                    before.targets.forEach(::delay)
                    standing.forEach { energize(it, BREATH) }
                }
                Element.SACRED -> before.band.filter { it.isDown }.let { fallen -> if (fallen.isEmpty()) standing.forEach { heal(it, (fighters[it].stats.life * 0.2f).roundToInt()) } else fallen.forEach { raise(it.id) } }
            }
        }

        fun hurt(id: Int, power: Float, chance: Random, isCritical: Boolean = false) {
            val target = fighters[id]
            // Both together are little more than one of them, or nothing would hurt
            val share = SHARES[(if (target.guarded >= before.round) 1 else 0) + if (who.calmed >= before.round && id != who.id) 1 else 0]
            val isWeak = isWeak(id)
            val amount = (power * (if (isWeak) WEAK else 1f) * (0.85f + 0.3f * chance.nextFloat()) * share).roundToInt().coerceAtLeast(1)
            lose(id, amount)
            effects += Effect.Hurt(id, amount, fighters[id].isDown, isCritical, isWeak = isWeak)
        }

        private fun lose(id: Int, amount: Int) = change(id) {
            val fills = if (it.isOurs) FILLS else if (before.rival(id).hasFifth) BOSS_FILLS else null
            val felt = if (fills == null) 0 else (amount * FULL / (it.stats.life * fills)).roundToInt()
            it.copy(life = (it.life - amount).coerceAtLeast(0), fifth = (it.fifth + felt).coerceAtMost(FULL))
        }

        fun burn(id: Int, amount: Float) {
            if (!fighters[id].isUp) return
            change(id) { it.copy(burning = before.round + LASTS, burn = (amount * if (isWeak(id)) WEAK else 1f).roundToInt().coerceAtLeast(1)) }
            effects += Effect.Burning(id)
        }

        fun inspire(id: Int) {
            change(id) { it.copy(fervent = before.round + LASTS) }
            effects += Effect.Fervent(id)
        }

        fun energize(id: Int, amount: Int) {
            val had = fighters[id].energy
            change(id) { it.copy(energy = (it.energy + amount).coerceAtMost(ENERGY)) }
            effects += Effect.Energized(id, fighters[id].energy - had)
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
        fun raise(id: Int, share: Float = RAISED) {
            change(id) { it.copy(life = (it.stats.life * share).roundToInt().coerceAtLeast(1), acted = it.stats.turns, guarded = 0) }
            effects += Effect.Raised(id, fighters[id].life)
        }

        /** All of them, instead of its fifth. */
        fun rise(share: Float) {
            change(who.id) { it.copy(fifth = 0) }
            before.band.filter { it.isDown }.forEach { raise(it.id, share) }
        }

        /** Who was looking comes in with what the blow left. */
        fun recruit() {
            val one = before.onlooker!!
            val amount = (one.stats.life * Meddler.BLOW).roundToInt().coerceIn(1, one.stats.life - 1)
            // It didn't like it at all, and the band pays for it
            fighters += one.copy(life = one.life - amount, fervent = before.round + LASTS)
            effects += Effect.Hurt(one.id, amount, falls = false)
            effects += Effect.Enraged(one.id)
        }

        /** One blow is enough for who only came to look. */
        fun scare(id: Int) {
            isGone = true
            effects += Effect.Left(id)
        }

        fun guard(id: Int) {
            change(id) { it.copy(guarded = before.round + LASTS) }
            effects += Effect.Guarded(id)
        }

        fun calm(id: Int, lasts: Int = LASTS) {
            change(id) { it.copy(calmed = before.round + lasts) }
            effects += Effect.Calmed(id)
        }

        fun delay(id: Int) {
            if (!fighters[id].isUp) return
            change(id) { it.copy(isLate = true) }
            effects += Effect.Delayed(id)
        }

        fun done(chance: Random): Played {
            // The fire hurts who carries it once it has acted
            val now = fighters[who.id]
            if (now.isUp && now.burning >= before.round) {
                lose(now.id, now.burn)
                effects += Effect.Hurt(now.id, now.burn, fighters[now.id].isDown, isBurn = true)
            }
            val hasJoined = fighters.size > before.fighters.size
            val after = before.copy(fighters = fighters.toList(), rivals = before.rivals + listOfNotNull(before.watcher.takeIf { hasJoined }), watcher = before.watcher.takeIf { !hasJoined && !isGone }, gone = if (isGone) before.watcher else before.gone).watched(chance)
            val isRoundOver = after.ending == null && after.turn == null
            return Played(who.id, act, effects, if (isRoundOver) after.copy(round = before.round + 1, fighters = after.fighters.map { it.copy(acted = 0) }) else after, timing, counter, power)
        }
    }

    companion object {
        val BAND = Post.entries.size
        const val ENERGY = 20
        private const val ENERGY_EACH = 2

        /** What protects and what calms, besides the round when it is done. */
        private const val LASTS = 2
        private const val RAISED = 0.4f

        /** What is felt of a blow with nothing against it, with one thing and with two. */
        private val SHARES = floatArrayOf(1f, 0.5f, 0.4f)
        private const val RAMPAGE = 0.3f
        private const val RAMPAGE_POWER = 0.6f
        private const val FINAL_POWER = 1.1f

        /** Of its four attacks together. */
        private const val WRATH_POWER = 1.2f
        private const val COUNTER_POWER = 0.8f

        /** Of the blows to one: those that seem to come before, and those that are several. */
        private const val FEINTS = 0.2f
        private const val COMBOS = 0.25f
        private const val BREATH = 6
        private const val CRITICAL = 1.5f
        private const val RIVAL_CRITICALS = 0.08f
        private const val FERVENT = 1.35f
        private const val WEAK = 1.5f

        /** When the fifth can be used, and what part of its life somebody has to lose for it. */
        const val FULL = 100
        private const val FILLS = 1.5f
        private const val BOSS_FILLS = 0.5f
        private const val FIFTH = 4f
        private const val FIFTH_FIRE = 4.5f

        /** What a boss that helps does to each rival. */
        private const val SUMMON = 3.5f

        /** What part of its life the bonesetter gives back to each one. */
        private const val BONES = 0.3f

        /** @param elements of each one of the band @param canMeddle whether somebody can come to look, and end on the side of a boss */
        fun begin(rivals: List<Rival>, strength: Strength = Strength(), elements: Map<Post, Element> = Post.entries.associateWith { it.element }, summons: List<Boss> = emptyList(), canMeddle: Boolean = false): Battle =
            Battle(Post.entries.map { Fighter(it.ordinal, strength.of(it), elements[it] ?: it.element) } + rivals.mapIndexed { index, rival -> Fighter(BAND + index, rival.stats) }, rivals, cheer = strength.cheer, summons = summons, canMeddle = canMeddle)
    }
}
