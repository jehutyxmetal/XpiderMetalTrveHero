package com.jehutyx.apps.trvehero.core.career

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
    CLASSIC(GearKind.GUITAR, 250, 5),
    SPIKES(GearKind.GUITAR, 900, 12),
    TWO_NECKS(GearKind.GUITAR, 2_600, 25),

    ONE_KICK(GearKind.DRUMS, 0, 0),
    TWO_KICKS(GearKind.DRUMS, 500, 10),
    GONG(GearKind.DRUMS, 2_200, 25),

    BARS(GearKind.BACKDROP, 0, 0),
    RAYS(GearKind.BACKDROP, 400, 8),
    WEB(GearKind.BACKDROP, 1_200, 15),
    RINGS(GearKind.BACKDROP, 3_000, 30);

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
    /** Each career has its own band. 0 until it is kept. */
    val id: Int = 0
) {
    val bonus: Int get() = used.values.sumOf { it.bonus } + if (isClassic) 0 else lineup.bonus

    fun canBuy(gear: Gear): Boolean = gear !in owned && money >= gear.price

    /** It is used at once. The same band if it can't be bought. */
    fun buy(gear: Gear): Band = if (!canBuy(gear)) this else copy(money = money - gear.price, owned = owned + gear).use(gear)

    fun use(gear: Gear): Band = if (gear in owned) copy(used = used + (gear.kind to gear)) else this

    companion object {
        const val LONGEST_NAME = 24
    }
}

/** What the stage looks like. Without a [gig] it is a big one. */
data class StageLook(val band: Band? = null, val gig: Gig? = null) {
    val venue: Venue? get() = gig?.venue

    /** Null when the band is the one in full color. */
    val lineup: Lineup? get() = band?.takeIf { !it.isClassic }?.lineup

    fun gear(kind: GearKind): Gear = band?.used?.get(kind) ?: Gear.first.first { it.kind == kind }
}
