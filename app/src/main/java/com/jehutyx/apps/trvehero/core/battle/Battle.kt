package com.jehutyx.apps.trvehero.core.battle

import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.story.Ending
import kotlin.math.roundToInt
import kotlin.random.Random

/** @property turns how many times it acts in each round @property energy the most that it can have */
data class Stats(val life: Int, val attack: Int, val magic: Int, val speed: Int, val turns: Int = 1, val energy: Int = Battle.ENERGY) {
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
    FALLEN,

    /** Only who does it. */
    SELF
}

/** What can be done with each element: four for each one. @property cost in energy */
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
    BLESSING(Element.SACRED, 10, Reach.RIVALS),

    // What they play is full of their element for a while: it hits harder, finds the weakness, and leaves something of its own
    /** It leaves who it hits burning. */
    FIRE_EDGE(Element.FIRE, 6, Reach.SELF),

    /** It gives back part of what it hurts. */
    WATER_EDGE(Element.WATER, 6, Reach.SELF),

    /** Who hits is hurt less until the round ends. */
    EARTH_EDGE(Element.EARTH, 6, Reach.SELF),

    /** It leaves who it hits for the end of the round. */
    AIR_EDGE(Element.AIR, 6, Reach.SELF),

    /** It is critical much more often. */
    SACRED_EDGE(Element.SACRED, 6, Reach.SELF);

    /** Whether it is for what who casts it plays. */
    val isEdge: Boolean get() = reach == Reach.SELF

    /** In which order those of its element are learned: first one that hits or protects. */
    val step: Int
        get() = when (this) {
            BLADES, LIGHT -> 0
            GALE, VIGIL -> 1
            BREATH -> 2
            else -> ordinal - entries.first { it.element == element && !it.isEdge }.ordinal
        }.let { if (isEdge) EACH - 1 else it }

    companion object {
        const val EACH = 4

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
 * @property foe who it is, when it is of the streets. Null for all the others
 */
data class Rival(val id: String, val stats: Stats, val final: String? = null, val every: Int = 3, val powers: Int = if (final == null) 0 else 1, val weakness: Element? = null, val meddler: Meddler? = null, val foe: Foe? = null) {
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
 * @property edged until when what it plays is full of its element
 * @property fifth from 0 to [Battle.FULL], what it has been hurt. Full, it can use its fifth. Of the rivals, only the bosses
 * @property waited how many turns it had since its final attack, and [isReady] whether that is what comes next
 * @property finals how many of them it did
 * @property turns how many times it has acted, in all the battle
 * @property exposed until when all hurts it more, [keen] until when its blows are critical more often, and [loud] until when the rivals go for it
 * @property mending until when it is healed when it acts, and [mends] how much
 * @property isSharp whether its next blow is critical
 * @property quick in which round it acts before the others
 * @property skips how many turns it loses
 * @property rests until the end of which round each skill rests
 */
data class Fighter(
    val id: Int, val stats: Stats, val element: Element? = null, val life: Int = stats.life, val energy: Int = stats.energy, val guarded: Int = 0, val calmed: Int = 0,
    val acted: Int = 0, val isLate: Boolean = false, val burning: Int = 0, val burn: Int = 0, val fervent: Int = 0, val edged: Int = 0, val fifth: Int = 0,
    val waited: Int = 0, val isReady: Boolean = false, val finals: Int = 0, val turns: Int = 0,
    val exposed: Int = 0, val keen: Int = 0, val loud: Int = 0, val mending: Int = 0, val mends: Int = 0, val isSharp: Boolean = false, val quick: Int = 0, val skips: Int = 0, val rests: Map<Skill, Int> = emptyMap()
) {
    val isOurs: Boolean get() = id < Battle.BAND
    val isDown: Boolean get() = life <= 0

    /** Whether it can use its fifth. */
    val isFull: Boolean get() = fifth >= Battle.FULL

    /** Whether it still fights. */
    val isUp: Boolean get() = !isDown

    /** What its blows are made of in this round, besides what it plays. */
    fun edge(round: Int): Element? = element?.takeIf { isUp && edged >= round }
}

sealed interface Command {
    data class Fight(val target: Int) : Command

    /** @property target null for a magic that is for all */
    data class Cast(val magic: Magic, val target: Int? = null) : Command

    /** With what it plays. @property target null for what is for all, or for who does it */
    data class Perform(val skill: Skill, val target: Int? = null) : Command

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

    /** One of those that the band carries. @property target null for what is for all */
    data class Use(val item: Item, val target: Int? = null) : Command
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
    data class Performance(val skill: Skill) : Act

    /** The crowd helps. */
    data object Cheer : Act
    data class Summon(val boss: Boss, val attack: Int) : Act {
        val blast: Blast get() = boss.blasts[attack]
    }

    /** @property patient who has a bone put in its place: the one that was hurt the most */
    data class Bones(val patient: Int) : Act

    data class Rise(val card: Card) : Act
    data class Use(val item: Item) : Act

    /** A boss hits who was looking, who has to fight on its side. */
    data object Recruit : Act
}

/** Somebody that likes the band, and fights with it without being told. @property figure one of the Cast */
data class Fan(val figure: Int) {
    companion object {
        /** In what is played: it is not one of those that take turns. */
        const val ID = -1
    }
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

    /** All hurts it more. */
    data class Exposed(override val who: Int) : Effect

    /** It loses its turn. */
    data class Stunned(override val who: Int) : Effect

    /** It hits one of its own. */
    data class Confused(override val who: Int) : Effect

    /** Its next blow is critical, or they are more often. */
    data class Sharpened(override val who: Int) : Effect

    /** It acts before the others. */
    data class Hastened(override val who: Int) : Effect

    /** It is healed for a while. */
    data class Mending(override val who: Int) : Effect

    /** The rivals go for it. */
    data class Loud(override val who: Int) : Effect

    /** Its skills don't rest any more. */
    data class Ready(override val who: Int) : Effect

    /** What it plays is full of its element. */
    data class Edged(override val who: Int) : Effect

    /** Its fifth is ready. */
    data class Filled(override val who: Int) : Effect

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
 * @property edge what the blow of the band is made of, when what hits is full of an element
 */
data class Played(val who: Int, val act: Act, val effects: List<Effect>, val after: Battle, val timing: Timing = Timing.NONE, val counter: Int? = null, val power: Int = 0, val edge: Element? = null)

/** A battle in turns, which waits for the player. Nothing in it changes: each turn makes another one. @property cheer what part of its life the crowd can still give back to each one @property summons the bosses that can come to help. None once one did @property hasBonesetter whether he has not come yet @property canMeddle whether somebody may still come to look @property watcher who is looking, and does not fight yet @property gone who was looking, until the band made them leave @property bag what the band carries, and [used] what it has already used of it @property known what the band has learned @property fan somebody that helps the band, and [cheered] the last round when they did */
data class Battle(val fighters: List<Fighter>, val rivals: List<Rival>, val round: Int = 1, val cheer: Float = 0f, val summons: List<Boss> = emptyList(), val hasBonesetter: Boolean = true, val canMeddle: Boolean = false, val watcher: Rival? = null, val gone: Rival? = null, val bag: Map<Item, Int> = emptyMap(), val used: Map<Item, Int> = emptyMap(), val known: Known = Known(), val fan: Fan? = null, val cheered: Int = 0) {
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
        get() = if (ending != null) null else fighters.filter { it.isUp && it.acted < it.stats.turns }.minWithOrNull(compareBy({ it.acted }, { it.quick != round }, { it.isLate }, { -it.stats.speed }, { it.id }))

    /** Of who acts now. None for a rival. */
    val magics: List<Magic> get() = turn?.element?.let(Magic::of).orEmpty().filter(known::has).sortedBy { it.step }

    /** Of who acts now, with what it plays. */
    val skills: List<Skill> get() = turn?.takeIf { it.isOurs }?.let { known.skills[Post.entries[it.id]] }.orEmpty()

    /** How many rounds are left until it can be used. 0 if it can. */
    fun restOf(skill: Skill): Int = turn?.rests?.get(skill)?.let { (it - round + 1).coerceAtLeast(0) } ?: 0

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
        Reach.RIVALS, Reach.BAND, Reach.SELF -> emptyList()
    }

    fun can(command: Command): Boolean = turn?.isOurs == true && when (command) {
        is Command.Fight -> command.target in strikable
        is Command.Cast -> command.magic in magics && hasEnergyFor(command.magic) && command.target.fits(targetsOf(command.magic.reach))
        is Command.Perform -> command.skill in skills && restOf(command.skill) == 0 && command.target.fits(targetsOf(command.skill.reach))
        Command.Fifth -> turn!!.isFull
        Command.Cheer -> cheer > 0f
        Command.Bones -> turn?.element == Element.EARTH && hasBonesetter
        is Command.Rise -> turn!!.element == Element.FIRE && turn!!.isFull && band.any { it.isDown }
        is Command.Use -> canUse(command.item) && command.target.fits(targetsOf(command.item.reach))
        is Command.Summon -> canSummon && command.boss in summons && command.attack in 0 until Boss.ATTACKS
    }

    /** What is left of what the band carries. */
    val items: Map<Item, Int> get() = bag.mapValues { it.value - (used[it.key] ?: 0) }.filterValues { it > 0 }

    /** Whether there is some of it, and somebody for it. */
    fun canUse(item: Item): Boolean = turn?.isOurs == true && item in items && when (item) {
        Item.TAMALE -> band.any { it.isUp && it.life < it.stats.life }
        Item.COFFEE -> band.any { it.isUp && it.energy < it.stats.energy }
        Item.MEZCAL -> band.any { it.isDown }
        Item.FIREWORK -> true
        Item.PICK -> known.hasFifth && !turn!!.isFull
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
            is Command.Perform -> Making(this, who, Act.Performance(command.skill), timing = timing).apply { perform(command.skill, command.target, who.stats.attack * timing.hits, chance, timing.criticals) }
            Command.Fifth -> Making(this, who, Act.Fifth(who.element!!)).apply { fifth(who.element, maxOf(who.stats.attack, who.stats.magic).toFloat(), chance) }
            Command.Cheer -> Making(copy(cheer = 0f), who, Act.Cheer).apply { band.filter { it.isUp }.forEach { heal(it.id, (it.stats.life * cheer).roundToInt()) } }
            Command.Bones -> band.filter { it.isUp }.let { standing ->
                Making(copy(hasBonesetter = false), who, Act.Bones(standing.minBy { it.life.toFloat() / it.stats.life }.id)).apply { standing.forEach { heal(it.id, (it.stats.life * BONES).roundToInt()) } }
            }
            is Command.Rise -> (command.card ?: Card.entries.random(chance)).let { card -> Making(this, who, Act.Rise(card)).apply { rise(card.life) } }
            is Command.Use -> Making(copy(used = used + (command.item to (used[command.item] ?: 0) + 1)), who, Act.Use(command.item)).apply { use(command.item, command.target, maxOf(who.stats.attack, who.stats.magic).toFloat(), chance) }
            is Command.Summon -> Making(copy(summons = emptyList()), who, Act.Summon(command.boss, command.attack)).apply { targets.forEach { hurt(it, maxOf(who.stats.attack, who.stats.magic) * SUMMON, chance) } }
        }.done(chance)
    }

    /** Whether who helps the band has something to do before anybody acts. */
    val isFanDue: Boolean get() = fan != null && round > cheered && ending == null

    /** Who helps the band hits one of the rivals, once in each round. Null if it is not the moment. */
    fun playFan(chance: Random): Played? {
        if (!isFanDue) return null
        val target = targets.random(chance)
        val amount = (band.map { it.stats.attack }.average() * FAN * (0.85f + 0.3f * chance.nextFloat())).roundToInt().coerceAtLeast(1)
        val after = copy(cheered = round, fighters = fighters.map { if (it.id == target) it.copy(life = (it.life - amount).coerceAtLeast(0)) else it })
        return Played(Fan.ID, Act.Strike, listOf(Effect.Hurt(target, amount, after[target].isDown)), after.settled())
    }

    /** Who lost its turn is passed by, and when all have acted another round begins. */
    private fun settled(): Battle {
        var now = this
        while (now.ending == null) {
            val next = now.turn
            now = if (next == null) now.copy(round = now.round + 1, fighters = now.fighters.map { it.copy(acted = 0) })
            else if (next.skips > 0) now.copy(fighters = now.fighters.map { if (it.id == next.id) it.copy(skips = it.skips - 1, acted = it.acted + 1, isLate = false) else it })
            else return now
        }
        return now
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
        // Who makes the most noise is who they see
        val target = listOf(band.find { it.isUp && it.loud >= round }?.id ?: standing.random(chance))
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
        private var edge: Element? = null

        /** What it is done with. None for a blow. */
        private val element: Element? = when (act) {
            is Act.Spell -> act.magic.element
            is Act.Fifth -> act.element
            is Act.Summon -> act.blast.element
            else -> null
        }

        private fun isWeak(id: Int, with: Element? = element) = with != null && id >= BAND && before.rival(id).weakness == with

        init {
            // Some energy comes back each turn
            change(who.id) { it.copy(acted = it.acted + 1, turns = it.turns + 1, isLate = false, waited = it.waited + 1, energy = (it.energy - cost + ENERGY_EACH).coerceAtMost(it.stats.energy)) }
        }

        private fun change(id: Int, how: (Fighter) -> Fighter) {
            fighters[id] = how(fighters[id])
        }

        fun getReady(isReady: Boolean) = change(who.id) { it.copy(isReady = isReady, waited = 0, finals = it.finals + if (isReady) 0 else 1) }

        /** What it was getting ready for is also gone. */
        fun calmDown() = change(who.id) { it.copy(fifth = 0, isReady = false, waited = 0) }

        /** A blow, which now and then is a critical one. */
        /** @param isLast whether the element leaves something: only once, when they are several */
        fun strike(id: Int, power: Float, chance: Random, criticals: Float, isLast: Boolean = true) {
            val with = who.edge(before.round)
            edge = with
            val isCritical = chance.nextFloat() < criticals + (if (with == Element.SACRED) EDGE_CRITICALS else 0f) + (if (who.keen >= before.round) KEEN else 0f) || fighters[who.id].isSharp
            if (fighters[who.id].isSharp) change(who.id) { it.copy(isSharp = false) }
            val fervor = if (who.fervent >= before.round) FERVENT else 1f
            val had = fighters[id].life
            hurt(id, power * fervor * (if (with != null) EDGE else 1f) * if (isCritical) CRITICAL else 1f, chance, isCritical, with)
            if (isLast) when (with) {
                Element.FIRE -> burn(id, power * EDGE_BURN, with)
                Element.WATER -> heal(who.id, ((had - fighters[id].life) * EDGE_DRINKS).roundToInt().coerceAtLeast(1))
                Element.EARTH -> guard(who.id, lasts = 0)
                Element.AIR -> delay(id)
                Element.SACRED, null -> Unit
            }
        }

        /** With what it plays. */
        fun perform(skill: Skill, target: Int?, power: Float, chance: Random, criticals: Float) {
            change(who.id) { it.copy(rests = it.rests + (skill to before.round + skill.rest - if (before.known.isMaster) 1 else 0)) }
            val standing = before.band.filter { it.isUp }.map { it.id }
            /** Those that are several stop when it falls. */
            fun hit(id: Int, share: Float, times: Int = 1, more: Float = 0f) = repeat(times) { if (fighters[id].isUp) strike(id, power * share, chance, criticals + more, isLast = it == times - 1) }
            fun hitAll(share: Float, times: Int = 1) = before.targets.forEach { hit(it, share, times) }
            when (skill) {
                Skill.RIFF -> hit(target!!, 2f)
                Skill.MUTE -> {
                    hit(target!!, 0.8f)
                    calm(target)
                }
                Skill.SOLO -> hit(target!!, 0.75f, times = 5)
                Skill.BOW -> hit(target!!, 1.5f, more = 0.5f)
                Skill.TREMOLO -> {
                    hit(target!!, 1.2f)
                    delay(target)
                }
                Skill.DANCE -> {
                    val had = before.targets.sumOf { fighters[it].life }
                    hitAll(1.5f)
                    heal(who.id, ((had - before.targets.sumOf { fighters[it].life }) * 0.5f).roundToInt().coerceAtLeast(1))
                }
                Skill.STRINGS -> hitAll(1f)
                Skill.LULLABY -> stun(target!!)
                Skill.ARPEGGIO -> standing.forEach { heal(it, (fighters[it].stats.life * 0.4f).roundToInt()) }
                Skill.SLAP -> {
                    hit(target!!, 1.5f)
                    expose(target)
                }
                Skill.LINE -> standing.forEach(::guard)
                Skill.DEPTHS -> {
                    hitAll(1.5f)
                    before.targets.forEach(::expose)
                }
                Skill.BELLOWS -> {
                    hit(target!!, 1.6f)
                    delay(target)
                }
                Skill.REDOVA -> standing.forEach { id ->
                    change(id) { it.copy(quick = before.round + 1) }
                    effects += Effect.Hastened(id)
                }
                Skill.STOMP -> hitAll(0.9f, times = 2)
                Skill.DIRGE -> {
                    hit(target!!, 1.6f)
                    calm(target, lasts = 1)
                }
                Skill.CHORALE -> standing.forEach { id ->
                    change(id) { it.copy(mending = before.round + LASTS, mends = (it.stats.life * 0.14f).roundToInt()) }
                    effects += Effect.Mending(id)
                }
                Skill.TOCCATA -> hitAll(2.3f)
                Skill.BREEZE -> hit(target!!, 0.95f, times = 2)
                Skill.HYPNOSIS -> confuse(target!!, chance)
                Skill.SONG -> standing.forEach {
                    heal(it, (fighters[it].stats.life * 0.25f).roundToInt())
                    energize(it, BREATH)
                }
                Skill.BLARE -> {
                    hit(target!!, 1.6f)
                    if (chance.nextFloat() < STUNS) stun(target)
                }
                Skill.CHARGE -> standing.forEach(::inspire)
                Skill.FANFARE -> {
                    hitAll(1.4f)
                    standing.forEach { id ->
                        change(id) { it.copy(keen = before.round + LASTS) }
                        effects += Effect.Sharpened(id)
                    }
                }
                Skill.DOUBLE_KICK -> hit(target!!, 0.65f, times = 3)
                Skill.ROLL -> standing.forEach { id ->
                    change(id) { it.copy(isSharp = true) }
                    effects += Effect.Sharpened(id)
                }
                Skill.BLAST_BEAT -> repeat(8) { blow -> fighters.filter { !it.isOurs && it.isUp }.let { if (it.isNotEmpty()) hit(it[blow % it.size].id, 0.5f) } }
                Skill.BUCKET -> {
                    hit(target!!, 1.5f)
                    before.targets.filter { it != target }.randomOrNull(chance)?.let { hit(it, 1f) }
                }
                Skill.RACKET -> {
                    change(who.id) { it.copy(loud = before.round + LASTS) }
                    effects += Effect.Loud(who.id)
                    guard(who.id)
                }
                Skill.CRASH -> {
                    hitAll(1.4f)
                    before.targets.forEach { if (chance.nextFloat() < STUNS) stun(it) }
                }
                Skill.MALLET -> hit(target!!, if (isInTrouble(fighters[target])) 2.3f else 1.5f)
                Skill.BELLS -> standing.filter { it != who.id }.forEach { id ->
                    change(id) { it.copy(rests = emptyMap()) }
                    effects += Effect.Ready(id)
                }
                Skill.BONE_DANCE -> repeat(6) { fighters.filter { !it.isOurs && it.isUp }.randomOrNull(chance)?.let { hit(it.id, 0.65f) } }
                Skill.GROWL -> {
                    hitAll(1f)
                    before.targets.forEach { calm(it, lasts = 0) }
                }
                Skill.CHOIR -> standing.forEach {
                    heal(it, (fighters[it].stats.life * 0.2f).roundToInt())
                    energize(it, BREATH)
                }
                // Each one with its own strength
                Skill.WALL_OF_DEATH -> standing.forEach { if (fighters[target!!].isUp) strike(target, fighters[it].stats.attack * timing.hits * 0.9f, chance, criticals, isLast = it == standing.last()) }
            }
        }

        private fun isInTrouble(one: Fighter) = one.life * 2 <= one.stats.life || one.burning >= before.round || one.calmed >= before.round || one.exposed >= before.round || one.isLate

        fun expose(id: Int) {
            if (!fighters[id].isUp) return
            change(id) { it.copy(exposed = before.round + LASTS) }
            effects += Effect.Exposed(id)
        }

        /** A boss doesn't lose its turn: it only hurts less. */
        fun stun(id: Int) {
            val one = fighters[id]
            if (!one.isUp) return
            if (before.rival(id).hasFifth) return calm(id, lasts = if (one.acted >= one.stats.turns) 1 else 0)
            change(id) { it.copy(skips = it.skips + 1) }
            effects += Effect.Stunned(id)
        }

        /** It hits another one of them. */
        fun confuse(id: Int, chance: Random) {
            val other = before.targets.filter { it != id }.randomOrNull(chance)
            if (before.rival(id).hasFifth || other == null) return calm(id, lasts = 1)
            effects += Effect.Confused(id)
            hurt(other, fighters[id].stats.attack * 2f, chance)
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
                Magic.FIRE_EDGE, Magic.WATER_EDGE, Magic.EARTH_EDGE, Magic.AIR_EDGE, Magic.SACRED_EDGE -> {
                    change(who.id) { it.copy(edged = before.round + LASTS) }
                    effects += Effect.Edged(who.id)
                }
            }
        }

        fun use(item: Item, target: Int?, power: Float, chance: Random) {
            val standing = before.band.filter { it.isUp }.map { it.id }
            when (item) {
                Item.TAMALE -> heal(target!!, (fighters[target].stats.life * TAMALE).roundToInt())
                Item.COFFEE -> standing.forEach { energize(it, fighters[it].stats.energy) }
                Item.MEZCAL -> raise(target!!, MEZCAL)
                Item.FIREWORK -> before.targets.forEach { hurt(it, power * FIREWORK, chance) }
                Item.PICK -> {
                    change(who.id) { it.copy(fifth = FULL) }
                    effects += Effect.Filled(who.id)
                }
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

        /** @param with what it is made of */
        fun hurt(id: Int, power: Float, chance: Random, isCritical: Boolean = false, with: Element? = element) {
            val target = fighters[id]
            // Both together are little more than one of them, or nothing would hurt
            val share = SHARES[(if (target.guarded >= before.round) 1 else 0) + if (who.calmed >= before.round && id != who.id) 1 else 0]
            val isWeak = isWeak(id, with)
            val amount = (power * (if (isWeak) WEAK else 1f) * (if (target.exposed >= before.round) EXPOSED else 1f) * (0.85f + 0.3f * chance.nextFloat()) * share).roundToInt().coerceAtLeast(1)
            lose(id, amount)
            effects += Effect.Hurt(id, amount, fighters[id].isDown, isCritical, isWeak = isWeak)
        }

        private fun lose(id: Int, amount: Int) = change(id) {
            val fills = if (it.isOurs) FILLS.takeIf { before.known.hasFifth } else if (before.rival(id).hasFifth) BOSS_FILLS else null
            val felt = if (fills == null) 0 else (amount * FULL / (it.stats.life * fills)).roundToInt()
            it.copy(life = (it.life - amount).coerceAtLeast(0), fifth = (it.fifth + felt).coerceAtMost(FULL))
        }

        fun burn(id: Int, amount: Float, with: Element? = element) {
            if (!fighters[id].isUp) return
            val burn = (amount * if (isWeak(id, with)) WEAK else 1f).roundToInt().coerceAtLeast(1)
            // A small fire doesn't put out a big one
            change(id) { it.copy(burning = before.round + LASTS, burn = if (it.burning >= before.round) maxOf(it.burn, burn) else burn) }
            effects += Effect.Burning(id)
        }

        fun inspire(id: Int) {
            change(id) { it.copy(fervent = before.round + LASTS) }
            effects += Effect.Fervent(id)
        }

        fun energize(id: Int, amount: Int) {
            val had = fighters[id].energy
            change(id) { it.copy(energy = (it.energy + amount).coerceAtMost(it.stats.energy)) }
            effects += Effect.Energized(id, fighters[id].energy - had)
        }

        fun parry(id: Int) {
            effects += Effect.Parried(id)
        }

        fun hitBack(id: Int, chance: Random) {
            counter = id
            edge = fighters[id].edge(before.round)
            hurt(who.id, fighters[id].stats.attack * COUNTER_POWER * if (edge != null) EDGE else 1f, chance, with = edge)
        }

        fun heal(id: Int, amount: Int) {
            val before = fighters[id].life
            if (!fighters[id].isUp) return
            change(id) { it.copy(life = (it.life + amount).coerceAtMost(it.stats.life)) }
            effects += Effect.Healed(id, fighters[id].life - before)
        }

        /** It has to wait for the next round, as it lost its turn. */
        fun raise(id: Int, share: Float = RAISED) {
            change(id) { it.copy(life = (it.stats.life * share).roundToInt().coerceAtLeast(1), acted = it.stats.turns, guarded = 0, edged = 0) }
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

        fun guard(id: Int, lasts: Int = LASTS) {
            change(id) { it.copy(guarded = maxOf(it.guarded, before.round + lasts)) }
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
            if (fighters[who.id].let { it.isUp && it.mending >= before.round }) heal(who.id, fighters[who.id].mends)
            val hasJoined = fighters.size > before.fighters.size
            val after = before.copy(fighters = fighters.toList(), rivals = before.rivals + listOfNotNull(before.watcher.takeIf { hasJoined }), watcher = before.watcher.takeIf { !hasJoined && !isGone }, gone = if (isGone) before.watcher else before.gone).watched(chance)
            return Played(who.id, act, effects, after.settled(), timing, counter, power, edge)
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

        /** What an element adds to a blow, and what each one leaves. */
        private const val EDGE = 1.3f
        private const val EDGE_CRITICALS = 0.3f
        private const val EDGE_BURN = 0.25f
        private const val EDGE_DRINKS = 0.35f

        /** How much more what is exposed is hurt, how many more are critical, how often some skills take a turn away, and what a fan does next to the band. */
        private const val EXPOSED = 1.25f
        private const val KEEN = 0.25f
        private const val STUNS = 0.4f
        private const val FAN = 0.9f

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

        /** What part of the life of one each thing gives back, and how strong the firework is for each rival. */
        private const val TAMALE = 0.6f
        private const val MEZCAL = 0.7f
        private const val FIREWORK = 2.5f

        /** @param elements of each one of the band @param canMeddle whether somebody can come to look, and end on the side of a boss @param bag what the band carries @param worn how each one comes from the fight before @param hurt what part of their life the rivals have already lost */
        fun begin(rivals: List<Rival>, strength: Strength = Strength(), elements: Map<Post, Element> = Post.entries.associateWith { it.element }, summons: List<Boss> = emptyList(), canMeddle: Boolean = false, bag: Map<Item, Int> = emptyMap(), worn: Map<Post, Worn> = emptyMap(), known: Known = Known(), fan: Fan? = null, hurt: Float = 0f): Battle =
            Battle(Post.entries.map { post ->
                val stats = strength.of(post)
                val left = worn[post] ?: Worn(Worn.WHOLE, Worn.WHOLE)
                Fighter(post.ordinal, stats, elements[post] ?: post.element, life = (stats.life * left.life / Worn.WHOLE).coerceAtLeast(1), energy = stats.energy * left.energy / Worn.WHOLE)
            } + rivals.mapIndexed { index, rival -> Fighter(BAND + index, rival.stats, life = (rival.stats.life * (1f - hurt)).roundToInt().coerceAtLeast(1)) }, rivals, cheer = strength.cheer, summons = summons, canMeddle = canMeddle, bag = bag, known = known, fan = fan)
    }
}
