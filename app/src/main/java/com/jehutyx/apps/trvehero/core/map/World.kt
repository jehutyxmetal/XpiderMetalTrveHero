package com.jehutyx.apps.trvehero.core.map

import com.jehutyx.apps.trvehero.core.career.Venue
import kotlin.random.Random

/** What stands in the map, and nobody can walk through. @property wide and [deep] how many tiles of the ground it takes */
enum class Thing(val wide: Int, val deep: Int) { TREE(1, 1), AGAVE(1, 1), CACTUS(1, 1), ROCK(1, 1), LAMP(1, 1), HOUSE(4, 2), STORE(3, 1), QUESADILLAS(3, 1), VENUE(7, 3), GATE(3, 1) }

/** @property column and [row] the tile of its corner @property look tells two of the same kind apart @property leadsTo only for a gate */
data class Placed(val thing: Thing, val column: Int, val row: Int, val look: Int = 0, val leadsTo: Venue? = null) {
    /** Where it touches the ground, in dots: who is under it is before it. */
    val floor: Float get() = (row + thing.deep) * World.TILE.toFloat()
    val middle: Float get() = (column + thing.wide / 2f) * World.TILE
}

/** A point of the map, in dots from its corner. */
data class Spot(val x: Float, val y: Float) {
    fun farFrom(other: Spot): Float = kotlin.math.hypot(x - other.x, y - other.y)

    /** To keep it. */
    val text: String get() = "${x.toInt()}:${y.toInt()}"

    companion object {
        fun of(text: String): Spot? = text.split(':').mapNotNull(String::toFloatOrNull).takeIf { it.size == 2 }?.let { (x, y) -> Spot(x, y) }
    }
}

/**
 * The town where the band plays. Each place has its own quarter, and there is a single way through all of them, in the order of the
 * tour: from the garage, below at the left, going up as a snake to the festival. Between two quarters there is a gate, closed until
 * the band has the stars for the next place. It is always the same town.
 */
object World {
    /** How many dots each tile has from side to side. */
    const val TILE = 16
    private const val WIDE = 22
    private const val TALL = 20
    const val COLUMNS = WIDE * 2
    const val ROWS = TALL * 3
    const val WIDTH = COLUMNS * TILE
    const val HEIGHT = ROWS * TILE

    /** In each quarter: the road in front of the place, and the one that goes up to the next quarter. */
    private val STREET = 12..14
    private val AVENUE = 17..19
    private const val FRONT = 11

    /** The corner of each quarter, in tiles. */
    private val quarters = mapOf(
        Venue.GARAGE to (0 to 2), Venue.BAR to (1 to 2), Venue.CLUB to (1 to 1), Venue.THEATER to (0 to 1), Venue.ARENA to (0 to 0), Venue.FESTIVAL to (1 to 0)
    ).mapValues { (_, at) -> at.first * WIDE to at.second * TALL }

    /** Whether a tile is of a road. */
    private val roads = BooleanArray(COLUMNS * ROWS)
    val things: List<Placed>

    /** In front of who sells quesadillas in each quarter: there the band recovers. */
    val stands: Map<Venue, Spot>

    /** In front of the store of each quarter. */
    val stores: Map<Venue, Spot>

    /** What nobody can walk through, whatever is open. */
    private val solid = BooleanArray(COLUMNS * ROWS)
    private val gates = HashMap<Int, Venue>()

    init {
        val placed = ArrayList<Placed>()
        fun at(column: Int, row: Int) = row * COLUMNS + column
        fun fill(columns: IntRange, rows: IntRange) { for (row in rows) for (column in columns) roads[at(column, row)] = true }
        for ((venue, corner) in quarters) {
            val (left, top) = corner
            fill(left + 2..left + WIDE - 3, top + STREET.first..top + STREET.last)
            fill(left + FRONT - 1..left + FRONT, top + 8..top + STREET.first)
            placed += Placed(Thing.VENUE, left + 7, top + 5, venue.ordinal)
        }
        for ((from, to) in Venue.entries.zipWithNext()) {
            val (left, top) = quarters.getValue(from)
            val (nextLeft, nextTop) = quarters.getValue(to)
            if (top == nextTop) {
                val border = maxOf(left, nextLeft)
                fill(border - 3..border + 2, top + STREET.first..top + STREET.last)
                for (row in STREET) gates[at(if (nextLeft > left) border else border - 1, top + row)] = to
                placed += Placed(Thing.GATE, border - 1 - if (nextLeft > left) 0 else 1, top + STREET.last, 1, to)
            } else {
                fill(left + AVENUE.first..left + AVENUE.last, nextTop + STREET.first..top + STREET.last)
                for (column in AVENUE) gates[at(left + column, top - 1)] = to
                placed += Placed(Thing.GATE, left + AVENUE.first, top - 1, 0, to)
            }
        }
        for (one in placed) if (one.thing != Thing.GATE) take(one)
        // Always the same one
        val chance = Random(1970)
        fun isFree(one: Placed, room: Int) = (one.row - room until one.row + one.thing.deep + room).all { row -> (one.column - room until one.column + one.thing.wide + room).all { column -> column in 0 until COLUMNS && row in 0 until ROWS && !roads[at(column, row)] && !solid[at(column, row)] } }
        fun put(one: Placed, room: Int = 0): Boolean = isFree(one, room).also { if (it) { placed += one; take(one) } }
        for ((venue, corner) in quarters) {
            val (left, top) = corner
            // Around each quarter, but where the roads go out
            for (row in 0 until TALL) for (column in 0 until WIDE) if (row == 0 || column == 0 || row == TALL - 1 || column == WIDE - 1)
                put(Placed(if (chance.nextFloat() < 0.75f) Thing.TREE else Thing.CACTUS, left + column, top + row, chance.nextInt(3)))
            for (side in listOf(FRONT - 3, FRONT + 2)) put(Placed(Thing.LAMP, left + side, top + 11, venue.ordinal))
            fun scatter(thing: Thing, count: Int, room: Int) {
                var left2 = count
                repeat(120) { if (left2 > 0 && put(Placed(thing, left + chance.nextInt(1, WIDE - thing.wide), top + chance.nextInt(2, TALL - thing.deep), chance.nextInt(4)), room)) left2-- }
            }
            scatter(Thing.HOUSE, 4, 1)
            scatter(Thing.QUESADILLAS, 1, 1)
            scatter(Thing.STORE, 1, 1)
            scatter(Thing.TREE, 7, 0)
            scatter(Thing.AGAVE, 9, 0)
            scatter(Thing.CACTUS, 4, 0)
            scatter(Thing.ROCK, 5, 0)
        }
        things = placed
        fun frontOf(thing: Thing) = placed.filter { it.thing == thing }.associate { quarterOf(Spot(it.middle, it.floor)) to Spot(it.middle, it.floor + TILE / 2) }
        stands = frontOf(Thing.QUESADILLAS)
        stores = frontOf(Thing.STORE)
    }

    private fun take(one: Placed) {
        for (row in one.row until one.row + one.thing.deep) for (column in one.column until one.column + one.thing.wide) solid[row * COLUMNS + column] = true
    }

    fun isRoad(column: Int, row: Int): Boolean = column in 0 until COLUMNS && row in 0 until ROWS && roads[row * COLUMNS + column]

    /** @param open how many places are open: the gates of the others are closed */
    fun isFree(column: Int, row: Int, open: Int): Boolean {
        if (column !in 0 until COLUMNS || row !in 0 until ROWS) return false
        val at = row * COLUMNS + column
        return !solid[at] && gates[at].let { it == null || it.ordinal < open }
    }

    /** Whether somebody fits with the feet there. */
    fun isFree(spot: Spot, open: Int): Boolean = listOf(-FEET, FEET).all { x -> listOf(-FEET, 0f).all { y -> isFree(tileOf(spot.x + x), tileOf(spot.y + y), open) } }

    fun tileOf(dots: Float): Int = Math.floorDiv(dots.toInt(), TILE)

    fun middleOf(column: Int, row: Int) = Spot((column + 0.5f) * TILE, (row + 0.5f) * TILE)

    fun quarterOf(spot: Spot): Venue = quarters.entries.minBy { (_, corner) -> spot.farFrom(middleOf(corner.first + WIDE / 2, corner.second + TALL / 2)) }.key

    /** In front of the door of a place. */
    fun doorOf(venue: Venue): Spot = quarters.getValue(venue).let { (left, top) -> Spot((left + FRONT - 0.5f) * TILE, (top + 8.9f) * TILE) }

    /** The tiles of a quarter, in dots: from the left, the top, the right and the bottom. */
    fun tilesOf(venue: Venue): List<Pair<Int, Int>> = quarters.getValue(venue).let { (left, top) -> (top until top + TALL).flatMap { row -> (left until left + WIDE).map { it to row } } }

    /** The way to where somebody wants to go, or to the nearest point that can be reached. Empty if they are already there. */
    fun way(from: Spot, to: Spot, open: Int): List<Spot> {
        val start = tileOf(from.y) * COLUMNS + tileOf(from.x)
        val came = IntArray(COLUMNS * ROWS) { -1 }
        came[start] = start
        val queue = ArrayDeque(listOf(start))
        fun far(tile: Int) = middleOf(tile % COLUMNS, tile / COLUMNS).farFrom(to)
        var best = start
        while (queue.isNotEmpty()) {
            val tile = queue.removeFirst()
            if (far(tile) < far(best)) best = tile
            val column = tile % COLUMNS
            val row = tile / COLUMNS
            for ((x, y) in STEPS) {
                val next = (row + y) * COLUMNS + column + x
                // No corner is cut
                if (isFree(column + x, row + y, open) && isFree(column + x, row, open) && isFree(column, row + y, open) && came[next] < 0) {
                    came[next] = tile
                    queue += next
                }
            }
        }
        return generateSequence(best) { came[it] }.takeWhile { it != start }.map { middleOf(it % COLUMNS, it / COLUMNS) }.toList().reversed()
    }

    /** How far from its middle a body touches, in dots. */
    private const val FEET = 5f
    private val STEPS = listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0, 1 to -1, 1 to 1, -1 to 1, -1 to -1)
}
