package com.jehutyx.apps.trvehero.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.roundToInt
import kotlin.math.sin
import com.jehutyx.apps.trvehero.core.career.Gig

/** The main concerts have a diamond, and those of the street a star. By rows, and the same at both sides: what each one fills from its middle. */
private val Diamond = listOf(0, 1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1, 0)
private val Star = listOf(0, 0, 1, 1, 6, 5, 4, 3, 3, 4, 4, 5, 5)

/** What a concert is known by, in the map and in what is told of it. */
internal fun Gig.color(isWon: Boolean, isNext: Boolean): Color = if (isNext) Neon.Peyote else if (!isMain) Neon.Solar else if (isWon) Neon.Green else Neon.Turquoise

/** @param middle of its lowest row @param dot how big each of its dots is */
internal fun DrawScope.drawMark(isMain: Boolean, middle: Offset, dot: Float, color: Color) {
    val rows = if (isMain) Diamond else Star
    // The legs of the star are apart
    fun gapOf(row: Int) = if (isMain) 0 else when (row) { 10 -> 1; 11 -> 2; 12 -> 4; else -> 0 }
    fun put(row: Int, from: Int, to: Int, high: Int, paint: Color, alpha: Float = 1f) {
        val top = (row - rows.size) * dot
        drawRect(paint, middle + Offset((from - 0.5f) * dot, top), Size((to - from + 1) * dot, high * dot), alpha)
        if (from > 0) drawRect(paint, middle + Offset((-to - 0.5f) * dot, top), Size((to - from + 1) * dot, high * dot), alpha)
        else drawRect(paint, middle + Offset((-to - 0.5f) * dot, top), Size(to * dot, high * dot), alpha)
    }
    for ((row, wide) in rows.withIndex()) for (shift in -1..1) put(row + shift, (gapOf(row) - 1).coerceAtLeast(0), wide + 1, 1, Neon.Obsidian)
    for ((row, wide) in rows.withIndex()) put(row, gapOf(row), wide, 1, color)
    // The light comes from above, at the left
    if (isMain) for (row in 2..5) drawRect(Color.White, middle + Offset((1.5f - row) * dot, (row - rows.size) * dot), Size(2 * dot, dot), 0.75f)
    else for (row in 2..6) drawRect(Color.White, middle + Offset(-dot, (row - rows.size) * dot), Size(dot, dot), 0.75f)
}

/** The small stage of a concert, seen from above: whoever walks over it is drawn on its boards. @param isNext whether the tour goes on there */
internal fun DrawScope.drawStop(gig: Gig, floor: Offset, pixel: Int, beat: Float, isWon: Boolean, isNext: Boolean, moves: Boolean) {
    val dot = pixel.toFloat()
    val color = gig.color(isWon, isNext)
    val glow = if (moves) 0.5f + 0.5f * sin(beat / 300f) else 0.5f
    fun box(x: Float, y: Float, wide: Float, high: Float, paint: Color, alpha: Float = 1f) = drawRect(paint, floor + Offset(x, y) * dot, Size(wide, high) * dot, alpha)
    drawOval(color, floor + Offset(-27f, -14f) * dot, Size(54f, 28f) * dot, 0.12f + 0.16f * glow)
    drawOval(color, floor + Offset(-27f, -14f) * dot, Size(54f, 28f) * dot, 0.5f + 0.5f * glow, Stroke(dot))
    if (!gig.isMain) {
        // Only a rug and an amplifier
        box(-15f, -6f, 30f, 13f, Neon.Obsidian)
        box(-14f, -5f, 28f, 11f, Neon.Peyote)
        box(-12f, -3f, 24f, 7f, Color(0xFF3B1E5E))
        for (knot in 0 until 5) box(-10f + knot * 5, -1f, 2f, 3f, if (knot % 2 == 0) Neon.Turquoise else Neon.Solar)
    } else {
        box(-20f, -9f, 40f, 18f, Neon.Obsidian)
        for (board in 0 until 4) box(-19f, -8f + board * 4, 38f, 3f, if (board % 2 == 0) Color(0xFF7A4A24) else Color(0xFF69401F))
        box(-19f, 8f, 38f, 3f, Color(0xFF3B2412))
        for (light in 0 until 6) box(-17f + light * 6.4f, 9f, 2f, 1f, color, if (moves && (beat / 180f).toInt() % 6 == light) 1f else 0.55f)
    }
    // An amplifier at each side
    for (x in if (gig.isMain) listOf(-20f, 12f) else listOf(8f)) {
        box(x, -20f, 8f, 13f, Neon.Obsidian)
        box(x + 1, -19f, 6f, 11f, Color(0xFF2B2B38))
        box(x + 2, -18f, 4f, 1f, color)
        box(x + 2, -16f, 4f, 3f, Color(0xFF8D8DA3))
        box(x + 2, -12f, 4f, 3f, Color(0xFF8D8DA3))
    }
    val jump = if (moves) (3f * glow).roundToInt().toFloat() else 0f
    drawMark(gig.isMain, floor + Offset(0f, -40f + jump) * dot, dot, color)
    if (!isNext) return
    // An arrow that says where to go
    for (row in 0 until 6) {
        box(-6.5f + row, -64f + row + jump, 13f - 2 * row, 1f, Neon.Obsidian)
        if (row < 5) box(-5.5f + row, -64f + row + jump, 11f - 2 * row, 1f, color)
    }
    box(-2.5f, -70f + jump, 5f, 6f, color)
}
