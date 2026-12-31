package com.jehutyx.apps.trvehero.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.Hold
import com.jehutyx.apps.trvehero.core.game.StageQuality
import com.jehutyx.apps.trvehero.core.game.TapArea
import com.jehutyx.apps.trvehero.core.game.TapShape
import com.jehutyx.apps.trvehero.core.game.TapSize
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.components.Toggle

@get:StringRes
private val TapShape.label: Int
    get() = when (this) {
        TapShape.BAR -> R.string.game_shape_bar
        TapShape.ROUND -> R.string.game_shape_round
        TapShape.SQUARE -> R.string.game_shape_square
        TapShape.DIAMOND -> R.string.game_shape_diamond
    }

@get:StringRes
private val TapSize.label: Int
    get() = when (this) {
        TapSize.NORMAL -> R.string.game_size_normal
        TapSize.LARGE -> R.string.game_size_large
        TapSize.HUGE -> R.string.game_size_huge
    }

@get:StringRes
private val TapArea.label: Int
    get() = when (this) {
        TapArea.LANE -> R.string.game_area_lane
        TapArea.BUTTON -> R.string.game_area_button
    }

@get:StringRes
private val Hold.label: Int
    get() = when (this) {
        Hold.AUTO -> R.string.game_hold_auto
        Hold.UPRIGHT -> R.string.game_hold_upright
        Hold.LYING -> R.string.game_hold_lying
    }

@get:StringRes
private val StageQuality.label: Int
    get() = when (this) {
        StageQuality.LOW -> R.string.game_quality_low
        StageQuality.MEDIUM -> R.string.game_quality_medium
        StageQuality.HIGH -> R.string.game_quality_high
    }

/** How the buttons are, which can be tried there. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GameOptionsSheet(options: GameOptions, onChange: (GameOptions) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(stringResource(R.string.game_buttons), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Options(R.string.game_hold, Hold.entries, options.hold, { it.label }) { onChange(options.copy(hold = it)) }
            Sample(options)
            Hint(stringResource(R.string.game_buttons_try))
            Options(R.string.game_shape, TapShape.entries, options.shape, { it.label }) { onChange(options.copy(shape = it)) }
            Options(R.string.game_size, TapSize.entries, options.size, { it.label }) { onChange(options.copy(size = it)) }
            Options(R.string.game_area, TapArea.entries, options.area, { it.label }) { onChange(options.copy(area = it)) }
            Options(R.string.game_quality, StageQuality.entries, options.quality, { it.label }) { onChange(options.copy(quality = it)) }
            Toggle(stringResource(R.string.game_auto_fury), stringResource(R.string.game_auto_fury_desc), options.startsFury) { onChange(options.copy(startsFury = it)) }
            Toggle(stringResource(R.string.game_breaks), stringResource(R.string.game_breaks_desc), options.breaksNotes) { onChange(options.copy(breaksNotes = it)) }
            Toggle(stringResource(R.string.game_moves), stringResource(R.string.game_moves_desc), options.movesStage) { onChange(options.copy(movesStage = it)) }
        }
    }
}

@Composable
private fun <T> Options(@StringRes title: Int, all: List<T>, chosen: T, labelOf: (T) -> Int, onChoose: (T) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Label(title)
    Segments(all, chosen, { stringResource(labelOf(it)) }, onChoose = onChoose)
}

@Composable
private fun Sample(options: GameOptions) {
    val lanes = GameLevel.NORMAL.lanes
    val path = remember { Path() }
    val flashes = remember { arrayOfNulls<LaneFlash>(lanes) }
    val bursts = remember { ArrayDeque<NoteBurst>() }
    val current by rememberUpdatedState(options)
    var lastTouch by remember { mutableLongStateOf(0L) }
    var frame by remember { mutableLongStateOf(0L) }
    // Only while something moves
    LaunchedEffect(lastTouch) {
        val until = System.nanoTime() + NoteBurst.LASTS_NS.toLong()
        while (lastTouch != 0L && System.nanoTime() < until) withFrameNanos { frame = it }
        bursts.clear()
        frame = 0L
    }
    Canvas(
        Modifier.fillMaxWidth().height(170.dp).pointerInput(Unit) {
            awaitEachGesture {
                val lane = NeckView.laneAt(awaitFirstDown().position.x, size.width.toFloat(), lanes)
                val now = System.nanoTime()
                flashes[lane] = LaneFlash(Touch.PERFECT, now)
                if (current.breaksNotes) bursts += NoteBurst(lane, now)
                lastTouch = now
            }
        }
    ) {
        frame
        val look = TapLook(this, size.width / lanes, options.shape, options.size)
        val view = NeckView(size.width, size.height, lanes, below = look.button.height / 2 + 8.dp.toPx())
        drawTargets(view, look, path, flashes, hasMarks = true) { false }
        drawBursts(view, look, path, bursts)
    }
}
