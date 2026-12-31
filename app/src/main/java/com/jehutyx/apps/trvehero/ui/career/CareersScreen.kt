package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.data.career.Career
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
                Choice(stringResource(R.string.careers_delete), color = Neon.Crimson) {
                    viewModel.delete(career.band)
                    leaving = null
                }
                Choice(stringResource(R.string.careers_keep)) { leaving = null }
            }
        }
    }
    Page(stringResource(R.string.careers), onBack) {
        items(careers, key = { it.band.id }) { career ->
            CareerRow(career, isPlayed = career === careers.first(), onOpen = { viewModel.open(career.band, onOpened) }, onDelete = { leaving = career.band.id })
        }
        item { Choice(stringResource(R.string.careers_new), Modifier.padding(top = 32.dp), isMain = true, onClick = onNew) }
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
internal fun SetupScreen(viewModel: CareerViewModel, band: Band, state: CareerState, onOpenBand: () -> Unit, onOpenCareers: () -> Unit, onBack: () -> Unit) {
    val chosen by viewModel.chosen.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var first by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val gig = opened?.let(Gig::of)
    if (gig != null && tracks.isNotEmpty()) SongsSheet(tracks, first, onDone = {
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
    Page(stringResource(R.string.career_songs), onBack) {
        item {
            Row(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                BandFace(band.image, band.logo, band.color, Modifier.size(72.dp), corner = 10.dp, inside = 10.dp)
                Text(band.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Hint(stringResource(R.string.setup_how))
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
                            Text(stringResource(R.string.gig_number, number + 1))
                            Text(
                                songs?.joinToString(" · ") { it.title } ?: stringResource(if (venue == Venue.FESTIVAL) R.string.setup_chance_festival else R.string.setup_chance),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (songs != null) Tag("${songs.size}", Neon.Green)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(16.dp)) {
                if (state.pool.wanted == 0) Text(stringResource(R.string.career_no_songs))
                Hint(stringResource(R.string.setup_last))
                Choice(stringResource(R.string.career_start), isMain = true) { viewModel.start() }
                Choice(stringResource(R.string.band_edit), onClick = onOpenBand)
                Choice(stringResource(R.string.careers), color = Neon.Marigold, onClick = onOpenCareers)
            }
        }
    }
}
