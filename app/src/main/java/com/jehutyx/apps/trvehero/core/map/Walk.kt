package com.jehutyx.apps.trvehero.core.map

import com.jehutyx.apps.trvehero.core.battle.Foe
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.story.Encounter
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Somebody that is in the map.
 *
 * @property figure one of the [Cast]
 * @property foe who it is if it wants to fight. Null for those that only walk
 * @property line which of the things that can be said is theirs
 * @property slot which of those of its quarter that can like the band it is. Null for all the others
 */
class Person(val figure: Int, val foe: Foe?, val quarter: Venue, val home: Spot, val line: Int, val slot: Int? = null) {
    /** What it does for the band, whose shirt it wears. Null if it doesn't know it yet. */
    var help: Help? = null
        internal set

    /** Whether it has already done it. */
    var hasHelped = false
        internal set

    /** Whether it has something for the band. */
    val isGenerous: Boolean get() = help != null && help != Help.GREET && !hasHelped
    var spot = home
        internal set
    var looksRight = false
        internal set
    var isMoving = false
        internal set

    /** Whether it runs to who leads the band. */
    var isChasing = false
        internal set

    /** How long until it comes back, once it was beaten. */
    internal var awayMs = 0f
    internal var goal: Spot? = null

    /** Around what is between it and who it runs to. */
    internal var detour: List<Spot> = emptyList()
    internal var restMs = 0f

    /** For how long somebody who likes the band doesn't let it go, and for how long it runs away. */
    internal var heldMs = 0f
    internal var scaredMs = 0f
    val isHeld: Boolean get() = heldMs > 0f || scaredMs > 0f
    val isHere: Boolean get() = awayMs <= 0f
    val isAnimal: Boolean get() = figure in Cast.PEOPLE until Cast.HERO
}

/** A boss that was not beaten, and waits for the band. */
data class Waiting(val encounter: Encounter, val spot: Spot)

/**
 * Who leads the band, walking through the [World] with all the others. All of it changes in [pass].
 *
 * @param start where it was. In front of the first place if it can't be there
 * @param open how many places are open
 * @param hasFoes whether somebody wants to fight: not in a career without battles
 */
class Walk(start: Spot?, open: Int, hasFoes: Boolean, private val chance: Random) {
    var open = open
        private set
    var spot: Spot = World.doorOf(Venue.entries.first())
        private set
    var looksRight = true
        private set
    var isMoving = false
        private set

    /** Whether somebody already knows how to walk. */
    var hasWalked = false
        private set

    /** For a while after a fight nobody begins another one. */
    var calmMs = CALM_MS
        private set
    val people: List<Person>
    private var way: List<Spot> = emptyList()
    private var pushX = 0f
    private var pushY = 0f

    init {
        if (start != null && World.isFree(start, open) && World.quarterOf(start).ordinal < open) spot = start
        people = Venue.entries.flatMap { venue ->
            val door = World.doorOf(venue)
            val reached = World.tilesOf(venue).filter { (column, row) -> World.isFree(column, row, Venue.entries.size) }.map { (column, row) -> World.middleOf(column, row) }.filter { World.isFree(it, Venue.entries.size) }
            val far = reached.filter { it.farFrom(door) > SAFE && World.stands.getValue(venue).farFrom(it) > SAFE }
            val foes = if (hasFoes) Foe.entries.shuffled(chance).take(FOES).map { foe -> Person(foe.figure, foe, venue, far.random(chance), 0) } else emptyList()
            val others = Calm.shuffled(chance).take(OTHERS).map { Person(it, null, venue, reached.random(chance), chance.nextInt(1_000)) }
            val fans = Fans.figures.shuffled(chance).take(Fans.MOST).mapIndexed { index, figure -> Person(figure, null, venue, reached.random(chance), chance.nextInt(1_000), Fans.slot(venue, index)) }
            foes + others + fans
        }
    }

    /** The bosses that wait for the band. */
    var waiting: List<Waiting> = emptyList()

    /** The one of them that is near. */
    val boss: Waiting? get() = waiting.filter { it.encounter.venue.ordinal < open }.minByOrNull { it.spot.farFrom(spot) }?.takeIf { it.spot.farFrom(spot) < NEAR_BOSS }

    /** Who has just helped the band. The one who reads it takes it. */
    private val thanks = ArrayDeque<Person>()

    fun takeThanks(): Person? = thanks.removeFirstOrNull()

    /** @param all what each one brings @param helped those who already did it */
    fun like(all: Map<Int, Help>, helped: Set<Int>) {
        for (one in people) one.slot?.let {
            // What was done here may not be kept yet
            one.hasHelped = it in helped || one.hasHelped && one.help == all[it]
            one.help = all[it]
        }
    }

    /** After a concert all of them have something again. */
    fun renew() = people.forEach { it.hasHelped = false }

    /** Those who are near and fight for the band, each one in its own way. They have done it once they are asked. */
    fun backers(): List<Help> = listOf(Help.AMBUSH, Help.JOIN).filter { help ->
        people.filter { it.help == help && it.isGenerous && it.spot.farFrom(spot) < BACKS }.minByOrNull { it.spot.farFrom(spot) }?.also(::thank) != null
    }

    private fun thank(one: Person) {
        one.hasHelped = true
        thanks += one
    }

    /** What they do without being asked. */
    private fun help() {
        people.find { (it.help == Help.GIFT || it.help == Help.LESSON) && it.isGenerous && it.spot.farFrom(spot) < NEAR }?.let(::thank)
        val foe = people.find { it.isChasing } ?: return
        val friend = people.filter { (it.help == Help.DISTRACT || it.help == Help.SCARE) && it.isGenerous && it.spot.farFrom(foe.spot) < STOPS }.minByOrNull { it.spot.farFrom(foe.spot) } ?: return
        foe.isChasing = false
        if (friend.help == Help.SCARE) foe.scaredMs = SCARED_MS else {
            foe.heldMs = HELD_MS
            friend.heldMs = HELD_MS
            friend.looksRight = foe.spot.x > friend.spot.x
            foe.looksRight = !friend.looksRight
        }
        thank(friend)
    }

    /** Where the concerts are. */
    var stops: Map<Gig, Spot> = emptyMap()

    /** The concert whose stage is near. */
    val stop: Gig? get() = stops.filterKeys { it.venue.ordinal < open }.minByOrNull { it.value.farFrom(spot) }?.takeIf { it.value.farFrom(spot) < NEAR_STOP }?.key

    /** Nobody fights in front of a place, where the band eats or where it plays. */
    private val isSafe: Boolean get() = calmMs > 0f || World.doorOf(World.quarterOf(spot)).farFrom(spot) < SAFE || World.stands.values.any { it.farFrom(spot) < SAFE } || isAtStore || stop != null || boss != null

    /** The place whose door is near. */
    val door: Venue? get() = Venue.entries.find { it.ordinal < open && World.doorOf(it).farFrom(spot) < NEAR_DOOR }

    /** Whether who sells quesadillas is near. */
    val isAtStand: Boolean get() = World.stands.values.any { it.farFrom(spot) < NEAR_STAND }

    /** Whether a store is near. */
    val isAtStore: Boolean get() = World.stores.any { (venue, store) -> venue.ordinal < open && store.farFrom(spot) < NEAR_STAND }

    /** The place behind a closed gate that is near. */
    val closed: Venue? get() = World.things.find { it.thing == Thing.GATE && it.leadsTo!!.ordinal >= open && Spot(it.middle, it.floor - World.TILE * if (it.look == 1) 1.5f else 0.5f).farFrom(spot) < NEAR_GATE }?.leadsTo

    /** The one that says something: the nearest one of those that don't want to fight. */
    val speaker: Person? get() = people.filter { it.foe == null && it.spot.farFrom(spot) < NEAR }.minByOrNull { it.spot.farFrom(spot) }

    fun openUpTo(count: Int) {
        open = count
    }

    /** To where it is pushed, from -1 to 1. Both 0 to stop. */
    fun push(x: Float, y: Float) {
        pushX = x
        pushY = y
        if (x != 0f || y != 0f) way = emptyList()
    }

    fun goTo(where: Spot) {
        way = World.way(spot, where, open)
    }

    fun stop() {
        push(0f, 0f)
        way = emptyList()
        isMoving = false
    }

    /** At once, for who can't see the way, and for who lost. */
    fun jumpTo(venue: Venue) = jumpTo(World.doorOf(venue))

    fun jumpTo(where: Spot) {
        stop()
        spot = where
    }

    /** After a fight, or once who came was given something. Who was beaten is not seen for a while, and who lost wakes up in front of the nearest place. */
    fun finish(foe: Person?, isWon: Boolean) {
        calmMs = CALM_MS
        people.forEach { it.isChasing = false }
        if (isWon) foe?.run {
            awayMs = AWAY_MS
            spot = home
            goal = null
        } else jumpTo(World.quarterOf(spot))
    }

    /** Without fighting. */
    fun flee() {
        stop()
        calmMs = CALM_MS * 1.5f
        people.forEach { it.isChasing = false }
    }

    /** Returns who reached the band and wants to fight, or null. */
    fun pass(ms: Float): Person? {
        calmMs = (calmMs - ms).coerceAtLeast(0f)
        walk(ms)
        for (one in people) move(one, ms)
        help()
        return if (isSafe) null else people.find { it.foe != null && it.isHere && !it.isHeld && it.spot.farFrom(spot) < TOUCH }
    }

    private fun walk(ms: Float) {
        val length = hypot(pushX, pushY)
        var left = SPEED * ms / 1000f
        val before = spot
        if (length > 0f) {
            val share = length.coerceAtMost(1f) / length
            spot = slide(spot, pushX * share * left, pushY * share * left, open)
        } else while (way.isNotEmpty() && left > 0f) {
            val next = way.first()
            val far = next.farFrom(spot)
            spot = if (far <= left) next.also { way = way.drop(1) } else Spot(spot.x + (next.x - spot.x) * left / far, spot.y + (next.y - spot.y) * left / far)
            left -= far
        }
        isMoving = spot != before
        if (isMoving) hasWalked = true
        if (spot.x != before.x) looksRight = spot.x > before.x
    }

    private fun move(one: Person, ms: Float) {
        if (!one.isHere) {
            // Not before the eyes of who beat it
            if (one.awayMs - ms > 0f || one.home.farFrom(spot) > LOSES) one.awayMs -= ms
            return
        }
        if (one.heldMs > 0f) {
            one.heldMs -= ms
            one.isMoving = false
            one.isChasing = false
            return
        }
        if (one.scaredMs > 0f) {
            one.scaredMs -= ms
            one.isChasing = false
            val way = one.spot.farFrom(spot).coerceAtLeast(1f)
            val before = one.spot
            one.spot = slide(one.spot, (one.spot.x - spot.x) / way * SPEED * ms / 1000f, (one.spot.y - spot.y) / way * SPEED * ms / 1000f, one.quarter)
            one.isMoving = true
            if (one.spot.x != before.x) one.looksRight = one.spot.x > before.x
            if (one.scaredMs <= 0f) {
                one.awayMs = AWAY_MS
                one.spot = one.home
                one.goal = null
            }
            return
        }
        val far = one.spot.farFrom(spot)
        one.isChasing = one.foe != null && !isSafe && World.quarterOf(spot) == one.quarter && far < if (one.isChasing) LOSES else SEES
        // Who is spoken to stays
        if (one.foe == null && far < NEAR) {
            one.isMoving = false
            if (far > 1f) one.looksRight = spot.x > one.spot.x
            return
        }
        if (!one.isChasing && one.goal == null) {
            one.isMoving = false
            one.restMs -= ms
            if (one.restMs <= 0f) one.goal = Spot(one.home.x + chance.nextInt(-ROAMS, ROAMS + 1), one.home.y + chance.nextInt(-ROAMS, ROAMS + 1))
            return
        }
        if (!one.isChasing) one.detour = emptyList()
        val goal = if (one.isChasing) one.detour.firstOrNull() ?: spot else one.goal!!
        val left = (if (one.isChasing) CHASE else STROLL) * ms / 1000f
        val way = goal.farFrom(one.spot)
        val before = one.spot
        if (way > left) one.spot = slide(one.spot, (goal.x - one.spot.x) / way * left, (goal.y - one.spot.y) / way * left, one.quarter)
        one.isMoving = one.spot != before
        if (one.spot.x != before.x) one.looksRight = one.spot.x > before.x
        if (one.isChasing) {
            if (way <= left) one.detour = one.detour.drop(1)
            // A stall or a tree in between: a few steps around it, and straight again
            else if (one.spot.farFrom(before) < left * 0.4f) one.detour = World.way(one.spot, spot, Venue.entries.size).take(DETOUR)
        }
        // There, or it can't go on
        if (!one.isChasing && (way <= left || one.spot.farFrom(before) < left * 0.4f)) {
            one.goal = null
            one.restMs = chance.nextInt(800, 4_000).toFloat()
        }
    }

    /** What stops it at one side doesn't stop it at the other. */
    private fun slide(from: Spot, x: Float, y: Float, open: Int): Spot {
        val side = Spot(from.x + x, from.y).takeIf { World.isFree(it, open) } ?: from
        return Spot(side.x, from.y + y).takeIf { World.isFree(it, open) } ?: side
    }

    /** Nobody leaves their quarter. */
    private fun slide(from: Spot, x: Float, y: Float, quarter: Venue): Spot = slide(from, x, y, Venue.entries.size).takeIf { World.quarterOf(it) == quarter } ?: from

    companion object {
        /** Who doesn't want to fight: those who work, the ones of the towns and the animals. */
        private val Calm = listOf(10, 11, 12, 13, 14, 18, 19, 21, 22, 23, 24, 25, 27, 28, 29) + (Cast.PEOPLE until Cast.HERO).filter { it != Foe.DOG.figure && it != Foe.CAT.figure } + listOf(0, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19).map { Cast.FOLK + it }
        private const val FOES = 3
        private const val OTHERS = 3

        /** In dots for each second. Who leads the band is always faster. */
        private const val SPEED = 78f
        private const val CHASE = 46f
        private const val STROLL = 20f
        private const val ROAMS = 56
        private const val DETOUR = 5

        /** In dots: from where they see who leads the band, and from where not any more. */
        private const val SEES = 52f
        private const val LOSES = 96f
        private const val TOUCH = 15f
        private const val NEAR = 30f
        private const val NEAR_DOOR = 24f
        private const val NEAR_STAND = 26f
        private const val NEAR_STOP = 24f
        private const val NEAR_GATE = 44f
        private const val NEAR_BOSS = 40f

        /** How near somebody has to be to the band to fight for it, and to who runs to it to stop them. */
        private const val BACKS = 150f
        private const val STOPS = 80f
        private const val HELD_MS = 7_000f
        private const val SCARED_MS = 1_800f

        /** How far from there nobody fights. */
        private const val SAFE = 56f
        private const val CALM_MS = 3_000f
        private const val AWAY_MS = 40_000f
    }
}
