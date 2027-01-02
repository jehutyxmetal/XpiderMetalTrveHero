package com.jehutyx.apps.trvehero.ui.career

import android.content.res.Resources
import android.graphics.ImageDecoder
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.ui.game.Air
import com.jehutyx.apps.trvehero.ui.game.Backdrop
import com.jehutyx.apps.trvehero.ui.game.Hung
import com.jehutyx.apps.trvehero.ui.game.Sight
import com.jehutyx.apps.trvehero.ui.game.seenFrom
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import java.lang.ref.SoftReference
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The pictures of the places at half their size, which is enough for the menus. They are kept while there is memory. */
private val smallPlaces = ConcurrentHashMap<Backdrop, SoftReference<ImageBitmap>>()

private fun smallPlace(resources: Resources, backdrop: Backdrop): ImageBitmap = smallPlaces[backdrop]?.get()
    ?: ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, backdrop.picture)) { decoder, _, _ -> decoder.setTargetSampleSize(2) }.asImageBitmap()
        .also { smallPlaces[backdrop] = SoftReference(it) }

/**
 * The place of a concert, at its time and with its weather.
 *
 * @param sight which one of its many looks
 * @param isOpen in black and white if the band can't play there yet
 * @param top what is out of the screen over it, as a part of its height
 * @param isAlive whether its weather and its lights move. Nothing moves if the player doesn't want it to
 */
@Composable
internal fun PlaceView(gig: Gig, sight: Int, modifier: Modifier = Modifier, isOpen: Boolean = true, isAlive: Boolean = false, fadesTo: Color? = null, top: Float = 0f) {
    val backdrop = Backdrop.of(gig.venue) ?: return
    val seen = remember(gig, sight) { Sight.of(gig, sight) }
    val atmosphere = seen.atmosphere
    val resources = LocalContext.current.resources
    val picture by produceState(smallPlaces[backdrop]?.get(), backdrop) {
        // The story goes from one place to another: until the new one is read, the one before stays
        value = smallPlaces[backdrop]?.get() ?: withContext(Dispatchers.IO) { smallPlace(resources, backdrop) }
    }
    val moves = isAlive && isOpen && LocalMoves.current
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(moves) { while (moves) withFrameMillis { now = it } }
    val unit = with(LocalDensity.current) { 1.dp.toPx() }
    val air = remember(seen, unit) { Air(atmosphere, Air.countOf(if (isAlive) StageQuality.MEDIUM else StageQuality.LOW), unit) }
    Spacer(modifier.clipToBounds().drawWithCache {
        // The strings go from side to side, over who stands there
        val hung = Hung(seen.dress, Rect(Offset(0f, size.height * top), Size(size.width, size.height * (1f - top) * 0.5f)))
        onDrawBehind {
            val image = picture ?: return@onDrawBehind
            val scale = maxOf(size.width / image.width, size.height / image.height) * seen.near
            val drawn = Size(image.width * scale, image.height * scale)
            // Its middle, and what stands on the ground
            val left = (size.width / 2 - backdrop.focusOf(seen) * drawn.width).coerceIn(size.width - drawn.width, 0f)
            val top = (size.height * 0.84f - backdrop.ground * drawn.height).coerceIn(size.height - drawn.height, 0f)
            val area = Rect(Offset(left, top), drawn)
            seenFrom(seen.isMirrored, area) { drawImage(
                image, dstOffset = IntOffset(left.toInt(), top.toInt()), dstSize = IntSize(drawn.width.toInt() + 1, drawn.height.toInt() + 1),
                colorFilter = if (isOpen) atmosphere.filter else Shut, alpha = if (isOpen) 1f else 0.45f
            ) }
            if (isOpen) {
                val beat = now / 560f
                val pulse = if (moves) (0.5f + 0.5f * sin(beat * 2f * PI.toFloat())) else 0f
                with(air) {
                    drawLamps(backdrop, area, beat, pulse, energy = 0.5f, seen.isMirrored)
                    with(hung) { drawHung(now.toFloat(), pulse, isCalm = !moves) }
                    drawWeather(Rect(Offset.Zero, size), now.toFloat(), energy = 0.5f, isCalm = !moves)
                }
            }
            if (fadesTo != null) drawRect(Brush.verticalGradient(0.35f to Color.Transparent, 1f to fadesTo))
        }
    })
}

private val Shut = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
