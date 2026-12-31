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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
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
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.theme.Neon

/**
 * The first screen of the game: its name, the career, a song, the records and the options.
 *
 * @param isSongMissing whether another app asked for one that is not here
 */
@Composable
internal fun GameHome(isSongMissing: Boolean, onPickSong: () -> Unit, onOpenCareer: () -> Unit, onOpenOptions: () -> Unit, onOpenRecords: () -> Unit, onExit: () -> Unit) = Column(Modifier.fillMaxSize()) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
        RoundButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = onExit)
    }
    val ways: @Composable () -> Unit = {
        if (isSongMissing) Label("[${stringResource(R.string.game_missing)}]", color = MaterialTheme.colorScheme.primary)
        Choice(stringResource(R.string.career), color = Neon.Crimson, onClick = onOpenCareer)
        Choice(stringResource(R.string.game_pick_song), isMain = true, onClick = onPickSong)
        Choice(stringResource(R.string.records_title), color = Neon.Solar, onClick = onOpenRecords)
        Choice(stringResource(R.string.options_title), onClick = onOpenOptions)
    }
    // The name takes what the buttons leave
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        if (maxWidth > maxHeight) Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 16.dp), Arrangement.spacedBy(32.dp), Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { Wordmark(Modifier, 120) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), Arrangement.spacedBy(16.dp)) { ways() }
        } else Column(Modifier.align(Alignment.TopCenter).widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 24.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Wordmark(Modifier, 120) }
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
