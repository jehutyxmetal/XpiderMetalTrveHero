package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Level
import com.jehutyx.apps.trvehero.ui.components.Stars
import com.jehutyx.apps.trvehero.ui.components.beadFrame
import com.jehutyx.apps.trvehero.ui.components.detail
import com.jehutyx.apps.trvehero.ui.components.lit
import com.jehutyx.apps.trvehero.ui.theme.Neon

/**
 * A song in a [Poster].
 *
 * @property rating how hard it is, from 1 to 5. Null if nobody has listened to it yet
 * @property stars the ones that it got in this concert. Null if it was not played
 */
data class PosterSong(val track: Track, val rating: Int?, val stars: Int? = null, val isNext: Boolean = false)

/** Which one of its place it is. */
@Composable
fun Gig.said(): String = if (isMain) stringResource(R.string.gig_number, number + 1) else stringResource(R.string.gig_street)

/** What a concert is called, by the genre that it is about. Null if it is about none. The same concert has always the same name. */
@Composable
fun gigName(gig: Gig, theme: String): String? {
    if (theme.isEmpty() || !gig.isMain) return null
    val names = stringArrayResource(R.array.gig_names)
    return names[Gig.all.indexOf(gig) % names.size].format(theme).replaceFirstChar(Char::titlecase)
}

/** The songs of a concert, as the poster at the door of the place. */
@Composable
fun Poster(gig: Gig, theme: String, songs: List<PosterSong>, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth().beadFrame().background(Neon.Panel, RoundedCornerShape(16.dp)).padding(horizontal = 18.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    val place = "${stringResource(gig.venue.label)} · ${gig.said()}"
    val name = gigName(gig, theme)
    if (name != null) Label(place, color = Neon.Turquoise)
    Text(
        (name ?: place).uppercase(), Modifier.padding(top = 6.dp, bottom = 12.dp).semantics { heading() }, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineMedium.lit(), maxLines = 3, overflow = TextOverflow.Ellipsis
    )
    songs.forEachIndexed { index, song -> PosterRow(index + 1, song) }
}

@Composable
private fun PosterRow(number: Int, song: PosterSong) = Row(
    Modifier.fillMaxWidth().then(if (song.isNext) Modifier.background(Neon.Solar.copy(alpha = 0.16f), RoundedCornerShape(10.dp)) else Modifier).padding(horizontal = 8.dp, vertical = 7.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    val color = if (song.isNext) Neon.Solar else if (song.stars != null) MaterialTheme.colorScheme.onSurfaceVariant else Neon.Text
    Text("$number", Modifier.widthIn(min = 18.dp), Neon.Peyote, style = MaterialTheme.typography.titleLarge)
    Column(Modifier.weight(1f)) {
        if (song.isNext) Label(stringResource(R.string.gig_now_next), color = Neon.Solar)
        Text(song.track.title, color = color, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(song.track.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (song.stars != null) Stars(song.stars, stringResource(R.string.stars_said, song.stars))
    else if (song.rating != null) Level(song.rating, stringResource(R.string.difficulty_said, song.rating))
}
