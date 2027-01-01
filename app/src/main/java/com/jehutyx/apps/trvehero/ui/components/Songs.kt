package com.jehutyx.apps.trvehero.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Genres
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.core.util.DurationFormatter
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.game.RecentGame
import com.jehutyx.apps.trvehero.ui.game.part
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.min

/** Only one song, chosen by touching it. The [recent] ones are first, until something is searched. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongPickerSheet(tracks: List<Track>, recent: List<RecentGame>, ratings: Map<Long, Int>, onPick: (Track) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    Sheet(stringResource(R.string.game_pick_song), Neon.Green, onDismiss) {
        Column(Modifier.fillMaxHeight().imePadding().navigationBarsPadding()) {
            SearchField(query) { query = it }
            val words = query.trim()
            val shown = remember(tracks, words) {
                if (words.isEmpty()) tracks
                else tracks.filter { it.title.contains(words, true) || it.artist.contains(words, true) || it.album.contains(words, true) }
            }
            if (shown.isEmpty()) Hint(stringResource(R.string.no_songs), Modifier.padding(24.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                if (words.isEmpty() && recent.isNotEmpty()) {
                    item { Label(R.string.game_recent, Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 4.dp).semantics { heading() }) }
                    items(recent, key = { "recent ${it.track.id}" }) { game ->
                        SongLabel(
                            game.track.title, game.record?.part() ?: stringResource(R.string.game_never_finished), game.track.albumArtUri,
                            Modifier.songRow { onPick(game.track) }, end = game.record?.best?.score?.withThousands()
                        )
                    }
                    item { Label(R.string.game_all_songs, Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp).semantics { heading() }) }
                }
                items(shown, key = { it.id }) { track -> SongLabel(track.title, "${track.artist} · ${track.album}", track.albumArtUri, Modifier.songRow { onPick(track) }, rating = ratings[track.id]) }
            }
        }
    }
}

/** As many songs as wanted, in the order in which they are touched. The ones that were [chosen] are first. Without any, they will be by chance. */
@Composable
internal fun SongsSheet(tracks: List<Track>, chosen: List<Long>, ratings: Map<Long, Int>, onDone: (List<Long>) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf(chosen) }
    val sorted = remember(tracks) { tracks.sortedBy { track -> chosen.indexOf(track.id).let { if (it < 0) chosen.size else it } } }
    Sheet(stringResource(R.string.gig_choose), Neon.Green, onDismiss) {
        Column(Modifier.fillMaxHeight().imePadding().navigationBarsPadding()) {
            SearchField(query) { query = it }
            val words = query.trim()
            val shown = remember(sorted, words) { sorted.filter { track -> words.isEmpty() || listOf(track.title, track.artist, track.album, track.genre).any { it.contains(words, true) } } }
            if (shown.isEmpty()) Hint(stringResource(R.string.no_songs), Modifier.padding(24.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                items(shown, key = { it.id }) { track ->
                    val place = picked.indexOf(track.id)
                    Row(
                        Modifier.semantics { toggleableState = ToggleableState(place >= 0) }.songRow { picked = if (place >= 0) picked - track.id else picked + track.id },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeonCheck(place >= 0, Modifier.padding(end = 14.dp))
                        SongLabel(track.title, track.detail, track.albumArtUri, Modifier.weight(1f), end = if (place >= 0) "${place + 1}" else null, rating = ratings[track.id])
                    }
                }
            }
            Choice(if (picked.isEmpty()) stringResource(R.string.gig_songs_none) else stringResource(R.string.gig_songs_done, picked.size), Modifier.padding(horizontal = 24.dp, vertical = 12.dp), isMain = true, icon = Icons.Outlined.Check) { onDone(picked) }
        }
    }
}

/** With how long it is and its genre, which is what the concerts look at. */
internal val Track.detail: String get() = listOfNotNull(DurationFormatter.formatMs(durationMs), artist, genre.takeIf { Genres.of(it).isNotEmpty() }).joinToString(" · ")

@Composable
private fun Modifier.songRow(onClick: () -> Unit): Modifier =
    padding(horizontal = 24.dp, vertical = 4.dp).neonRow(onClick = onClick).padding(10.dp)

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) = LineField(query, onChange, stringResource(R.string.search_hint), Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp))

/** Something to write, in a frame that shines while it is written. */
@Composable
fun LineField(text: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val touches = remember { MutableInteractionSource() }
    val isFocused by touches.collectIsFocusedAsState()
    val neon = MaterialTheme.typography.bodyLarge.copy(color = Neon.Text)
    BasicTextField(
        text, onChange, modifier.fillMaxWidth().semantics { contentDescription = hint }, textStyle = neon, singleLine = true, interactionSource = touches, cursorBrush = SolidColor(Neon.Turquoise),
        decorationBox = { field ->
            Box(Modifier.fillMaxWidth().neonField(isFocused).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp), Alignment.CenterStart) {
                if (text.isEmpty()) Text(hint, color = Neon.Hint, style = neon, maxLines = 1, overflow = TextOverflow.Ellipsis)
                field()
            }
        }
    )
}

/** @param rating how hard it is, from 1 to 5. Null if it is not known */
@Composable
fun SongLabel(title: String, detail: String, coverUri: String?, modifier: Modifier = Modifier, end: String? = null, rating: Int? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        TrackArtwork(coverUri, 48.dp, 4.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        if (rating != null) Level(rating, stringResource(R.string.difficulty_said, rating), Modifier.padding(start = 12.dp))
        if (end != null) Text(end, Modifier.padding(start = 12.dp), Neon.Solar, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun TrackArtwork(uri: String?, size: Dp, cornerRadius: Dp, modifier: Modifier = Modifier) = CoverSquare(uri, cornerRadius, modifier.size(size))

/** As big as [modifier] says. */
@Composable
fun CoverSquare(uri: String?, cornerRadius: Dp, modifier: Modifier) = SubcomposeAsyncImage(
    model = uri,
    contentDescription = null,
    contentScale = ContentScale.Crop,
    modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(MaterialTheme.colorScheme.surfaceVariant),
    error = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
)
