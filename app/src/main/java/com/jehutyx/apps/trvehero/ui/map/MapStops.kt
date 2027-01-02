package com.jehutyx.apps.trvehero.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.roundToInt
import kotlin.math.sin

/** The small stage of a concert, seen from above: whoever walks over it is drawn on its boards. @param isNext whether the tour goes on there */
internal fun DrawScope.drawStop(floor: Offset, pixel: Int, beat: Float, isWon: Boolean, isNext: Boolean, moves: Boolean) {
    val dot = pixel.toFloat()
    val color = if (isNext) Neon.Peyote else if (isWon) Neon.Green else Neon.Solar
    val glow = if (moves) 0.5f + 0.5f * sin(beat / 300f) else 0.5f
    fun box(x: Float, y: Float, wide: Float, high: Float, paint: Color, alpha: Float = 1f) = drawRect(paint, floor + Offset(x, y) * dot, Size(wide, high) * dot, alpha)
    drawOval(color, floor + Offset(-27f, -14f) * dot, Size(54f, 28f) * dot, 0.12f + 0.16f * glow)
    drawOval(color, floor + Offset(-27f, -14f) * dot, Size(54f, 28f) * dot, 0.5f + 0.5f * glow, Stroke(dot))
    box(-20f, -9f, 40f, 18f, Neon.Obsidian)
    for (board in 0 until 4) box(-19f, -8f + board * 4, 38f, 3f, if (board % 2 == 0) Color(0xFF7A4A24) else Color(0xFF69401F))
    box(-19f, 8f, 38f, 3f, Color(0xFF3B2412))
    for (light in 0 until 6) box(-17f + light * 6.4f, 9f, 2f, 1f, color, if (moves && (beat / 180f).toInt() % 6 == light) 1f else 0.55f)
    // An amplifier at each side
    for (x in listOf(-20f, 12f)) {
        box(x, -20f, 8f, 13f, Neon.Obsidian)
        box(x + 1, -19f, 6f, 11f, Color(0xFF2B2B38))
        box(x + 2, -18f, 4f, 1f, color)
        box(x + 2, -16f, 4f, 3f, Color(0xFF8D8DA3))
        box(x + 2, -12f, 4f, 3f, Color(0xFF8D8DA3))
    }
    if (!isNext) return
    // An arrow that says where to go
    val jump = if (moves) (3f * glow).roundToInt().toFloat() else 0f
    for (row in 0 until 6) {
        box(-6.5f + row, -52f + row + jump, 13f - 2 * row, 1f, Neon.Obsidian)
        if (row < 5) box(-5.5f + row, -52f + row + jump, 11f - 2 * row, 1f, color)
    }
    box(-2.5f, -58f + jump, 5f, 6f, color)
}
