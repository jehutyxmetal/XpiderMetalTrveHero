package com.jehutyx.apps.trvehero.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.components.drawGlow
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** The hotter, the harder. */
private val GameLevel.color: Color
    get() = when (this) {
        GameLevel.EASY -> Neon.Green
        GameLevel.NORMAL -> Neon.Solar
        GameLevel.HARD -> Neon.Marigold
        GameLevel.EXPERT -> Neon.Peyote
    }

/** The levels in two rows, or one under the other with a big text. The [chosen] one shines more. */
@Composable
internal fun LevelTiles(chosen: GameLevel, scoreOf: (GameLevel) -> Long?, edited: Set<GameLevel>, onChoose: (GameLevel) -> Unit) {
    if (LocalDensity.current.fontScale <= 1.3f) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (pair in GameLevel.entries.chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) {
            for (level in pair) Column(
                Modifier.weight(1f).fillMaxHeight().levelTile(level.color, level == chosen) { onChoose(level) }.heightIn(min = 84.dp).padding(horizontal = 6.dp, vertical = 10.dp),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally
            ) { LevelFacts(level, scoreOf(level), level in edited) }
        }
    } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (level in GameLevel.entries) Row(
            Modifier.fillMaxWidth().levelTile(level.color, level == chosen) { onChoose(level) }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically
        ) { LevelFacts(level, scoreOf(level), level in edited) }
    }
}

@Composable
private fun LevelFacts(level: GameLevel, score: Long?, isEdited: Boolean) {
    // Its name says the same to a screen reader
    Row { repeat(level.ordinal + 1) { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = level.color, modifier = Modifier.size(28.dp)) } }
    Text(stringResource(level.label).uppercase(), color = Neon.Text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    if (score != null) Text(score.withThousands(), color = Neon.Solar, style = MaterialTheme.typography.labelMedium)
    if (isEdited) Text(stringResource(R.string.editor_edited).uppercase(), color = Neon.QuietText, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun Modifier.levelTile(color: Color, isChosen: Boolean, onClick: () -> Unit): Modifier = drawWithCache {
    val path = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(16.dp.toPx()))) }
    val back = Brush.verticalGradient(listOf(lerp(Neon.Obsidian, color, if (isChosen) 0.38f else 0.16f), Color(0xFF0B0612)))
    onDrawBehind {
        if (isChosen) drawGlow(path, color)
        drawPath(path, back)
        drawPath(path, color, alpha = if (isChosen) 1f else 0.6f, style = Stroke((if (isChosen) 2.5f else 1.5f).dp.toPx()))
    }
}.clip(RoundedCornerShape(16.dp)).selectable(isChosen, role = Role.RadioButton, onClick = onClick)

/** Null for the usual ones, which need no name. */
@Composable
internal fun Frets.said(): String? = count?.let { stringResource(R.string.game_frets_said, it) }

/** How many buttons the guitar and the bass have. The drums have always theirs. */
@Composable
internal fun FretsPicker(instrument: Instrument, chosen: Frets, onChoose: (Frets) -> Unit) {
    if (!instrument.hasFrets) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(R.string.game_frets)
        Segments(Frets.entries, chosen, { it.count?.toString() ?: stringResource(R.string.game_frets_auto) }, onChoose = onChoose)
    }
}

/** Short, for its button. */
@get:StringRes
private val PlayStyle.label: Int
    get() = when (this) {
        PlayStyle.TAPS -> R.string.game_style_taps
        PlayStyle.PATH -> R.string.game_style_path
        PlayStyle.STRETCHES -> R.string.game_style_stretches
        PlayStyle.MIXED -> R.string.game_style_mixed
    }

/** Null for the taps, which need no name. */
@Composable
internal fun PlayStyle.said(): String? = when (this) {
    PlayStyle.TAPS -> null
    PlayStyle.PATH -> stringResource(R.string.game_style_path_said)
    PlayStyle.STRETCHES -> stringResource(R.string.game_style_stretches_said)
    PlayStyle.MIXED -> stringResource(R.string.game_style_mixed_said)
}

/** How the guitar and the bass are played. The drums are always touched. */
@Composable
internal fun StylePicker(instrument: Instrument, chosen: PlayStyle, onChoose: (PlayStyle) -> Unit) {
    if (!instrument.hasFrets) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(R.string.game_style)
        Segments(PlayStyle.entries, chosen, { stringResource(it.label) }, onChoose = onChoose)
        when (chosen) {
            PlayStyle.TAPS -> Unit
            PlayStyle.PATH -> Hint(stringResource(R.string.game_style_path_desc))
            PlayStyle.STRETCHES -> Hint(stringResource(R.string.game_style_stretches_desc))
            PlayStyle.MIXED -> Hint(stringResource(R.string.game_style_mixed_desc))
        }
    }
}
