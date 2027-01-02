package com.jehutyx.apps.trvehero.ui.game

import com.jehutyx.apps.trvehero.core.battle.Lesson
import androidx.compose.ui.res.stringArrayResource
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.core.game.Ending
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.Hold
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.core.util.DurationFormatter
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.data.career.GigEnd
import com.jehutyx.apps.trvehero.ui.career.Poster
import com.jehutyx.apps.trvehero.ui.career.PosterSong
import com.jehutyx.apps.trvehero.ui.career.ToolView
import com.jehutyx.apps.trvehero.ui.career.said
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Figure
import com.jehutyx.apps.trvehero.ui.components.Footer
import com.jehutyx.apps.trvehero.ui.components.Hero
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.Line
import com.jehutyx.apps.trvehero.ui.components.LineThumb
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SacredBackground
import com.jehutyx.apps.trvehero.ui.components.SegmentBar
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.components.SmallerText
import com.jehutyx.apps.trvehero.ui.components.SongLabel
import com.jehutyx.apps.trvehero.ui.components.SongPickerSheet
import com.jehutyx.apps.trvehero.ui.components.Stars
import com.jehutyx.apps.trvehero.ui.components.TrackArtwork
import com.jehutyx.apps.trvehero.ui.components.Working
import com.jehutyx.apps.trvehero.ui.components.beadFrame
import com.jehutyx.apps.trvehero.ui.components.drawBeadRow
import com.jehutyx.apps.trvehero.ui.components.lit
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop

@get:StringRes
internal val GameLevel.label: Int
    get() = when (this) {
        GameLevel.EASY -> R.string.game_easy
        GameLevel.NORMAL -> R.string.game_normal
        GameLevel.HARD -> R.string.game_hard
        GameLevel.EXPERT -> R.string.game_expert
    }

@get:StringRes
internal val Instrument.label: Int
    get() = when (this) {
        Instrument.GUITAR -> R.string.game_guitar
        Instrument.BASS -> R.string.game_bass
        Instrument.DRUMS -> R.string.game_drums
    }

/** Plays a song as notes to touch. It begins with the last songs, unless it was opened for one. */
@Composable
fun GameScreen(viewModel: GameViewModel, onExit: () -> Unit, onOpenOptions: () -> Unit, onOpenRecords: () -> Unit, onOpenBosses: () -> Unit, onOpenCareer: () -> Unit, onEdit: (Track, Instrument, GameLevel) -> Unit) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    var isChangingButtons by rememberSaveable { mutableStateOf(false) }
    val options by viewModel.options.collectAsStateWithLifecycle()
    val look by viewModel.look.collectAsStateWithLifecycle()
    val phase = viewModel.phase
    val isRunning = phase == GamePhase.Playing || phase == GamePhase.Countdown
    HoldScreen(isRunning, options.hold)
    LaunchedEffect(viewModel) { viewModel.takeRequests() }
    // Another app can bring a song while they are open
    LaunchedEffect(viewModel.track?.id) {
        isPicking = false
        isChangingButtons = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.pause()
    }
    BackHandler {
        when {
            isRunning -> viewModel.pause()
            phase == GamePhase.Booed -> viewModel.endBoo()
            phase == GamePhase.Paused -> viewModel.quit { if (viewModel.isTest || !viewModel.goBack()) onExit() }
            !viewModel.goBack() -> onExit()
        }
    }
    LaunchedEffect(isRunning) { while (isRunning) withFrameNanos { viewModel.onFrame() } }

    val isOnStage = viewModel.session != null && phase !is GamePhase.Finished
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
        if (isOnStage && options.hasRooster) Rooster(viewModel, isCalm = !options.movesStage, Modifier.fillMaxSize())
        val isHome = viewModel.track == null && !viewModel.isGig && !viewModel.isTest && !isRunning && phase != GamePhase.Booed
        val isMenu = !isOnStage && phase !is GamePhase.Finished
        if (isMenu) SacredBackground(if (isHome) 1f else 0.6f)
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (isOnStage) Stage(viewModel, options, isRunning)
            if (phase == GamePhase.Countdown && viewModel.countdown > 0) {
                Text(viewModel.countdown.toString(), Modifier.align(Alignment.Center), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.displayLarge.copy(fontSize = 160.sp, lineHeight = 160.sp))
            }
            when {
                isRunning -> Unit
                phase == GamePhase.Booed -> Boo(viewModel::endBoo)
                isHome ->
                    GameHome(viewModel.isSongMissing, isCalm = !options.movesStage, onPickSong = { isPicking = true }, onOpenCareer = onOpenCareer, onOpenOptions = onOpenOptions, onOpenRecords = onOpenRecords, onOpenBosses = onOpenBosses, onExit = onExit)
                else -> Panel(viewModel, phase, onExit, onChangeButtons = { isChangingButtons = true }, onEdit)
            }
        }
        if (phase is GamePhase.Finished && !phase.isFailed) FinishParty(viewModel.finishedAtNs, isCalm = !options.movesStage, Modifier.fillMaxSize())
    }
    if (isPicking) {
        val songs by viewModel.songs.collectAsStateWithLifecycle()
        val recent by viewModel.recent.collectAsStateWithLifecycle()
        val ratings by viewModel.ratings.collectAsStateWithLifecycle()
        SongPickerSheet(
            tracks = songs,
            recent = recent.orEmpty(),
            ratings = ratings,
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
internal fun HoldScreen(isRunning: Boolean, hold: Hold) {
    val view = LocalView.current
    val activity = view.context as? Activity
    DisposableEffect(isRunning) {
        view.keepScreenOn = isRunning
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(isRunning, hold) {
        val isLying = view.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isHeldRight = hold == Hold.AUTO || isLying == (hold == Hold.LYING)
        activity?.requestedOrientation = when {
            // A concert begins at once, and it can't be locked before it is as the player asked
            isRunning && isHeldRight -> ActivityInfo.SCREEN_ORIENTATION_LOCKED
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
    // In a pill, to be read over any stage
    val pill = Modifier.weight(1f, fill = false).background(Neon.Panel, RoundedCornerShape(16.dp)).border(2.dp, if (numbers.isFurious) Neon.Peyote else Neon.Solar, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 2.dp)
    Column(pill) {
        Text(numbers.score.withThousands(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge.copy(fontSize = 24.sp, lineHeight = 26.sp, letterSpacing = 0.sp), softWrap = false, maxLines = 1)
        Text(
            stringResource(R.string.game_combo, numbers.combo, numbers.multiplier).uppercase(), color = if (numbers.isFurious) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium, softWrap = false, maxLines = 1
        )
        if (viewModel.hasCrowd) CrowdMeter(numbers.crowd)
    }
}

/** What the crowd still stands. */
@Composable
private fun CrowdMeter(crowd: Float) {
    val said = stringResource(R.string.gig_crowd)
    val color = if (crowd < GameSession.ANGRY_CROWD) Neon.Peyote else MaterialTheme.colorScheme.onBackground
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
    val style = viewModel.style
    val isSlide = style != PlayStyle.TAPS
    LaunchedEffect(isSlide) {
        if (isSlide) snapshotFlow { viewModel.slidNotes }.drop(1).collect { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
    }
    Fretboard(
        viewModel, options, isWide,
        // A thumb at the edge plays, and doesn't go back
        Modifier.fillMaxSize().systemGestureExclusion().pointerInput(instrument, lanes, options, isWide, style) {
            val layout = StageLayout(this, Size(size.width.toFloat(), size.height.toFloat()), instrument, lanes, options, isWide, isSlide)
            if (isSlide) slideFinger(layout, view, viewModel, touches = style != PlayStyle.PATH) else followFingers(layout, view, viewModel)
        }
    )
}

/**
 * The last finger that came down is the one that slides. When it goes up, one that was still there takes its place.
 *
 * @param touches whether they also touch notes, each in the lane where it came down
 */
private suspend fun PointerInputScope.slideFinger(layout: StageLayout, view: View, viewModel: GameViewModel, touches: Boolean) = awaitPointerEventScope {
    val lanes = HashMap<PointerId, Int>()
    val tracks = HashMap<PointerId, SlideTrack>()
    val places = LinkedHashMap<PointerId, Float>()
    while (true) {
        for (change in awaitPointerEvent().changes) {
            val atNs = change.uptimeMillis * 1_000_000L
            if (change.changedToDown()) {
                val track = layout.trackAt(change.position.x, change.position.y) ?: continue
                tracks[change.id] = track
                places[change.id] = track.at(change.position.x)
                val lane = if (touches) layout.laneAt(change.position.x, change.position.y) else null
                if (lane != null) {
                    lanes[change.id] = lane
                    val touch = viewModel.press(lane, atNs)
                    if (touch != null && touch != Touch.MISS) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                viewModel.slide(places[change.id], 0f, atNs)
            } else if (change.changedToUpIgnoreConsumed()) {
                if (tracks.remove(change.id) == null) continue
                places.remove(change.id)
                val lane = lanes.remove(change.id)
                if (lane != null && lane !in lanes.values) viewModel.release(lane, atNs)
                viewModel.slide(places.values.lastOrNull(), 0f, atNs)
            } else if (change.pressed) {
                places[change.id] = tracks[change.id]?.at(change.position.x) ?: continue
                val byDp = (change.position - change.previousPosition).getDistance() / density
                if (change.id == places.keys.last()) viewModel.slide(places[change.id], byDp, atNs) else lanes[change.id]?.let { viewModel.bend(it, byDp) }
            }
        }
    }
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
            } else if (change.pressed) {
                // It can go out of its lane: only lifting it ends the note
                fingers[change.id]?.let { viewModel.bend(it, (change.position - change.previousPosition).getDistance() / density) }
            }
        }
    }
}

@Composable
private fun FuryBar(viewModel: GameViewModel, modifier: Modifier) {
    val view = LocalView.current
    val numbers = viewModel.numbers
    val isReady = numbers.canStartFury && !numbers.isFurious
    val shape = RoundedCornerShape(16.dp)
    Box(
        contentAlignment = if (isReady) Alignment.Center else Alignment.TopStart,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .drawBehind {
                // Read with each frame, only while drawing
                viewModel.timeMs
                val fury = viewModel.session?.fury ?: 0f
                drawBeadFury(fury, isReady, numbers.isFurious)
            }
            .border(2.dp, if (numbers.isFurious) Neon.Peyote else Neon.Solar, shape)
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
            Modifier.padding(horizontal = 12.dp, vertical = if (isReady) 0.dp else 10.dp), if (!isReady) MaterialTheme.colorScheme.onBackground else Neon.Obsidian,
            style = if (isReady) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium
        )
    }
}

/** The fury in beads, which turn hot as they fill. Once it is ready it is a button of gold, with beads at its edges. */
private fun DrawScope.drawBeadFury(fury: Float, isReady: Boolean, isFurious: Boolean) {
    val side = 12.dp.toPx()
    if (isReady) {
        drawRect(Brush.horizontalGradient(listOf(Neon.Marigold, Neon.Solar, Neon.Marigold)))
        for (top in floatArrayOf(6.dp.toPx(), size.height - 14.dp.toPx())) inset(side, top, side, size.height - top - 8.dp.toPx()) { drawBeadRow(1f, Neon.Peyote) }
        return
    }
    drawRect(Neon.Panel)
    inset(side, size.height - 23.dp.toPx(), side, 8.dp.toPx()) { drawBeadRow(fury, if (isFurious) Neon.Solar else null) }
}

/** What is shown while nothing moves. */
@Composable
private fun Panel(
    viewModel: GameViewModel, phase: GamePhase, onExit: () -> Unit,
    onChangeButtons: () -> Unit, onEdit: (Track, Instrument, GameLevel) -> Unit
) {
    val track = viewModel.track ?: return
    val onPickSong = { viewModel.quit(viewModel::leaveSong) }
    // Back to where the song came from
    val onLeave: () -> Unit = if (viewModel.isGig || viewModel.isFromApp) onExit else viewModel::chooseAgain
    val isSmall = phase == GamePhase.Paused || phase == GamePhase.ThrownOut || phase is GamePhase.Finished
    val options by viewModel.options.collectAsStateWithLifecycle()
    val ways = waysOf(viewModel, phase, onPickSong, onLeave, onExit, onChangeButtons) { onEdit(track, options.instrument, viewModel.level) }
    val facts: @Composable ColumnScope.() -> Unit = {
        when (phase) {
            GamePhase.Choosing -> {
                InstrumentPicker(viewModel)
                PartPicker(track, viewModel.part, viewModel::choosePart)
                val best by viewModel.best.collectAsStateWithLifecycle()
                val edited by viewModel.editedLevels.collectAsStateWithLifecycle()
                Label(R.string.game_choose_level, Modifier.padding(top = 12.dp))
                LevelTiles(viewModel.level, { best[it]?.score }, edited, viewModel::choose)
                FretsPicker(options.instrument, options.frets) { viewModel.change(options.copy(frets = it)) }
                StylePicker(options.instrument, options.style) { viewModel.change(options.copy(style = it)) }
            }
            GamePhase.Loading -> Working(stringResource(R.string.game_loading), { viewModel.progress }, Modifier.padding(top = 48.dp))
            GamePhase.Unreadable -> Message(R.string.game_unreadable)
            GamePhase.EmptyPart -> Message(R.string.game_empty_part)
            GamePhase.Paused -> Title(R.string.game_paused)
            GamePhase.ThrownOut -> {
                Title(R.string.gig_thrown_out, Neon.Peyote)
                Message(R.string.gig_thrown_out_desc)
            }
            is GamePhase.Finished -> Result(viewModel, phase)
            GamePhase.Countdown, GamePhase.Playing, GamePhase.Booed -> Unit
        }
    }
    val ending = when (phase) {
        is GamePhase.Finished -> if (phase.isFailed) Ending.THROW else Ending.of(phase.result)
        GamePhase.ThrownOut -> Ending.THROW
        else -> null
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = if (phase == GamePhase.Paused || phase == GamePhase.ThrownOut) 0.92f else 0f))
            .then(if (isSmall) Modifier.padding(6.dp).beadFrame(20.dp).padding(8.dp) else Modifier)
    ) {
        val canClose = phase != GamePhase.Paused && phase != GamePhase.ThrownOut
        val onClose = if (viewModel.isGig || viewModel.isTest || viewModel.isFromApp) onExit else viewModel::leaveSong
        val isWide = maxWidth > maxHeight
        val isShort = maxHeight < 680.dp
        // On a small phone what is written goes first
        val heroHeight = if (isWide) 220.dp else (maxHeight * 0.3f).coerceIn(120.dp, 220.dp)
        val song: @Composable ColumnScope.() -> Unit = {
            if (!isSmall) SongHeader(track, if (isShort && !isWide) 72.dp else 128.dp, onClose) else {
                if (canClose) RoundButton(Icons.Outlined.Close, stringResource(R.string.close), Modifier.offset(x = (-8).dp).padding(bottom = 12.dp), onClick = onClose)
                SongLabel(track.title, track.artist, track.albumArtUri)
            }
        }
        if (isWide) {
            Row(Modifier.align(Alignment.Center).widthIn(max = 960.dp).fillMaxSize().padding(horizontal = 16.dp), Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(0.8f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                    song()
                    ending?.let { HeroShow(it, viewModel.finishedAtNs, isCalm = !options.movesStage, height = heroHeight, Modifier.padding(top = 16.dp)) }
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp), Arrangement.spacedBy(12.dp), content = facts)
                    if (ways.isNotEmpty()) Footer(content = { Ways(ways) })
                }
            }
        } else Column(Modifier.align(Alignment.TopCenter).widthIn(max = 480.dp).fillMaxHeight().padding(horizontal = 24.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
                song()
                // The numbers have to be seen too
                ending?.let { HeroShow(it, viewModel.finishedAtNs, isCalm = !options.movesStage, height = heroHeight, Modifier.padding(top = 4.dp)) }
                Spacer(Modifier.height(if (isSmall && ending == null) 32.dp else 4.dp))
                facts()
            }
            if (ways.isNotEmpty()) Footer(content = { Ways(ways) })
        }
    }
}

/** What can be done now: the [main] thing, and the others in a row under it. */
private class PanelWays(val main: Action?, val others: List<Action> = emptyList()) {
    fun isNotEmpty() = main != null || others.isNotEmpty()
}

@Composable
private fun Ways(ways: PanelWays) {
    ways.main?.let { Choice(it.name, isMain = true, icon = it.icon, onClick = it.onClick) }
    if (ways.others.isNotEmpty()) ActionRow(ways.others)
}

@Composable
private fun waysOf(
    viewModel: GameViewModel, phase: GamePhase, onPickSong: () -> Unit, onLeave: () -> Unit, onExit: () -> Unit, onChangeButtons: () -> Unit, onEdit: () -> Unit
): PanelWays {
    val pick = Action(Icons.Outlined.LibraryMusic, stringResource(R.string.game_other_song_short), Neon.Green, onClick = onPickSong)
    val toEditor = Action(Icons.Outlined.Edit, stringResource(R.string.editor_back), Neon.Marigold, onClick = onExit)
    val leave = Action(Icons.AutoMirrored.Outlined.Logout, stringResource(R.string.game_exit), Neon.Crimson) { viewModel.quit(onLeave) }
    return when (phase) {
        GamePhase.Choosing -> PanelWays(
            Action(Icons.Outlined.PlayArrow, stringResource(R.string.game_play)) { viewModel.start(viewModel.level) },
            listOf(Action(Icons.Outlined.Edit, stringResource(R.string.editor_open_short), Neon.Marigold, onClick = onEdit), pick, Action(Icons.Outlined.TouchApp, stringResource(R.string.game_buttons_short), onClick = onChangeButtons))
        )
        GamePhase.Unreadable -> PanelWays(
            if (viewModel.isGig) Action(Icons.Outlined.SkipNext, stringResource(R.string.gig_skip), onClick = viewModel::skipSong) else if (viewModel.isTest) toEditor
            else Action(pick.icon, stringResource(R.string.game_pick_other), onClick = onPickSong)
        )
        GamePhase.EmptyPart -> if (viewModel.isTest) PanelWays(toEditor) else PanelWays(Action(Icons.Outlined.ContentCut, stringResource(R.string.game_other_part), onClick = viewModel::chooseAgain), listOf(pick))
        GamePhase.Paused -> {
            val restart = Action(Icons.Outlined.Replay, stringResource(R.string.game_restart_short), Neon.Solar, onClick = viewModel::restart)
            val buttons = Action(Icons.Outlined.TouchApp, stringResource(R.string.game_buttons_short), onClick = onChangeButtons)
            PanelWays(
                Action(Icons.Outlined.PlayArrow, stringResource(R.string.game_resume), onClick = viewModel::resume),
                // In a concert there is no way back
                if (viewModel.isGig) listOf(buttons, leave) else if (viewModel.isTest) listOf(restart, buttons, toEditor) else listOf(restart, pick, buttons, leave)
            )
        }
        GamePhase.ThrownOut -> PanelWays(
            Action(Icons.Outlined.Replay, stringResource(R.string.gig_try_again), onClick = viewModel::restart),
            listOf(Action(leave.icon, stringResource(R.string.gig_leave), leave.color, onClick = onExit))
        )
        is GamePhase.Finished -> {
            val gig = viewModel.gig
            val again = Action(Icons.Outlined.Replay, stringResource(R.string.game_again), onClick = viewModel::restart)
            when {
                phase.gigEnd != null -> PanelWays(Action(Icons.Outlined.EmojiEvents, stringResource(R.string.gig_back), onClick = onExit))
                // Once the last one is paid, all of it is shown instead
                gig != null -> PanelWays(if (gig.isOver) null else Action(Icons.Outlined.SkipNext, stringResource(R.string.gig_next, gig.index + 1, gig.songs.size), onClick = viewModel::playNext))
                viewModel.isTest -> PanelWays(again, listOf(toEditor))
                else -> PanelWays(again, listOf(pick, Action(Icons.Outlined.LocalFireDepartment, stringResource(R.string.game_other_level_short), Neon.Solar, onClick = viewModel::chooseAgain), leave))
            }
        }
        GamePhase.Loading, GamePhase.Countdown, GamePhase.Playing, GamePhase.Booed -> PanelWays(null)
    }
}

/** The song. Its cover leaves room for all the levels under it. */
@Composable
private fun SongHeader(track: Track, coverSize: Dp, onClose: () -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
    Box(Modifier.fillMaxWidth()) {
        RoundButton(Icons.Outlined.Close, stringResource(R.string.close), Modifier.offset(x = (-8).dp), onClick = onClose)
        TrackArtwork(track.albumArtUri, coverSize, 16.dp, Modifier.align(Alignment.TopCenter).padding(top = 4.dp).beadFrame(16.dp).padding(5.dp))
    }
    Text(
        track.title.uppercase(), Modifier.padding(top = 10.dp).semantics { heading() }, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineLarge.lit(), maxLines = 3, overflow = TextOverflow.Ellipsis
    )
    Text(track.artist, color = Neon.Turquoise, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Hint(listOf(track.album, DurationFormatter.formatMs(track.durationMs)).filter { it.isNotBlank() }.joinToString(" · "))
}

/** What has happened, as the first thing that is seen. */
@Composable
internal fun Title(@StringRes text: Int, color: Color? = null) = Text(
    stringResource(text).uppercase(), Modifier.padding(bottom = 12.dp).semantics { heading() },
    style = MaterialTheme.typography.headlineLarge.let { if (color == null) it.lit() else it.copy(color = color) }
)

@Composable
private fun InstrumentPicker(viewModel: GameViewModel) {
    val options by viewModel.options.collectAsStateWithLifecycle()
    Segments(Instrument.entries, options.instrument, { stringResource(it.label) }) { viewModel.change(options.copy(instrument = it)) }
}

/** From the top, and what doesn't fit is scrolled. */
@Composable
internal fun PanelColumn(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).then(modifier), Arrangement.spacedBy(12.dp), content = content)

/** What the band learned, or what it needs to. */
@Composable
private fun Learned(lesson: Lesson) {
    if (lesson.experience == 0) return Hint(stringResource(R.string.song_not_learned, Lesson.ENOUGH))
    Text(stringResource(R.string.song_learned, lesson.experience), color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
    for ((level, posts) in lesson.levels.entries.groupBy({ it.value }, { it.key })) Text(stringResource(R.string.song_level, level, posts.map { it.said() }.joinToString(", ")), color = Neon.Green)
}

@Composable
private fun Result(viewModel: GameViewModel, finished: GamePhase.Finished) {
    val result = finished.result
    finished.gigEnd?.let {
        GigResult(it, viewModel.gig?.gig?.isMain != false)
        finished.lesson?.let { lesson -> Learned(lesson) }
        return GigPoster(viewModel)
    }
    if (finished.isFailed) {
        Title(R.string.game_failed, Neon.Peyote)
        Message(R.string.game_failed_desc)
    }
    if (finished.wasFedUp) Text(stringResource(R.string.gig_fed_up), color = Neon.Peyote)
    val played = listOfNotNull(stringResource(viewModel.instrument.label), stringResource(viewModel.level.label), viewModel.frets.said(), viewModel.style.said()).joinToString(" · ")
    Label(if (finished.isFailed) played else "${stringResource(if (finished.isPart) R.string.game_part_finished else R.string.game_song_finished)} $played")
    Hero(result.score.withThousands(), size = 72)
    if (finished.isRecord) NewRecord()
    GigPoster(viewModel)
    val accuracy = (result.accuracy * 100).roundToInt()
    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(R.string.game_accuracy, Modifier.weight(1f))
            Text("$accuracy %", style = MaterialTheme.typography.labelLarge)
        }
        SegmentBar({ result.accuracy }, Modifier.height(16.dp))
    }
    finished.lesson?.let { Learned(it) }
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
    }
}

/** The songs of the concert, with what was won in each one and the one that comes next. Nothing for a song alone. */
@Composable
private fun GigPoster(viewModel: GameViewModel) {
    val run = viewModel.gig ?: return
    val setlist = viewModel.gigSongs ?: return
    val ratings by viewModel.ratings.collectAsStateWithLifecycle()
    Poster(run.gig, setlist.theme, setlist.tracks.mapIndexed { place, track -> PosterSong(track, ratings[track.id], run.starsOf(place), isNext = place == run.index) })
}

/** An instrument that the band didn't have until now. */
@Composable
private fun NewTool(tool: Tool, evolution: Evolution, text: String) = Row(Modifier.padding(bottom = 12.dp).neonPanel(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    ToolView(tool, evolution, Modifier.size(96.dp, 64.dp))
    Text(text, Modifier.weight(1f), Neon.Solar)
}

/** What the band got for a concert. */
@Composable
private fun GigResult(end: GigEnd, isMain: Boolean) {
    Label(if (isMain) R.string.gig_finished else R.string.gig_street_finished)
    Stars(end.stars, stringResource(R.string.stars_said, end.stars), Modifier.padding(vertical = 16.dp), size = 40.dp)
    if (end.stars > end.before && end.before > 0) NewRecord()
    Column(Modifier.padding(bottom = 20.dp)) {
        if (isMain) {
            Figure(stringResource(R.string.gig_money), "+${end.reward.money.withThousands()} $")
            Figure(stringResource(R.string.gig_fans), "+${end.reward.fans.withThousands()}")
        }
        end.item?.let { Figure(stringResource(R.string.gig_street_item), stringArrayResource(R.array.item_names)[it.ordinal]) }
        if (end.timesOut > 0) Figure(stringResource(R.string.gig_times_out), end.timesOut.toString())
    }
    for ((tool, evolution) in end.evolved) NewTool(tool, evolution, stringResource(R.string.gig_evolved, tool.said(evolution)))
    for (tool in end.opened) NewTool(tool, Evolution.COMMON, stringResource(R.string.gig_opened, tool.said(Evolution.COMMON)))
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
internal fun NewRecord() = Text(stringResource(R.string.records_new).uppercase(), color = Neon.Peyote, style = MaterialTheme.typography.labelLarge)

@Composable
internal fun Message(@StringRes text: Int) = Text(stringResource(text))

internal const val DELAY_STEP_MS = 10
private const val SHORTEST_PART_MS = 10_000f
