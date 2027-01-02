package com.jehutyx.apps.trvehero.ui.map

import android.content.res.Resources
import android.graphics.ImageDecoder
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.map.Placed
import com.jehutyx.apps.trvehero.core.map.Thing
import com.jehutyx.apps.trvehero.core.map.World
import com.jehutyx.apps.trvehero.ui.game.Backdrop
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/** The town in 8 bits, painted once. Each dot of its pictures is one of the [World]. */
internal class MapArt(val ground: ImageBitmap, private val sprites: Map<Pair<Thing, Int>, ImageBitmap>) {
    fun of(one: Placed): ImageBitmap = sprites.getValue(one.thing to one.look)

    companion object {
        /** It takes a moment: not in the thread of the screen. */
        fun paint(resources: Resources): MapArt = MapArt(paintGround(), World.things.map { it.thing to it.look }.distinct().associateWith { (thing, look) -> paint(thing, look, resources) })
    }
}

/** Paints with whole dots. */
private class Dots(wide: Int, tall: Int) {
    val image = ImageBitmap(wide, tall)
    val canvas = Canvas(image)
    private val paint = Paint().apply { isAntiAlias = false }

    fun box(x: Int, y: Int, wide: Int, tall: Int, color: Color) {
        paint.color = color
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + wide).toFloat(), (y + tall).toFloat(), paint)
    }

    fun ball(x: Int, y: Int, size: Int, color: Color) {
        for (row in -size..size) sqrt((size * size - row * row).toFloat()).roundToInt().let { box(x - it, y + row, it * 2, 1, color) }
    }
}

private fun paint(wide: Int, tall: Int, how: Dots.() -> Unit): ImageBitmap = Dots(wide, tall).apply(how).image

private val Ink = Color(0xFF120A18)

/** The ground of each quarter, and what is scattered on it. */
private val Grounds = mapOf(
    Venue.GARAGE to (0xFF54465C to 0xFF6A5A73), Venue.BAR to (0xFF3F5560 to 0xFF527079), Venue.CLUB to (0xFF55406E to 0xFF6E558A),
    Venue.THEATER to (0xFF6B4446 to 0xFF84585A), Venue.ARENA to (0xFF3F5E4C to 0xFF537A63), Venue.FESTIVAL to (0xFF5A6634 to 0xFF758345)
).mapValues { (_, colors) -> Color(colors.first) to Color(colors.second) }

private val Road = Color(0xFF8C8296)
private val RoadEdge = Color(0xFF2C2336)
private val Beads = listOf(Neon.Turquoise, Neon.Peyote, Neon.Solar, Neon.Marigold, Neon.Green)

private fun paintGround(): ImageBitmap = paint(World.WIDTH, World.HEIGHT) {
    val chance = Random(7)
    val side = World.TILE
    for (venue in Venue.entries) {
        val (base, light) = Grounds.getValue(venue)
        for ((column, row) in World.tilesOf(venue)) {
            val x = column * side
            val y = row * side
            if (!World.isRoad(column, row)) {
                box(x, y, side, side, base)
                repeat(3) { box(x + chance.nextInt(side - 2), y + chance.nextInt(side - 1), 2, 1, light) }
                // A flower of beads now and then
                if (chance.nextInt(14) == 0) Beads.random(chance).let { bead ->
                    for ((dx, dy) in listOf(0 to -2, 2 to 0, 0 to 2, -2 to 0)) box(x + 7 + dx, y + 7 + dy, 2, 2, bead)
                    box(x + 7, y + 7, 2, 2, Color.White)
                }
                continue
            }
            box(x, y, side, side, Road)
            repeat(2) { box(x + chance.nextInt(side - 3), y + chance.nextInt(side - 1), 3, 1, Color(0xFF9C92A6)) }
            // Its edges have beads, as all that is sewn
            fun edge(dx: Int, dy: Int) {
                if (World.isRoad(column + dx, row + dy)) return
                val isSide = dx != 0
                val at = if (dx > 0 || dy > 0) side - 3 else 0
                if (isSide) box(x + at, y, 3, side, RoadEdge) else box(x, y + at, side, 3, RoadEdge)
                for (step in 0 until side step 4) Beads[(step / 4 + column + row) % Beads.size].let { if (isSide) box(x + at + 1, y + step + 1, 1, 2, it) else box(x + step + 1, y + at + 1, 2, 1, it) }
            }
            edge(-1, 0)
            edge(1, 0)
            edge(0, -1)
            edge(0, 1)
        }
    }
}

private fun paint(thing: Thing, look: Int, resources: Resources): ImageBitmap = when (thing) {
    Thing.TREE -> paint(24, 34) {
        // One of them is a jacaranda
        val (deep, base, light) = if (look == 1) Triple(Color(0xFF4A2470), Color(0xFF7B3FB0), Color(0xFFB57BE8)) else if (look == 2) Triple(Color(0xFF0F3B33), Color(0xFF1B6351), Color(0xFF38997C)) else Triple(Color(0xFF17401F), Color(0xFF2B7034), Color(0xFF58A84B))
        box(9, 22, 6, 12, Ink)
        box(10, 22, 4, 11, Color(0xFF6B4226))
        ball(12, 13, 12, Ink)
        ball(12, 13, 11, deep)
        ball(12, 11, 9, base)
        ball(9, 8, 4, light)
        box(15, 14, 3, 2, light)
        box(7, 17, 3, 2, light)
    }
    Thing.AGAVE -> paint(22, 18) {
        val (base, light) = if (look % 2 == 0) Color(0xFF3E8F86) to Color(0xFF7FD3C2) else Color(0xFF5B9A3C) to Color(0xFFA9DC72)
        for (color in listOf(Ink, base)) for (leaf in -3..3) for (step in 0..13) {
            val x = 11 + (leaf * step * 0.24f).roundToInt()
            val wide = (4 - step / 4).coerceAtLeast(1) + if (color == Ink) 2 else 0
            box(x - wide / 2, 16 - step + abs(leaf) * step / 7, wide, 2, color)
        }
        for (leaf in listOf(-2, 0, 2)) for (step in 3..10) box(11 + (leaf * step * 0.24f).roundToInt(), 16 - step + abs(leaf) * step / 7, 1, 1, light)
    }
    Thing.CACTUS -> paint(18, 30) {
        fun part(x: Int, y: Int, wide: Int, tall: Int) {
            box(x - 1, y, wide + 2, tall, Ink)
            box(x, y - 1, wide, tall + 1, Ink)
            box(x, y, wide, tall, Color(0xFF2F7D4A))
            box(x + 1, y + 1, 1, tall - 2, Color(0xFF6FC480))
        }
        part(2, 10, 4, 9)
        part(4, 16, 5, 4)
        part(13, 7, 4, 9)
        part(10, 13, 5, 4)
        part(6, 3, 6, 27)
        box(7, 1, 4, 3, if (look % 2 == 0) Neon.Peyote else Neon.Solar)
    }
    Thing.ROCK -> paint(18, 13) {
        ball(9, 9, 8, Ink)
        ball(9, 9, 7, Color(0xFF6F6878))
        ball(7, 7, 3, Color(0xFFA39CAD))
        box(0, 12, 18, 1, Color.Transparent)
    }
    Thing.LAMP -> paint(16, 44) {
        ball(8, 8, 8, Neon.Solar.copy(alpha = 0.25f))
        box(6, 10, 4, 34, Ink)
        box(7, 11, 2, 32, Color(0xFF7D7688))
        ball(8, 8, 5, Ink)
        ball(8, 8, 4, Beads[look % Beads.size])
        ball(7, 7, 2, Color.White)
    }
    Thing.HOUSE -> paint(66, 58) {
        val wall = listOf(Color(0xFFC2577A), Color(0xFF3D8FA8), Color(0xFFD08A2E), Color(0xFF6C5AA8))[look % 4]
        box(1, 10, 64, 48, Ink)
        box(2, 11, 62, 46, wall)
        box(2, 44, 62, 13, Color(0xFF3B2B45))
        box(0, 6, 66, 7, Ink)
        box(1, 7, 64, 5, Color(0xFF8A3B2C))
        // Cut paper under the roof
        for (flag in 0 until 8) Beads[(flag + look) % Beads.size].let { color ->
            box(3 + flag * 8, 14, 6, 5, color)
            box(4 + flag * 8, 19, 1, 1, color)
            box(7 + flag * 8, 19, 1, 1, color)
            box(5 + flag * 8, 16, 2, 1, wall)
        }
        for (x in listOf(7, 46)) {
            box(x - 1, 24, 14, 14, Ink)
            box(x, 25, 12, 12, Color(0xFFFFE29A))
            box(x + 5, 25, 2, 12, Ink)
            box(x, 30, 12, 1, Ink)
        }
        box(25, 28, 16, 30, Ink)
        box(26, 29, 14, 29, Color(0xFF5A3620))
        box(28, 32, 10, 8, Color(0xFF7D4E2E))
        box(37, 44, 2, 2, Neon.Solar)
    }
    Thing.STORE -> paint(54, 52) {
        box(1, 12, 52, 40, Ink)
        box(2, 13, 50, 38, Color(0xFFE9E2D2))
        box(2, 42, 50, 9, Neon.Crimson)
        // Its sign: three stripes, as those of the corner stores
        box(0, 0, 54, 15, Ink)
        box(1, 1, 52, 4, Neon.Crimson)
        box(1, 5, 52, 5, Neon.Solar)
        box(1, 10, 52, 4, Neon.Crimson)
        for (bead in 0 until 12) box(4 + bead * 4, 7, 2, 1, Ink)
        // The window, with what is sold
        box(4, 18, 27, 21, Ink)
        box(5, 19, 25, 19, Color(0xFF9FE7F2))
        for (shelf in 0 until 3) {
            box(5, 24 + shelf * 6, 25, 1, Ink)
            for (thing in 0 until 6) box(6 + thing * 4, 21 + shelf * 6, 3, 3, Beads[(thing + shelf * 2 + look) % Beads.size])
        }
        box(6, 19, 1, 19, Color.White)
        // The door is open
        box(34, 18, 15, 34, Ink)
        box(35, 19, 13, 33, Color(0xFF4A3A5E))
        box(36, 20, 11, 9, Color(0xFFFFE29A))
        box(37, 23, 9, 2, Neon.Green)
        box(45, 36, 2, 3, Neon.Solar)
    }
    Thing.QUESADILLAS -> paint(54, 56) {
        box(3, 14, 3, 42, Ink)
        box(48, 14, 3, 42, Ink)
        // The dark inside, for who sells to be seen
        box(6, 22, 42, 16, Color(0xFF2A1C33))
        box(2, 36, 50, 19, Ink)
        box(3, 37, 48, 17, Neon.Peyote)
        box(3, 37, 48, 3, Color(0xFFD9D2C3))
        for (bead in 0 until 12) Beads[(bead + 2) % Beads.size].let { box(5 + bead * 4, 43, 2, 2, it) }
        for (bead in 0 until 6) Beads[bead % Beads.size].let { color ->
            box(7 + bead * 8, 47, 2, 6, color)
            box(5 + bead * 8, 49, 6, 2, color)
        }
        // Three of them on the hot plate, with the cheese coming out
        box(8, 34, 38, 3, Color(0xFF55505E))
        for (one in 0 until 3) {
            box(10 + one * 12, 31, 10, 3, Color(0xFFE9B44C))
            box(12 + one * 12, 30, 6, 1, Color(0xFFE9B44C))
            box(13 + one * 12, 32, 2, 1, Color(0xFF9A5B2C))
            box(10 + one * 12, 34, 10, 1, Color(0xFFFFF3A0))
            box(16 + one * 12, 35, 2, 2, Color(0xFFFFF3A0))
        }
        box(0, 7, 54, 14, Ink)
        for (stripe in 0 until 13) {
            val color = if (stripe % 2 == 0) Neon.Marigold else Color.White
            box(1 + stripe * 4, 8, 4, 10, color)
            box(2 + stripe * 4, 18, 2, 2, color)
        }
        // A great one over the roof
        for (row in 0 until 9) box(27 - 9 + row / 2, row, 18 - row / 2 * 2, 1, Ink)
        for (row in 1 until 8) box(27 - 8 + row / 2, row, 16 - row / 2 * 2, 1, if (row == 1) Color(0xFFFFF3A0) else Color(0xFFE9B44C))
        box(22, 3, 2, 1, Color(0xFF9A5B2C))
        box(29, 4, 2, 1, Color(0xFF9A5B2C))
    }
    Thing.GATE -> if (look == 1) paint(14, 66) {
        for (y in listOf(0, 48)) {
            box(2, y, 10, 18, Ink)
            box(4, y + 2, 6, 14, Color(0xFFB9B2C4))
        }
        box(3, 12, 8, 44, Ink)
        for (part in 0 until 7) box(4, 13 + part * 6, 6, 6, if (part % 2 == 0) Neon.Crimson else Color.White)
        lock(7, 34)
    } else paint(50, 24) {
        for (x in listOf(1, 41)) {
            box(x, 2, 8, 22, Ink)
            box(x + 2, 4, 4, 18, Color(0xFFB9B2C4))
        }
        box(2, 6, 46, 9, Ink)
        for (part in 0 until 11) box(3 + part * 4, 7, 4, 7, if (part % 2 == 0) Neon.Crimson else Color.White)
        lock(25, 11)
    }
    Thing.VENUE -> paint(118, 100) {
        val venue = Venue.entries[look]
        val neon = listOf(Neon.Green, Neon.Marigold, Neon.Peyote, Neon.Solar, Neon.Turquoise, Color(0xFFB57BE8))[look]
        box(3, 14, 112, 86, Ink)
        box(4, 15, 110, 84, Color(0xFF241A30))
        // Its roof goes up in steps, as a temple
        for (step in 0 until 4) {
            box(8 + step * 12, 12 - step * 4, 102 - step * 24, 5, Ink)
            box(9 + step * 12, 13 - step * 4, 100 - step * 24, 3, neon)
        }
        // Its own stage is what is seen in front
        Backdrop.of(venue)?.let { backdrop ->
            // Small, and where it can be painted again
            val picture = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, backdrop.picture)) { decoder, _, _ ->
                decoder.setTargetSampleSize(4)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }.asImageBitmap()
            val wide = minOf(picture.width, picture.height * 100 / 54)
            val tall = wide * 54 / 100
            val left = (backdrop.focus * picture.width - wide / 2f).roundToInt().coerceIn(0, picture.width - wide)
            val top = (backdrop.ground * picture.height - tall * 0.75f).roundToInt().coerceIn(0, picture.height - tall)
            box(7, 18, 104, 58, neon)
            canvas.drawImageRect(picture, IntOffset(left, top), IntSize(wide, tall), IntOffset(9, 20), IntSize(100, 54), Paint().apply { filterQuality = FilterQuality.Medium })
        }
        for (bead in 0 until 26) Beads[bead % Beads.size].let { color ->
            box(8 + bead * 4, 18, 2, 1, color)
            box(8 + bead * 4, 75, 2, 1, color)
        }
        box(48, 76, 22, 24, neon)
        box(50, 78, 18, 22, Color(0xFF0B0612))
        box(58, 78, 2, 22, neon)
        for (x in listOf(10, 24, 80, 94)) {
            box(x, 80, 12, 16, Ink)
            box(x + 1, 81, 10, 14, Beads[(x + look) % Beads.size])
            box(x + 3, 84, 6, 2, Color.White)
            box(x + 3, 88, 6, 1, Ink)
        }
    }
}

private fun Dots.lock(x: Int, y: Int) {
    box(x - 5, y - 4, 10, 10, Ink)
    box(x - 4, y - 1, 8, 6, Neon.Solar)
    box(x - 3, y - 4, 1, 3, Neon.Solar)
    box(x + 2, y - 4, 1, 3, Neon.Solar)
    box(x - 1, y + 1, 2, 2, Ink)
}

/** The part of the map that is seen, in dots. */
internal fun Rect.hasNear(x: Float, y: Float, room: Float): Boolean = inflate(room).contains(Offset(x, y))
