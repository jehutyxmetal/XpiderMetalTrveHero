package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The tools of the Huichol style, inspired by the yarn paintings of the Wixárika people: threads that follow the edge of
 * each figure, from a dark one to a light one, and a twisted cord around what has a frame.
 */

/** What the game looks like, for what has no options at hand. */
val LocalArt = staticCompositionLocalOf { ArtStyle.HUICHOL }

/** The color of what matters most in a screen: the fury, or a new record. */
@Composable
@ReadOnlyComposable
fun signal(): Color = if (LocalArt.current == ArtStyle.HUICHOL) Yarns.Hot else Signal

/** A color of yarn, as it is wound in a figure: from the outside to the middle. */
data class Yarn(val deep: Color, val base: Color, val light: Color)

object Yarns {
    /** What is behind the figures, and what is drawn over the light ones. */
    val Ink = Color(0xFF120A24)
    val Cream = Color(0xFFFFF3D6)

    /** Read well over black, as text too. */
    val Hot = Color(0xFFFF4F9A)

    val Green = Yarn(Color(0xFF0B5A2A), Color(0xFF2FBF4A), Color(0xFFB4F27A))
    val Red = Yarn(Color(0xFF7A0C2E), Color(0xFFF0283C), Color(0xFFFF9C86))
    val Yellow = Yarn(Color(0xFFA85A00), Color(0xFFFFD21F), Color(0xFFFFF3A0))
    val Blue = Yarn(Color(0xFF14238C), Color(0xFF1F7BFF), Color(0xFF7FE3F5))
    val Orange = Yarn(Color(0xFF8C2A00), Color(0xFFFF8A1F), Color(0xFFFFD08A))
    val Pink = Yarn(Color(0xFF6E0F5C), Color(0xFFE0267F), Color(0xFFFF9BC8))
    val Purple = Yarn(Color(0xFF2B1466), Color(0xFF7A3FD0), Color(0xFFC9A4FF))
    val Turquoise = Yarn(Color(0xFF0A4A6B), Color(0xFF12A9B8), Color(0xFF9CF3E4))
    val Gray = Yarn(Color(0xFF333038), Color(0xFF6B6770), Color(0xFF9B97A0))

    /** One for each lane, from the left. */
    val lanes = listOf(Green, Red, Yellow, Blue, Orange)

    /** One for each drum. */
    val drums = listOf(Red, Yellow, Blue)

    /** From cold to hot, for what fills. */
    val heat = listOf(Turquoise.base, Yellow.base, Orange.base, Hot)

    /** For what only celebrates, and belongs to no lane. */
    val party = listOf(Pink, Orange, Yellow, Turquoise, Purple, Green)
}

/** The figures that tell a lane from the others, from the left. They are told by their edge alone when they are far away. */
enum class Motif {
    FLOWER, SNAKE, ARROW, CORN, STAR;

    /** In the middle of a square of [side], around 0. */
    fun path(side: Float): Path {
        val half = side / 2
        return when (this) {
            FLOWER -> polar(half, 72) { 0.76f + 0.24f * cos(6f * it) }
            STAR -> polar(half * 1.08f, 16, start = -PI.toFloat() / 2) { step -> if ((step / (PI.toFloat() / 8)).roundToInt() % 2 == 0) 1f else 0.45f }
            ARROW -> Path().apply {
                val right = listOf(0f to 1f, 0.8f to 0.16f, 0.32f to 0.24f, 0.32f to -0.14f, 0.8f to -0.4f, 0.8f to -1f, 0f to -0.62f)
                right.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x * half, y * half) else lineTo(x * half, y * half) }
                right.reversed().forEach { (x, y) -> lineTo(-x * half, y * half) }
                close()
            }
            SNAKE -> {
                // Thin at its tail, and with a head at the other end
                fun thick(part: Float) = half * (0.12f + 0.24f * minOf(1f, part * 2.5f))
                fun middle(part: Float) = Offset((part * 2f - 1f) * half * 0.86f, half * 0.44f * sin(part * SNAKE_BENDS))
                val body = Path()
                val steps = 36
                for (step in 0..steps) middle(step / steps.toFloat()).let { if (step == 0) body.moveTo(it.x, it.y - thick(0f)) else body.lineTo(it.x, it.y - thick(step / steps.toFloat())) }
                for (step in steps downTo 0) middle(step / steps.toFloat()).let { body.lineTo(it.x, it.y + thick(step / steps.toFloat())) }
                body.close()
                val head = Path().apply { addOval(Rect(middle(1f) - Offset(half * 0.3f, half * 0.36f), Size(half * 0.62f, half * 0.72f))) }
                Path.combine(PathOperation.Union, body, head)
            }
            CORN -> {
                val cob = Path().apply { addOval(Rect(-half * 0.44f, -half, half * 0.44f, half * 0.78f)) }
                val leaves = Path().apply {
                    for (way in intArrayOf(-1, 1)) {
                        moveTo(0f, half)
                        quadraticTo(way * half * 0.95f, half * 0.8f, way * half * 0.98f, -half * 0.3f)
                        quadraticTo(way * half * 0.5f, half * 0.05f, 0f, half * 0.55f)
                        close()
                    }
                }
                Path.combine(PathOperation.Union, cob, leaves)
            }
        }
    }

    companion object {
        fun of(lane: Int): Motif = entries[lane % entries.size]
    }
}

/** It ends with the head down, looking at who plays. */
private const val SNAKE_BENDS = 2.5f * PI.toFloat()

/** @param reach from 0 to 1, for an angle that begins in 0 */
private fun polar(radius: Float, steps: Int, start: Float = 0f, reach: (Float) -> Float) = Path().apply {
    for (step in 0 until steps) {
        val turn = step * 2f * PI.toFloat() / steps
        val far = radius * reach(turn)
        val at = Offset(cos(start + turn) * far, sin(start + turn) * far)
        if (step == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
    }
    close()
}

/** What is inside a figure, over it: the middle of a flower, the eye of a snake... */
fun DrawScope.drawMotifDetail(motif: Motif, center: Offset, side: Float, color: Color) {
    val half = side / 2
    when (motif) {
        Motif.FLOWER -> drawCircle(color, half * 0.24f, center)
        Motif.STAR -> drawCircle(color, half * 0.2f, center)
        Motif.SNAKE -> drawCircle(color, half * 0.11f, center + Offset(half * 0.92f, half * 0.34f))
        Motif.ARROW -> drawLine(color, center + Offset(0f, -half * 0.35f), center + Offset(0f, half * 0.5f), half * 0.12f, StrokeCap.Round)
        Motif.CORN -> for (row in 0..3) for (way in intArrayOf(-1, 1)) drawCircle(color, half * 0.1f, center + Offset(way * half * 0.17f, half * (-0.62f + 0.34f * row)))
    }
}

/**
 * Winds yarn in a figure, thread after thread from its edge. It is slow, so it belongs in a [Sprite]: nothing else can be
 * drawn there before, because the threads only stay over what has color.
 *
 * @param bands the colors from the edge, and how many threads each one has
 * @param core what is left in the middle
 * @param isWound whether the middle has threads too
 */
fun DrawScope.windYarn(path: Path, bands: List<Pair<Color, Int>>, core: Color, thread: Float, isWound: Boolean = true) {
    drawPath(path, core)
    val threads = bands.flatMap { (color, count) -> List(count) { color } }
    val reach = path.getBounds().run { minOf(width, height) / 2 }
    val count = if (isWound) maxOf(threads.size, ceil(reach / thread).toInt()) else threads.size
    // The widest first: each one covers all but its own thread
    for (at in count downTo 1) {
        val color = threads.getOrElse(at - 1) { core }
        val width = 2f * at * thread
        drawPath(path, lerp(color, Yarns.Ink, 0.42f), style = Stroke(width, join = StrokeJoin.Round), blendMode = BlendMode.SrcAtop)
        drawPath(path, color, style = Stroke(width - thread * 0.5f, join = StrokeJoin.Round), blendMode = BlendMode.SrcAtop)
        // The twist of the thread
        val twist = PathEffect.dashPathEffect(floatArrayOf(thread * 0.8f, thread * 1.3f), at * thread * 0.9f)
        drawPath(path, lerp(color, Color.White, 0.5f), alpha = 0.32f, style = Stroke(width - thread * 0.5f, join = StrokeJoin.Round, pathEffect = twist), blendMode = BlendMode.SrcAtop)
    }
}

/** A cord of two colors. [each] gives its place for every step, and how thick it is there. Slow too. */
fun DrawScope.twistCord(steps: Int, one: Color, other: Color, each: (Int) -> Triple<Offset, Offset, Float>) {
    // Its shadow, then each turn of the cord across it
    for (step in 0 until steps) each(step).let { (at, _, thick) -> drawCircle(Yarns.Ink, thick * 0.72f, at) }
    for (step in 0 until steps) each(step).let { (at, way, thick) ->
        val across = Offset(-way.y, way.x)
        val slant = across * (thick * 0.34f) + way * (thick * 0.26f)
        drawLine(if (step % 2 == 0) one else other, at - slant, at + slant, thick * 0.42f, StrokeCap.Round)
    }
}

/** A cord around a frame, with a corner of threads in each corner. */
fun DrawScope.drawCordFrame(inset: Float, thick: Float) {
    val area = Rect(inset, inset, size.width - inset, size.height - inset)
    fun side(from: Offset, to: Offset) {
        val length = (to - from).getDistance()
        val way = (to - from) / length
        val steps = (length / (thick * 0.55f)).toInt()
        twistCord(steps, Yarns.Pink.base, Yarns.Yellow.base) { Triple(from + way * (length * it / steps), way, thick) }
    }
    val corner = thick * 3.2f
    side(Offset(area.left + corner, area.top), Offset(area.right - corner, area.top))
    side(Offset(area.right, area.top + corner), Offset(area.right, area.bottom - corner))
    side(Offset(area.right - corner, area.bottom), Offset(area.left + corner, area.bottom))
    side(Offset(area.left, area.bottom - corner), Offset(area.left, area.top + corner))
    for (x in floatArrayOf(area.left, area.right)) for (y in floatArrayOf(area.top, area.bottom)) {
        val center = Offset(x + if (x == area.left) thick * 1.2f else -thick * 1.2f, y + if (y == area.top) thick * 1.2f else -thick * 1.2f)
        listOf(Yarns.Cream, Yarns.Turquoise.deep, Yarns.Turquoise.base, Yarns.Pink.base, Yarns.Yellow.base).forEachIndexed { index, color ->
            val part = thick * (2f - 0.4f * index)
            val diamond = Path().apply {
                moveTo(center.x, center.y - part)
                lineTo(center.x + part, center.y)
                lineTo(center.x, center.y + part)
                lineTo(center.x - part, center.y)
                close()
            }
            drawPath(diamond, color)
        }
    }
}

/** A row of triangles, up and down, that fills from the left. Each one has a smaller one inside. */
fun DrawScope.drawGreca(path: Path, fraction: Float, corner: Offset, room: Size, colors: List<Color>, rest: Color) {
    val count = (room.width / (room.height * 0.95f)).toInt().coerceAtLeast(6)
    val each = room.width / (count + 1)
    val lit = if (fraction <= 0f) 0 else if (fraction >= 1f) count else (fraction * count).roundToInt().coerceIn(1, count - 1)
    fun triangles(which: IntRange, small: Float) {
        path.reset()
        for (at in which) {
            val middle = corner.x + each * (at + 1)
            val isUp = at % 2 == 0
            val base = corner.y + if (isUp) room.height * (1f - small * 0.5f) else room.height * small * 0.5f
            val tip = corner.y + if (isUp) room.height * small else room.height * (1f - small)
            val half = each * 0.92f * (1f - small * 1.45f)
            path.moveTo(middle - half, base)
            path.lineTo(middle + half, base)
            path.lineTo(middle, tip)
            path.close()
        }
    }
    if (lit < count) {
        triangles(lit until count, 0f)
        drawPath(path, rest)
    }
    if (lit == 0) return
    val brush = Brush.horizontalGradient(colors, corner.x, corner.x + room.width)
    triangles(0 until lit, 0f)
    drawPath(path, brush)
    triangles(0 until lit, 0.3f)
    drawPath(path, Yarns.Cream)
}

/** Something that was drawn once, and is then only moved and scaled. */
class Sprite(val image: ImageBitmap, private val middle: Offset) {
    fun DrawScope.draw(center: Offset, scale: Float = 1f, alpha: Float = 1f) {
        if (alpha <= 0f) return
        withTransform({
            translate(center.x - middle.x, center.y - middle.y)
            if (scale != 1f) scale(scale, scale, middle)
        }) { drawImage(image, alpha = alpha.coerceAtMost(1f), filterQuality = FilterQuality.Medium) }
    }

    companion object {
        /** @param draw has 0 in the top left corner, and the middle in its center */
        fun of(density: Density, size: Size, draw: DrawScope.() -> Unit): Sprite {
            val image = ImageBitmap(ceil(size.width).toInt().coerceAtLeast(1), ceil(size.height).toInt().coerceAtLeast(1))
            CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(image.width.toFloat(), image.height.toFloat()), draw)
            // They are much smaller when they are far away
            image.asAndroidBitmap().setHasMipMap(true)
            image.prepareToDraw()
            return Sprite(image, Offset(image.width / 2f, image.height / 2f))
        }
    }
}
