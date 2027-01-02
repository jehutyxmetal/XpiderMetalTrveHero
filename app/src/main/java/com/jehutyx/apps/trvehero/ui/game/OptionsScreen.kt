package com.jehutyx.apps.trvehero.ui.game

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.FuryStart
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.TapCalibration
import com.jehutyx.apps.trvehero.data.prefs.Language
import com.jehutyx.apps.trvehero.data.prefs.Languages
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Divider
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Page
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Toggle
import com.jehutyx.apps.trvehero.ui.components.bigGem
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.theme.Neon

@get:StringRes
private val FuryStart.label: Int
    get() = when (this) {
        FuryStart.HALF -> R.string.game_fury_half
        FuryStart.FULL -> R.string.game_fury_full
    }

/** How the game is, when it sounds, and a copy of what was made in it. */
@Composable
fun OptionsScreen(viewModel: OptionsViewModel, onOpenFolders: () -> Unit, onOpenBackup: () -> Unit, onBack: () -> Unit) {
    var isChangingButtons by rememberSaveable { mutableStateOf(false) }
    val current by viewModel.options.collectAsStateWithLifecycle()
    val options = current ?: return
    val calibration = viewModel.calibration
    HoldScreen(calibration != null, options.hold)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.checkOutput() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.closeCalibration() }
    if (calibration != null) return Calibrator(viewModel, calibration)
    Page(stringResource(R.string.options_title), onBack) {
        item {
            ActionRow(listOf(
                Action(Icons.Outlined.Folder, stringResource(R.string.folders_short), Neon.Solar, onClick = onOpenFolders),
                Action(Icons.Outlined.TouchApp, stringResource(R.string.game_buttons_short)) { isChangingButtons = true },
                Action(Icons.Outlined.Save, stringResource(R.string.backup_short), Neon.Marigold, onClick = onOpenBackup)
            ), Modifier.padding(top = 8.dp, bottom = 24.dp))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Toggle(stringResource(R.string.game_auto_fury), stringResource(R.string.game_auto_fury_desc), options.startsFury) { viewModel.change(options.copy(startsFury = it)) }
                Options(R.string.game_fury_start, FuryStart.entries, options.furyStart, { it.label }) { viewModel.change(options.copy(furyStart = it)) }
                Toggle(stringResource(R.string.game_rooster), stringResource(R.string.game_rooster_desc), options.hasRooster) { viewModel.change(options.copy(hasRooster = it)) }
                Toggle(stringResource(R.string.game_breaks), stringResource(R.string.game_breaks_desc), options.breaksNotes) { viewModel.change(options.copy(breaksNotes = it)) }
                Toggle(stringResource(R.string.game_moves), stringResource(R.string.game_moves_desc), options.movesStage) { viewModel.change(options.copy(movesStage = it)) }
            }
        }
        item { LanguageCard() }
        item { FailingCard(options, viewModel::change) }
        item { BattlesCard(options, viewModel::change) }
        item { SoundsCard(options, viewModel::change) }
        item { DelayCard(viewModel) }
    }
    if (isChangingButtons) GameOptionsSheet(options, viewModel::change) { isChangingButtons = false }
}

@get:StringRes
private val Language.label: Int
    get() = when (this) {
        Language.PHONE -> R.string.language_phone
        Language.SPANISH -> R.string.language_spanish
        Language.ENGLISH -> R.string.language_english
    }

/** The screen begins again in the other language. */
@Composable
private fun LanguageCard() = Column(Modifier.padding(top = 24.dp).neonCard(), Arrangement.spacedBy(12.dp)) {
    val context = LocalContext.current
    Options(R.string.language, Language.entries, Languages.of(context), { it.label }) { Languages.choose(context, it, onKept = { (context as? Activity)?.recreate() }) }
    Hint(stringResource(R.string.language_desc))
}

/** Whether a song ends when the crowd has had enough. */
@Composable
private fun FailingCard(options: GameOptions, onChange: (GameOptions) -> Unit) = Column(Modifier.padding(top = 24.dp).neonCard(), Arrangement.spacedBy(16.dp)) {
    Label(R.string.game_failing)
    Toggle(stringResource(R.string.game_ends_song), stringResource(R.string.game_ends_song_desc), options.endsSong) { onChange(options.copy(endsSong = it)) }
    Toggle(stringResource(R.string.game_ends_gig), stringResource(R.string.game_ends_gig_desc), options.endsGig) { onChange(options.copy(endsGig = it)) }
}

/** The ones of the story. */
@Composable
private fun BattlesCard(options: GameOptions, onChange: (GameOptions) -> Unit) = Column(Modifier.padding(top = 24.dp).neonCard(), Arrangement.spacedBy(16.dp)) {
    Label(R.string.game_battles)
    Toggle(stringResource(R.string.game_battle_beat), stringResource(R.string.game_battle_beat_desc), options.battlesToTheBeat) { onChange(options.copy(battlesToTheBeat = it)) }
}

/** What is heard besides the song. Each kind is only shown while there is any. */
@Composable
private fun SoundsCard(options: GameOptions, onChange: (GameOptions) -> Unit) = Column(Modifier.padding(top = 24.dp).neonCard(), Arrangement.spacedBy(16.dp)) {
    Toggle(stringResource(R.string.game_sounds), stringResource(R.string.game_sounds_desc), options.hasSounds) { onChange(options.copy(hasSounds = it)) }
    if (!options.hasSounds) return@Column
    Divider()
    Toggle(stringResource(R.string.game_sound_count), stringResource(R.string.game_sound_count_desc), options.counts) { onChange(options.copy(counts = it)) }
    Toggle(stringResource(R.string.game_sound_crowd), stringResource(R.string.game_sound_crowd_desc), options.crowdSounds) { onChange(options.copy(crowdSounds = it)) }
    Toggle(stringResource(R.string.game_sound_crow), stringResource(R.string.game_sound_crow_desc), options.crows) { onChange(options.copy(crows = it)) }
    Toggle(stringResource(R.string.game_sound_dip), stringResource(R.string.game_sound_dip_desc), options.dips) { onChange(options.copy(dips = it)) }
    Toggle(stringResource(R.string.game_sound_vibrato), stringResource(R.string.game_sound_vibrato_desc), options.vibrates) { onChange(options.copy(vibrates = it)) }
    Toggle(stringResource(R.string.game_battle_music), stringResource(R.string.game_battle_music_desc), options.battleMusic) { onChange(options.copy(battleMusic = it)) }
}

/** How much later the song is heard than the phone says. */
@Composable
private fun DelayCard(viewModel: OptionsViewModel) {
    val delayMs by viewModel.delayMs.collectAsStateWithLifecycle()
    val isBluetooth by viewModel.usesBluetooth.collectAsStateWithLifecycle()
    Column(Modifier.padding(vertical = 24.dp).neonCard(), Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(if (isBluetooth) R.string.game_delay_bluetooth else R.string.game_delay, Modifier.weight(1f))
            RoundButton(Icons.Outlined.Remove, stringResource(R.string.game_delay_less)) { viewModel.changeDelay(-DELAY_STEP_MS) }
            Text("$delayMs ms", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 64.dp))
            RoundButton(Icons.Outlined.Add, stringResource(R.string.game_delay_more)) { viewModel.changeDelay(DELAY_STEP_MS) }
        }
        Hint(stringResource(R.string.game_delay_desc))
        Choice(stringResource(R.string.game_calibrate), Modifier.padding(top = 8.dp), color = Neon.Solar, icon = Icons.Outlined.GraphicEq, onClick = viewModel::calibrate)
    }
}

/** By ear only: anything that moved with the clicks would be followed with the eyes. So its background is still. */
@Composable
private fun Calibrator(viewModel: OptionsViewModel, calibration: Calibration) {
    BackHandler(onBack = viewModel::closeCalibration)
    LaunchedEffect(calibration.isOver) { while (!calibration.isOver) withFrameNanos { viewModel.onFrame() } }
    val top: @Composable () -> Unit = {
        RoundButton(Icons.Outlined.Close, stringResource(R.string.close), Modifier.offset(x = (-8).dp).padding(bottom = 24.dp), onClick = viewModel::closeCalibration)
        if (!calibration.isOver) {
            Title(R.string.game_calibrate)
            Message(R.string.game_calibrate_desc)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(), Alignment.TopCenter) {
        if (maxWidth > maxHeight) Row(Modifier.widthIn(max = 960.dp).fillMaxSize().padding(horizontal = 24.dp), Arrangement.spacedBy(32.dp)) {
            PanelColumn(Modifier.weight(1f).padding(vertical = 16.dp)) { top() }
            PanelColumn(Modifier.weight(1f).padding(vertical = 16.dp)) { Measure(viewModel, calibration) }
        } else PanelColumn(Modifier.widthIn(max = 480.dp).padding(horizontal = 24.dp, vertical = 8.dp)) {
            top()
            Measure(viewModel, calibration)
        }
    }
}

/** Where to touch, and then what was measured. */
@Composable
private fun Measure(viewModel: OptionsViewModel, calibration: Calibration) {
    if (calibration.isOver) {
        if (calibration.delayMs == null) {
            Message(R.string.game_calibrate_unsteady)
        } else {
            Label(R.string.game_calibrate_result)
            Hero("${calibration.delayMs}", Modifier.padding(bottom = 24.dp), unit = "ms", size = 96)
            Choice(stringResource(R.string.game_calibrate_use), isMain = true, icon = Icons.Outlined.Check, onClick = viewModel::saveCalibration)
        }
        Choice(stringResource(R.string.game_calibrate_again), isMain = calibration.delayMs == null, icon = Icons.Outlined.Replay, onClick = viewModel::calibrate)
        return
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth()
            .padding(top = 32.dp)
            .size(240.dp)
            .clip(CircleShape)
            .bigGem(Neon.Solar)
            .pointerInput(Unit) { awaitEachGesture { viewModel.tapClick(awaitFirstDown().uptimeMillis * 1_000_000L) } }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.game_calibrate_tap).uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            Text("${calibration.taps}/${TapCalibration.TAPS}", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
