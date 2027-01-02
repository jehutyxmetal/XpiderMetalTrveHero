package com.jehutyx.apps.trvehero.ui.map

import com.jehutyx.apps.trvehero.ui.components.Stars
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.career.gigName
import com.jehutyx.apps.trvehero.ui.career.StrengthSheet
import com.jehutyx.apps.trvehero.core.battle.Level
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.MusicNote
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Worn
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.map.Person
import com.jehutyx.apps.trvehero.core.map.Spot
import com.jehutyx.apps.trvehero.core.map.Thing
import com.jehutyx.apps.trvehero.core.map.Walk
import com.jehutyx.apps.trvehero.core.map.World
import com.jehutyx.apps.trvehero.core.util.withThousands
import com.jehutyx.apps.trvehero.ui.career.CareerViewModel
import com.jehutyx.apps.trvehero.ui.career.GigRows
import com.jehutyx.apps.trvehero.ui.career.label
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.Tag
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.story.BattleStage
import com.jehutyx.apps.trvehero.ui.story.CLOSES_MS
import com.jehutyx.apps.trvehero.ui.story.Curtain
import com.jehutyx.apps.trvehero.ui.story.FightFigures
import com.jehutyx.apps.trvehero.ui.story.Mood
import com.jehutyx.apps.trvehero.ui.story.OPENS_MS
import com.jehutyx.apps.trvehero.ui.story.StoryState
import com.jehutyx.apps.trvehero.ui.story.fightFigures
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.jehutyx.apps.trvehero.core.battle.Teaching
import com.jehutyx.apps.trvehero.core.career.BandColor
import com.jehutyx.apps.trvehero.core.map.Help
import com.jehutyx.apps.trvehero.ui.story.BossState
import com.jehutyx.apps.trvehero.ui.story.Taught
import com.jehutyx.apps.trvehero.ui.story.bossFigure
import com.jehutyx.apps.trvehero.ui.story.has
import com.jehutyx.apps.trvehero.ui.story.lessonsOf
import com.jehutyx.apps.trvehero.ui.story.names
import androidx.compose.runtime.key
import com.jehutyx.apps.trvehero.core.career.Tour
import com.jehutyx.apps.trvehero.ui.career.said
import androidx.compose.ui.res.pluralStringResource

/** Where the map leads, besides the concerts. */
class MapRoads(val toGig: (Gig) -> Unit, val toStory: (Gig?) -> Unit, val toTour: () -> Unit, val toShop: () -> Unit, val toBand: () -> Unit, val toCareers: () -> Unit, val back: () -> Unit)

/** The career begins here. The town of the band: who leads it walks from one place to another, and fights with those who look for it. */
@Composable
fun MapScreen(viewModel: MapViewModel, career: CareerViewModel, roads: MapRoads) {
    LifecycleStartEffect(viewModel) {
        viewModel.setSeen(true)
        onStopOrDispose { viewModel.setSeen(false) }
    }
    val walk = viewModel.walk
    val state = viewModel.state
    if (walk == null || state == null) return Box(Modifier.fillMaxSize().background(Neon.Obsidian))
    val battle = viewModel.battle
    val isMet = viewModel.isMet
    val moves = LocalMoves.current
    // It closes over the map and opens in the fight, and then the other way round
    val cover = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(isMet, battle) {
        if (isMet && battle == null) {
            if (moves) cover.animateTo(1f, tween(CLOSES_MS, easing = LinearEasing))
            viewModel.fight()
        } else cover.animateTo(0f, tween(OPENS_MS, easing = LinearEasing))
    }
    fun leave(how: () -> Unit) {
        if (!cover.isRunning || cover.targetValue != 1f) scope.launch {
            if (moves) cover.animateTo(1f, tween(CLOSES_MS / 2, easing = LinearEasing))
            how()
        }
    }
    // Whoever came doesn't wait forever
    BackHandler(viewModel.asking != null) { viewModel.refuse() }
    BackHandler(isMet) { if (battle != null) leave(viewModel::flee) }
    val names = remember(state) { state.names() }
    Box(Modifier.fillMaxSize()) {
        if (battle == null) Streets(viewModel, walk, state, career, roads)
        else BattleStage(battle, state, names, Gig(viewModel.quarter, 0), viewModel.sight, { ending -> leave { viewModel.finishBattle(ending) } }) {
            RoundButton(Icons.AutoMirrored.Outlined.DirectionsRun, stringResource(R.string.map_flee), color = Neon.Marigold) { leave(viewModel::flee) }
        }
        Curtain({ cover.value }, Modifier.fillMaxSize(), flashes = { viewModel.battle == null && viewModel.isMet })
    }
}

/** What is seen while nobody fights. */
@Composable
private fun Streets(viewModel: MapViewModel, walk: Walk, state: StoryState, career: CareerViewModel, roads: MapRoads) {
    var inside by rememberSaveable { mutableStateOf<Venue?>(null) }
    // Counts the frames: all that moves is read after it
    var now by remember { mutableLongStateOf(0L) }
    var isShopping by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(walk, inside, isShopping) {
        var last = withFrameNanos { it }
        while (inside == null && !isShopping) withFrameNanos {
            viewModel.pass(((it - last) / 1_000_000f).coerceAtMost(50f))
            last = it
            now = it
        }
    }
    if (isShopping) StoreSheet(state.band, viewModel::buy) { isShopping = false }
    LaunchedEffect(viewModel.settled) {
        if (viewModel.settled == null) return@LaunchedEffect
        delay(THANKS_MS)
        viewModel.onSettled()
    }
    inside?.let { VenueSheet(it, career, roads) { inside = null } }
    val tour by career.state.collectAsStateWithLifecycle()
    val prepared by career.prepared.collectAsStateWithLifecycle()
    val themes by career.themes.collectAsStateWithLifecycle()
    fun play(gig: Gig) = if (tour?.isToldBefore(gig) == true) roads.toStory(gig) else roads.toGig(gig)
    fun canPlay(gig: Gig) = tour?.pool?.canPlay == true || gig in prepared
    val stars = tour?.stars.orEmpty()
    // Where the story or the tour goes on
    val next = tour?.chapter?.gig ?: Gig.all.find { it.venue.ordinal < walk.open && (stars[it] ?: 0) == 0 }
    var isStrengthShown by rememberSaveable { mutableStateOf(false) }
    if (isStrengthShown) StrengthSheet(state.band, state.stars, state.known.takeIf { walk.people.any { it.foe != null } }) { isStrengthShown = false }
    LaunchedEffect(viewModel.moved, viewModel.opened) {
        if (viewModel.moved == null && viewModel.opened == null) return@LaunchedEffect
        delay(NEWS_MS)
        viewModel.onTold()
    }

    LaunchedEffect(viewModel.thanks) {
        if (viewModel.thanks == null) return@LaunchedEffect
        delay(THANKS_MS)
        viewModel.onThanked()
    }

    val resources = LocalContext.current.resources
    val art by produceState<MapArt?>(null) { value = withContext(Dispatchers.Default) { MapArt.paint(resources) } }
    val leader = state.band.lineup.of(state.band.lineup.leader).who
    val places = Venue.entries.take(walk.open)
    val names = places.associateWith { stringResource(it.label) }
    // No more than 32 can be told at once, so of the concerts and the bosses only those of this quarter
    val here = now.let { World.quarterOf(walk.spot) }
    val goes = places.map { venue -> CustomAccessibilityAction(stringResource(R.string.map_go, names.getValue(venue))) { walk.jumpTo(venue); true } } +
        walk.stops.filterKeys { it.venue == here && here in places }.map { (gig, spot) -> CustomAccessibilityAction(stringResource(R.string.map_go, stringResource(R.string.map_stop, names.getValue(gig.venue), gig.said()))) { walk.jumpTo(spot); true } } +
        walk.waiting.filter { it.encounter.venue == here && here in places }.map { boss -> CustomAccessibilityAction(stringResource(R.string.map_go, state.names().getValue(boss.encounter.rival.id))) { walk.jumpTo(boss.spot); true } }
    val hasFoes = walk.people.any { it.foe != null }
    val fights = CustomAccessibilityAction(stringResource(R.string.map_fight)) { viewModel.lookForFight(); true }
    val meal = World.stands[here]?.let { stand -> CustomAccessibilityAction(stringResource(R.string.map_eat)) { walk.jumpTo(stand); true } }
    val store = World.stores[here]?.let { front -> CustomAccessibilityAction(stringResource(R.string.map_go, stringResource(R.string.store))) { walk.jumpTo(front); true } }
    // It is told for a while
    var hasEaten by remember { mutableStateOf(false) }
    // The ones before a fight are not told again
    val before = remember { viewModel.meals }
    LaunchedEffect(viewModel.meals) {
        if (viewModel.meals == before) return@LaunchedEffect
        hasEaten = true
        delay(EATEN_MS)
        hasEaten = false
    }
    val life = Worn.lifeOf(state.band.worn)
    val bosses = remember(state) { state.names() }
    val said = stringResource(R.string.map_said, names[World.quarterOf(walk.spot)].orEmpty())
    Box(Modifier.fillMaxSize().background(Neon.Obsidian)) {
        art?.let { Town(walk, it, leader, state, viewModel.meals, stars, next, { now }, Modifier.fillMaxSize().semantics {
            contentDescription = said
            customActions = if (hasFoes) goes + listOfNotNull(fights, meal, store) else goes
        }) }
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.Top) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), onClick = roads.back)
                    RoundButton(Icons.Outlined.MusicNote, stringResource(R.string.tour), onClick = roads.toTour)
                    RoundButton(Icons.Outlined.ShoppingCart, stringResource(R.string.shop), color = Neon.Solar, onClick = roads.toShop)
                    if (tour?.hasStory == true) RoundButton(Icons.Outlined.SportsMma, stringResource(R.string.strength), color = Neon.Peyote) { isStrengthShown = true }
                    RoundButton(Icons.Outlined.Groups, stringResource(R.string.band_edit), onClick = roads.toBand)
                    RoundButton(Icons.Outlined.SwapHoriz, stringResource(R.string.careers), color = Neon.Marigold, onClick = roads.toCareers)
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tag(stringResource(R.string.career_money, state.band.money.withThousands()), Neon.Green)
                    if (tour?.hasStory == true) Tag(stringResource(R.string.map_level, Level.of(state.band.experience[state.band.lineup.leader] ?: 0)), Neon.Solar)
                    if (state.band.fallen.isNotEmpty()) Tag(stringResource(R.string.map_fallen, state.band.fallen.size), Neon.Marigold)
                    if (state.band.worn.isNotEmpty()) Left(life, Worn.energyOf(state.band.worn))
                    art?.let { SmallMap(walk, it.ground, stars, next, { now }, Modifier.size(66.dp, 90.dp)) }
                }
            }
            Spacer(Modifier.weight(1f))
            // Only when one of them changes
            val door = now.let { walk.door }
            val closed = walk.closed
            val stop = walk.stop
            val chaser = walk.people.find { it.isChasing }?.foe
            val boss = walk.boss
            val thanks = viewModel.thanks
            val asking = viewModel.asking
            val settled = viewModel.settled
            val foes = stringArrayResource(R.array.foe_names)
            if (asking != null) DealCard(asking.foe!!, state.band, viewModel.dealsWith(asking), viewModel::give, viewModel::refuse)
            else if (settled != null) Notice(stringResource(R.string.deal_done, foes[settled.ordinal]), Neon.Green)
            else if (thanks != null) Notice(when (thanks.help) {
                Help.GIFT -> stringResource(R.string.map_gift, thanks.item?.let { stringArrayResource(R.array.item_names)[it.ordinal] }.orEmpty())
                Help.LESSON -> stringResource(R.string.map_lesson, thanks.experience)
                Help.SCARE -> stringResource(R.string.map_scare)
                else -> stringResource(R.string.map_distract)
            }, Neon.Green)
            else if (hasEaten) Notice(stringResource(R.string.map_eaten), Neon.Green)
            else if (hasFoes && now.let { walk.isAtStore }) Row(Modifier.widthIn(max = 480.dp).neonCard(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.store).uppercase(), color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
                    Hint(stringResource(R.string.store_why))
                }
                SmallButton(stringResource(R.string.store_buy), color = Neon.Green, icon = Icons.Outlined.ShoppingCart) { isShopping = true }
            } else if (stop != null) Row(Modifier.widthIn(max = 480.dp).neonCard(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(4.dp)) {
                    val won = stars[stop] ?: 0
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(20.dp)) { drawMark(stop.isMain, Offset(size.width / 2, size.height * 14 / 15), size.height / 15, stop.color(won > 0, stop == next)) }
                        Text(stringResource(R.string.map_stop, stringResource(stop.venue.label), stop.said()).uppercase(), color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
                    }
                    if (stop.isMain) Stars(won, stringResource(R.string.stars_said, won))
                    if (!canPlay(stop)) Hint(stringResource(if (tour?.pool?.wanted == 0) R.string.career_no_songs else R.string.map_preparing))
                    else if (!stop.isMain) Hint(stringResource(R.string.gig_street_pay))
                    else gigName(stop, themes[stop].orEmpty())?.let { Hint(it) }
                }
                SmallButton(stringResource(R.string.map_play), color = Neon.Green, isEnabled = canPlay(stop), icon = Icons.Outlined.PlayArrow) { play(stop) }
            } else if (boss != null) Row(Modifier.widthIn(max = 480.dp).neonCard(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.map_boss, bosses.getValue(boss.encounter.rival.id)), color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
                    Teaching.of(boss.encounter.boss)?.takeIf { !state.known.has(it) }?.let { Text(stringResource(if (it.step == null) R.string.map_boss_teaches_fifth else R.string.map_boss_teaches_magic), color = Neon.Green) }
                    Hint(stringResource(R.string.map_boss_why))
                }
                SmallButton(stringResource(R.string.map_boss_fight), color = Neon.Crimson, icon = Icons.Outlined.SportsMma) { viewModel.challenge(boss) }
            } else if (door != null) Row(Modifier.widthIn(max = 480.dp).neonCard(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Text(stringResource(door.label).uppercase(), Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, Neon.Solar, style = MaterialTheme.typography.titleLarge)
                SmallButton(stringResource(R.string.map_enter), color = Neon.Green, icon = Icons.Outlined.PlayArrow) { inside = door }
            } else if (chaser != null) Notice(stringResource(R.string.map_near, stringArrayResource(R.array.foe_names)[chaser.ordinal]), Neon.Marigold)
            else if (closed != null) Notice(
                if (tour?.hasStory != true) stringResource(R.string.map_closed, stringResource(closed.label), closed.stars - state.stars)
                else Venue.entries[closed.ordinal - 1].let { before -> pluralStringResource(R.plurals.map_closed_story, Tour.left(stars, before), stringResource(closed.label), stringResource(before.label), Tour.left(stars, before)) }, Neon.Solar
            )
            else if (viewModel.opened != null || viewModel.moved != null) Notice(listOfNotNull(
                viewModel.opened?.let { stringResource(R.string.map_opened, stringResource(it.label)) }, viewModel.moved?.let { stringResource(R.string.map_moved, stringResource(it.venue.label)) }
            ).joinToString("\n\n"), Neon.Green)
            else if (life <= HUNGRY) Notice(stringResource(R.string.map_hungry), Neon.Marigold)
            else if (!walk.hasWalked) Notice(stringResource(if (tour?.hasStory == true) R.string.map_how_foes else R.string.map_how), Neon.Text)
            else if (tour?.chapter != null) SmallButton(stringResource(if (tour?.isStoryBegun == true) R.string.story_continue else R.string.story_begin), color = Neon.Solar, icon = Icons.Outlined.AutoStories) { roads.toStory(null) }
        }
        if (viewModel.lessons.isNotEmpty() || viewModel.isMaster) Taught(stringResource(R.string.taught_played), lessonsOf(state.band, viewModel.lessons), stringResource(R.string.taught_master).takeIf { viewModel.isMaster }, onNext = viewModel::onLearned)
    }
}

/** What the band has left, all together. */
@Composable
private fun Left(life: Int, energy: Int) {
    val said = stringResource(R.string.map_left, life, energy)
    Row(Modifier.background(Neon.Panel, CircleShape).border(2.dp, if (life <= HUNGRY) Neon.Crimson else Neon.Green, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp).clearAndSetSemantics { contentDescription = said }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        for ((icon, amount, color) in listOf(Triple(Icons.Filled.Favorite, life, if (life <= HUNGRY) Neon.Crimson else Neon.Green), Triple(Icons.Filled.AutoAwesome, energy, Neon.Turquoise))) {
            Icon(icon, null, Modifier.size(14.dp), color)
            Text("$amount%", color = color, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun Notice(text: String, color: Color) = Text(text, Modifier.widthIn(max = 480.dp).neonCard().semantics { liveRegion = LiveRegionMode.Polite }, color, textAlign = TextAlign.Center)

/** The concerts of the place where the band goes in. */
@Composable
private fun VenueSheet(venue: Venue, career: CareerViewModel, roads: MapRoads, onDismiss: () -> Unit) {
    val state by career.state.collectAsStateWithLifecycle()
    val prepared by career.prepared.collectAsStateWithLifecycle()
    val themes by career.themes.collectAsStateWithLifecycle()
    Sheet(stringResource(venue.label), Neon.Solar, onDismiss) {
        val now = state ?: return@Sheet
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(24.dp)) {
            if (now.pool.wanted == 0) Text(stringResource(R.string.career_no_songs), Modifier.padding(bottom = 16.dp))
            GigRows(venue, now.stars, themes, { now.pool.canPlay || it in prepared }, now::sightOf) { gig ->
                onDismiss()
                if (now.isToldBefore(gig)) roads.toStory(gig) else roads.toGig(gig)
            }
        }
    }
}

/** All the town in a corner, with where the band is and the places that are open. */
@Composable
private fun SmallMap(walk: Walk, ground: ImageBitmap, stars: Map<Gig, Int>, next: Gig?, clock: () -> Long, modifier: Modifier) = Canvas(modifier) {
    clock()
    drawImage(ground, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Low, alpha = 0.85f)
    fun at(spot: Spot) = Offset(spot.x / World.WIDTH * size.width, spot.y / World.HEIGHT * size.height)
    for (venue in Venue.entries) drawCircle(if (venue.ordinal < walk.open) Neon.Solar else Color.Black, 3.dp.toPx(), at(World.doorOf(venue)))
    for ((venue, stand) in World.stands) if (venue.ordinal < walk.open) drawRect(Neon.Marigold, at(stand) - Offset(2.dp.toPx(), 2.dp.toPx()), Size(4.dp.toPx(), 4.dp.toPx()))
    for ((venue, store) in World.stores) if (venue.ordinal < walk.open) drawRect(Neon.Crimson, at(store) - Offset(2.dp.toPx(), 2.dp.toPx()), Size(4.dp.toPx(), 4.dp.toPx()))
    for ((gig, spot) in walk.stops) if (gig.venue.ordinal < walk.open) at(spot).let { place ->
        drawMark(gig.isMain, place + Offset(0f, 3.5.dp.toPx()), if (gig.isMain) 0.62.dp.toPx() else 0.5.dp.toPx(), gig.color((stars[gig] ?: 0) > 0, gig == next))
        if (gig == next) drawCircle(Neon.Peyote, 6.5.dp.toPx(), place, style = Stroke(1.5.dp.toPx()))
    }
    for (boss in walk.waiting) if (boss.encounter.venue.ordinal < walk.open) at(boss.spot).let { place ->
        drawCircle(Neon.Obsidian, 4.5.dp.toPx(), place)
        drawCircle(Neon.Crimson, 3.5.dp.toPx(), place)
    }
    for (one in walk.people) if (one.help != null && one.isGenerous && one.quarter.ordinal < walk.open) drawCircle(Neon.Green, 1.5.dp.toPx(), at(one.spot))
    for (one in walk.people) if (one.foe != null && one.isHere && one.quarter.ordinal < walk.open) drawCircle(Neon.Crimson, 1.5.dp.toPx(), at(one.spot))
    drawCircle(Neon.Obsidian, 4.5.dp.toPx(), at(walk.spot))
    drawCircle(Neon.Turquoise, 3.dp.toPx(), at(walk.spot))
    drawRoundRect(Neon.Solar, cornerRadius = CornerRadius(2.dp.toPx()), alpha = 0.7f, style = Stroke(2.dp.toPx()))
}

/** What is around who leads the band, who goes where the finger says: as a stick while it slides, and to the point that it touches. */
@Composable
private fun Town(walk: Walk, art: MapArt, leader: Int, state: StoryState, meals: Int, stars: Map<Gig, Int>, next: Gig?, clock: () -> Long, modifier: Modifier) {
    val figures = fightFigures()
    val writer = rememberTextMeasurer()
    val moves = LocalMoves.current
    val lines = stringArrayResource(R.array.map_lines)
    val petLines = stringArrayResource(R.array.map_pet_lines)
    val fanLines = stringArrayResource(R.array.map_fan_lines).map { it.replace("%1\$s", state.band.name) }
    val called = remember(state) { state.names() }
    val bosses = walk.waiting.map { boss -> key(boss.encounter.boss) { Triple(boss, bossFigure(boss.encounter.boss), called.getValue(boss.encounter.rival.id).uppercase()) } }
    val names = Venue.entries.map { stringResource(it.label).uppercase() }
    val gigs = (Gig.all + Gig.street).associateWith { gig -> gig.said().uppercase() + (stars[gig]?.takeIf { it > 0 }?.let { " · $it/5" } ?: "") }
    val stand = stringResource(R.string.map_stand).uppercase()
    val store = stringResource(R.string.store).uppercase()
    val hasFoes = walk.people.any { it.foe != null }
    val before = remember { meals }
    val ate = remember(meals) { if (meals > before) clock() else 0L }
    val nameStyle = MaterialTheme.typography.titleMedium.copy(color = Neon.Text)
    val standStyle = MaterialTheme.typography.labelMedium.copy(color = Neon.Text)
    val lineStyle = MaterialTheme.typography.bodyMedium.copy(color = Neon.Obsidian, textAlign = TextAlign.Center)
    var held by remember { mutableStateOf<Offset?>(null) }
    var pushed by remember { mutableStateOf(Offset.Zero) }
    // Read when it is drawn, and when it is touched
    var dot by remember { mutableFloatStateOf(1f) }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.pointerInput(walk) {
        val reach = 48.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            var isStick = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.find { it.id == down.id } ?: break
                    val way = change.position - down.position
                    if (way.getDistance() > viewConfiguration.touchSlop) isStick = true
                    if (isStick) {
                        held = down.position
                        pushed = way / maxOf(way.getDistance(), reach)
                        walk.push(pushed.x, pushed.y)
                    }
                    change.consume()
                    if (!change.pressed) {
                        if (!isStick) walk.goTo(Spot((change.position.x - corner.x) / dot, (change.position.y - corner.y) / dot))
                        break
                    }
                }
            } finally {
                held = null
                if (isStick) walk.push(0f, 0f)
            }
        }
    }) {
        val now = clock()
        val pixel = (size.minDimension / 230f).toInt().coerceAtLeast(1)
        val all = Size(World.WIDTH * pixel.toFloat(), World.HEIGHT * pixel.toFloat())
        // In the middle, without going out of the town
        fun from(screen: Float, town: Float, at: Float) = if (town < screen) (screen - town) / 2 else (screen / 2 - at * pixel).coerceIn(screen - town, 0f)
        val left = from(size.width, all.width, walk.spot.x).roundToInt()
        val top = from(size.height, all.height, walk.spot.y - 16f).roundToInt()
        dot = pixel.toFloat()
        corner = Offset(left.toFloat(), top.toFloat())
        fun on(x: Float, y: Float) = Offset(left + x.roundToInt() * pixel.toFloat(), top + y.roundToInt() * pixel.toFloat())
        val seen = Rect(-left / pixel.toFloat(), -top / pixel.toFloat(), (size.width - left) / pixel, (size.height - top) / pixel)
        drawImage(art.ground, dstOffset = IntOffset(left, top), dstSize = IntSize(all.width.toInt(), all.height.toInt()), filterQuality = FilterQuality.None)

        val beat = now / 1_000_000f
        val drawn = ArrayList<Pair<Float, () -> Unit>>()
        for (one in World.things) {
            if (one.leadsTo.let { it != null && it.ordinal < walk.open } || !seen.hasNear(one.middle, one.floor, 110f)) continue
            drawn += one.floor to {
                val image = art.of(one)
                val at = on(one.middle - image.width / 2f, one.floor - image.height)
                drawImage(image, dstOffset = IntOffset(at.x.toInt(), at.y.toInt()), dstSize = IntSize(image.width * pixel, image.height * pixel), filterQuality = FilterQuality.None)
                if (one.thing == Thing.QUESADILLAS) drawSeller(figures, on(one.middle, one.floor), pixel, beat, moves) {
                    drawImage(image, srcOffset = IntOffset(0, COUNTER), srcSize = IntSize(image.width, image.height - COUNTER), dstOffset = IntOffset(at.x.toInt(), at.y.toInt() + COUNTER * pixel), dstSize = IntSize(image.width * pixel, (image.height - COUNTER) * pixel), filterQuality = FilterQuality.None)
                }
                val name = when (one.thing) {
                    Thing.VENUE -> names[one.look]
                    Thing.QUESADILLAS -> stand
                    Thing.STORE -> store.takeIf { hasFoes }
                    else -> null
                }
                if (name != null) drawName(writer, name, if (one.thing == Thing.VENUE) nameStyle else standStyle, on(one.middle, one.floor - image.height - 2f), if (one.thing == Thing.VENUE) Neon.Solar else if (one.thing == Thing.STORE) Neon.Crimson else Neon.Marigold)
            }
        }
        // Under who walks over them
        for ((gig, spot) in walk.stops) if (gig.venue.ordinal < walk.open && seen.hasNear(spot.x, spot.y, 70f)) drawn += spot.y - 14f to {
            drawStop(gig, on(spot.x, spot.y), pixel, beat, isWon = (stars[gig] ?: 0) > 0, isNext = gig == next, moves)
            drawName(writer, gigs.getValue(gig), standStyle, on(spot.x, spot.y - 22f), gig.color((stars[gig] ?: 0) > 0, gig == next))
        }
        for ((index, one) in walk.people.withIndex()) if (one.isHere && seen.hasNear(one.spot.x, one.spot.y, 50f))
            drawn += one.spot.y to { drawPerson(figures, one, state.band.color, on(one.spot.x, one.spot.y), pixel, beat + index * 310f, moves) }
        for ((boss, figure, name) in bosses) if (boss.encounter.venue.ordinal < walk.open && seen.hasNear(boss.spot.x, boss.spot.y, 130f)) drawn += boss.spot.y to {
            val at = on(boss.spot.x, boss.spot.y)
            drawOval(Color.Black, at - Offset(30f, 5f) * pixel.toFloat(), Size(60f, 10f) * pixel.toFloat(), 0.35f)
            drawOval(Neon.Crimson, at - Offset(34f, 7f) * pixel.toFloat(), Size(68f, 14f) * pixel.toFloat(), style = Stroke(2f * pixel))
            with(figure) { drawState(BossState.QUIET, at.x, at.y + 2 * pixel, pixel, dip = if (moves && (beat / 620f).toInt() % 2 != 0) 1 else 0) }
            drawName(writer, name, standStyle, on(boss.spot.x, boss.spot.y - figure.heightOf(BossState.QUIET) - 4f), Neon.Crimson)
        }
        drawn += walk.spot.y to {
            val at = on(walk.spot.x, walk.spot.y)
            drawOval(Neon.Turquoise, at - Offset(12f, 4f) * pixel.toFloat(), Size(24f, 8f) * pixel.toFloat(), 0.45f)
            drawOval(Neon.Turquoise, at - Offset(12f, 4f) * pixel.toFloat(), Size(24f, 8f) * pixel.toFloat(), style = Stroke(pixel.toFloat()))
            // For a while after a fight it can't be touched
            if (!moves || walk.calmMs <= 0f || walk.calmMs > SHOWN_CALM_MS || (beat / 110f).toInt() % 2 == 0)
                with(figures) { drawFigure(leader, null, if (walk.isMoving) Mood.RUN else Mood.WAIT, walk.looksRight, if (walk.isMoving) beat / 130f else beat / 560f, at.x, at.y + 2 * pixel, pixel, null) }
            if (ate > 0L && moves) drawMeal(at, pixel, (now - ate) / 1e9f)
        }
        drawn.sortedBy { it.first }.forEach { it.second() }
        // What is closed is seen without light
        for (venue in Venue.entries.drop(walk.open)) World.tilesOf(venue).let { tiles ->
            val (column, row) = tiles.first()
            val (lastColumn, lastRow) = tiles.last()
            drawRect(Neon.Obsidian, on(column * 16f, row * 16f), Size((lastColumn - column + 1) * 16f * pixel, (lastRow - row + 1) * 16f * pixel), 0.55f)
        }
        walk.speaker?.let { one ->
            val said = if (one.isAnimal) petLines[if (one.figure < 35) 0 else if (one.figure < 45) 1 else 2] else if (one.help != null) fanLines[one.line % fanLines.size] else lines[one.line % lines.size]
            drawLine(writer, said, lineStyle, on(one.spot.x, one.spot.y - if (one.isAnimal) 26f else 44f), pixel)
        }
        held?.let { at ->
            val reach = 48.dp.toPx()
            drawCircle(Neon.Obsidian, reach, at, 0.35f)
            drawCircle(Neon.Turquoise, reach, at, 0.6f, Stroke(2.dp.toPx()))
            drawCircle(Neon.Turquoise, reach * 0.42f, at + pushed * reach, 0.7f)
        }
    }
}

/** What something is called, over it. */
private fun DrawScope.drawName(writer: TextMeasurer, name: String, style: TextStyle, middle: Offset, color: Color) {
    val text = writer.measure(name, style, maxLines = 1)
    val box = Size(text.size.width + 16.dp.toPx(), text.size.height + 4.dp.toPx())
    val place = Offset(middle.x - box.width / 2, middle.y - box.height)
    drawRoundRect(Neon.Obsidian, place, box, CornerRadius(6.dp.toPx()), alpha = 0.85f)
    drawRoundRect(color, place, box, CornerRadius(6.dp.toPx()), style = Stroke(1.5.dp.toPx()))
    drawText(text, topLeft = place + Offset(8.dp.toPx(), 2.dp.toPx()))
}

/** Who sells is between the roof and the counter, which are drawn again over her, and her plate gives off steam. @param counter draws what is before her */
private fun DrawScope.drawSeller(figures: FightFigures, floor: Offset, pixel: Int, beat: Float, moves: Boolean, counter: () -> Unit) {
    clipRect(floor.x - 21 * pixel, floor.y - 35 * pixel, floor.x + 21 * pixel, floor.y) { with(figures) { drawFigure(SELLER, null, Mood.WAIT, true, if (moves) beat / 500f else 0f, floor.x, floor.y - 4 * pixel, pixel, null) } }
    counter()
    if (moves) for (puff in 0 until 6) {
        val part = (beat / 1_600f + puff / 6f) % 1f
        val x = (-14 + puff % 3 * 12 + (sin(part * 9f + puff) * 2f).roundToInt()) * pixel
        drawRect(Color.White, Offset(floor.x + x, floor.y - (26 + (part * 20f).roundToInt()) * pixel), Size(2f * pixel, 2f * pixel), (1f - part) * 0.6f)
    }
}

/** Life and Vibes that go up around who eats. @param time in seconds since then */
private fun DrawScope.drawMeal(at: Offset, pixel: Int, time: Float) {
    if (time !in 0f..MEAL_S) return
    for (bit in 0 until 14) {
        val part = time / MEAL_S * 1.5f - bit % 7 * 0.07f
        if (part !in 0f..1f) continue
        val middle = at + Offset((-18 + bit * 37 % 36).toFloat(), -4f - ((part * 46f).roundToInt())) * pixel.toFloat()
        val color = if (bit % 2 == 0) Neon.Green else Neon.Turquoise
        val alpha = ((1f - part) * 3f).coerceAtMost(1f)
        drawRect(color, middle + Offset(-3f, -1f) * pixel.toFloat(), Size(6f, 2f) * pixel.toFloat(), alpha)
        drawRect(color, middle + Offset(-1f, -3f) * pixel.toFloat(), Size(2f, 6f) * pixel.toFloat(), alpha)
    }
}

/** Who wants to fight has a ring at its feet and a mark over its head, which is bigger when it runs to the band. */
private fun DrawScope.drawPerson(figures: FightFigures, one: Person, shirt: BandColor, at: Offset, pixel: Int, beat: Float, moves: Boolean) {
    val dot = pixel.toFloat()
    drawOval(Color.Black, at - Offset(10f, 3f) * dot, Size(20f, 6f) * dot, 0.35f)
    if (one.foe != null) drawOval(Neon.Crimson, at - Offset(13f, 5f) * dot, Size(26f, 10f) * dot, style = Stroke(dot * if (one.isChasing) 2f else 1f))
    if (one.help != null) {
        with(figures) { drawFan(one.figure, shirt, if (one.isMoving) Mood.RUN else Mood.WAIT, one.looksRight, if (one.isMoving) beat / 260f else beat / 640f, at.x, at.y + 2 * pixel, pixel) }
        // Who still has something for the band shines
        if (one.isGenerous) for (bit in 0 until 5) {
            val part = if (moves) (beat / 1_400f + bit / 5f) % 1f else bit / 5f
            val place = at + Offset((-16 + bit * 8 + (bit % 2) * 3).toFloat(), (-10f - part * 38f).roundToInt().toFloat()) * dot
            val alpha = (1f - part).coerceIn(0f, 1f)
            drawRect(Neon.Solar, place - Offset(dot, 0f), Size(3f * dot, dot), alpha)
            drawRect(Neon.Solar, place - Offset(0f, dot), Size(dot, 3f * dot), alpha)
        }
        return
    }
    with(figures) { drawFigure(one.figure, null, if (one.isMoving) Mood.RUN else Mood.WAIT, one.looksRight, if (one.isMoving) beat / if (one.isChasing) 120f else 260f else beat / 640f, at.x, at.y + 2 * pixel, pixel, null) }
    if (one.foe == null) return
    val jump = if (moves) (sin(beat / if (one.isChasing) 70f else 260f) * 2f).roundToInt() else 0
    val marks = if (one.isChasing) 2 else 1
    val wide = 5 + 4 * marks
    val corner = at + Offset(-wide / 2f, -62f + jump) * dot
    drawRect(Neon.Obsidian, corner - Offset(dot, dot), Size(wide + 2f, 15f) * dot)
    drawRect(Neon.Crimson, corner, Size(wide.toFloat(), 13f) * dot)
    drawRect(Neon.Crimson, corner + Offset(wide / 2f - 1.5f, 13f) * dot, Size(3f, 2f) * dot)
    for (mark in 0 until marks) {
        drawRect(Color.White, corner + Offset(3f + 4 * mark, 2f) * dot, Size(3f, 6f) * dot)
        drawRect(Color.White, corner + Offset(3f + 4 * mark, 9f) * dot, Size(3f, 2f) * dot)
    }
}

/** What somebody says, over its head and always whole in the screen. */
private fun DrawScope.drawLine(writer: TextMeasurer, said: String, style: TextStyle, at: Offset, pixel: Int) {
    val text = writer.measure(said, style, constraints = Constraints(maxWidth = (size.width * 0.6f).toInt()))
    val room = 8.dp.toPx()
    val box = Size(text.size.width + 2 * room, text.size.height + 1.2f * room)
    val left = (at.x - box.width / 2).coerceIn(room, maxOf(room, size.width - box.width - room))
    val top = (at.y - box.height - 3 * pixel).coerceAtLeast(room)
    drawRoundRect(Neon.Obsidian, Offset(left - 2 * pixel, top - 2 * pixel), Size(box.width + 4 * pixel, box.height + 4 * pixel), CornerRadius(room))
    drawRoundRect(Color.White, Offset(left, top), box, CornerRadius(room))
    drawRect(Color.White, Offset(at.x - 2 * pixel, top + box.height), Size(4f * pixel, 3f * pixel))
    drawText(text, topLeft = Offset(left + room, top + room * 0.6f))
}

private const val SHOWN_CALM_MS = 2_900f

/** With how much of its life the band is told where to eat. */
private const val HUNGRY = 50
private const val EATEN_MS = 3_500L
private const val NEWS_MS = 9_000L
private const val THANKS_MS = 3_800L
private const val MEAL_S = 2f

/** The lady of the gray hair, with her apron, and where her counter begins in the picture of the stand. */
private const val SELLER = Cast.FOLK + 13
private const val COUNTER = 29
