package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.game.said
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** Those who fell in a battle and will not be in the concert, and what raises them. Nothing if all of them stand. */
@Composable
internal fun FallenCard(band: Band, onRaise: (Post) -> Unit) {
    if (band.fallen.isEmpty()) return
    Column(Modifier.neonPanel(), Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            BeerIcon(Modifier.size(24.dp, 42.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.fallen), color = Neon.Marigold, style = MaterialTheme.typography.titleMedium)
                Hint(if (band.beers > 0) pluralStringResource(R.plurals.beer_count, band.beers, band.beers) else stringResource(R.string.beer_none))
            }
        }
        for (post in Post.entries) if (post in band.fallen) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(band.lineup.of(post).name)
                Hint(post.said())
            }
            SmallButton(stringResource(R.string.beer_give), color = Neon.Solar, isEnabled = band.beers > 0) { onRaise(post) }
        }
    }
}

/** A big brown bottle, in dots. */
private val Bottle = listOf(
    "...ww...", "...rr...", "...bb...", "...bl...", "...bl...", "..bbbl..", ".bbbbbl.", ".bbbbbl.", ".yyyyyy.", ".yrryyy.", ".yrrryy.", ".yyyyyy.", ".bbbbbl.", ".bbbbbl.", ".bbbbbl.", ".dddddd."
)
private val Glass = mapOf('w' to Color(0xFFF2F2F2), 'r' to Color(0xFFE0102A), 'b' to Color(0xFF8A4A16), 'l' to Color(0xFFD08A3C), 'y' to Color(0xFFFFD23F), 'd' to Color(0xFF55290A))

@Composable
internal fun BeerIcon(modifier: Modifier = Modifier) = Canvas(modifier) {
    val dot = minOf(size.width / 8f, size.height / Bottle.size).toInt().coerceAtLeast(1).toFloat()
    val corner = Offset(((size.width - 8 * dot) / 2).toInt().toFloat(), size.height - Bottle.size * dot)
    Bottle.forEachIndexed { row, dots -> dots.forEachIndexed { column, name -> Glass[name]?.let { drawRect(it, corner + Offset(column * dot, row * dot), Size(dot, dot)) } } }
}
