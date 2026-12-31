package com.jehutyx.apps.trvehero.ui.career

import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.career.Gear
import com.jehutyx.apps.trvehero.core.career.GearKind
import com.jehutyx.apps.trvehero.core.career.Logo
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.data.career.BandImages
import com.jehutyx.apps.trvehero.ui.components.beadFrame
import com.jehutyx.apps.trvehero.ui.theme.Neon
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@get:StringRes
internal val Venue.label: Int
    get() = when (this) {
        Venue.GARAGE -> R.string.venue_garage
        Venue.BAR -> R.string.venue_bar
        Venue.CLUB -> R.string.venue_club
        Venue.THEATER -> R.string.venue_theater
        Venue.ARENA -> R.string.venue_arena
        Venue.FESTIVAL -> R.string.venue_festival
    }

@get:StringRes
internal val BandColor.label: Int
    get() = when (this) {
        BandColor.RED -> R.string.color_red
        BandColor.WHITE -> R.string.color_white
        BandColor.YELLOW -> R.string.color_yellow
        BandColor.GREEN -> R.string.color_green
        BandColor.BLUE -> R.string.color_blue
    }

@get:StringRes
internal val GearKind.label: Int
    get() = when (this) {
        GearKind.GUITAR -> R.string.gear_guitars
        GearKind.DRUMS -> R.string.gear_drums
        GearKind.BACKDROP -> R.string.gear_backdrops
    }

@get:StringRes
internal val Gear.label: Int
    get() = when (this) {
        Gear.ARROW -> R.string.gear_arrow
        Gear.CLASSIC -> R.string.gear_classic
        Gear.SPIKES -> R.string.gear_spikes
        Gear.TWO_NECKS -> R.string.gear_two_necks
        Gear.ONE_KICK -> R.string.gear_one_kick
        Gear.TWO_KICKS -> R.string.gear_two_kicks
        Gear.GONG -> R.string.gear_gong
        Gear.BARS -> R.string.gear_bars
        Gear.RAYS -> R.string.gear_rays
        Gear.WEB -> R.string.gear_web
        Gear.RINGS -> R.string.gear_rings
    }

@Composable
internal fun LogoView(logo: Logo, color: BandColor, modifier: Modifier) {
    val off = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) { drawLogo(logo, Color(color.argb), off) }
}

/** Each dot is a glass bead, with its light. */
private fun DrawScope.drawLogo(logo: Logo, color: Color, off: Color) {
    val gap = size.minDimension / Logo.SIDE
    for (row in 0 until Logo.SIDE) for (column in 0 until Logo.SIDE) {
        val isOn = logo.isOn(column, row)
        val center = Offset((column + 0.5f) * gap, (row + 0.5f) * gap)
        drawCircle(if (isOn) color else off, gap * if (isOn) 0.42f else 0.2f, center)
        if (isOn) {
            drawCircle(lerp(color, Color.Black, 0.45f), gap * 0.14f, center)
            drawCircle(Color.White, gap * 0.09f, center - Offset(gap * 0.2f, gap * 0.2f), alpha = 0.7f)
        }
    }
}

/** The picture of the band, or its logo if it has none. */
@Composable
internal fun BandFace(image: String, logo: Logo, color: BandColor, modifier: Modifier, corner: Dp = 16.dp, inside: Dp = 24.dp) {
    val picture = bandPicture(image)
    val shape = RoundedCornerShape(corner)
    if (picture == null) LogoView(logo, color, modifier.beadFrame().background(Neon.Panel, shape).padding(inside))
    else Image(picture, stringResource(R.string.band_image), modifier.beadFrame().clip(shape), contentScale = ContentScale.Crop)
}

/** Null if there is none, or while it is read. */
@Composable
internal fun bandPicture(name: String): ImageBitmap? {
    val context = LocalContext.current
    var picture by remember(name) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(name) {
        if (name.isNotEmpty()) picture = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(File(BandImages.folderOf(context), name).path)?.asImageBitmap() }
    }
    return picture
}
