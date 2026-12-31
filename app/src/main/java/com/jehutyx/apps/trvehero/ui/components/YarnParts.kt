package com.jehutyx.apps.trvehero.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import com.jehutyx.apps.trvehero.ui.game.petal
import com.jehutyx.apps.trvehero.ui.game.picture
import com.jehutyx.apps.trvehero.ui.theme.LocalArt
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Sprite
import com.jehutyx.apps.trvehero.ui.theme.Yarn
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import com.jehutyx.apps.trvehero.ui.theme.drawCordFrame
import com.jehutyx.apps.trvehero.ui.theme.drawGreca
import com.jehutyx.apps.trvehero.ui.theme.drawMotifDetail
import com.jehutyx.apps.trvehero.ui.theme.windYarn
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/* What the menus have only in the Huichol style. In the other one, each of these is what was there before, or nothing. */

@get:Composable
@get:ReadOnlyComposable
val isYarn: Boolean get() = LocalArt.current == ArtStyle.HUICHOL

/** Behind a round button: threads around a flat middle, where a text is read. */
fun Modifier.yarnPill(bands: List<Pair<Color, Int>>, core: Color): Modifier = drawWithCache {
    val sprite = Sprite.of(this, size) {
        val pill = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(size.minDimension / 2))) }
        windYarn(pill, bands, core, 2.dp.toPx(), isWound = false)
    }
    onDrawBehind { with(sprite) { draw(center) } }
}

internal val MainBands = listOf(Yarns.Pink.base to 2, Yarns.Pink.deep to 1, Yarns.Orange.base to 1)
internal val OtherBands = listOf(Yarns.Purple.base to 1, Yarns.Turquoise.deep to 1)

/** A cord around it. What is inside needs some room. */
@Composable
fun Modifier.cordFrame(): Modifier = if (!isYarn) this else drawWithCache {
    val frame = Sprite.of(this, size) { drawCordFrame(7.dp.toPx(), 5.dp.toPx()) }
    onDrawBehind { with(frame) { draw(center) } }
}

/** Between two rows: a thread with its stitches. */
@Composable
fun Divider(color: Color? = null) {
    if (!isYarn) return if (color == null) HorizontalDivider() else HorizontalDivider(color = color)
    Spacer(Modifier.fillMaxWidth().height(2.dp).drawBehind {
        drawLine(color ?: Yarns.Purple.deep, Offset(0f, center.y), Offset(size.width, center.y), size.height)
        val stitch = 5.dp.toPx()
        if (color == null) drawLine(Yarns.Purple.base, Offset(0f, center.y), Offset(size.width, center.y), size.height, pathEffect = PathEffect.dashPathEffect(floatArrayOf(stitch, stitch * 1.6f)))
    })
}

/** A row of triangles that parts a screen. Nothing in the other style. */
@Composable
fun GrecaLine(modifier: Modifier = Modifier) {
    if (!isYarn) return
    val path = remember { Path() }
    Spacer(modifier.fillMaxWidth().height(10.dp).drawBehind { drawGreca(path, 1f, Offset.Zero, size, Yarns.heat, Color.Transparent) })
}

/** The figure of something, to find it at a glance. It says nothing that isn't written beside it. */
@Composable
fun Badge(which: Int, size: Dp, modifier: Modifier = Modifier, isQuiet: Boolean = false) {
    if (!isYarn) return
    val yarn = if (isQuiet) Yarns.Gray else Yarns.party[which % Yarns.party.size]
    Spacer(modifier.size(size).drawWithCache {
        val sprite = Sprite.of(this, this.size) { drawBadge(Motif.of(which), yarn) }
        onDrawBehind { with(sprite) { draw(center) } }
    })
}

private fun DrawScope.drawBadge(motif: Motif, yarn: Yarn) {
    windYarn(Path().apply { addOval(Rect(Offset.Zero, size)) }, listOf(yarn.base to 2, yarn.deep to 1), Yarns.Ink, 1.6.dp.toPx())
    val side = size.minDimension * 0.52f
    drawPath(motif.path(side).apply { translate(center) }, yarn.light)
    drawMotifDetail(motif, center, side, Yarns.Ink)
}

/** The axolotl of the icon, in a sun of yarn. */
@Composable
fun Emblem(modifier: Modifier) {
    val axolotl = picture(R.drawable.axolotl)
    Canvas(modifier) {
        val path = Path()
        val radius = size.minDimension * 0.36f
        for ((part, colors) in listOf(1f to (Yarns.Pink.base to Yarns.Turquoise.base), 0.6f to (Yarns.Yellow.base to Yarns.Cream))) for (ray in 0 until 18) {
            val angle = ray * 2f * PI.toFloat() / 18
            val long = size.minDimension * 0.075f
            path.petal(center + Offset(cos(angle), sin(angle)) * (radius + long * 0.8f), long * part, angle)
            drawPath(path, if (ray % 2 == 0) colors.first else colors.second)
        }
        listOf(Yarns.Ink, Yarns.Red.deep, Yarns.Red.base, Yarns.Orange.base, Yarns.Yellow.base, Yarns.Turquoise.base, Yarns.Blue.deep, Yarns.Purple.deep)
            .forEachIndexed { index, color -> drawCircle(color, radius * (1f - 0.055f * index)) }
        val wide = radius * 1.5f
        val tall = wide * axolotl.height / axolotl.width
        drawImage(
            axolotl, dstOffset = IntOffset((center.x - wide / 2).toInt(), (center.y - tall / 2).toInt()), dstSize = IntSize(wide.toInt(), tall.toInt()), filterQuality = FilterQuality.Medium
        )
    }
}
