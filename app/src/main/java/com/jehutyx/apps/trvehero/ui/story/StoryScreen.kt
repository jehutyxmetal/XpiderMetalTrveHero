package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.Script
import com.jehutyx.apps.trvehero.core.story.ScriptReader
import com.jehutyx.apps.trvehero.core.story.Speaker
import com.jehutyx.apps.trvehero.core.story.Step
import com.jehutyx.apps.trvehero.ui.career.BandOnStage
import com.jehutyx.apps.trvehero.ui.career.PlaceView
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.game.dimmed
import com.jehutyx.apps.trvehero.ui.game.pixelPlayers
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlinx.coroutines.delay

/** What happens to the band before a concert. */
@Composable
fun StoryScreen(viewModel: StoryViewModel, onExit: () -> Unit) {
    val exit by rememberUpdatedState(onExit)
    LaunchedEffect(viewModel.isOver) { if (viewModel.isOver) exit() }
    val languages = LocalConfiguration.current.locales
    LaunchedEffect(languages) { viewModel.readAgain() }
    LifecycleStartEffect(viewModel) {
        viewModel.setSeen(true)
        onStopOrDispose { viewModel.setSeen(false) }
    }
    val state = viewModel.state ?: return
    val place = state.progress.place ?: return
    val step = state.script.stepAt(place) ?: return
    var isSkipping by rememberSaveable { mutableStateOf(false) }
    if (isSkipping) SkipSheet(isBattle = step is Step.Battle, hasBattle = state.script.nextBattle(place) != null, onSkip = {
        isSkipping = false
        viewModel.skip()
    }, onDismiss = { isSkipping = false })

    val names = remember(state.band, state.script) { state.names() }
    // The ground goes up in a battle, for the whole band to stand on it. In a standing phone the commands hide what is missing under it
    val isBattle = step is Step.Battle
    val isStanding = LocalConfiguration.current.run { screenHeightDp > screenWidthDp }
    val lens = remember(viewModel.battle) { Lens() }
    val moves = LocalMoves.current
    // A battle is discovered when a curtain opens
    val cover = remember(viewModel.battle) { Animatable(if (moves && viewModel.battle?.count == 0) 1f else 0f) }
    LaunchedEffect(cover) { cover.animateTo(0f, tween(OPENS_MS, easing = LinearEasing)) }
    Box(Modifier.fillMaxSize().background(Neon.Obsidian)) {
        StagePlace(state.script.scenes[place.scene]?.place ?: Gig.all.first(), place.scene.hashCode(), isBattle, lens)
        // When the phone lies down the battle needs all the height, and the buttons stay over it
        val battle = viewModel.battle?.takeIf { step is Step.Battle && viewModel.bosses.isEmpty() }
        if (!isStanding && battle != null) Box(Modifier.fillMaxSize().safeDrawingPadding()) { BattleView(battle, state, names, lens, viewModel::finishBattle) }
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.SpaceBetween) {
                RoundButton(Icons.Outlined.Close, stringResource(R.string.story_leave), onClick = onExit)
                RoundButton(Icons.Outlined.SkipNext, stringResource(if (step is Step.Battle) R.string.story_skip_battle else R.string.story_skip), color = Neon.Marigold) { isSkipping = true }
            }
            when (step) {
                is Step.Say -> Saying(state, step, Script.fill(step.text, names), names, lineKey = place, onNext = viewModel::advance)
                is Step.Battle -> if (viewModel.bosses.isNotEmpty()) BossCards(viewModel.bosses, viewModel::meetBosses) else battle?.takeIf { isStanding }?.let { BattleView(it, state, names, lens, viewModel::finishBattle) }
                else -> Unit
            }
        }
        Curtain({ cover.value }, Modifier.fillMaxSize())
    }
}

/** What is behind those who speak, and behind those who fight, for whom the ground goes up. */
@Composable
private fun StagePlace(gig: Gig, sight: Int, isBattle: Boolean, lens: Lens) {
    val isStanding = LocalConfiguration.current.run { screenHeightDp > screenWidthDp }
    PlaceView(gig, sight, Modifier.fillMaxSize().seenThrough(lens).graphicsLayer {
        if (isBattle && isStanding) translationY = -size.height * 0.26f
        if (isBattle && !isStanding) {
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleX = 1.45f
            scaleY = 1.45f
            translationY = -size.height * 0.24f
        }
    }, isAlive = true, fadesTo = Neon.Obsidian, top = if (!isBattle) 0f else if (isStanding) 0.28f else 0.5f)
}

/** A battle that is not of the story, with [leave] in its corner. Once it is won and celebrated it ends by itself. */
@Composable
internal fun BattleStage(battle: BattleRun, state: StoryState, names: Map<String, String>, place: Gig, sight: Int, onEnd: (Ending) -> Unit, leave: @Composable () -> Unit) {
    val lens = remember(battle) { Lens() }
    // Who listens to the screen needs the time that it takes to read what was won
    val isListened = isListened()
    val end by rememberUpdatedState(onEnd)
    LaunchedEffect(battle, battle.isCelebrating) {
        // And what a boss taught needs to be read
        if (!battle.isCelebrating || isListened || state.teachingOf(battle.battle) != null) return@LaunchedEffect
        delay(if (battle.spoils?.let(state.band::levelsUp).isNullOrEmpty()) CELEBRATES_MS else CELEBRATES_MS + LEVELS_MS)
        end(Ending.WON)
    }
    val isStanding = LocalConfiguration.current.run { screenHeightDp > screenWidthDp }
    Box(Modifier.fillMaxSize().background(Neon.Obsidian)) {
        StagePlace(place, sight, isBattle = true, lens)
        if (!isStanding) Box(Modifier.fillMaxSize().safeDrawingPadding()) { BattleView(battle, state, names, lens, onEnd) }
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) { leave() }
            if (isStanding) BattleView(battle, state, names, lens, onEnd)
        }
    }
}

/** What goes instead of each mark of the script. */
internal fun StoryState.names(): Map<String, String> = buildMap {
    for (guest in script.guests.values) put(guest.id, guest.name)
    for ((post, name) in ScriptReader.posts) put(name, band.lineup.of(post).name)
    put(ScriptReader.LEADER, band.lineup.of(band.lineup.leader).name)
    put(ScriptReader.BAND, band.name)
}

private fun StoryState.nameOf(who: Speaker, names: Map<String, String>): String? = when (who) {
    Speaker.Narrator -> null
    Speaker.Leader -> names[ScriptReader.LEADER]
    is Speaker.Player -> band.lineup.of(who.post).name
    is Speaker.Other -> names[who.id]
}

internal fun StoryState.figureOf(who: Speaker): Int? = when (who) {
    Speaker.Narrator -> null
    Speaker.Leader -> band.lineup.of(band.lineup.leader).who
    is Speaker.Player -> band.lineup.of(who.post).who
    is Speaker.Other -> script.guests[who.id]?.figure
}

/** Somebody speaks. A touch anywhere shows all that is said, and another one goes on. */
@Composable
private fun Saying(state: StoryState, step: Step.Say, text: String, names: Map<String, String>, lineKey: Any, onNext: () -> Unit) {
    // Who listens to the screen should not have to touch twice
    val isAtOnce = !LocalMoves.current || isListened()
    var shown by remember(lineKey) { mutableIntStateOf(if (isAtOnce) text.length else 0) }
    LaunchedEffect(lineKey) {
        while (shown < text.length) {
            delay(LETTER_MS)
            shown++
        }
    }
    val touch by rememberUpdatedState { if (shown < text.length) shown = text.length else onNext() }
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { touch() } }, Alignment.BottomCenter) {
        val most = maxHeight * 0.62f
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Figures(state, step.who, Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth())
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).widthIn(max = 640.dp).heightIn(max = most)
                    .clickable(interactionSource = null, indication = null, onClickLabel = stringResource(R.string.story_next), role = Role.Button) { touch() }
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }.neonCard()
            ) {
                val name = state.nameOf(step.who, names)
                if (name != null) Text(name, Modifier.padding(bottom = 6.dp), if (step.who is Speaker.Other) Neon.Marigold else Neon.Turquoise, style = MaterialTheme.typography.titleLarge)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Text(text.shownUpTo(shown), Modifier.heightIn(min = 72.dp), if (name == null) MaterialTheme.colorScheme.onSurfaceVariant else Neon.Text, style = MaterialTheme.typography.bodyLarge)
                }
                // Its place is kept, for nothing to move
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.align(Alignment.End).size(24.dp), if (shown < text.length) Color.Transparent else Neon.Solar)
            }
        }
    }
}

/** Whether the screen is read aloud, and touched in another way. */
@Composable
internal fun isListened(): Boolean {
    val context = LocalContext.current
    return remember { (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager).isTouchExplorationEnabled }
}

/** All of it takes its room from the beginning, or the words would jump from one line to the next. */
private fun String.shownUpTo(count: Int): AnnotatedString = buildAnnotatedString {
    append(take(count))
    withStyle(SpanStyle(color = Color.Transparent)) { append(drop(count)) }
}

/** The one of the band at the left and the other one at the right, with more light on who speaks. Before anybody speaks, the band plays. */
@Composable
private fun Figures(state: StoryState, speaker: Speaker, modifier: Modifier) {
    val place = state.progress.place ?: return
    val (ours, other) = state.script.figuresAt(place)
    if (ours == null && other == null) return Box(modifier, Alignment.BottomCenter) { BandOnStage(state.band.lineup, Modifier.fillMaxHeight().heightIn(max = 260.dp)) }
    Row(modifier, Arrangement.Center, Alignment.Bottom) {
        for (who in listOf(ours, other)) {
            val figure = who?.let { state.figureOf(it) }
            if (figure == null) Spacer(Modifier.weight(1f)) else FigureView(figure, isLit = who == speaker, Modifier.weight(1f).fillMaxHeight().heightIn(max = 300.dp))
        }
    }
}

@Composable
private fun FigureView(figure: Int, isLit: Boolean, modifier: Modifier) {
    val players = pixelPlayers()
    val boss = Boss.of(figure)?.let { bossFigure(it) }
    if (boss != null) return Canvas(modifier) { with(boss) { drawState(BossState.QUIET, size.width / 2, size.height, bossDot(size), if (isLit) null else Shade) } }
    Canvas(modifier) {
        // Whole, for all the dots to be the same. A body is half as wide as its cell
        val dot = minOf(size.width / 42f, size.height / 54f).toInt().coerceAtLeast(1)
        with(players) { drawWho(figure, size.width / 2, size.height, dot, if (isLit) null else Shade) }
    }
}

@Composable
private fun SkipSheet(isBattle: Boolean, hasBattle: Boolean, onSkip: () -> Unit, onDismiss: () -> Unit) {
    val title = stringResource(if (isBattle) R.string.story_skip_battle else R.string.story_skip)
    Sheet(title, Neon.Marigold, onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(24.dp), Arrangement.spacedBy(16.dp)) {
            Text(stringResource(if (isBattle) R.string.story_skip_battle_why else if (hasBattle) R.string.story_skip_to_battle else R.string.story_skip_to_end))
            Choice(title, color = Neon.Marigold, icon = Icons.Outlined.SkipNext, onClick = onSkip)
            Choice(stringResource(R.string.story_stay), icon = Icons.Outlined.Close, onClick = onDismiss)
        }
    }
}

private const val LETTER_MS = 22L

/** The tune of who won, and a while to read what it gave. */
private const val CELEBRATES_MS = 5_500L

/** More, for what each level gives. */
private const val LEVELS_MS = 2_500L

/** For who listens. */
private val Shade = dimmed(0.5f)
