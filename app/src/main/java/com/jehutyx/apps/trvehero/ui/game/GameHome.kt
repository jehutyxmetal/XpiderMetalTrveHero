package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.theme.Neon

/**
 * The first screen of the game: its name, the career, a song, the records, the bosses and the options.
 *
 * @param isSongMissing whether another app asked for one that is not here
 * @param isCalm whether nothing moves by itself
 */
@Composable
internal fun GameHome(isSongMissing: Boolean, isCalm: Boolean, onPickSong: () -> Unit, onOpenCareer: () -> Unit, onOpenOptions: () -> Unit, onOpenRecords: () -> Unit, onOpenBosses: () -> Unit, onExit: () -> Unit) = Column(Modifier.fillMaxSize()) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
        RoundButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = onExit)
    }
    val ways: @Composable () -> Unit = {
        if (isSongMissing) Label("[${stringResource(R.string.game_missing)}]", color = MaterialTheme.colorScheme.primary)
        Choice(stringResource(R.string.career), color = Neon.Crimson, icon = Icons.Outlined.EmojiEvents, onClick = onOpenCareer)
        Choice(stringResource(R.string.game_pick_song), isMain = true, icon = Icons.Outlined.MusicNote, onClick = onPickSong)
        ActionRow(listOf(
            Action(Icons.Outlined.Leaderboard, stringResource(R.string.records_title), Neon.Solar, onClick = onOpenRecords),
            Action(Icons.Outlined.SportsMma, stringResource(R.string.bosses_title), Neon.Crimson, onClick = onOpenBosses),
            Action(Icons.Outlined.Tune, stringResource(R.string.options_title), onClick = onOpenOptions)
        ))
    }
    // The name takes what the buttons leave
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        if (maxWidth > maxHeight) Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 16.dp), Arrangement.spacedBy(32.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Wordmark(Modifier, 120) }
                PixelParty(isCalm, Modifier.fillMaxWidth().height(this@BoxWithConstraints.maxHeight * 0.38f))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), Arrangement.spacedBy(16.dp)) { ways() }
        } else Column(Modifier.align(Alignment.TopCenter).widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 24.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Wordmark(Modifier, 120) }
            PixelParty(isCalm, Modifier.fillMaxWidth().height(this@BoxWithConstraints.maxHeight * 0.2f))
            Column(Modifier.padding(top = 16.dp, bottom = 32.dp), Arrangement.spacedBy(16.dp)) { ways() }
        }
    }
}

/** The name of the game, which is the same in all the languages. */
@Composable
internal fun Wordmark(modifier: Modifier, size: Int) {
    val name = stringResource(R.string.app_name)
    val said = modifier.clearAndSetSemantics { contentDescription = name; heading() }
    Box(said.fillMaxWidth(), Alignment.Center) {
        Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.heightIn(max = (size * 3).dp), contentScale = ContentScale.Fit)
    }
}
