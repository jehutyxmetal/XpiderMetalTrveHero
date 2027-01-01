package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.data.db.GameRecordEntity
import com.jehutyx.apps.trvehero.data.game.GameRecordsRepository
import com.jehutyx.apps.trvehero.data.game.SongRecord
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.SongLabel
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Null until they are read. */
@HiltViewModel
class GameRecordsViewModel @Inject constructor(records: GameRecordsRepository) : ViewModel() {
    val songs: StateFlow<List<SongRecord>?> = records.songs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun GameRecordsScreen(viewModel: GameRecordsViewModel, onBack: () -> Unit) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val all = songs ?: return
    val best = all.maxByOrNull { it.best.score }
    Page(stringResource(R.string.records_title), onBack) {
        if (best == null) return@Page item { Hint(stringResource(R.string.records_none)) }
        item { Hero(best.best.score.withThousands(), Modifier.padding(top = 8.dp, bottom = 24.dp).neonCard(), unit = best.track.title) }
        items(all, key = { "${it.track.id}/${it.best.level}" }) { record ->
            Column(Modifier.padding(vertical = 4.dp).neonPanel()) {
                SongLabel(record.track.title, record.part(), record.track.albumArtUri, Modifier.fillMaxWidth().padding(top = 0.dp), end = record.best.score.withThousands())
                Label(record.best.summary(), Modifier.padding(start = 64.dp, top = 4.dp, bottom = 0.dp))
            }
        }
    }
}

@Composable
internal fun SongRecord.part(): String =
    listOfNotNull(stringResource(instrument.label), stringResource(level.label), frets.said(), style.said(), if (isEdited) stringResource(R.string.editor_edited) else null).joinToString(" · ")

@Composable
internal fun GameRecordEntity.summary(): String =
    "${(accuracy * 100).roundToInt()} % · ${stringResource(R.string.game_best_combo)} ${bestCombo.withThousands()}"
