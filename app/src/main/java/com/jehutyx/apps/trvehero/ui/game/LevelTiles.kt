package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.foundation.clickable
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
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.components.drawGlow
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** The hotter, the harder. */
private val GameLevel.color: Color
    get() = when (this) {
        GameLevel.EASY -> Neon.Green
        GameLevel.NORMAL -> Neon.Solar
        GameLevel.HARD -> Neon.Marigold
        GameLevel.EXPERT -> Neon.Peyote
    }

/** The levels in two rows, or one under the other with a big text. Touching one plays it, and the [last] one shines more. */
@Composable
internal fun LevelTiles(last: GameLevel, scoreOf: (GameLevel) -> Long?, edited: Set<GameLevel>, onStart: (GameLevel) -> Unit) {
    if (LocalDensity.current.fontScale <= 1.3f) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (pair in GameLevel.entries.chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) {
            for (level in pair) Column(
                Modifier.weight(1f).fillMaxHeight().levelTile(level.color, level == last) { onStart(level) }.heightIn(min = 84.dp).padding(horizontal = 6.dp, vertical = 10.dp),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally
            ) { LevelFacts(level, scoreOf(level), level in edited) }
        }
    } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (level in GameLevel.entries) Row(
            Modifier.fillMaxWidth().levelTile(level.color, level == last) { onStart(level) }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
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
private fun Modifier.levelTile(color: Color, isLast: Boolean, onClick: () -> Unit): Modifier = drawWithCache {
    val path = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(16.dp.toPx()))) }
    val back = Brush.verticalGradient(listOf(lerp(Neon.Obsidian, color, if (isLast) 0.38f else 0.16f), Color(0xFF0B0612)))
    onDrawBehind {
        if (isLast) drawGlow(path, color)
        drawPath(path, back)
        drawPath(path, color, alpha = if (isLast) 1f else 0.6f, style = Stroke((if (isLast) 2.5f else 1.5f).dp.toPx()))
    }
}.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick)
