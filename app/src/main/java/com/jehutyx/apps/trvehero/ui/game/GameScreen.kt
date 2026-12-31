package com.jehutyx.apps.trvehero.ui.game

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import com.jehutyx.apps.trvehero.core.game.Ending
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.Hold
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.TapCalibration
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.core.util.DurationFormatter
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.data.career.GigEnd
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Figure
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Line
import com.jehutyx.apps.trvehero.ui.components.LineThumb
import com.jehutyx.apps.trvehero.ui.components.LinkRow
import com.jehutyx.apps.trvehero.ui.components.MainBands
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SegmentBar
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.components.SmallerText
import com.jehutyx.apps.trvehero.ui.components.SongLabel
import com.jehutyx.apps.trvehero.ui.components.SongPickerSheet
import com.jehutyx.apps.trvehero.ui.components.Stars
import com.jehutyx.apps.trvehero.ui.components.TrackArtwork
import com.jehutyx.apps.trvehero.ui.components.Working
import com.jehutyx.apps.trvehero.ui.components.drawBlocks
import com.jehutyx.apps.trvehero.ui.components.isYarn
import com.jehutyx.apps.trvehero.ui.components.yarnPill
import com.jehutyx.apps.trvehero.ui.theme.LocalArt
import com.jehutyx.apps.trvehero.ui.theme.Signal
import com.jehutyx.apps.trvehero.ui.theme.Sprite
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import com.jehutyx.apps.trvehero.ui.theme.drawCordFrame
import com.jehutyx.apps.trvehero.ui.theme.drawGreca
import com.jehutyx.apps.trvehero.ui.theme.signal
import kotlin.math.abs
import kotlin.math.roundToInt

@get:StringRes
internal val GameLevel.label: Int
    get() = when (this) {
        GameLevel.EASY -> R.string.game_easy
        GameLevel.NORMAL -> R.string.game_normal
        GameLevel.HARD -> R.string.game_hard
    }

@get:StringRes
internal val Instrument.label: Int
    get() = when (this) {
        Instrument.GUITAR -> R.string.game_guitar
        Instrument.DRUMS -> R.string.game_drums
    }

/** Plays a song as notes to touch. It begins with the last songs, unless it was opened for one. */
@Composable
fun GameScreen(viewModel: GameViewModel, onExit: () -> Unit, onOpenRecords: () -> Unit, onOpenBackup: () -> Unit, onOpenCareer: () -> Unit, onEdit: (Track, Instrument, GameLevel) -> Unit) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    var isChangingButtons by rememberSaveable { mutableStateOf(false) }
    val options by viewModel.options.collectAsStateWithLifecycle()
    val look by viewModel.look.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val phase = viewModel.phase
    val isRunning = phase == GamePhase.Playing || phase == GamePhase.Countdown
    val isCalibrating = phase == GamePhase.Calibrating
    HoldScreen(isRunning || isCalibrating, options.hold)
    LaunchedEffect(viewModel) { viewModel.takeRequests() }
    // Another app can bring a song while they are open
    LaunchedEffect(viewModel.track?.id) {
        isPicking = false
        isChangingButtons = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.pause()
        viewModel.closeCalibration()
    }
    BackHandler {
        when {
            isRunning -> viewModel.pause()
            isCalibrating -> viewModel.closeCalibration()
            phase == GamePhase.Booed -> viewModel.endBoo()
            phase == GamePhase.Paused -> viewModel.quit { if (viewModel.isTest || !viewModel.goBack()) onExit() }
            !viewModel.goBack() -> onExit()
        }
    }
    LaunchedEffect(isRunning, isCalibrating) { while (isRunning || isCalibrating) withFrameNanos { viewModel.onFrame() } }

    val isOnStage = viewModel.session != null && phase !is GamePhase.Finished && !isCalibrating
    // The stage has its own light
    Box(Modifier.fillMaxSize().background(if (isOnStage) Color.Black else MaterialTheme.colorScheme.background)) {
        if (isOnStage) AsyncImage(
            model = viewModel.track?.albumArtUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.22f,
            modifier = Modifier.fillMaxSize()
        )
        if (isOnStage) Scenery(viewModel, options, look, Modifier.fillMaxSize())
        if (isOnStage) Rooster(viewModel, isCalm = !options.movesStage, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (isOnStage) Stage(viewModel, options, isRunning)
            if (phase == GamePhase.Countdown) {
                Text(viewModel.countdown.toString(), Modifier.align(Alignment.Center), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.displayLarge.copy(fontSize = 160.sp, lineHeight = 160.sp))
            }
            when {
                isRunning -> Unit
                phase == GamePhase.Booed -> Boo(viewModel::endBoo)
                viewModel.track == null && !viewModel.isGig && !viewModel.isTest && !isCalibrating ->
                    GameHome(recent, viewModel.isSongMissing, viewModel::pick, onPickOther = { isPicking = true }, onOpenCareer = onOpenCareer, onOpenRecords = onOpenRecords, onOpenBackup = onOpenBackup, onExit = onExit)
                else -> Panel(viewModel, phase, onExit, onOpenRecords = onOpenRecords, onChangeButtons = { isChangingButtons = true }, onEdit)
            }
        }
        if (phase is GamePhase.Finished) FinishParty(viewModel.finishedAtNs, isCalm = !options.movesStage, Modifier.fillMaxSize())
    }
    if (isPicking) {
        val songs by viewModel.songs.collectAsStateWithLifecycle()
        SongPickerSheet(
            tracks = songs,
            onPick = {
                isPicking = false
                viewModel.pick(it)
            },
            onDismiss = { isPicking = false }
        )
    }
    if (isChangingButtons) GameOptionsSheet(options, viewModel::change) { isChangingButtons = false }
}

/**
 * Lit while something moves, and held as the user likes. In the middle of a song it doesn't turn by accident: it is
 * paused first.
 */
@Composable
private fun HoldScreen(isRunning: Boolean, hold: Hold) {
    val view = LocalView.current
    val activity = view.context as? Activity
    DisposableEffect(isRunning) {
        view.keepScreenOn = isRunning
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(isRunning, hold) {
        activity?.requestedOrientation = when {
            isRunning -> ActivityInfo.SCREEN_ORIENTATION_LOCKED
            hold == Hold.UPRIGHT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            hold == Hold.LYING -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

@Composable
private fun Stage(viewModel: GameViewModel, options: GameOptions, isRunning: Boolean) = BoxWithConstraints(Modifier.fillMaxSize()) {
    // Its places have a fixed size, and the fingers know where they are
    SmallerText(1.15f) {
        if (maxWidth > maxHeight) WideStage(viewModel, options, isRunning) else TallStage(viewModel, options, isRunning)
    }
}

@Composable
private fun TallStage(viewModel: GameViewModel, options: GameOptions, isRunning: Boolean) = Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
    Row(Modifier.fillMaxWidth().height(StageLayout.HEADER), verticalAlignment = Alignment.CenterVertically) {
        Score(viewModel, Modifier.weight(1f))
        PauseButton(viewModel, isRunning)
    }
    Box(Modifier.fillMaxWidth().weight(1f)) {
        TouchedNeck(viewModel, options, isWide = false)
        Combo(viewModel, isRunning, Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
    }
    FuryBar(viewModel, Modifier.padding(top = 10.dp, bottom = 8.dp))
}

/** The neck in the middle, and at each side a hand: what it touches is below, and what is only looked at above. */
@Composable
private fun WideStage(viewModel: GameViewModel, options: GameOptions, isRunning: Boolean) = BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
    val density = LocalDensity.current
    val side = with(density) { StageLayout.sideWidth(this, constraints.maxWidth.toFloat()).toDp() }
    TouchedNeck(viewModel, options, isWide = true)
    Column(Modifier.width(side).align(Alignment.TopStart)) {
        Score(viewModel, Modifier.fillMaxWidth().height(StageLayout.HEADER))
        Box(Modifier.fillMaxWidth().height(StageLayout.SLOT), contentAlignment = Alignment.Center) { Combo(viewModel, isRunning) }
    }
    Column(Modifier.width(side).align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
        Box(Modifier.height(StageLayout.HEADER), contentAlignment = Alignment.Center) { PauseButton(viewModel, isRunning) }
        FuryBar(viewModel, Modifier.padding(horizontal = 5.dp, vertical = 8.dp))
    }
}

@Composable
private fun Score(viewModel: GameViewModel, modifier: Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    val numbers = viewModel.numbers
    viewModel.track?.albumArtUri?.let { TrackArtwork(it, 48.dp, 4.dp, Modifier.padding(end = 12.dp)) }
    Column(Modifier.weight(1f)) {
        val isYarn = LocalArt.current == ArtStyle.HUICHOL
        InkedText(numbers.score.withThousands(), MaterialTheme.typography.labelLarge.copy(fontSize = 24.sp, lineHeight = 26.sp, letterSpacing = 0.sp), isYarn, MaterialTheme.colorScheme.primary)
        InkedText(
            stringResource(R.string.game_combo, numbers.combo, numbers.multiplier).uppercase(), MaterialTheme.typography.labelMedium, isYarn,
            if (numbers.isFurious) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (viewModel.isGig) CrowdMeter(numbers.crowd)
    }
}

/** What the crowd still stands. */
@Composable
private fun CrowdMeter(crowd: Float) {
    val said = stringResource(R.string.gig_crowd)
    val color = if (crowd < GameSession.ANGRY_CROWD) signal() else MaterialTheme.colorScheme.onBackground
    SegmentBar({ crowd }, Modifier.padding(top = 3.dp).widthIn(max = 160.dp).height(5.dp), blocks = 20, color = color, said = said)
}

@Composable
private fun PauseButton(viewModel: GameViewModel, isRunning: Boolean) =
    RoundButton(Icons.Outlined.Pause, stringResource(R.string.pause), isEnabled = isRunning, onClick = viewModel::pause)

/** It has nothing to touch, so the fingers go through it. */
@Composable
private fun Combo(viewModel: GameViewModel, isRunning: Boolean, modifier: Modifier = Modifier) {
    val combo = viewModel.numbers.combo
    // Before the song it is only a point, because its first time takes long
    if (viewModel.phase == GamePhase.Countdown && combo == 0) ComboFire(SHOWN_COMBO, modifier.scale(0.01f))
    if (combo >= SHOWN_COMBO && isRunning) ComboFire(combo, modifier)
}

@Composable
private fun TouchedNeck(viewModel: GameViewModel, options: GameOptions, isWide: Boolean) {
    val view = LocalView.current
    val lanes = viewModel.lanes
    val instrument = viewModel.instrument
    Fretboard(
        viewModel, options, isWide,
        // A thumb at the edge plays, and doesn't go back
        Modifier.fillMaxSize().systemGestureExclusion().pointerInput(instrument, lanes, options, isWide) {
            followFingers(StageLayout(this, Size(size.width.toFloat(), size.height.toFloat()), instrument, lanes, options, isWide), view, viewModel)
        }
    )
}

/** Each finger belongs to the lane where it came down, until it goes up. */
private suspend fun PointerInputScope.followFingers(layout: StageLayout, view: View, viewModel: GameViewModel) = awaitPointerEventScope {
    val fingers = HashMap<PointerId, Int>()
    while (true) {
        for (change in awaitPointerEvent().changes) {
            val atNs = change.uptimeMillis * 1_000_000L
            if (change.changedToDown()) {
                val lane = layout.laneAt(change.position.x, change.position.y) ?: continue
                fingers[change.id] = lane
                val touch = viewModel.press(lane, atNs)
                if (touch != null && touch != Touch.MISS) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } else if (change.changedToUpIgnoreConsumed()) {
                // Also when the system takes it away
                val lane = fingers.remove(change.id)
                if (lane != null && lane !in fingers.values) viewModel.release(lane, atNs)
            }
        }
    }
}

@Composable
private fun FuryBar(viewModel: GameViewModel, modifier: Modifier) {
    val view = LocalView.current
    val numbers = viewModel.numbers
    val isReady = numbers.canStartFury && !numbers.isFurious
    val blockOff = MaterialTheme.colorScheme.outline
    val isYarn = LocalArt.current == ArtStyle.HUICHOL
    val signal = signal()
    val path = remember { Path() }
    Box(
        contentAlignment = if (isReady) Alignment.Center else Alignment.TopStart,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .drawBehind {
                // Read with each frame, only while drawing
                viewModel.timeMs
                val fury = viewModel.session?.fury ?: 0f
                if (isYarn) return@drawBehind drawYarnFury(path, fury, isReady, numbers.isFurious)
                drawRect(if (isReady) Signal else Color.Black)
                if (!isReady) inset(12.dp.toPx(), size.height - 20.dp.toPx(), 12.dp.toPx(), 12.dp.toPx()) {
                    drawBlocks(fury, 32, if (numbers.isFurious) Signal else Color.White, blockOff)
                }
            }
            .border(1.dp, if (isYarn) Yarns.Yellow.base else if (isReady || numbers.isFurious) signal else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            // On touching, because lifting the finger would be late
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (viewModel.startFury()) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
    ) {
        Text(
            stringResource(if (isReady) R.string.game_fury_ready else R.string.game_fury).uppercase(),
            Modifier.padding(horizontal = 12.dp, vertical = if (isReady) 0.dp else 10.dp), if (isReady) Color.White else MaterialTheme.colorScheme.onBackground,
            style = if (isReady) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium
        )
    }
}

/** The fury in triangles, which turn hot as they fill. Once it is ready they are the edges of its button. */
private fun DrawScope.drawYarnFury(path: Path, fury: Float, isReady: Boolean, isFurious: Boolean) {
    val side = 10.dp.toPx()
    if (isReady) {
        drawRect(Yarns.Pink.deep)
        val tall = 11.dp.toPx()
        for (y in floatArrayOf(5.dp.toPx(), size.height - 5.dp.toPx() - tall)) drawGreca(path, 1f, Offset(side, y), Size(size.width - 2 * side, tall), Yarns.heat, Yarns.Pink.deep)
        return
    }
    drawRect(Yarns.Ink)
    val tall = 19.dp.toPx()
    drawGreca(path, fury, Offset(side, size.height - tall - 7.dp.toPx()), Size(size.width - 2 * side, tall), if (isFurious) listOf(Yarns.Yellow.base, Yarns.Hot) else Yarns.heat, Yarns.Purple.deep)
}

/** What is shown while nothing moves. */
@Composable
private fun Panel(
    viewModel: GameViewModel, phase: GamePhase, onExit: () -> Unit,
    onOpenRecords: () -> Unit, onChangeButtons: () -> Unit, onEdit: (Track, Instrument, GameLevel) -> Unit
) {
    val track = viewModel.track ?: return
    val onPickSong = { viewModel.quit(viewModel::leaveSong) }
    val isSmall = phase == GamePhase.Paused || phase == GamePhase.ThrownOut || phase is GamePhase.Finished
    val song: @Composable ColumnScope.() -> Unit = {
        if (isSmall) SongLabel(track.title, track.artist, track.albumArtUri)
        else if (phase != GamePhase.Calibrating) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                Text(track.title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineLarge, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                Hint(track.artist)
            }
            TrackArtwork(track.albumArtUri, 88.dp, 4.dp)
        }
    }
    val choices: @Composable ColumnScope.() -> Unit = choices@{
        when (phase) {
            GamePhase.Choosing -> {
                InstrumentPicker(viewModel)
                PartPicker(track, viewModel.part, viewModel::choosePart)
                val best by viewModel.best.collectAsStateWithLifecycle()
                val edited by viewModel.editedLevels.collectAsStateWithLifecycle()
                val options by viewModel.options.collectAsStateWithLifecycle()
                Label(R.string.game_choose_level, Modifier.padding(top = 12.dp))
                GameLevel.entries.forEach { level ->
                    val mark = if (level in edited) stringResource(R.string.editor_edited) else null
                    val detail = listOfNotNull(mark, best[level]?.score?.withThousands()).joinToString(" · ")
                    Choice(stringResource(level.label), isMain = level == viewModel.level, detail = detail) { viewModel.start(level) }
                }
                Column(Modifier.padding(top = 20.dp)) {
                    LinkRow(stringResource(R.string.editor_open)) { onEdit(track, options.instrument, viewModel.level) }
                    LinkRow(stringResource(R.string.game_buttons), onClick = onChangeButtons)
                    LinkRow(stringResource(R.string.records_title), onClick = onOpenRecords)
                    LinkRow(stringResource(R.string.game_pick_other), onClick = onPickSong)
                }
                DelayRow(viewModel)
            }
            GamePhase.Loading -> {
                Working(stringResource(R.string.game_loading), { viewModel.progress }, Modifier.padding(top = 48.dp))
            }
            GamePhase.Unreadable -> {
                Message(R.string.game_unreadable)
                if (viewModel.isGig) Choice(stringResource(R.string.gig_skip), isMain = true, onClick = viewModel::skipSong) else if (viewModel.isTest) BackToEditor(onExit) else Choice(stringResource(R.string.game_pick_other), isMain = true, onClick = onPickSong)
            }
            GamePhase.EmptyPart -> {
                Message(R.string.game_empty_part)
                if (viewModel.isTest) return@choices BackToEditor(onExit)
                Choice(stringResource(R.string.game_other_part), isMain = true, onClick = viewModel::chooseAgain)
                Choice(stringResource(R.string.game_pick_other), onClick = onPickSong)
            }
            GamePhase.Paused -> {
                Title(R.string.game_paused)
                Choice(stringResource(R.string.game_resume), isMain = true, onClick = viewModel::resume)
                // In a concert there is no way back
                if (!viewModel.isGig) {
                    Choice(stringResource(R.string.game_restart), onClick = viewModel::restart)
                    if (!viewModel.isTest) Choice(stringResource(R.string.game_pick_other), onClick = onPickSong)
                }
                Choice(stringResource(R.string.game_buttons), onClick = onChangeButtons)
                if (viewModel.isTest) BackToEditor(onExit) else Choice(stringResource(R.string.game_exit)) { viewModel.quit(onExit) }
                DelayRow(viewModel)
            }
            GamePhase.ThrownOut -> {
                Title(R.string.gig_thrown_out, signal())
                Message(R.string.gig_thrown_out_desc)
                Choice(stringResource(R.string.gig_try_again), isMain = true, onClick = viewModel::restart)
                Choice(stringResource(R.string.gig_leave), onClick = onExit)
            }
            is GamePhase.Finished -> Result(viewModel, phase, onPickSong, onExit)
            GamePhase.Calibrating -> Calibrator(viewModel)
            GamePhase.Countdown, GamePhase.Playing, GamePhase.Booed -> Unit
        }
    }
    val options by viewModel.options.collectAsStateWithLifecycle()
    val ending = when (phase) {
        is GamePhase.Finished -> Ending.of(phase.result)
        GamePhase.ThrownOut -> Ending.THROW
        else -> null
    }
    val hasFrame = isSmall && LocalArt.current == ArtStyle.HUICHOL
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = if (phase == GamePhase.Paused || phase == GamePhase.ThrownOut) 0.92f else 0f))
            .drawWithCache {
                // It is wound once, and what is scrolled goes under it
                val frame = if (hasFrame) Sprite.of(this, size) { drawCordFrame(8.dp.toPx(), 7.dp.toPx()) } else null
                onDrawWithContent {
                    drawContent()
                    if (frame != null) with(frame) { draw(center) }
                }
            }
            .padding(if (hasFrame) 12.dp else 0.dp)
    ) {
        val canClose = phase != GamePhase.Paused && phase != GamePhase.ThrownOut
        val top: @Composable () -> Unit = {
            if (canClose) RoundButton(
                Icons.Outlined.Close, stringResource(R.string.close), Modifier.padding(bottom = 24.dp),
                onClick = if (phase == GamePhase.Calibrating) viewModel::closeCalibration else if (viewModel.isGig || viewModel.isTest) onExit else viewModel::leaveSong
            )
        }
        if (maxWidth > maxHeight) {
            Row(Modifier.align(Alignment.Center).widthIn(max = 960.dp).fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(0.8f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                    top()
                    song()
                    ending?.let { HeroShow(it, viewModel.finishedAtNs, isCalm = !options.movesStage, height = 220.dp, Modifier.padding(top = 16.dp)) }
                }
                PanelColumn(Modifier.weight(1f).padding(vertical = 16.dp), content = choices)
            }
        } else {
            PanelColumn(Modifier.align(Alignment.TopCenter).widthIn(max = 480.dp).padding(horizontal = 24.dp, vertical = 8.dp)) {
                Box(Modifier.offset(x = (-8).dp)) { top() }
                song()
                ending?.let { HeroShow(it, viewModel.finishedAtNs, isCalm = !options.movesStage, height = 300.dp, Modifier.padding(top = 12.dp)) }
                Spacer(Modifier.height(if (isSmall && ending == null) 32.dp else 12.dp))
                choices()
            }
        }
    }
}

/** What has happened, as the first thing that is seen. */
@Composable
private fun Title(@StringRes text: Int, color: Color = MaterialTheme.colorScheme.primary) =
    Text(stringResource(text), Modifier.padding(bottom = 12.dp).semantics { heading() }, color, style = MaterialTheme.typography.headlineLarge)

@Composable
private fun InstrumentPicker(viewModel: GameViewModel) {
    val options by viewModel.options.collectAsStateWithLifecycle()
    Segments(Instrument.entries, options.instrument, { stringResource(it.label) }) { viewModel.change(options.copy(instrument = it)) }
}

/** From the top, and what doesn't fit is scrolled. */
@Composable
private fun PanelColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).then(modifier), Arrangement.spacedBy(12.dp), content = content)

@Composable
private fun Result(viewModel: GameViewModel, finished: GamePhase.Finished, onPickSong: () -> Unit, onExit: () -> Unit) {
    val result = finished.result
    finished.gigEnd?.let { return GigResult(it, onExit) }
    Label("${stringResource(if (finished.isPart) R.string.game_part_finished else R.string.game_song_finished)} ${stringResource(viewModel.instrument.label)} · ${stringResource(viewModel.level.label)}")
    Hero(result.score.withThousands(), size = 88)
    if (finished.isRecord) NewRecord()
    val accuracy = (result.accuracy * 100).roundToInt()
    Column(Modifier.padding(top = 24.dp), Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(R.string.game_accuracy, Modifier.weight(1f))
            Text("$accuracy %", style = MaterialTheme.typography.labelLarge)
        }
        SegmentBar({ result.accuracy }, Modifier.height(16.dp))
    }
    Column {
        Figure(stringResource(R.string.game_best_combo), result.bestCombo.withThousands())
        Figure(stringResource(R.string.game_perfect), result.perfect.withThousands())
        Figure(stringResource(R.string.game_good), result.good.withThousands())
        Figure(stringResource(R.string.game_missed), result.missed.withThousands())
    }
    // Always late, or always early, is the phone and not the player
    val lateness = result.latenessMs?.let { (it / DELAY_STEP_MS.toFloat()).roundToInt() * DELAY_STEP_MS } ?: 0
    if (abs(lateness) >= 2 * DELAY_STEP_MS) {
        Hint(stringResource(if (lateness > 0) R.string.game_was_late else R.string.game_was_early, abs(lateness)))
        DelayRow(viewModel)
    }
    Spacer(Modifier.height(4.dp))
    val gig = viewModel.gig
    if (gig != null) {
        // Once the last one is paid, all of it is shown instead
        if (!gig.isOver) Choice(stringResource(R.string.gig_next, gig.index + 1, gig.songs.size), isMain = true, onClick = viewModel::playNext)
        return
    }
    Choice(stringResource(R.string.game_again), isMain = true, onClick = viewModel::restart)
    if (viewModel.isTest) return BackToEditor(onExit)
    Choice(stringResource(R.string.game_pick_other), onClick = onPickSong)
    Choice(stringResource(R.string.game_other_level), onClick = viewModel::chooseAgain)
    Choice(stringResource(R.string.game_exit), onClick = onExit)
}

@Composable
private fun BackToEditor(onClick: () -> Unit) = Choice(stringResource(R.string.editor_back), onClick = onClick)

/** What the band got for a concert. */
@Composable
private fun GigResult(end: GigEnd, onExit: () -> Unit) {
    Label(R.string.gig_finished)
    Stars(end.stars, stringResource(R.string.stars_said, end.stars), Modifier.padding(vertical = 16.dp), size = 40.dp)
    if (end.stars > end.before && end.before > 0) NewRecord()
    Column(Modifier.padding(bottom = 20.dp)) {
        Figure(stringResource(R.string.gig_money), "+${end.reward.money.withThousands()} $")
        Figure(stringResource(R.string.gig_fans), "+${end.reward.fans.withThousands()}")
        if (end.timesOut > 0) Figure(stringResource(R.string.gig_times_out), end.timesOut.toString())
    }
    Choice(stringResource(R.string.gig_back), isMain = true, onClick = onExit)
}

/** The whole song, or from where to where. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartPicker(track: Track, part: ClosedFloatingPointRange<Float>?, onChange: (ClosedFloatingPointRange<Float>?) -> Unit) {
    val whole = 0f..track.durationMs.toFloat()
    // Too short to have a part
    if (whole.endInclusive < 2 * SHORTEST_PART_MS) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(R.string.game_which_part)
        Segments(listOf(false, true), part != null, { stringResource(if (it) R.string.game_only_part else R.string.game_from_start_to_end) }) { if (!it) onChange(null) else if (part == null) onChange(whole) }
        if (part == null) return@Column
        val start = DurationFormatter.formatMs(part.start.toLong())
        val end = DurationFormatter.formatMs(part.endInclusive.toLong())
        Text(stringResource(R.string.game_part, start, end), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        val startLabel = stringResource(R.string.game_part_start)
        val endLabel = stringResource(R.string.game_part_end)
        RangeSlider(
            value = part,
            onValueChange = { new ->
                // The one that is moved stops before the other one
                val from = if (new.start != part.start) new.start.coerceAtMost(part.endInclusive - SHORTEST_PART_MS) else part.start
                val to = if (new.endInclusive != part.endInclusive) new.endInclusive.coerceAtLeast(part.start + SHORTEST_PART_MS) else part.endInclusive
                onChange(from..to)
            },
            valueRange = whole,
            // At the edge of the screen a finger would go back instead
            modifier = Modifier.systemGestureExclusion(),
            startThumb = { LineThumb(Modifier.semantics { contentDescription = "$startLabel $start" }) },
            endThumb = { LineThumb(Modifier.semantics { contentDescription = "$endLabel $end" }) },
            track = { state -> Line { state.activeRangeStart / whole.endInclusive..state.activeRangeEnd / whole.endInclusive } }
        )
        Hint(stringResource(R.string.game_part_note))
    }
}

@Composable
internal fun NewRecord() = Text(stringResource(R.string.records_new).uppercase(), color = signal(), style = MaterialTheme.typography.labelLarge)

@Composable
internal fun Message(@StringRes text: Int) = Text(stringResource(text))

/** How much later the song is heard than the phone says. */
@Composable
private fun DelayRow(viewModel: GameViewModel) {
    val delayMs by viewModel.delayMs.collectAsStateWithLifecycle()
    val isBluetooth by viewModel.usesBluetooth.collectAsStateWithLifecycle()
    Column(Modifier.padding(top = 32.dp), Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(if (isBluetooth) R.string.game_delay_bluetooth else R.string.game_delay, Modifier.weight(1f))
            RoundButton(Icons.Outlined.Remove, stringResource(R.string.game_delay_less)) { viewModel.changeDelay(-DELAY_STEP_MS) }
            Text("$delayMs ms", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 64.dp))
            RoundButton(Icons.Outlined.Add, stringResource(R.string.game_delay_more)) { viewModel.changeDelay(DELAY_STEP_MS) }
        }
        Hint(stringResource(R.string.game_delay_desc))
        Choice(stringResource(R.string.game_calibrate), Modifier.padding(top = 8.dp), onClick = viewModel::calibrate)
    }
}

/** By ear only: anything that moved with the clicks would be followed with the eyes. */
@Composable
private fun Calibrator(viewModel: GameViewModel) {
    val calibration = viewModel.calibration
    if (calibration.isOver) {
        if (calibration.delayMs == null) {
            Message(R.string.game_calibrate_unsteady)
        } else {
            Label(R.string.game_calibrate_result)
            Hero("${calibration.delayMs}", Modifier.padding(bottom = 24.dp), unit = "ms", size = 96)
            Choice(stringResource(R.string.game_calibrate_use), isMain = true, onClick = viewModel::saveCalibration)
        }
        Choice(stringResource(R.string.game_calibrate_again), isMain = calibration.delayMs == null, onClick = viewModel::calibrate)
        Choice(stringResource(R.string.cancel), onClick = viewModel::closeCalibration)
        return
    }
    Title(R.string.game_calibrate)
    Message(R.string.game_calibrate_desc)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(top = 32.dp)
            .size(240.dp)
            .clip(CircleShape)
            .then(if (isYarn) Modifier.yarnPill(MainBands, MaterialTheme.colorScheme.primary) else Modifier.background(MaterialTheme.colorScheme.primary))
            .pointerInput(Unit) { awaitEachGesture { viewModel.tapClick(awaitFirstDown().uptimeMillis * 1_000_000L) } }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.game_calibrate_tap).uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            Text("${calibration.taps}/${TapCalibration.TAPS}", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

private const val DELAY_STEP_MS = 10
private const val SHORTEST_PART_MS = 10_000f
