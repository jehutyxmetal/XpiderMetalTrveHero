package com.jehutyx.apps.trvehero.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.model.Track
import kotlin.math.min

/** Only one song, chosen by touching it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongPickerSheet(tracks: List<Track>, onPick: (Track) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight().imePadding().navigationBarsPadding()) {
            SearchField(query) { query = it }
            val words = query.trim()
            val shown = remember(tracks, words) {
                if (words.isEmpty()) tracks
                else tracks.filter { it.title.contains(words, true) || it.artist.contains(words, true) || it.album.contains(words, true) }
            }
            if (shown.isEmpty()) Hint(stringResource(R.string.no_songs), Modifier.padding(24.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                items(shown, key = { it.id }) { track ->
                    SongLabel(
                        track.title, "${track.artist} · ${track.album}", track.albumArtUri,
                        Modifier.fillMaxWidth().clickable { onPick(track) }.padding(horizontal = 24.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) = LineField(query, onChange, stringResource(R.string.search_hint), Modifier.padding(horizontal = 24.dp))

/** Something to write, over a line. */
@Composable
fun LineField(text: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleLarge) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        text, onChange, modifier.fillMaxWidth().semantics { contentDescription = hint }, textStyle = style.copy(color = colors.onBackground), singleLine = true, cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Column {
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), Alignment.CenterStart) {
                    if (text.isEmpty()) Text(hint, color = colors.onSurfaceVariant, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                HorizontalDivider(color = if (text.isEmpty()) colors.outline else colors.onBackground)
            }
        }
    )
}

@Composable
fun SongLabel(title: String, detail: String, coverUri: String?, modifier: Modifier = Modifier, end: String? = null) {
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
        if (end != null) Text(end, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
