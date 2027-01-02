package com.jehutyx.apps.trvehero.ui.game

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.data.game.BackupRepository
import com.jehutyx.apps.trvehero.data.game.Restored
import com.jehutyx.apps.trvehero.data.game.Saved
import com.jehutyx.apps.trvehero.data.game.SongHitsRepository
import com.jehutyx.apps.trvehero.data.prefs.Languages
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.theme.Neon
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.launch

/** What the last backup, or its return, came to. */
sealed interface BackupPhase {
    data object Idle : BackupPhase
    data object Working : BackupPhase
    data class Done(val saved: Saved?) : BackupPhase
    data class Back(val restored: Restored) : BackupPhase
}

@HiltViewModel
class BackupViewModel @Inject constructor(private val backup: BackupRepository, private val songHits: SongHitsRepository) : ViewModel() {
    var phase by mutableStateOf<BackupPhase>(BackupPhase.Idle)
        private set

    /** How many songs have their rhythm in the phone. Null until it is known. */
    var count by mutableStateOf<Int?>(null)
        private set

    init {
        viewModelScope.launch { count = songHits.files().size }
    }

    fun save(to: Uri) = work { BackupPhase.Done(backup.save(to)) }

    fun restore(from: Uri) = work { BackupPhase.Back(backup.restore(from)) }

    private fun work(what: suspend () -> BackupPhase) {
        if (phase == BackupPhase.Working) return
        phase = BackupPhase.Working
        viewModelScope.launch {
            phase = what()
            count = songHits.files().size
        }
    }
}

/** To take all that the game keeps out of the phone, and to bring it back. */
@Composable
fun BackupScreen(viewModel: BackupViewModel, onBack: () -> Unit) {
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { it?.let(viewModel::save) }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel::restore) }
    val context = LocalContext.current
    val language = (viewModel.phase as? BackupPhase.Back)?.restored?.game?.language
    LaunchedEffect(language) { if (language != null) Languages.choose(context, language, onKept = { (context as? Activity)?.recreate() }) }
    val count = viewModel.count ?: return
    Page(stringResource(R.string.backup_title), onBack) {
        item { Hero("$count", Modifier.padding(top = 8.dp, bottom = 24.dp).neonCard(), unit = stringResource(R.string.backup_count)) }
        item { Column(Modifier, Arrangement.spacedBy(8.dp)) { for (text in listOf(R.string.backup_what, R.string.backup_how)) Hint(stringResource(text)) } }
        item {
            Column(Modifier.padding(vertical = 32.dp), Arrangement.spacedBy(12.dp)) {
                Choice(stringResource(R.string.backup_save), isMain = true, icon = Icons.Outlined.Save) { saver.launch("trve-hero-${LocalDate.now()}.zip") }
                Choice(stringResource(R.string.backup_restore), color = Neon.Marigold, icon = Icons.Outlined.Restore) { opener.launch(ZIPS) }
            }
        }
        item {
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(8.dp)) { for (line in viewModel.phase.lines()) Text(line, Modifier.neonPanel(), viewModel.phase.color)}
        }
    }
}

/** Whether it went well, at a glance. */
private val BackupPhase.color: Color
    get() = when (this) {
        BackupPhase.Idle, BackupPhase.Working -> Neon.Text
        is BackupPhase.Done -> if (saved == null) Neon.Peyote else Neon.Green
        is BackupPhase.Back -> if (restored.isDamaged) Neon.Peyote else Neon.Green
    }

@Composable
private fun BackupPhase.lines(): List<String> = when (this) {
    BackupPhase.Idle -> emptyList()
    BackupPhase.Working -> listOf(stringResource(R.string.backup_working))
    is BackupPhase.Done -> listOf(if (saved == null) stringResource(R.string.backup_not_saved) else stringResource(R.string.backup_saved, saved.careers, saved.records, saved.rhythms, saved.edited))
    is BackupPhase.Back -> buildList {
        val nothing = restored.rhythms + restored.old + restored.edited + restored.kept == 0 && restored.game == null
        if (restored.isDamaged) add(stringResource(if (nothing) R.string.backup_not_one else R.string.backup_damaged))
        if (!nothing || !restored.isDamaged) add(stringResource(R.string.backup_restored, restored.rhythms, restored.edited))
        restored.game?.let { game ->
            add(stringResource(R.string.backup_restored_game, game.careers, game.records))
            if (game.same > 0) add(stringResource(R.string.backup_same, game.same))
            if (game.away > 0) add(stringResource(R.string.backup_away, game.away))
            add(stringResource(R.string.backup_calibrate))
        }
        if (restored.kept > 0) add(stringResource(R.string.backup_kept, restored.kept))
        if (restored.old > 0) add(stringResource(R.string.backup_old, restored.old))
    }
}

/** Not all the apps with files call them the same. */
private val ZIPS = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
