package com.jehutyx.apps.trvehero.ui.theme

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil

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
