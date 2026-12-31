package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Emblem
import com.jehutyx.apps.trvehero.ui.components.GrecaLine
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SongLabel
import com.jehutyx.apps.trvehero.ui.components.isYarn

/**
 * The first screen of the game: the last songs, and a button for any other one.
 *
 * @param isSongMissing whether another app asked for one that is not here
 */
@Composable
internal fun GameHome(recent: List<RecentGame>?, isSongMissing: Boolean, onPick: (Track) -> Unit, onPickOther: () -> Unit, onOpenCareer: () -> Unit, onOpenRecords: () -> Unit, onOpenBackup: () -> Unit, onExit: () -> Unit) {
    val corner: @Composable (Modifier) -> Unit = { modifier ->
        Row(modifier, Arrangement.spacedBy(8.dp)) {
            RoundButton(Icons.Outlined.SaveAlt, stringResource(R.string.backup_title), onClick = onOpenBackup)
            RoundButton(Icons.Outlined.EmojiEvents, stringResource(R.string.records_title), onClick = onOpenRecords)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(0.8f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    RoundButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = onExit)
                    Wordmark(Modifier.padding(start = 8.dp, top = 16.dp, bottom = 24.dp), 64)
                    Ways(onOpenCareer, onPickOther)
                }
                Column(Modifier.weight(1f)) {
                    corner(Modifier.align(Alignment.End))
                    LazyColumn(Modifier.fillMaxSize()) { songs(recent, isSongMissing, onPick) }
                }
            }
        } else {
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 640.dp).fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.SpaceBetween) {
                    RoundButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = onExit)
                    corner(Modifier)
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 24.dp)) {
                    item { Wordmark(Modifier.padding(top = 32.dp, bottom = 48.dp), 96) }
                    songs(recent, isSongMissing, onPick)
                }
                GrecaLine(Modifier.padding(horizontal = 24.dp))
                Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) { Ways(onOpenCareer, onPickOther) }
            }
        }
    }
}

/** The name of the game, which is the same in all the languages. */
@Composable
internal fun Wordmark(modifier: Modifier, size: Int) {
    val name = stringResource(R.string.app_name)
    Column(modifier.clearAndSetSemantics { contentDescription = name; heading() }, Arrangement.spacedBy(8.dp)) {
        Label("Xpider Metal")
        if (isYarn) Row(verticalAlignment = Alignment.CenterVertically) {
            Hero("TRVE\nHERO", Modifier.weight(1f), size = size)
            Emblem(Modifier.size(if (size > 80) 148.dp else 112.dp))
        } else Hero("TRVE\nHERO", size = size)
    }
}

@Composable
private fun Ways(onOpenCareer: () -> Unit, onPickOther: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Choice(stringResource(R.string.career), onClick = onOpenCareer)
    Choice(stringResource(R.string.game_pick_song), isMain = true, onClick = onPickOther)
}

private fun LazyListScope.songs(recent: List<RecentGame>?, isSongMissing: Boolean, onPick: (Track) -> Unit) {
    if (isSongMissing) item { Label("[${stringResource(R.string.game_missing)}]", Modifier.padding(bottom = 24.dp), MaterialTheme.colorScheme.primary) }
    if (recent == null) return
    item { if (recent.isEmpty()) Hint(stringResource(R.string.game_home_empty)) else Label(R.string.game_recent, Modifier.padding(bottom = 8.dp)) }
    items(recent, key = { it.track.id }) { game ->
        SongLabel(
            game.track.title, game.record?.part() ?: stringResource(R.string.game_never_finished), game.track.albumArtUri,
            Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(game.track) }.padding(vertical = 10.dp), end = game.record?.best?.score?.withThousands()
        )
    }
}
