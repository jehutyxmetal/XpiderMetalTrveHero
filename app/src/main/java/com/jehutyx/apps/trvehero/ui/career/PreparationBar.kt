package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.data.career.Preparation
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SegmentBar
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlinx.coroutines.flow.StateFlow

/** Under any screen but the stage: how the songs for the concerts are going, and then that they can be played. */
@Composable
fun PreparationBar(state: Preparation, progress: StateFlow<Float>, onPlay: () -> Unit, onClose: () -> Unit) {
    if (state == Preparation.None) return
    Column(
        Modifier.fillMaxWidth().background(Neon.Panel).drawBehind { drawRect(if (state == Preparation.Ready) Neon.Green else Neon.Turquoise, size = size.copy(height = 2.dp.toPx())) }
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 24.dp, vertical = 12.dp),
        Arrangement.spacedBy(8.dp)
    ) {
        if (state is Preparation.Working) {
            val song by progress.collectAsStateWithLifecycle()
            Label(stringResource(R.string.songs_preparing, state.done, state.wanted), color = Neon.Turquoise)
            SegmentBar({ (state.done + song) / state.wanted })
            Hint(stringResource(R.string.songs_preparing_desc))
        } else Row(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Text(stringResource(R.string.songs_ready), Modifier.weight(1f))
            SmallButton(stringResource(R.string.songs_ready_play).uppercase(), color = Neon.Green, icon = Icons.Outlined.PlayArrow, onClick = onPlay)
            RoundButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = onClose)
        }
    }
}
