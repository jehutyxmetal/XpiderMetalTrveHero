package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.RemoveDone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.library.MusicFolder
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.NeonCheck
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.neonRow
import com.jehutyx.apps.trvehero.ui.theme.Neon
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class FoldersViewModel @Inject constructor(library: LibraryRepository, private val settings: GameSettingsRepository) : ViewModel() {
    /** Null until they are read. */
    val folders: StateFlow<List<MusicFolder>?> = combine(library.all.filterNotNull(), settings.folders) { tracks, rules -> MusicFolder.tree(tracks.map { it.folder }, rules) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun set(folders: List<MusicFolder>, isOn: Boolean) {
        viewModelScope.launch { settings.changeFolders { rules -> folders.fold(rules) { made, folder -> made.set(folder.path, isOn) } } }
    }
}

/** Which folders of the phone the songs of the game come from. */
@Composable
fun FoldersScreen(viewModel: FoldersViewModel, onBack: () -> Unit) {
    val current by viewModel.folders.collectAsStateWithLifecycle()
    val folders = current ?: return
    // Alone it says little
    var opened by rememberSaveable { mutableStateOf(listOfNotNull(folders.singleOrNull()?.path)) }
    val songs = folders.sumOf { it.songs }
    val used = folders.sumOf { it.used }
    fun rows(of: List<MusicFolder>, depth: Int): List<Pair<MusicFolder, Int>> = of.flatMap { listOf(it to depth) + if (it.path in opened) rows(it.inside, depth + 1) else emptyList() }
    Page(stringResource(R.string.folders_title), onBack) {
        if (songs == 0) return@Page item { Hint(stringResource(R.string.folders_none)) }
        item {
            Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Text(stringResource(R.string.folders_used, used, songs), Modifier.weight(1f), if (used == 0) Neon.Peyote else Neon.Solar)
                RoundButton(Icons.Outlined.DoneAll, stringResource(R.string.folders_all), isEnabled = used < songs, color = Neon.Green) { viewModel.set(folders, isOn = true) }
                RoundButton(Icons.Outlined.RemoveDone, stringResource(R.string.folders_nothing), isEnabled = used > 0, color = Neon.Crimson) { viewModel.set(folders, isOn = false) }
            }
            Hint(stringResource(R.string.folders_why), Modifier.padding(bottom = 12.dp))
        }
        items(rows(folders, 0), key = { it.first.path }) { (folder, depth) ->
            val isOpen = folder.path in opened
            FolderRow(folder, depth, isOpen, onOpen = { opened = if (isOpen) opened - folder.path else opened + folder.path }) { viewModel.set(listOf(folder), isOn = folder.used < folder.songs) }
        }
    }
}

@Composable
private fun FolderRow(folder: MusicFolder, depth: Int, isOpen: Boolean, onOpen: () -> Unit, onChange: () -> Unit) {
    val state = if (folder.used == 0) ToggleableState.Off else if (folder.used == folder.songs) ToggleableState.On else ToggleableState.Indeterminate
    Row(
        // Deep ones still need room for their names
        Modifier.padding(start = 20.dp * depth.coerceAtMost(4), top = 4.dp, bottom = 4.dp).semantics { toggleableState = state }.neonRow(onClick = onChange).heightIn(min = 56.dp).padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically
    ) {
        NeonCheck(state != ToggleableState.Off, isPart = state == ToggleableState.Indeterminate)
        Column(Modifier.weight(1f).fillMaxWidth()) {
            Text(if (folder.isStorage) storageName(folder.path) else folder.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Hint(if (state == ToggleableState.Indeterminate) stringResource(R.string.folders_part, folder.used, folder.songs) else stringResource(R.string.folders_songs, folder.songs))
        }
        if (folder.inside.isNotEmpty()) IconButton(onOpen, Modifier.size(48.dp)) {
            Icon(if (isOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, stringResource(if (isOpen) R.string.folders_close else R.string.folders_open, folder.name), tint = Neon.Turquoise)
        }
    }
}

/** As Android calls them: the phone itself, or the number of a card. */
@Composable
private fun storageName(volume: String): String = stringResource(if (volume == "external_primary") R.string.folders_phone else R.string.folders_card)
