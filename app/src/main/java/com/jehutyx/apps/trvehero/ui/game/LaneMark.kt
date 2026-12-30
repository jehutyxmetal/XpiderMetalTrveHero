package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** What tells a lane from the others without its color. They are simple enough to be read when they are far away. */
internal enum class LaneMark {
    DOT, DASH, TRIANGLE, BARS, PLUS;

    companion object {
        /** From the left. The kick has none: it is the only one that goes across the neck. */
        fun of(lane: Int): LaneMark = entries[lane % entries.size]
    }
}

/** @param side of the square where it fits */
internal fun DrawScope.drawMark(path: Path, mark: LaneMark, color: Color, center: Offset, side: Float) {
    val half = side / 2
    fun bar(middle: Offset, width: Float, height: Float) = drawRect(color, middle - Offset(width / 2, height / 2), Size(width, height))
    when (mark) {
        LaneMark.DOT -> drawCircle(color, half * 0.8f, center)
        LaneMark.DASH -> bar(center, side * 1.5f, side * 0.34f)
        LaneMark.TRIANGLE -> {
            path.reset()
            path.moveTo(center.x, center.y - half)
            path.lineTo(center.x + half * 1.15f, center.y + half)
            path.lineTo(center.x - half * 1.15f, center.y + half)
            path.close()
            drawPath(path, color)
        }
        LaneMark.BARS -> for (at in intArrayOf(-1, 1)) bar(center + Offset(at * half * 0.62f, 0f), side * 0.32f, side)
        LaneMark.PLUS -> {
            bar(center, side, side * 0.32f)
            bar(center, side * 0.32f, side)
        }
    }
}
