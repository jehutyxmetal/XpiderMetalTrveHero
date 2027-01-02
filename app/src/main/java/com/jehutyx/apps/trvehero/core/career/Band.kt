package com.jehutyx.apps.trvehero.core.career

import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.battle.Worn
import com.jehutyx.apps.trvehero.core.map.Spot
import com.jehutyx.apps.trvehero.core.map.Stops
import kotlin.random.Random
import com.jehutyx.apps.trvehero.core.battle.Deal
import com.jehutyx.apps.trvehero.core.battle.Good

/** The color of the band, over its black and white. */
enum class BandColor(val argb: Long) {
    RED(0xFFD71921), WHITE(0xFFF2F2F2), YELLOW(0xFFF5C400), GREEN(0xFF3FB950), BLUE(0xFF3D8BFF)
}

enum class GearKind { GUITAR, DRUMS, BACKDROP }

/**
 * What is sold. It changes what is seen on the stage, and brings more fans, but not the points: a record is worth the
 * same for everybody.
 *
 * @property bonus how many more fans come, in hundredths
 */
enum class Gear(val kind: GearKind, val price: Int, val bonus: Int) {
    ARROW(GearKind.GUITAR, 0, 0),
    CLASSIC(GearKind.GUITAR, 120, 5),
    SPIKES(GearKind.GUITAR, 350, 12),
    TWO_NECKS(GearKind.GUITAR, 900, 25),

    ONE_KICK(GearKind.DRUMS, 0, 0),
    TWO_KICKS(GearKind.DRUMS, 200, 10),
    GONG(GearKind.DRUMS, 800, 25),

    BARS(GearKind.BACKDROP, 0, 0),
    RAYS(GearKind.BACKDROP, 160, 8),
    WEB(GearKind.BACKDROP, 450, 15),
    RINGS(GearKind.BACKDROP, 1_000, 30);

    companion object {
        /** What every band has when it begins. */
        val first: Set<Gear> = entries.filter { it.price == 0 }.toSet()
    }
}

/** A drawing of dots, the same at both sides as the ones of metal bands usually are. */
data class Logo(private val dots: String) {
    fun isOn(column: Int, row: Int): Boolean = dots.getOrNull(row * SIDE + column) == '1'

    /** Changes a dot and the one at the other side. */
    fun toggle(column: Int, row: Int): Logo {
        val new = if (isOn(column, row)) '0' else '1'
        return Logo(String(CharArray(SIDE * SIDE) {
            val at = it % SIDE
            if (it / SIDE == row && (at == column || at == SIDE - 1 - column)) new else dots.getOrElse(it) { '0' }
        }))
    }

    val text: String get() = dots

    companion object {
        const val SIDE = 11

        /** Some to begin with. Only the left half and the middle are written. */
        val samples: List<Logo> = listOf(
            // A spider
            "...... #..#.. .#..#. ..#.## ...### ####.# ...### ..#### .#..## #..#.. ......",
            // A skull
            "..#### .##### ###### ##..## #...## ##..#. ####.# .##### ..#.#. ..#.#. ......",
            // A star
            ".....# ....## ....#. ####.# .#.... ..#... ..#..# .#..## .#.#.. ###... ......",
            // A crown of nails
            "#....# #....# ##..## ##..## ###.## ###### .##### ..#### ...### ....## .....#"
        ).map(::mirrored)

        private fun mirrored(half: String) = Logo(half.split(' ').joinToString("") { row ->
            (row + row.dropLast(1).reversed()).replace('#', '1').replace('.', '0')
        })
    }
}

data class Band(
    val name: String,
    val logo: Logo,
    val color: BandColor,
    val money: Long = 0L,
    val fans: Long = 0L,
    val owned: Set<Gear> = Gear.first,
    /** One of each kind. */
    val used: Map<GearKind, Gear> = Gear.first.associateBy { it.kind },
    /** The file of the picture that is seen instead of the [logo]. Empty if there is none. */
    val image: String = "",
    /** Who made it, if it came from the internet. */
    val imageCredit: String = "",
    /** Whether the player chooses the songs of the concerts, and not the chance. */
    val picksSongs: Boolean = false,
    /** From then on the songs of the concerts can't be changed. */
    val hasStarted: Boolean = true,
    val lineup: Lineup = Lineup(),
    /** Whether the stage has the band of the beginning in full color, with what it bought, and not the [lineup] in 8 bits. */
    val isClassic: Boolean = true,
    /** Of the songs by chance. */
    val songLength: SongLength = SongLength.ANY,
    /** Each one raises somebody who fell in a battle. */
    val beers: Int = FIRST_BEERS,
    /** Those who fell and were not raised yet. */
    val fallen: Set<Post> = emptySet(),
    /** What each post has learned in them. */
    val experience: Map<Post, Int> = emptyMap(),
    /** What was won in them, for the next ones. */
    val items: Map<Item, Int> = emptyMap(),
    /** Where its leader is in the map, as Walk writes it. Empty before going out for the first time. */
    val spot: String = "",
    /** What the fights of the streets left of each one, until they eat something. */
    val worn: Map<Post, Worn> = emptyMap(),
    /** Where its concerts are in the map. Those that are not here are where they begin. */
    val stops: Map<Gig, Spot> = emptyMap(),
    /** Those of the map who already helped it since the last concert. */
    val helped: Set<Int> = emptySet(),
    /** What it bought for those who look for trouble. */
    val goods: Map<Good, Int> = emptyMap(),
    /** Each career has its own band. 0 until it is kept. */
    val id: Int = 0
) {
    val bonus: Int get() = used.values.sumOf { it.bonus } + if (isClassic) 0 else lineup.bonusWithout(absent)

    /** Those who are not in the concerts. There is always somebody on the stage. */
    val absent: Set<Post> get() = if (isClassic && fallen.containsAll(Post.entries - Post.WINDS)) fallen - Post.SINGER else fallen

    fun canBuy(gear: Gear): Boolean = gear !in owned && money >= gear.price

    /** It is used at once. The same band if it can't be bought. */
    fun buy(gear: Gear): Band = if (!canBuy(gear)) this else copy(money = money - gear.price, owned = owned + gear).use(gear)

    fun use(gear: Gear): Band = if (gear in owned) copy(used = used + (gear.kind to gear)) else this

    val canBuyBeer: Boolean get() = money >= BEER && beers < MOST_BEERS

    /** The same band if it can't be bought. */
    fun buyBeer(): Band = if (!canBuyBeer) this else copy(money = money - BEER, beers = beers + 1)

    fun canBuy(good: Good): Boolean = money >= good.price && (goods[good] ?: 0) < Good.MOST

    /** The same band if it can't be bought. */
    fun buy(good: Good): Band = if (!canBuy(good)) this else copy(money = money - good.price, goods = goods + (good to (goods[good] ?: 0) + 1))

    fun canGive(deal: Deal): Boolean = when (deal) {
        is Deal.Pesos -> money >= deal.amount
        is Deal.Gift -> (goods[deal.good] ?: 0) > 0
        Deal.Client -> fans > 0
    }

    /** For somebody to leave it alone. The same band if it can't. */
    fun give(deal: Deal): Band = if (!canGive(deal)) this else when (deal) {
        is Deal.Pesos -> copy(money = money - deal.amount)
        is Deal.Gift -> copy(goods = (goods + (deal.good to goods.getValue(deal.good) - 1)).filterValues { it > 0 })
        Deal.Client -> this
    }

    /** Somebody who fell drinks one, and can play again. The same band if there is none left. */
    fun raise(post: Post): Band = if (beers == 0 || post !in fallen) this else copy(beers = beers - 1, fallen = fallen - post)

    /** After a concert, which goes somewhere else. The band rests, and has all its life again. */
    fun rested(gig: Gig, chance: Random): Band = copy(worn = emptyMap(), helped = emptySet(), stops = Stops.moved(Stops.of(stops, id), gig, chance))

    /** Somebody of the map helped it, and maybe gave it something. */
    fun helpedBy(slots: Collection<Int>, gift: Spoils? = null): Band = (if (gift == null) this else after(gift)).copy(helped = helped + slots)

    /** After a battle. If all of them fell, who leads gets up alone: a concert can always be played, and it pays for the rest. */
    fun after(spoils: Spoils): Band {
        val down = fallen + spoils.fallen
        val kept = Item.entries.associateWith { ((items[it] ?: 0) - (spoils.used[it] ?: 0) + if (spoils.item == it) 1 else 0).coerceIn(0, Item.MOST) }.filterValues { it > 0 }
        return copy(
            money = money + spoils.money, items = kept, worn = (spoils.worn ?: worn) - levelsUp(spoils).keys,
            beers = (beers + spoils.beers).coerceAtMost(MOST_BEERS), fallen = if (down.size == Post.entries.size) down - lineup.leader else down,
            experience = learned(spoils)
        )
    }

    private fun learned(spoils: Spoils) = Post.entries.associateWith { ((experience[it] ?: 0) + (spoils.experience[it] ?: 0)).coerceAtMost(Level.from(Level.LAST)) }

    /** Who is in a higher level after a battle, and in which one. They also feel as new. */
    fun levelsUp(spoils: Spoils): Map<Post, Int> = learned(spoils).mapValues { Level.of(it.value) }.filter { (post, level) -> level > Level.of(experience[post] ?: 0) }

    companion object {
        const val LONGEST_NAME = 24

        /** What a beer costs, how many can be carried, and how many there are when the band begins. */
        const val BEER = 30
        const val MOST_BEERS = 9
        const val FIRST_BEERS = 2
    }
}

/**
 * What the stage looks like. Without a [gig] it is a big one.
 *
 * @property sight which one of the many looks of its place
 */
data class StageLook(val band: Band? = null, val gig: Gig? = null, val sight: Int = 0) {
    val venue: Venue? get() = gig?.venue

    /** Null when the band is the one in full color. */
    val lineup: Lineup? get() = band?.takeIf { !it.isClassic }?.lineup

    /** Those who fell in a battle are not in the concert. */
    val absent: Set<Post> get() = if (gig == null) emptySet() else band?.absent.orEmpty()

    fun gear(kind: GearKind): Gear = band?.used?.get(kind) ?: Gear.first.first { it.kind == kind }
}
