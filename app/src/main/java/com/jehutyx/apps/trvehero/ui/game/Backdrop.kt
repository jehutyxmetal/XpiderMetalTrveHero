package com.jehutyx.apps.trvehero.ui.game

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Venue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The picture of a place, behind the band. All but [dim] are parts of the picture.
 *
 * @property focus what stays in the middle when the sides don't fit
 * @property ground where the buildings end and the floor begins: upright, the band stands there
 * @property sky what is out of the screen lying down, where only a strip fits over the stage
 * @property dim how much darker it is, for the notes and the band to be seen over it. More by day
 * @property isWritten there is something to read in it, so it can't be mirrored
 */
internal enum class Backdrop(@param:DrawableRes val picture: Int, val focus: Float, val ground: Float, val sky: Float, val dim: Float, val isWritten: Boolean = false) {
    GARAGE(R.drawable.stage_garage, focus = 0.5f, ground = 0.48f, sky = 0.12f, dim = 0.10f),
    BAR(R.drawable.stage_bar, focus = 0.504f, ground = 0.82f, sky = 0.2f, dim = 0.16f, isWritten = true),
    CLUB(R.drawable.stage_club, focus = 0.36f, ground = 0.82f, sky = 0.04f, dim = 0.22f),
    THEATER(R.drawable.stage_theater, focus = 0.45f, ground = 0.73f, sky = 0.02f, dim = 0.22f, isWritten = true),
    ARENA(R.drawable.stage_arena, focus = 0.5f, ground = 0.53f, sky = 0.06f, dim = 0.06f),
    FESTIVAL(R.drawable.stage_festival, focus = 0.5f, ground = 0.64f, sky = 0.08f, dim = 0.10f, isWritten = true);

    /** Where the whole [picture] goes for its floor to be at [floor], with no hole at any side. */
    fun place(picture: Size, screen: Size, floor: Float, sight: Sight? = null): Rect {
        val isWide = screen.width > screen.height
        // It moves a little with the music
        val width = screen.width * (1f + 2 * SPARE)
        val scale = maxOf(width / picture.width, if (isWide) 0f else floor * (1f + SPARE) / (picture.height * ground)) * (sight?.near ?: 1f)
        val size = picture * scale
        val spare = screen.width * SPARE
        val left = (screen.width / 2 - focusOf(sight) * size.width).coerceAtLeast(screen.width + spare - size.width).coerceAtMost(-spare)
        return Rect(Offset(left, if (isWide) -sky * size.height else floor - ground * size.height), size)
    }

    /** What stays in the middle one time, from the side from where it is seen. */
    fun focusOf(sight: Sight?): Float = ((if (sight?.isMirrored == true) 1f - focus else focus) + (sight?.aside ?: 0f)).coerceIn(0f, 1f)

    companion object {
        const val SPARE = 0.02f

        /** A song out of the career still has the wall of dots. */
        fun of(venue: Venue?): Backdrop? = when (venue) {
            Venue.GARAGE -> GARAGE
            Venue.BAR -> BAR
            Venue.CLUB -> CLUB
            Venue.THEATER -> THEATER
            Venue.ARENA -> ARENA
            Venue.FESTIVAL -> FESTIVAL
            null -> null
        }
    }
}

/**
 * A place in two depths: the whole picture, and over it its ground alone, which moves more.
 *
 * @property near begins at [nearTop], a part of the picture, little by little
 */
internal class PlacePicture(val far: ImageBitmap, val near: ImageBitmap, val nearTop: Float) {
    companion object {
        /** How much of the picture the ground takes to begin. */
        private const val SOFT = 0.07f

        fun of(resources: Resources, backdrop: Backdrop): PlacePicture {
            val far = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, backdrop.picture))
            val top = ((backdrop.ground - SOFT) * far.height).toInt()
            val near = Bitmap.createBitmap(far.width, far.height - top, Bitmap.Config.ARGB_8888)
            val readable = far.copy(Bitmap.Config.ARGB_8888, false)
            Canvas(near).apply {
                drawBitmap(readable, 0f, -top.toFloat(), null)
                val soft = SOFT * far.height
                drawRect(0f, 0f, near.width.toFloat(), soft, Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, soft, android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK, Shader.TileMode.CLAMP)
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                })
            }
            readable.recycle()
            // As fast to draw as the other one
            val fast = near.copy(Bitmap.Config.HARDWARE, false)?.also { near.recycle() } ?: near
            return PlacePicture(far.asImageBitmap(), fast.asImageBitmap(), top / far.height.toFloat())
        }
    }
}

/** They are big, so they are read out of the thread that draws. Null until then. */
@Composable
internal fun backdropPicture(backdrop: Backdrop?): PlacePicture? {
    val resources = LocalContext.current.resources
    val image by produceState<PlacePicture?>(null, backdrop) {
        value = backdrop?.let { withContext(Dispatchers.IO) { PlacePicture.of(resources, it) } }
    }
    return image
}
