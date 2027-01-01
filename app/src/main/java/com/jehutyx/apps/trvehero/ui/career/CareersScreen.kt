package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapHoriz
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.SongLength
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.data.career.Career
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Badge
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.components.SongsSheet
import com.jehutyx.apps.trvehero.ui.components.Tag
import com.jehutyx.apps.trvehero.ui.components.neonRow
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** All the careers, the one that is played first. */
@Composable
fun CareersScreen(viewModel: CareerViewModel, onOpened: () -> Unit, onNew: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val careers = state?.careers ?: return
    var leaving by rememberSaveable { mutableStateOf<Int?>(null) }
    careers.find { it.band.id == leaving }?.let { career ->
        Sheet(stringResource(R.string.careers_delete), Neon.Crimson, { leaving = null }) {
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.careers_delete_why, career.band.name, career.stars))
                Choice(stringResource(R.string.careers_delete), color = Neon.Crimson, icon = Icons.Outlined.Delete) {
                    viewModel.delete(career.band)
                    leaving = null
                }
                Choice(stringResource(R.string.careers_keep), icon = Icons.Outlined.Close) { leaving = null }
            }
        }
    }
    Page(stringResource(R.string.careers), onBack, footer = { Choice(stringResource(R.string.careers_new), isMain = true, icon = Icons.Outlined.Add, onClick = onNew) }) {
        items(careers, key = { it.band.id }) { career ->
            CareerRow(career, isPlayed = career === careers.first(), onOpen = { viewModel.open(career.band, onOpened) }, onDelete = { leaving = career.band.id })
        }
    }
}

@Composable
private fun CareerRow(career: Career, isPlayed: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(vertical = 6.dp).neonRow(onClick = onOpen).padding(12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically
) {
    val band = career.band
    BandFace(band.image, band.logo, band.color, Modifier.size(72.dp), corner = 10.dp, inside = 10.dp)
    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        Text(band.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Hint(
            if (!band.hasStarted) stringResource(R.string.careers_not_started)
            // Each number stays with its name
            else listOf(stringResource(R.string.career_stars, career.stars), stringResource(R.string.career_fans, band.fans.withThousands()), stringResource(R.string.career_money, band.money.withThousands()))
                .joinToString(" · ") { it.replace(' ', '\u00A0') }
        )
        if (isPlayed) Tag(stringResource(R.string.careers_now), Neon.Green)
    }
    RoundButton(Icons.Outlined.Delete, stringResource(R.string.careers_delete), color = Neon.Crimson, onClick = onDelete)
}

/** The songs of all the concerts, which are chosen only here: once the career begins, they stay. */
@Composable
internal fun SetupScreen(viewModel: CareerViewModel, band: Band, state: CareerState, onOpenBand: () -> Unit, onOpenCareers: () -> Unit, onOpenStory: () -> Unit, onBack: () -> Unit) {
    val chosen by viewModel.chosen.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val themes by viewModel.themes.collectAsStateWithLifecycle()
    val ratings by viewModel.ratings.collectAsStateWithLifecycle()
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var first by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val gig = opened?.let(Gig::of)
    // One of those that were chosen may be in a folder that is not in the game any more
    val shown = remember(tracks, chosen, gig) { (tracks + chosen[gig].orEmpty()).distinctBy { it.id } }
    if (gig != null && tracks.isNotEmpty()) SongsSheet(shown, first, ratings, onDone = {
        viewModel.setSongs(gig, it)
        opened = null
    }, onDismiss = { opened = null })
    fun open(gig: Gig) {
        val before = chosen[gig]
        if (before != null) {
            first = before.map { it.id }
            opened = gig.key
        } else viewModel.suggest(gig) {
            first = it
            opened = gig.key
        }
    }
    val footer: @Composable ColumnScope.() -> Unit = {
        Hint(stringResource(R.string.setup_last))
        Choice(stringResource(R.string.career_start), isMain = true, icon = Icons.Outlined.PlayArrow) { viewModel.start { if (state.chapter != null) onOpenStory() } }
    }
    Page(stringResource(R.string.career_songs), onBack, footer = footer) {
        item {
            Row(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                BandFace(band.image, band.logo, band.color, Modifier.size(72.dp), corner = 10.dp, inside = 10.dp)
                Text(band.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            ActionRow(listOf(
                Action(Icons.Outlined.Groups, stringResource(R.string.band_edit), onClick = onOpenBand),
                Action(Icons.Outlined.SwapHoriz, stringResource(R.string.careers), Neon.Marigold, onClick = onOpenCareers)
            ), Modifier.padding(bottom = 12.dp))
            Hint(stringResource(R.string.setup_how))
            if (band.songLength != SongLength.ANY) Hint(stringResource(R.string.setup_length, band.songLength.minutes), Modifier.padding(top = 8.dp))
            if (state.pool.wanted == 0) Text(stringResource(R.string.career_no_songs), Modifier.padding(top = 12.dp))
        }
        Venue.entries.forEach { venue ->
            item(key = venue.name) {
                Row(Modifier.padding(top = 28.dp, bottom = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Badge(venue.ordinal, 36.dp)
                    Text(stringResource(venue.label).uppercase(), Modifier.semantics { heading() }, Neon.Solar, style = MaterialTheme.typography.headlineSmall)
                }
                for (number in 0 until Gig.IN_EACH) {
                    val one = Gig(venue, number)
                    val songs = chosen[one]
                    Row(Modifier.padding(vertical = 4.dp).neonRow { open(one) }.padding(horizontal = 14.dp, vertical = 8.dp).heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(gigName(one, themes[one].orEmpty()) ?: stringResource(R.string.gig_number, number + 1))
                            Text(
                                songs?.joinToString(" · ") { it.title } ?: stringResource(R.string.setup_chance, one.songs),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (songs != null) Tag("${songs.size}", Neon.Green)
                    }
                }
            }
        }
    }
}
