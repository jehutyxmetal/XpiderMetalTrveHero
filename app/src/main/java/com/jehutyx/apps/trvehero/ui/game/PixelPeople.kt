package com.jehutyx.apps.trvehero.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.CrowdPose
import com.jehutyx.apps.trvehero.core.game.Passerby
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** A drawing in 8 bits: each row is somebody, and each column is something that they do. They stand in the middle of their cell. */
/** @param top where its first row is in the picture @param legs how tall they are, in dots */
internal class PixelSheet(private val image: ImageBitmap, private val cell: IntSize, private val top: Int = 0, private val legs: Int = 10) {
    /** From its floor to the first row of it with something more than a loose dot. */
    fun heightOf(row: Int, column: Int): Int {
        val dots = image.toPixelMap(column * cell.width, top + row * cell.height, cell.width, cell.height)
        return cell.height - ((0 until cell.height).firstOrNull { y -> (0 until cell.width).count { dots[it, y].alpha > 0.5f } > 5 } ?: 0)
    }

    /**
     * @param pixel how big each of its dots is, always whole so that all are the same
     * @param dip how many dots the body goes down over the legs, to breathe
     */
    fun DrawScope.draw(row: Int, column: Int, x: Float, floor: Float, pixel: Int, isMirrored: Boolean = false, filter: ColorFilter? = null, dip: Int = 0) {
        val size = IntSize(cell.width * pixel, cell.height * pixel)
        val corner = IntOffset(x.roundToInt() - size.width / 2, floor.roundToInt() - size.height)
        scale(if (isMirrored) -1f else 1f, 1f, Offset(corner.x + size.width / 2f, floor)) {
            if (dip == 0) drawImage(image, IntOffset(column * cell.width, top + row * cell.height), cell, corner, size, colorFilter = filter, filterQuality = FilterQuality.None)
            else {
                fun part(from: Int, to: Int, down: Int) = drawImage(
                    image, IntOffset(column * cell.width, top + row * cell.height + from), IntSize(cell.width, to - from), corner + IntOffset(0, (from + down) * pixel), IntSize(size.width, (to - from) * pixel),
                    colorFilter = filter, filterQuality = FilterQuality.None
                )
                val hip = cell.height - legs
                part(hip + dip, cell.height, 0)
                part(0, hip, dip)
            }
        }
    }
}

/** All the ones that are not of the band, from the template of the author of the game. */
internal class PixelCrowd(val people: PixelSheet, val animals: PixelSheet) {
    /** @param from and [to] where its way begins and ends, out of the screen */
    fun DrawScope.drawPasserby(one: Passerby, from: Float, to: Float, floor: Float, pixel: Int, filter: ColorFilter? = null) {
        val part = if (one.goesRight) one.part else 1f - one.part
        val x = from + (to - from) * part
        val step = ((to - from) / pixel * one.part / if (one.isFast) 18f else 12f).toInt() % 2
        // All the people look to the left when they walk, and so do the animals
        val sheet = if (one.isAnimal) animals else people
        with(sheet) { draw(one.who, step, x, floor - if (step == 1) pixel * 2 else 0, pixel, isMirrored = one.goesRight, filter = filter) }
    }
}

@Composable
internal fun pixelCrowd(): PixelCrowd {
    val people = picture(R.drawable.pixel_people)
    val animals = picture(R.drawable.pixel_animals)
    return remember(people, animals) { PixelCrowd(PixelSheet(people, IntSize(60, 48)), PixelSheet(animals, IntSize(60, 48))) }
}

/**
 * The ones of the game, in the order of their drawing.
 *
 * @property x where it stands, from 0 to 1
 * @property isBehind whether it is in the second row
 */
private enum class PixelHero(@StringRes val label: Int, val x: Float, val isBehind: Boolean) {
    HERO(R.string.pixel_hero, 0.5f, false),
    ROOSTER(R.string.pixel_rooster, 0.24f, false),
    AXOLOTL(R.string.pixel_axolotl, 0.76f, false),
    GUITARIST(R.string.pixel_guitarist, 0.36f, true),
    BASSIST(R.string.pixel_bassist, 0.64f, true),
    SINGER(R.string.pixel_singer, 0.88f, true),
    DRUMMER(R.string.pixel_drummer, 0.12f, true)
}

private const val STAND = 0
private const val BREATHE = 1
private const val ARMS_UP = 2
private const val ACT = 3
private const val GESTURE_MS = 1_600L

/** How many of its dots the whole group is tall, and how many it needs at least from side to side. */
private const val PARTY_DOTS_TALL = 92
private const val PARTY_DOTS_WIDE = 224

/**
 * The hero, the rooster, the axolotl and the band, with the people of the street that pass between them. When one is touched it
 * plays, or crows.
 */
@Composable
internal fun PixelParty(isCalm: Boolean, modifier: Modifier = Modifier) = BoxWithConstraints(modifier) {
    val heroes = PixelSheet(picture(R.drawable.pixel_heroes), IntSize(80, 56))
    val street = pixelCrowd()
    var now by remember { mutableLongStateOf(0L) }
    val touched = remember { mutableStateListOf(*Array(PixelHero.entries.size) { -GESTURE_MS }) }
    // Like the old games, a few drawings each second. It also stops when nobody sees it
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) {
            delay(50)
            withFrameMillis { now = it - start }
        }
    }
    val wide = constraints.maxWidth.toFloat()
    val tall = constraints.maxHeight.toFloat()
    val pixel = minOf(wide / PARTY_DOTS_WIDE, tall / PARTY_DOTS_TALL).toInt().coerceAtLeast(1)
    // Together in the middle of a wide screen
    val group = minOf(wide, pixel * 300f)
    fun x(who: PixelHero) = (wide - group) / 2 + group * who.x
    fun floor(who: PixelHero) = tall - if (who.isBehind) pixel * 30 else 0

    Canvas(Modifier.fillMaxSize()) {
        // They pass between the band and the ones in front
        fun drawStreet() {
            if (!isCalm) for (lane in 0..1) Passerby.at(now, lane)?.let { one ->
                with(street) { drawPasserby(one, -pixel * 32f, size.width + pixel * 32f, tall - pixel * (18 - 6 * lane), pixel, Dusk) }
            }
        }
        for (who in PixelHero.entries.sortedByDescending { it.isBehind }) {
            if (who == PixelHero.HERO) drawStreet()
            val since = now - touched[who.ordinal]
            val isActing = since < GESTURE_MS
            val column = when {
                isActing -> if (since < GESTURE_MS / 4) ARMS_UP else ACT + (since / 160 % 2).toInt()
                isCalm -> STAND
                // Each one breathes at its own time
                else -> if ((now + who.ordinal * 230L) / 480 % 2 == 0L) STAND else BREATHE
            }
            val jump = if (isActing && !isCalm) (abs(sin(since / 400f * Math.PI.toFloat())) * 10).roundToInt() * pixel else 0
            with(heroes) { draw(who.ordinal, column, x(who), floor(who) - jump, pixel) }
        }
    }
    val density = LocalDensity.current
    // The ones in front are touched first
    for (who in PixelHero.entries.sortedByDescending { it.isBehind }) {
        val said = stringResource(who.label)
        val side = maxOf(with(density) { (pixel * 40).toDp() }, 40.dp)
        val height = with(density) { (pixel * 52).toDp() }
        val corner = with(density) { IntOffset((x(who) - side.toPx() / 2).roundToInt(), (floor(who) - height.toPx()).roundToInt()) }
        Box(
            Modifier.offset { corner }.size(side, height).semantics { contentDescription = said }
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { touched[who.ordinal] = now }
        )
    }
}

/** They are not the ones to look at. */
private val Dusk = dimmed(1f)

/** Less light, and a little of [color]. */
internal fun dimmed(light: Float, color: Color = Color(0xFFD8D0FF)) =
    ColorFilter.tint(Color(color.red * light, color.green * light, color.blue * light), BlendMode.Modulate)

/** The column of each pose in the drawing of the people. */
internal val CrowdPose.column: Int get() = ordinal
