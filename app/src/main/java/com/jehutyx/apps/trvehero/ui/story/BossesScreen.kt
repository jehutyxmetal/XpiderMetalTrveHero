package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.data.story.StoryRepository
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.PageTop
import com.jehutyx.apps.trvehero.ui.components.SacredBackground
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.components.neonRow
import com.jehutyx.apps.trvehero.ui.theme.Neon
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** One of the story. @property isKnown whether it was ever beaten */
data class MetBoss(val boss: Boss, val rival: Rival, val isKnown: Boolean)

/** Null until they are read. */
@HiltViewModel
class BossesViewModel @Inject constructor(stories: StoryRepository) : ViewModel() {
    val bosses: StateFlow<List<MetBoss>?> = stories.beaten.map { beaten -> stories.script().bosses.map { (boss, rival) -> MetBoss(boss, rival, boss in beaten) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** All the bosses. Of those that were never beaten nothing is told. */
@Composable
fun BossesScreen(viewModel: BossesViewModel, onOpen: (Boss) -> Unit, onBack: () -> Unit) {
    val all = viewModel.bosses.collectAsStateWithLifecycle().value ?: return
    Page(stringResource(R.string.bosses_title), onBack) {
        item { Hero("${all.count { it.isKnown }} / ${all.size}", Modifier.padding(top = 8.dp, bottom = 12.dp).neonCard(), unit = stringResource(R.string.bosses_beaten)) }
        item { Hint(stringResource(R.string.bosses_hint), Modifier.padding(bottom = 12.dp)) }
        items(all, key = { it.boss.name }) { if (it.isKnown) Known(it.boss) { onOpen(it.boss) } else Unknown() }
    }
}

@Composable
private fun Known(boss: Boss, onClick: () -> Unit) = Row(
    Modifier.padding(vertical = 4.dp).neonRow(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically
) {
    val figure = bossFigure(boss)
    Canvas(Modifier.size(72.dp, 88.dp).clipToBounds()) {
        val dot = minOf(size.width / WIDEST, size.height / figure.heightOf(BossState.QUIET)).toInt().coerceAtLeast(1)
        with(figure) { drawState(BossState.QUIET, size.width / 2, size.height, dot) }
    }
    Column(Modifier.weight(1f)) {
        Text(stringArrayResource(R.array.boss_names)[boss.ordinal], color = Neon.Text, style = MaterialTheme.typography.titleLarge)
        Text(stringArrayResource(R.array.boss_titles)[boss.ordinal], color = Neon.Solar, style = MaterialTheme.typography.labelLarge)
    }
    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(24.dp), Neon.Turquoise)
}

@Composable
private fun Unknown() = Row(Modifier.padding(vertical = 4.dp).neonPanel().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Box(Modifier.size(72.dp, 44.dp), Alignment.Center) { Icon(Icons.Outlined.Lock, null, Modifier.size(28.dp), Neon.Text.copy(alpha = 0.6f)) }
    Hint(stringResource(R.string.bosses_unknown))
}

/** Who one of them is. */
@Composable
fun BossScreen(viewModel: BossesViewModel, name: String?, onBack: () -> Unit) {
    val bosses by viewModel.bosses.collectAsStateWithLifecycle()
    val met = bosses?.find { it.boss.name == name && it.isKnown } ?: return
    Box(Modifier.fillMaxSize()) {
        SacredBackground(power = 0.6f)
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            PageTop(stringResource(R.string.bosses_one), onBack)
            BossCards(listOf(met.boss to met.rival), onFight = null)
        }
    }
}

/** More or less, in dots: their pictures have room around. */
private const val WIDEST = 84f
