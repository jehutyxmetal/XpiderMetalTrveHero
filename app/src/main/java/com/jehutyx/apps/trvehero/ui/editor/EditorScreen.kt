package com.jehutyx.apps.trvehero.ui.editor

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.editor.Snap
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.core.util.DurationFormatter
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.LineSlider
import com.jehutyx.apps.trvehero.ui.components.NeonCheck
import com.jehutyx.apps.trvehero.ui.components.NeonRadio
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SelectableChip
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.SmallerText
import com.jehutyx.apps.trvehero.ui.components.WindowOver
import com.jehutyx.apps.trvehero.ui.components.Working
import com.jehutyx.apps.trvehero.ui.components.beadFrame
import com.jehutyx.apps.trvehero.ui.game.Message
import com.jehutyx.apps.trvehero.ui.game.label
import com.jehutyx.apps.trvehero.ui.game.said
import com.jehutyx.apps.trvehero.ui.theme.Neon

@get:StringRes
private val Snap.label: Int
    get() = when (this) {
        Snap.FREE -> R.string.editor_snap_free
        Snap.BEAT -> R.string.editor_snap_beat
        Snap.HALF -> R.string.editor_snap_half
        Snap.THIRD -> R.string.editor_snap_third
        Snap.QUARTER -> R.string.editor_snap_quarter
    }

/** What asks before it is done. */
private enum class Question(@StringRes val title: Int, @StringRes val text: Int) {
    AUTOMATIC(R.string.editor_automatic, R.string.editor_automatic_desc),
    CLEAR(R.string.editor_clear, R.string.editor_clear_desc)
}

/** The notes of a song over its time, to put them, move them and take them out. */
@Composable
fun EditorScreen(viewModel: EditorViewModel, onTest: (Track, Instrument, GameLevel, Int) -> Unit, onBack: () -> Unit) {
    var question by rememberSaveable { mutableStateOf<Question?>(null) }
    val view = LocalView.current
    val isPlaying = viewModel.isPlaying
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.stop() }
    LaunchedEffect(isPlaying) { while (isPlaying) withFrameNanos { viewModel.onFrame() } }
    DisposableEffect(isPlaying) {
        view.keepScreenOn = isPlaying
        onDispose { view.keepScreenOn = false }
    }
    val isLying = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TopRow(viewModel, isLying, onBack) { question = it }
        // There isn't room for all of it in one line
        if (!isLying && viewModel.notes != null) LevelPicker(viewModel, Modifier.padding(start = 4.dp))
        when {
            viewModel.isUnreadable -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Message(R.string.game_unreadable) }
            viewModel.notes == null -> Working(stringResource(R.string.game_loading), { viewModel.progress }, Modifier.padding(24.dp))
            else -> SmallerText(1.3f) { BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxWidth > maxHeight) {
                    Row {
                        Timeline(viewModel, isWide = true, Modifier.weight(1f).fillMaxHeight())
                        Column(Modifier.width(272.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { Controls(viewModel, isWide = true, onTest) }
                    }
                } else {
                    Column {
                        Timeline(viewModel, isWide = false, Modifier.weight(1f).fillMaxWidth())
                        Column(Modifier.padding(horizontal = 12.dp)) { Controls(viewModel, isWide = false, onTest) }
                    }
                }
            } }
        }
    }
    question?.let { asked ->
        WindowOver()
        AlertDialog(
            onDismissRequest = { question = null },
            titleContentColor = Neon.Crimson,
            modifier = Modifier.beadFrame(),
            title = { Text(stringResource(asked.title).uppercase()) },
            text = { Text(stringResource(asked.text)) },
            confirmButton = {
                val onAccept = {
                    if (asked == Question.AUTOMATIC) viewModel.backToAutomatic() else viewModel.clear()
                    question = null
                }
                val name = stringResource(R.string.editor_do_it).uppercase()
                SmallButton(name, color = Neon.Crimson, onClick = onAccept)
            },
            dismissButton = {
                val name = stringResource(R.string.cancel).uppercase()
                SmallButton(name) { question = null }
            }
        )
    }
}

@Composable
private fun LevelPicker(viewModel: EditorViewModel, modifier: Modifier = Modifier) = Box(modifier) {
    var isChoosing by remember { mutableStateOf(false) }
    val name = listOfNotNull(stringResource(viewModel.instrument.label), stringResource(viewModel.level.label), viewModel.frets.said()).joinToString(" · ").uppercase()
    SmallButton(name, Modifier.padding(horizontal = 8.dp), icon = Icons.Outlined.ArrowDropDown) { isChoosing = true }
    Menu(isChoosing, { isChoosing = false }) {
        for (instrument in Instrument.entries) for (level in GameLevel.entries) {
            Item("${stringResource(instrument.label)} · ${stringResource(level.label)}", isOn = instrument == viewModel.instrument && level == viewModel.level, mark = { isOn, place -> NeonRadio(isOn, place) }) {
                isChoosing = false
                viewModel.open(instrument, level)
            }
        }
    }
}

@Composable
private fun TopRow(viewModel: EditorViewModel, isLying: Boolean, onBack: () -> Unit, onAsk: (Question) -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    var isMore by remember { mutableStateOf(false) }
    RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), onClick = onBack)
    Column(Modifier.weight(1f)) {
        Text(viewModel.track?.title.orEmpty(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Label(if (viewModel.isAutomatic) R.string.editor_is_automatic else R.string.editor_is_edited)
    }
    if (viewModel.notes == null) return@Row
    if (isLying) LevelPicker(viewModel)
    Box {
        RoundButton(Icons.Outlined.MoreVert, stringResource(R.string.editor_more)) { isMore = true }
        Menu(isMore, { isMore = false }) {
            Item(stringResource(R.string.editor_hear), isOn = viewModel.hearsNotes, mark = { isOn, place -> NeonCheck(isOn, place) }) { viewModel.hearsNotes = !viewModel.hearsNotes }
            // The same as with two fingers
            Item(stringResource(R.string.editor_zoom_in)) { viewModel.zoom(1.5f) }
            Item(stringResource(R.string.editor_zoom_out)) { viewModel.zoom(1 / 1.5f) }
            Item(stringResource(R.string.editor_clear), isEnabled = viewModel.notes?.isNotEmpty() == true) {
                isMore = false
                onAsk(Question.CLEAR)
            }
            Item(stringResource(R.string.editor_automatic), isEnabled = !viewModel.isAutomatic) {
                isMore = false
                onAsk(Question.AUTOMATIC)
            }
        }
    }
}

@Composable
private fun Menu(isOpen: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) = DropdownMenu(
    isOpen, onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 0.dp,
    border = BorderStroke(2.dp, Neon.Turquoise), content = content
)

/** @param mark what says if it is on */
@Composable
private fun Item(text: String, isOn: Boolean = false, isEnabled: Boolean = true, mark: (@Composable (Boolean, Modifier) -> Unit)? = null, onClick: () -> Unit) {
    val said = stringResource(R.string.editor_on)
    DropdownMenuItem(
        text = { Text(text) }, onClick = onClick, enabled = isEnabled,
        leadingIcon = if (mark != null) ({ mark(isOn, if (isOn) Modifier.semantics { contentDescription = said } else Modifier) }) else null
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Controls(viewModel: EditorViewModel, isWide: Boolean, onTest: (Track, Instrument, GameLevel, Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        // Without beats there is nothing to choose
        Snap.entries.filter { it == Snap.FREE || !viewModel.grid.isEmpty }.forEach { SelectableChip(it == viewModel.snap, stringResource(it.label)) { viewModel.snap = it } }
    }
    // As high with a note as without it, or the times would jump under the finger
    Box(Modifier.fillMaxWidth().heightIn(min = if (isWide) 96.dp else 48.dp), Alignment.CenterStart) {
        if (viewModel.selected == null) {
            Hint(stringResource(R.string.editor_how))
        } else {
            FlowRow(Modifier.fillMaxWidth(), if (isWide) Arrangement.Start else Arrangement.SpaceBetween) {
                Tool(Icons.Outlined.Delete, R.string.editor_delete, color = Neon.Crimson, onClick = viewModel::delete)
                // As the time goes in the picture
                Tool(if (isWide) Icons.AutoMirrored.Outlined.KeyboardArrowLeft else Icons.Outlined.KeyboardArrowDown, R.string.editor_earlier) { viewModel.nudge(isLater = false) }
                Tool(if (isWide) Icons.AutoMirrored.Outlined.KeyboardArrowRight else Icons.Outlined.KeyboardArrowUp, R.string.editor_later) { viewModel.nudge(isLater = true) }
                Tool(if (isWide) Icons.Outlined.SwapVert else Icons.Outlined.SwapHoriz, R.string.editor_lane) { viewModel.changeLane(if (viewModel.selected?.lane == viewModel.lanes - 1) 1 - viewModel.lanes else 1) }
                if (viewModel.hasLongNotes) {
                    Tool(Icons.Outlined.Remove, R.string.editor_shorter, isEnabled = viewModel.selected?.isLong == true) { viewModel.lengthen(isLonger = false) }
                    Tool(Icons.Outlined.Add, R.string.editor_longer) { viewModel.lengthen(isLonger = true) }
                }
            }
        }
    }
    Seeker(viewModel)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Tool(Icons.AutoMirrored.Outlined.Undo, R.string.editor_undo, viewModel.canUndo, onClick = viewModel::undo)
        Tool(Icons.AutoMirrored.Outlined.Redo, R.string.editor_redo, viewModel.canRedo, onClick = viewModel::redo)
        Tool(Icons.Outlined.SkipPrevious, R.string.editor_previous) { viewModel.goToNote(isNext = false) }
        Tool(if (viewModel.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (viewModel.isPlaying) R.string.pause else R.string.editor_listen, color = Neon.Green, onClick = viewModel::play)
        Tool(Icons.Outlined.SkipNext, R.string.editor_next) { viewModel.goToNote(isNext = true) }
    }
    Choice(stringResource(R.string.editor_test), Modifier.padding(vertical = 8.dp), isMain = true, icon = Icons.Outlined.PlayArrow) { viewModel.test(onTest) }
}

@Composable
private fun Seeker(viewModel: EditorViewModel) = Row(verticalAlignment = Alignment.CenterVertically) {
    // The text changes only with each second, and not with each frame
    val time by remember(viewModel) { derivedStateOf { DurationFormatter.formatMs(viewModel.cursorMs.toLong()) } }
    val said = stringResource(R.string.editor_place)
    Text(time, style = MaterialTheme.typography.labelMedium)
    SeekSlider(viewModel, Modifier.weight(1f).padding(horizontal = 12.dp).semantics { contentDescription = said })
    Text(DurationFormatter.formatMs(viewModel.songMs.toLong()), style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun SeekSlider(viewModel: EditorViewModel, modifier: Modifier) = LineSlider(
    viewModel.cursorMs,
    {
        viewModel.stop()
        viewModel.moveTo(it)
    },
    0f..viewModel.songMs.toFloat().coerceAtLeast(1f), modifier
)

@Composable
private fun Tool(icon: ImageVector, @StringRes name: Int, isEnabled: Boolean = true, color: Color = Neon.Turquoise, onClick: () -> Unit) =
    RoundButton(icon, stringResource(name), isEnabled = isEnabled, color = color, onClick = onClick)
