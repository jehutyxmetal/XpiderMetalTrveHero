package com.jehutyx.apps.trvehero.ui.game

import android.graphics.ImageDecoder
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
 */
internal enum class Backdrop(@param:DrawableRes val picture: Int, val focus: Float, val ground: Float, val sky: Float, val dim: Float) {
    GARAGE(R.drawable.stage_garage, focus = 0.5f, ground = 0.48f, sky = 0.12f, dim = 0.3f),
    CLUB(R.drawable.stage_club, focus = 0.36f, ground = 0.82f, sky = 0.04f, dim = 0.42f),
    THEATER(R.drawable.stage_theater, focus = 0.45f, ground = 0.73f, sky = 0.02f, dim = 0.42f),
    ARENA(R.drawable.stage_arena, focus = 0.5f, ground = 0.53f, sky = 0.06f, dim = 0.18f),
    FESTIVAL(R.drawable.stage_festival, focus = 0.5f, ground = 0.64f, sky = 0.08f, dim = 0.28f);

    /** Where the whole [picture] goes for its floor to be at [floor], with no hole at any side. */
    fun place(picture: Size, screen: Size, floor: Float): Rect {
        val isWide = screen.width > screen.height
        // It moves a little with the music
        val width = screen.width * (1f + 2 * SPARE)
        val scale = maxOf(width / picture.width, if (isWide) 0f else floor * (1f + SPARE) / (picture.height * ground))
        val size = picture * scale
        val spare = screen.width * SPARE
        val left = (screen.width / 2 - focus * size.width).coerceAtLeast(screen.width + spare - size.width).coerceAtMost(-spare)
        return Rect(Offset(left, if (isWide) -sky * size.height else floor - ground * size.height), size)
    }

    companion object {
        const val SPARE = 0.02f

        /** The bar, and a song out of the career, still have the wall of dots. */
        fun of(venue: Venue?): Backdrop? = when (venue) {
            Venue.GARAGE -> GARAGE
            Venue.CLUB -> CLUB
            Venue.THEATER -> THEATER
            Venue.ARENA -> ARENA
            Venue.FESTIVAL -> FESTIVAL
            Venue.BAR, null -> null
        }
    }
}

/** They are big, so they are read out of the thread that draws. Null until then. */
@Composable
internal fun backdropPicture(backdrop: Backdrop?): ImageBitmap? {
    val resources = LocalContext.current.resources
    val image by produceState<ImageBitmap?>(null, backdrop) {
        value = backdrop?.let { withContext(Dispatchers.IO) { ImageDecoder.decodeBitmap(ImageDecoder.createSource(resources, it.picture)).asImageBitmap() } }
    }
    return image
}
