package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Spoils
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Style
import kotlin.math.abs
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.battle.Aim
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.key
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Played
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.SmallerText
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.game.Auras
import com.jehutyx.apps.trvehero.ui.game.color
import com.jehutyx.apps.trvehero.ui.game.dimmed
import com.jehutyx.apps.trvehero.ui.game.icon
import com.jehutyx.apps.trvehero.ui.game.said
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** What is asked before a command is ready. */
private sealed interface Menu {
    data object Commands : Menu
    data object Magics : Menu
    data object Summons : Menu
    class Attacks(val boss: Boss) : Menu
    class Targets(val all: List<Int>, val before: Menu, val command: (Int) -> Command) : Menu
}

/** The band on the left and the rivals on the right, with what can be done under them. When the phone lies down it is a strip as wide as the screen. */
@Composable
internal fun BattleView(run: BattleRun, state: StoryState, names: Map<String, String>, lens: Lens, onEnd: (Ending) -> Unit) {
    val battle = run.battle
    // A new turn begins with the commands
    var menu by remember(run, run.count, run.isWaiting) { mutableStateOf<Menu>(Menu.Commands) }
    val meddlers = stringArrayResource(R.array.meddler_names)
    val nameOf: (Int) -> String = { id -> if (id < Battle.BAND) state.band.lineup.of(Post.entries[id]).name else battle.rival(id).let { rival -> rival.meddler?.let { meddlers[it.ordinal] } ?: names[rival.id].orEmpty() } }
    fun choose(command: Command) = run.choose(command)
    /** Nothing is asked when there is only one answer. */
    fun aim(all: List<Int>, command: (Int) -> Command) {
        if (all.size == 1) choose(command(all.single())) else menu = Menu.Targets(all, menu, command)
    }
    val targets = menu as? Menu.Targets
    // Where the feet of each one are, to run to whom it hits
    val spots = remember(run) { Spots() }
    val isListened = isListened()
    val finals = stringArrayResource(R.array.boss_attack_names)
    // With the strongest blows the ground trembles
    val moves = LocalMoves.current
    val tremor = remember(run) { Animatable(0f) }
    LaunchedEffect(run.count, run.hasLanded) {
        val act = run.played?.act
        if (!moves || !run.hasLanded) return@LaunchedEffect
        val isGreat = act == Act.Final || act == Act.Wrath || act is Act.Fifth || act is Act.Summon
        val isCritical = run.played?.effects.orEmpty().any { it is Effect.Hurt && it.isCritical }
        if (!isGreat && !isCritical && act != Act.Rampage && act != Act.Recruit) return@LaunchedEffect
        tremor.snapTo(if (isGreat) 1f else if (isCritical || act == Act.Recruit) 0.6f else 0.4f)
        tremor.animateTo(0f, tween(if (isGreat) 900 else 400, easing = LinearEasing))
    }
    LaunchedEffect(run.hits) {
        if (!moves || run.hits == 0) return@LaunchedEffect
        tremor.snapTo(0.8f)
        tremor.animateTo(0f, tween(450, easing = LinearEasing))
    }
    val shaken = Modifier.graphicsLayer {
        translationX = sin(tremor.value * 46f) * tremor.value * 9.dp.toPx()
        translationY = sin(tremor.value * 61f) * tremor.value * 5.dp.toPx()
    }
    ParryCamera(run, spots, lens)
    val view = LocalView.current
    LaunchedEffect(run) {
        run.isListened = isListened
        while (true) withFrameNanos { run.onFrame(System.nanoTime()) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(run) {
        // Before the buttons: while a blow is waited for, a touch anywhere is for it
        awaitPointerEventScope {
            while (true) for (change in awaitPointerEvent(PointerEventPass.Initial).changes) if (run.needsTouch) {
                if (change.changedToDown() && run.tap(change.uptimeMillis * 1_000_000L) == Timing.PERFECT) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                change.consume()
            }
        }
    }, Alignment.Center) {
        val isWide = maxWidth > maxHeight
        val all = maxHeight
        var tallest by remember(run, maxWidth) { mutableIntStateOf(0) }
        val fighter: @Composable (Fighter, Modifier) -> Unit = { one, place ->
            FighterView(one, run, state, spots, nameOf(one.id), onPick = targets?.takeIf { one.id in it.all }?.let { { choose(it.command(one.id)) } }, isWide, place)
        }
        val line: @Composable (List<Post>, Modifier) -> Unit = { posts, place ->
            // Who hits goes over all the others, for its instrument to be seen
            val hits = run.played?.let { if (it.counter != null) it.counter else it.who.takeIf { _ -> it.act == Act.Strike } } ?: run.mirror
            Column(place.zIndex(if (posts.any { it.ordinal == hits }) 1f else 0f)) {
                // Who is alone stands between those of the other lines
                val rest = (Formation.maxOf { it.size } - posts.size) / 2f
                if (isWide && rest > 0f) Spacer(Modifier.weight(rest))
                for (post in posts) fighter(battle[post.ordinal], Modifier.weight(1f).fillMaxWidth().zIndex(if (post.ordinal == hits) 1f else 0f))
                if (isWide && rest > 0f) Spacer(Modifier.weight(rest))
            }
        }
        val rivals: @Composable (Modifier) -> Unit = { place ->
            // Beside each other when there is more width than height
            // Who came to look takes less room than a boss, and is before it
            val (small, great) = (battle.others + listOfNotNull(battle.onlooker ?: battle.leaver?.takeIf { run.isLeaving })).partition { battle.rival(it.id).meddler != null }
            if (isWide) Row(place, verticalAlignment = Alignment.Bottom) { for (one in small + great) key(one.id) { fighter(one, Modifier.weight(if (one in small) 0.8f else 1f).heightIn(max = if (one in small) 190.dp else 300.dp).fillMaxHeight()) } }
            else Column(place, Arrangement.Center) { for (one in great + small) key(one.id) { fighter(one, Modifier.weight(if (one in small) 0.7f else 1f, fill = false).heightIn(max = if (state.bossOf(battle, one.id) != null) 300.dp else if (one in small) 200.dp else 210.dp).fillMaxWidth()) } }
        }
        // What is told and its name or question, one over the other or beside it
        val halves: @Composable (Float, @Composable () -> Unit, @Composable () -> Unit) -> Unit = { share, first, second ->
            if (isWide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(share).verticalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp)) { first() }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp)) { second() }
            } else {
                first()
                second()
            }
        }
        val panel: @Composable (Modifier) -> Unit = { place ->
            // The strip is always as tall: there is no room to spare
            val strip = Modifier.height(122.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.35f))
            Column(if (isWide) place.padding(start = 16.dp, end = 16.dp, bottom = 8.dp) else place.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                // As tall as it has been with the commands, or the ones that fight would jump in each turn
                val measured = if (menu == Menu.Magics || menu == Menu.Summons || menu is Menu.Attacks) Modifier else Modifier.onSizeChanged { if (it.height > tallest) tallest = it.height }
                val known = Modifier.onGloballyPositioned { spots.card = it.boundsInRoot() }
                Column(if (isWide) strip.then(known).neonCard() else known.heightIn(min = with(LocalDensity.current) { tallest.toDp() }.coerceAtLeast(168.dp)).then(measured).neonCard(), Arrangement.spacedBy(8.dp)) {
                    val ending = battle.ending
                    val played = run.played
                    val aim = run.aim
                    when {
                        aim != null -> halves(1.6f, { Touching(aim, battle[aim.who].let { !it.isOurs && it.isFull }, nameOf) }, { run.judged?.let { Text(stringResource(it.label), color = it.color, style = MaterialTheme.typography.titleLarge) } })
                        played != null -> Told(played, run.hasLanded, if (played.who < Battle.BAND) "" else state.bossOf(battle, played.who)?.let { finals[it.ordinal * Boss.ATTACKS + played.power] } ?: battle.rival(played.who).final.orEmpty(), nameOf, halves)
                        run.spinningMs != null -> halves(1.6f, { Title(stringResource(R.string.battle_rises, nameOf(battle.turn!!.id)), Neon.Turquoise) }, { Text(stringResource(R.string.battle_rises_touch), color = Neon.Solar) })
                        run.isNoticing -> halves(1f, { Title(stringResource(R.string.battle_watched), Neon.Solar) }, { battle.onlooker?.let { Text(nameOf(it.id), color = Neon.Text, style = MaterialTheme.typography.titleMedium) } })
                        ending != null -> {
                            val said = if (ending == Ending.LOST) R.string.battle_lost else R.string.battle_won
                            val next: @Composable () -> Unit = { Choice(stringResource(R.string.story_next), isMain = true, icon = Icons.Outlined.PlayArrow) { onEnd(ending) } }
                            val left: @Composable () -> Unit = {
                                run.spoils?.let { Won(it, state.band) }
                                if (ending == Ending.WON) for (one in battle.others) state.bossOf(battle, one.id)?.let { Text(stringResource(R.string.battle_now_summon, nameOf(one.id)), color = Element.SACRED.color) }
                            }
                            val title: @Composable () -> Unit = { Title(stringResource(said), if (ending == Ending.LOST) Neon.Marigold else Neon.Solar) }
                            if (isWide) halves(0.6f, { title(); next() }, left) else {
                                title()
                                left()
                                next()
                            }
                        }
                        !run.isWaiting -> Title(stringResource(R.string.battle_against, battle.others.joinToString(", ") { nameOf(it.id) }), Neon.Solar)
                        else -> when (val now = menu) {
                            Menu.Commands -> Commands(battle, nameOf(battle.turn!!.id), halves, onFight = { aim(battle.strikable) { Command.Fight(it) } }, onMagic = { menu = Menu.Magics }, onFifth = { choose(Command.Fifth) }, onCheer = { choose(Command.Cheer) }, onSummon = { menu = Menu.Summons }, onBones = { choose(Command.Bones) }, onRise = { choose(Command.Rise()) })
                            Menu.Magics -> halves(0.36f, { Asked(stringResource(R.string.battle_which_magic)) { menu = Menu.Commands } }) {
                                Magics(battle, isWide) { magic -> battle.targetsOf(magic.reach).let { whom -> if (whom.isEmpty()) choose(Command.Cast(magic)) else aim(whom) { Command.Cast(magic, it) } } }
                            }
                            Menu.Summons -> halves(0.36f, { Asked(stringResource(R.string.battle_which_summon)) { menu = Menu.Commands } }) {
                                Summons(battle.summons, isWide) { menu = Menu.Attacks(it) }
                            }
                            is Menu.Attacks -> halves(0.36f, { Asked(stringResource(R.string.battle_which_attack, stringArrayResource(R.array.boss_names)[now.boss.ordinal])) { menu = Menu.Summons } }) {
                                Attacks(now.boss, isWide) { choose(Command.Summon(now.boss, it)) }
                            }
                            is Menu.Targets -> halves(0.5f, { Asked(stringResource(R.string.battle_whom)) { menu = now.before } }) {
                                Whom(now.all.map { it to nameOf(it) }) { choose(now.command(it)) }
                            }
                        }
                    }
                }
            }
        }
        Impact(run, state, spots, Modifier.fillMaxSize().zIndex(2f).seenThrough(lens))
        BossEffects(run, state, spots, Modifier.fillMaxSize().zIndex(2.5f).seenThrough(lens))
        HitEffects(run, state, spots, Modifier.fillMaxSize().zIndex(2.7f).seenThrough(lens))
        Mirrors(run, state, spots, Modifier.fillMaxSize().zIndex(2.8f).seenThrough(lens))
        Tarot(run, spots, Modifier.fillMaxSize().zIndex(2.9f).behindCard(spots))
        Bonesetter(run, state, spots, Modifier.fillMaxSize().zIndex(2.9f).behindCard(spots))
        Summoned(run, spots, Modifier.fillMaxSize().zIndex(2.9f).behindCard(spots))
        Wrath(run, state, spots, Modifier.fillMaxSize().zIndex(2.6f).behindCard(spots))
        BeatRings(run, spots, Modifier.fillMaxSize().zIndex(3f))
        if (isWide) Column(Modifier.fillMaxSize()) {
            // The buttons of the corners are over it
            Row(Modifier.weight(1f).fillMaxWidth().seenThrough(lens).then(shaken).padding(start = 72.dp, end = 48.dp, top = 4.dp, bottom = 4.dp)) {
                for (posts in Formation) line(posts, Modifier.weight(1f).fillMaxHeight())
                rivals(Modifier.weight(if (battle.fighters.size + (if (battle.onlooker != null || run.isLeaving) 1 else 0) > Battle.BAND + 1) 1.75f else 1.5f).fillMaxHeight())
            }
            panel(Modifier)
        } else Column(Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth().seenThrough(lens).then(shaken).padding(start = 12.dp, end = 4.dp, bottom = 2.dp)) {
                line(Post.entries, Modifier.weight(0.95f).fillMaxHeight())
                // Between both, for the blows to have some way to go
                Spacer(Modifier.weight(0.2f))
                rivals(Modifier.weight(1f).fillMaxHeight())
            }
            panel(Modifier.heightIn(max = all * 0.5f))
        }
    }
}

/** How the band stands when the phone lies down: as the five of a die, from behind to the rivals. Else they are all in one line. */
private val Formation = listOf(listOf(Post.WINDS, Post.BASSIST), listOf(Post.SINGER), listOf(Post.GUITARIST, Post.DRUMMER))

@Composable
private fun Title(text: String, color: Color) = Text(text, Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, color, style = MaterialTheme.typography.titleLarge)

/** What is asked, with the way back. */
@Composable
private fun Asked(text: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), onClick = onBack)
    Title(text, Neon.Solar)
}

@Composable
private fun Commands(battle: Battle, name: String, halves: @Composable (Float, @Composable () -> Unit, @Composable () -> Unit) -> Unit, onFight: () -> Unit, onMagic: () -> Unit, onFifth: () -> Unit, onCheer: () -> Unit, onSummon: () -> Unit, onBones: () -> Unit, onRise: () -> Unit) {
    val turn = battle.turn ?: return
    val element = turn.element ?: return
    val actions = listOfNotNull(
        // Only for who was hurt enough
        if (turn.isFull) Action(element.icon, stringResource(R.string.battle_fifth), Neon.Marigold, onClick = onFifth) else null,
        // Or this instead of it, when somebody fell
        if (battle.can(Command.Rise())) Action(Icons.Outlined.Style, stringResource(R.string.battle_rise), Element.FIRE.color, onClick = onRise) else null,
        Action(Icons.Outlined.SportsMma, stringResource(R.string.battle_fight), Neon.Crimson, onClick = onFight),
        Action(Icons.Outlined.AutoAwesome, stringResource(R.string.battle_magic), Neon.Turquoise, onClick = onMagic),
        // Only once, and only for who has somebody to call
        if (battle.can(Command.Cheer)) Action(Icons.Outlined.Groups, stringResource(R.string.battle_cheer), Neon.Peyote, onClick = onCheer) else null,
        // Only once too, and only for who is sacred
        if (battle.canSummon) Action(Element.SACRED.icon, stringResource(R.string.battle_summon), Element.SACRED.color, onClick = onSummon) else null,
        // And only for who is of the earth
        if (battle.can(Command.Bones)) Action(Icons.Outlined.Healing, stringResource(R.string.battle_bones), Element.EARTH.color, onClick = onBones) else null
    )
    val told: @Composable () -> Unit = {
        Title(stringResource(R.string.battle_turn, name), Neon.Solar)
        Hint(
            if (turn.isFull) stringResource(R.string.battle_fifth_ready, stringArrayResource(R.array.fifth_names)[element.ordinal])
            else stringResource(R.string.battle_element, element.said(), turn.energy, Battle.ENERGY)
        )
    }
    // In two rows when they don't fit in one
    halves(0.6f, told) { BoxWithConstraints {
        val rows = if (maxWidth < 58.dp * actions.size) 2 else 1
        Column { for (row in actions.chunked((actions.size + rows - 1) / rows)) ActionRow(row) }
    } }
}

/** The bosses that can come. */
@Composable
private fun Summons(all: List<Boss>, isLow: Boolean, onPick: (Boss) -> Unit) = LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(all, key = { it.key }) { boss ->
        val figure = bossFigure(boss)
        val shape = RoundedCornerShape(12.dp)
        Column(Modifier.width(104.dp).clip(shape).border(2.dp, Element.SACRED.color.copy(alpha = 0.6f), shape).clickable(role = Role.Button) { onPick(boss) }.padding(if (isLow) 3.dp else 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.fillMaxWidth().height(if (isLow) 62.dp else 76.dp).clipToBounds()) {
                val dot = (size.height / 66f).toInt().coerceAtLeast(1)
                with(figure) { drawState(BossState.QUIET, size.width / 2, size.height, dot) }
            }
            SmallerText(1.25f) { Text(stringArrayResource(R.array.boss_names)[boss.ordinal], color = Neon.Text, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = if (isLow) 1 else 2, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** What can be chosen: one under the other, or beside it in the strip, where they slide when they don't fit. */
@Composable
private fun Offers(count: Int, isLow: Boolean, offer: @Composable (Int, Modifier) -> Unit) {
    if (!isLow) for (index in 0 until count) offer(index, Modifier.fillMaxWidth())
    else BoxWithConstraints {
        val wide = ((maxWidth - 8.dp * (count - 1)) / count).coerceAtLeast(140.dp * LocalDensity.current.fontScale)
        Row(Modifier.horizontalScroll(rememberScrollState()).height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) { for (index in 0 until count) offer(index, Modifier.width(wide).fillMaxHeight()) }
    }
}

/** The four of a boss, with the element of each one. */
@Composable
private fun Attacks(boss: Boss, isLow: Boolean, onPick: (Int) -> Unit) {
    val names = stringArrayResource(R.array.boss_attack_names)
    val hints = stringArrayResource(R.array.boss_attack_hints)
    Offers(Boss.ATTACKS, isLow) { attack, place ->
        val element = boss.blasts[attack].element
        val at = boss.ordinal * Boss.ATTACKS + attack
        val said = element?.said().orEmpty()
        Offer(names[at], said, said, hints[at], element?.color ?: Neon.QuietText, place, isLow = isLow) { onPick(attack) }
    }
}

/** The three of the element of who has the turn. */
@Composable
private fun Magics(battle: Battle, isLow: Boolean, onPick: (Magic) -> Unit) {
    val names = stringArrayResource(R.array.magic_names)
    val hints = stringArrayResource(R.array.magic_hints)
    val magics = battle.magics
    Offers(magics.size, isLow) { index, place ->
        val magic = magics[index]
        val isEnough = battle.hasEnergyFor(magic)
        val cost = stringResource(R.string.battle_cost, magic.cost)
        Offer(names[magic.ordinal], cost, cost, if (isEnough) hints[magic.ordinal] else stringResource(R.string.battle_no_energy), magic.element.color, place, isEnough, isLow) { onPick(magic) }
    }
}

/** Something that can be used. @param detail how much there is of it, or it takes, [said] for who listens. @param isLow whether its name needs all the width */
@Composable
private fun Offer(name: String, detail: String, said: String, hint: String, color: Color, modifier: Modifier, isEnabled: Boolean = true, isLow: Boolean = false, onPick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.alpha(if (isEnabled) 1f else 0.5f).clip(shape).border(2.dp, color.copy(alpha = 0.6f), shape).clickable(isEnabled, role = Role.Button, onClick = onPick).padding(horizontal = 10.dp, vertical = 6.dp)) {
        val much: @Composable () -> Unit = { Text(detail, Modifier.semantics { contentDescription = said }, color, style = MaterialTheme.typography.labelLarge) }
        Row {
            Text(name, Modifier.weight(1f), Neon.Text, style = MaterialTheme.typography.labelLarge)
            if (!isLow) much()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(hint, Modifier.weight(1f), Neon.QuietText, style = MaterialTheme.typography.bodySmall)
            if (isLow) much()
        }
    }
}

/** What the battle left. */
@Composable
private fun Won(spoils: Spoils, band: Band) {
    Text(stringResource(R.string.battle_learned, spoils.experience.values.max()), color = Neon.Text)
    // Those who are a level higher now
    val later = band.after(spoils)
    val higher = Post.entries.filter { Level.of(later.experience[it] ?: 0) > Level.of(band.experience[it] ?: 0) }.groupBy { Level.of(later.experience[it] ?: 0) }
    for ((level, posts) in higher) Text(stringResource(R.string.battle_level, level, posts.joinToString(", ") { band.lineup.of(it).name.substringBefore(' ') }), color = Neon.Green)
    // Also those who were already waiting for a beer
    val fallen = later.fallen
    if (fallen.isNotEmpty()) Text(stringResource(R.string.battle_absent, fallen.sorted().joinToString(", ") { band.lineup.of(it).name.substringBefore(' ') }), color = Neon.Marigold)
    if (spoils.beers > 0) Text(pluralStringResource(R.plurals.battle_beers, spoils.beers, spoils.beers), color = Neon.Solar)
}

/** They can also be touched where they are. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Whom(all: List<Pair<Int, String>>, onPick: (Int) -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    for ((id, name) in all) SmallButton(name) { onPick(id) }
}

/** What to do while a blow comes. */
@Composable
private fun Touching(aim: Aim, isWrath: Boolean, nameOf: (Int) -> String) {
    val isOurs = aim.who < Battle.BAND
    Title(stringResource(if (isWrath) R.string.battle_wrath else if (isOurs) R.string.battle_strikes else R.string.battle_threatens, nameOf(aim.who)), if (isOurs) Neon.Turquoise else Neon.Marigold)
    Text(stringResource(if (isWrath) R.string.battle_touch_wrath else if (isOurs) R.string.battle_touch else R.string.battle_touch_parry))
}

private val Judged.label: Int
    get() = when (timing) {
        Timing.PERFECT -> if (isParry) R.string.battle_parry else R.string.battle_perfect
        Timing.NEAR -> R.string.battle_near
        else -> R.string.battle_missed
    }
private val Judged.color: Color get() = if (timing == Timing.PERFECT) Neon.Green else if (timing == Timing.NEAR) Neon.Solar else Neon.QuietText

/** What is happening, in words. */
@Composable
private fun Told(played: Played, hasLanded: Boolean, final: String, nameOf: (Int) -> String, halves: @Composable (Float, @Composable () -> Unit, @Composable () -> Unit) -> Unit) {
    val who = nameOf(played.who)
    val act = when (val act = played.act) {
        Act.Strike -> stringResource(R.string.battle_strikes, who)
        Act.Rampage -> stringResource(R.string.battle_rampage, who)
        Act.Prepare -> stringResource(R.string.battle_prepares, who)
        Act.Final -> "$who: $final"
        Act.Wrath -> stringResource(R.string.battle_wrath, who)
        Act.Cheer -> stringResource(R.string.battle_cheers, who)
        is Act.Spell -> stringResource(R.string.battle_casts, who, stringArrayResource(R.array.magic_names)[act.magic.ordinal])
        is Act.Fifth -> stringResource(R.string.battle_uses_fifth, who, stringArrayResource(R.array.fifth_names)[act.element.ordinal])
        is Act.Bones -> stringResource(R.string.battle_calls_bones, who)
        is Act.Rise -> stringResource(R.string.battle_rises, who)
        Act.Recruit -> stringResource(R.string.battle_recruits, who)
        is Act.Summon -> stringResource(R.string.battle_summons, who, stringArrayResource(R.array.boss_names)[act.boss.ordinal])
    }
    halves(1.6f, {
        Title(act, if (played.who < Battle.BAND) Neon.Turquoise else Neon.Marigold)
        // There is time to think of something
        if (played.act == Act.Wrath) Text(stringResource(R.string.battle_wrath_what), color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
        if (played.act == Act.Prepare && final.isNotEmpty()) Text(final, color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
        (played.act as? Act.Bones)?.let { Text(stringResource(R.string.battle_bones_what, nameOf(it.patient)), color = Neon.Solar, style = MaterialTheme.typography.titleMedium) }
        (played.act as? Act.Rise)?.let { Text(if (hasLanded) stringResource(R.string.battle_card_said, stringArrayResource(R.array.card_names)[it.card.ordinal], (it.card.life * 100).roundToInt()) else stringResource(R.string.battle_rises_what), color = Neon.Solar, style = MaterialTheme.typography.titleMedium) }
        if (played.act == Act.Recruit && hasLanded) Text(stringResource(R.string.battle_joins, nameOf(played.effects.first().who)), color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
        (played.act as? Act.Summon)?.let { Text(stringArrayResource(R.array.boss_attack_names)[it.boss.ordinal * Boss.ATTACKS + it.attack], color = Neon.Solar, style = MaterialTheme.typography.titleMedium) }
    }) { if (hasLanded) Followed(played, nameOf) }
}

/** What came of it. */
@Composable
private fun Followed(played: Played, nameOf: (Int) -> String) {
    val said = played.effects.mapNotNull { effect ->
        when {
            effect is Effect.Left -> stringResource(R.string.battle_leaves, nameOf(effect.who))
            effect is Effect.Hurt && effect.falls -> stringResource(R.string.battle_falls, nameOf(effect.who))
            else -> null
        }
    }
    val counter = played.counter?.let { stringResource(R.string.battle_counters, nameOf(it)) }
    val critical = if (played.effects.any { it is Effect.Hurt && it.isCritical }) stringResource(R.string.battle_critical) else null
    val weak = if (played.effects.any { it is Effect.Hurt && it.isWeak }) stringResource(R.string.battle_weak) else null
    val all = listOfNotNull(counter, critical, weak) + said
    if (all.isNotEmpty()) Text(all.joinToString(" "), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

/** Somebody that fights, with its name and what it has left. @param onPick when it can be chosen */
@Composable
private fun FighterView(one: Fighter, run: BattleRun, state: StoryState, spots: Spots, name: String, onPick: (() -> Unit)?, isWide: Boolean, modifier: Modifier) {
    val battle = run.battle
    val isWatching = battle.onlooker?.id == one.id
    val isLeaving = run.isLeaving && battle.leaver?.id == one.id
    DisposableEffect(one.id) {
        onDispose {
            spots.remove(one.id)
            spots.rooms.remove(one.id)
        }
    }
    val isTurn = (run.played?.who ?: battle.turn?.id) == one.id
    val isGuarded = one.isUp && one.guarded >= battle.round
    val isCalm = one.isUp && one.calmed >= battle.round
    val isFurious = one.isUp && one.isFull
    val isAngry = one.isUp && !one.isOurs && battle.rival(one.id).meddler != null && one.fervent >= battle.round
    val isBurning = one.isUp && one.burning >= battle.round
    val isFervent = one.isUp && one.fervent >= battle.round
    val weakness = if (one.isOurs) null else battle.rival(one.id).weakness
    val said = if (isWatching || isLeaving) listOf(name, stringResource(if (isLeaving) R.string.battle_left else R.string.battle_watching)).joinToString(", ") else listOfNotNull(
        name, stringResource(R.string.battle_life_said, one.life, one.stats.life),
        if (one.isOurs) stringResource(R.string.battle_energy_said, one.energy, Battle.ENERGY) else null, if (one.isOurs || battle.rival(one.id).hasFifth) stringResource(R.string.battle_fifth_said, one.fifth) else null,
        if (isGuarded) stringResource(R.string.battle_guarded) else null, if (isCalm) stringResource(R.string.battle_calmed) else null,
        if (isFurious || isAngry) stringResource(R.string.battle_fury) else null, if (isBurning) stringResource(R.string.battle_burning) else null, if (isFervent) stringResource(R.string.battle_fervent) else null,
        if (one.isReady && one.isUp) stringResource(R.string.battle_ready) else null, weakness?.let { stringResource(R.string.boss_weakness, it.said()) }
    ).joinToString(", ")
    val shape = RoundedCornerShape(12.dp)
    // Over the others while it goes to them
    val place = modifier.zIndex(if (run.played?.who == one.id) 1f else 0f).padding(2.dp).then(if (onPick == null) Modifier else Modifier.clip(shape).border(2.dp, Neon.Solar, shape).clickable(role = Role.Button, onClick = onPick)).padding(4.dp)
        .clearAndSetSemantics {
            contentDescription = said
            if (onPick != null) {
                role = Role.Button
                onClick { onPick(); true }
            }
        }
    val figure: @Composable (Modifier) -> Unit = {
        Box(it.onGloballyPositioned { at -> 
            spots[one.id] = at.positionInRoot() + Offset(at.size.width / 2f, at.size.height.toFloat())
            spots.rooms[one.id] = at.size.toSize()
        }, Alignment.BottomCenter) {
            Figure(one, run, state, spots)
            // Who runs to hit leaves it behind
            val act = run.played?.act
            if (isTurn && battle.ending == null && act != Act.Strike && act != Act.Rampage && act != Act.Recruit && run.mirror == null) TurnHand(state.bossOf(battle, one.id) != null, Modifier.fillMaxSize())
            Floating(run, one.id)
        }
    }
    val known: @Composable (Modifier, Alignment.Horizontal) -> Unit = { where, side ->
        Column(where, horizontalAlignment = side) {
            // The places are small
            SmallerText(1.25f) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isGuarded) Mark(Icons.Outlined.Shield, Neon.Green)
                    if ((one.isReady || !one.isOurs && one.isFull) && one.isUp) Mark(Icons.Filled.Bolt, Neon.Crimson)
                    if (isCalm) Mark(Icons.Outlined.LocalCafe, Neon.Marigold)
                    if (isBurning) Mark(Icons.Filled.Whatshot, Element.FIRE.color)
                    if (isFervent && !isAngry) Mark(Icons.AutoMirrored.Filled.TrendingUp, Neon.Crimson)
                    // The surname doesn't fit
                    Text(if (one.isOurs) name.substringBefore(' ') else name, Modifier.weight(1f, fill = false), if (isTurn) Neon.Solar else Neon.Text, style = MaterialTheme.typography.titleSmall.onStage(), textAlign = if (one.isOurs) null else TextAlign.Center, maxLines = if (one.isOurs) 1 else 2, overflow = TextOverflow.Ellipsis)
                    // What hurts it the most
                    if (weakness != null) Icon(weakness.icon, null, Modifier.padding(start = 4.dp).size(18.dp), weakness.color)
                }
                if (isWatching || isLeaving) return@SmallerText Text(stringResource(if (isLeaving) R.string.battle_left else R.string.battle_watching), color = Neon.Solar, style = MaterialTheme.typography.labelLarge.onStage().copy(letterSpacing = 0.sp), maxLines = 1)
                val share = one.life.toFloat() / one.stats.life
                // Somebody with a bit of life left doesn't have none
                // In the same line, for it not to get smaller when it gets angry
                Row(Modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Share(Icons.Filled.Favorite, if (one.isUp) (share * 100).roundToInt().coerceAtLeast(1) else 0, if (share > 0.25f) Neon.Green else Neon.Crimson, isBig = true)
                    if (isAngry) Share(Icons.Filled.LocalFireDepartment, 0, Neon.Solar, name = stringResource(R.string.battle_fury).uppercase())
                }
                if (one.isOurs) Share(Icons.Filled.AutoAwesome, one.energy * 100 / Battle.ENERGY, Neon.Turquoise)
                // It is a state when it is full
                if (one.isOurs || battle.rival(one.id).hasFifth) Share(Icons.Filled.LocalFireDepartment, one.fifth * 100 / Battle.FULL, if (isFurious) Neon.Solar else Neon.Marigold, name = if (isFurious) stringResource(R.string.battle_fury).uppercase() else null)
            }
        }
    }
    // In a line there is more room beside them than under them
    if (one.isOurs) Row(place, Arrangement.spacedBy(4.dp), Alignment.Bottom) {
        known(Modifier.weight(if (isWide) 1.05f else 0.85f).padding(bottom = 6.dp), Alignment.Start)
        figure(Modifier.weight(1.1f).fillMaxHeight())
    } else Column(place, horizontalAlignment = Alignment.CenterHorizontally) {
        figure(Modifier.weight(1f).fillMaxWidth())
        known(Modifier, Alignment.CenterHorizontally)
    }
}

/** How much there is left of something, in hundredths. @param name what is said in place of it */
@Composable
private fun Share(icon: ImageVector, amount: Int, color: Color, isBig: Boolean = false, name: String? = null) = Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, null, Modifier.padding(end = 2.dp).size(if (isBig) 16.dp else 13.dp), color)
    Text(name ?: "$amount%", color = color, style = (if (isBig) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge).onStage().copy(letterSpacing = 0.sp), maxLines = 1, softWrap = false)
}

/** To be read over the picture of the place. */
private fun androidx.compose.ui.text.TextStyle.onStage() = copy(shadow = Shadow(Neon.Obsidian, Offset(0f, 2f), 8f))

@Composable
private fun Mark(icon: ImageVector, color: Color) = Icon(icon, null, Modifier.padding(end = 2.dp).size(16.dp), color)

/** Who waits breathes, who acts runs to the others and comes back, and who is hit shakes and shines. */
@Composable
private fun Figure(one: Fighter, run: BattleRun, state: StoryState, spots: Spots) {
    val figures = fightFigures()
    val moves = LocalMoves.current
    val played = run.played
    // Read only here: what is drawn can't know it before its time begins again, or who hits would be at home for a moment
    val hasLanded = run.hasLanded
    val isActing = played?.who == one.id
    val isTurn = played == null && run.battle.turn?.id == one.id
    val mine = if (hasLanded) played?.effects?.filter { it.who == one.id }.orEmpty() else emptyList()
    val isLeaving = mine.any { it is Effect.Left }
    val isHit = isLeaving || mine.any { it is Effect.Hurt && !(it.isBurn && isActing) }
    // With its fifth ready it doesn't stop burning
    // And who was hit by the boss is as angry, once it feels it
    val isEnraged = mine.any { it is Effect.Enraged }
    val isAngry = one.isUp && !one.isOurs && one.fervent >= run.battle.round && run.battle.rival(one.id).meddler != null
    val isFurious = one.isUp && one.isOurs && one.isFull && !isHit || isAngry && (!isHit || isEnraged)
    val aura = played?.element()?.takeIf { mine.isNotEmpty() || isActing } ?: (one.element ?: Element.FIRE).takeIf { isFurious }
    val isBlow = isActing && (played.act == Act.Strike || played.act == Act.Rampage || played.act == Act.Recruit)
    val isAnswering = hasLanded && played?.counter == one.id
    // From 0 to 1 in each turn, and again when it lands
    val time = remember(run.count, hasLanded) { Animatable(if (moves && played != null) 0f else 1f) }
    LaunchedEffect(run.count, hasLanded) {
        if (!moves || played == null) return@LaunchedEffect
        time.snapTo(0f)
        time.animateTo(1f, tween(if (played.act == Act.Final || played.act == Act.Wrath || played.act == Act.Prepare || played.act is Act.Fifth || played.act is Act.Summon || played.act is Act.Bones || played.act is Act.Rise) (if (hasLanded) played.act.landMs else played.act.actMs).toInt() else if (hasLanded) 1_000 else 450, easing = LinearEasing))
    }
    // Each one breathes at its own pace
    val waiting = if (moves) rememberInfiniteTransition(label = "waiting").animateFloat(0f, 8f, infiniteRepeatable(tween(4_400 + one.id * 370, easing = LinearEasing)), label = "breath") else null
    val who = if (one.isOurs) state.band.lineup.of(Post.entries[one.id]).who else state.rivalFigure(run.battle, one.id) ?: return
    val isWeak = one.life * 4 <= one.stats.life
    val boss = state.bossOf(run.battle, one.id)
    val drawn = boss?.let { bossFigure(it) }
    val isThreatened = !isActing && !hasLanded && played != null && played.who < Battle.BAND && played.act == Act.Strike && played.effects.any { it.who == one.id }
    Canvas(Modifier.fillMaxSize().graphicsLayer {
        alpha = if (one.isDown) 0.75f else 1f
        val now = time.value
        // It stays a moment where it hits
        val way = if (!isActing) 0f else if (hasLanded) 1f - ((now - 0.45f) / 0.55f).coerceIn(0f, 1f) else now
        val ahead = if (one.isOurs) 1f else -1f
        val aim = if (isBlow) played.effects.map { it.who }.filter { it != one.id }.distinct().singleOrNull()?.let { spots[it] } else null
        val from = spots[one.id]
        // Beside a boss, for what it hits with to be seen over it
        val reach = played?.effects?.firstOrNull { it.who >= Battle.BAND && state.bossOf(run.battle, it.who) != null }?.let { spots.rooms[it.who] }?.let { bossDot(it) * 30f + 24.dp.toPx() }
        // Who is beside it is near: it only has to lean on them
        val goes = if (aim != null && from != null && played?.act == Act.Recruit) (aim - from) * 0.45f else if (aim != null && from != null) aim - from - Offset((if (one.isOurs && reach != null) reach else 60.dp.toPx()) * ahead, 0f) else Offset(ahead * if (isBlow) size.width * 0.6f else 14.dp.toPx(), 0f)
        translationX = (if (moves) way * goes.x else 0f) + if (isTurn) 10.dp.toPx() * ahead else 0f
        translationY = if (moves) way * goes.y else 0f
        // It jumps forward and stays there: it was not the blow yet
        val feint = run.aim?.takeIf { it.who == one.id }?.feintMs
        if (feint != null && moves) translationX += ahead * 44.dp.toPx() * (1f - abs(run.nowMs - feint + Aim.FEINT_SHOWS_MS) / 260f).coerceAtLeast(0f)
        if (isAnswering && moves) translationX += 24.dp.toPx() * sin(now.coerceAtMost(0.5f) * 2f * PI.toFloat())
        // It gets up and runs out of the screen
        if (isLeaving && moves) translationX += ((now - RUNS) / (1f - RUNS)).coerceAtLeast(0f).let { it * it } * size.width * 2.5f
        if (isHit && moves) translationX += sin(now * 8f * PI.toFloat()) * (1f - now) * 8.dp.toPx()
    }) {
        val now = time.value
        // Its final attack takes its place for a moment
        if (isActing && boss != null && played.act == Act.Final && hasLanded && now in 0f..IMPACT) return@Canvas
        // It is over all the others, in a much bigger size
        if (isActing && boss != null && played.act == Act.Wrath && !hasLanded && run.mirror == null) return@Canvas
        // The bosses are taller, and have more dots
        val dot = if (boss != null) bossDot(size) else personDot(size)
        val middle = size.width / 2
        val mood = when {
            one.isDown -> Mood.DOWN
            isLeaving && now > RUNS -> Mood.RUN
            isLeaving -> Mood.SCARED
            isEnraged && now > FEELS -> Mood.FURY
            isHit -> Mood.HURT
            isAnswering && now < 0.6f || run.mirror == one.id -> Mood.STRIKE
            isActing -> when (played.act) {
                Act.Strike, Act.Recruit -> if (!hasLanded) Mood.RUN else if (now < 0.45f) Mood.STRIKE else Mood.WAIT
                Act.Rampage -> Mood.RAMPAGE
                Act.Prepare -> Mood.PREPARE
                // It looks at what it did when the impact is over
                Act.Wrath -> if (hasLanded) Mood.FINISH else Mood.UNLEASH
                Act.Final -> if (hasLanded && now > IMPACT) Mood.FINISH else Mood.UNLEASH
                is Act.Spell, is Act.Fifth, is Act.Summon, is Act.Bones, is Act.Rise -> Mood.CAST
                Act.Cheer -> Mood.HAPPY
            }
            run.battle.ending == (if (one.isOurs) Ending.WON else Ending.LOST) -> Mood.HAPPY
            one.isFull || isAngry -> Mood.FURY
            one.isReady -> Mood.PREPARE
            isWeak -> Mood.WEAK
            else -> Mood.WAIT
        }
        // With what it plays: up while it runs, and down when it lands
        val blow = when {
            !one.isOurs || one.isDown || isHit -> null
            run.mirror == one.id -> 0.5f
            isAnswering && now < 0.5f -> if (moves) (0.8f + now * 2.5f).coerceAtMost(1f + now) else 1f
            isActing && played.act == Act.Strike && (!hasLanded || now < 0.45f || !moves) -> if (hasLanded && moves) 1f + now else now
            else -> null
        }
        // The light goes with the blow
        val filter = when {
            one.isDown -> Fallen
            isHit && now < 0.18f && moves -> Struck
            else -> null
        }
        val beat = if (isActing) now * if (hasLanded) 6f else 4f else waiting?.value ?: 0f
        // Who is happy jumps
        val jump = if (mood == Mood.HAPPY && beat.toInt() % 2 != 0) 2 * dot else 0
        fun drawElement(isFront: Boolean) {
            if (aura != null) withTransform({ translate(middle.roundToInt().toFloat(), size.height.roundToInt().toFloat() - dot * 4) }) {
                with(Auras) { drawAura(aura, if (isFurious) dot else (dot * 3 / 4).coerceAtLeast(1), if (isFurious) (waiting?.value ?: 0f) * 620f else run.count * 1_000f + now * 900f, if (isFurious) 0.85f else if (hasLanded && moves) (1f - now).coerceIn(0f, 1f) * 0.9f else 0.7f, isFront) }
            }
        }
        val wide = if (boss != null) 34f else 16f
        drawOval(Color.Black, Offset(middle - wide * dot, size.height - 4f * dot), Size(wide * 2 * dot, 6f * dot), 0.35f)
        drawElement(isFront = false)
        if (drawn != null) with(drawn) {
            val moment = when (mood) {
                Mood.PREPARE -> Moment.PREPARE
                Mood.UNLEASH -> Moment.UNLEASH
                Mood.FINISH -> Moment.FINISH
                else -> null
            }
            val isOdd = beat.toInt() % 2 != 0
            // What it throws is as wide as it is: a bit nearer the others, to be seen whole
            if (moment != null) drawMoment(if (isActing) played.power else run.battle.powerOf(one.id), moment, middle - 18 * dot, size.height, dot, filter)
            else drawState(stateOf(mood, one, run.battle, isThreatened, isOdd), middle, size.height - jump, dot, filter, dip = if (isOdd && mood == Mood.WAIT) 1 else 0)
        } else with(figures) { drawFigure(who, if (one.isOurs) state.band.lineup.of(Post.entries[one.id]) else null, mood, looksRight = one.isOurs || isLeaving && now > RUNS, if (isLeaving) now * 9f else beat, middle, size.height - jump, dot, filter, blow) }
        drawElement(isFront = true)
    }
}

/** What a boss looks like when it doesn't use its final attacks. */
private fun stateOf(mood: Mood, one: Fighter, battle: Battle, isThreatened: Boolean, isOdd: Boolean): BossState = when (mood) {
    Mood.RUN -> if (isOdd) BossState.FAST else BossState.RUN
    Mood.STRIKE, Mood.RAMPAGE, Mood.FURY -> BossState.FURY
    Mood.HURT -> BossState.HIT
    Mood.HAPPY -> if (!isOdd) BossState.EXCITED else BossState.EUPHORIC
    Mood.DOWN -> BossState.ASLEEP
    else -> when {
        isThreatened -> BossState.FEAR
        // The wind left it for the end, and the coffee took its anger
        one.isLate -> BossState.CONFUSED
        one.calmed >= battle.round -> BossState.SAD
        mood == Mood.WEAK -> BossState.TIRED
        else -> BossState.QUIET
    }
}

/** What the final attack of a boss does, over all the band. */
@Composable
private fun Impact(run: BattleRun, state: StoryState, spots: Map<Int, Offset>, modifier: Modifier) {
    val played = run.played ?: return
    if (played.act != Act.Final || !run.hasLanded) return
    val figure = bossFigure(state.bossOf(run.battle, played.who) ?: return)
    val moves = LocalMoves.current
    val time = remember(run.count) { Animatable(0f) }
    LaunchedEffect(run.count) { time.animateTo(1f, tween(played.act.landMs.toInt(), easing = LinearEasing)) }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val now = time.value
        if (now > IMPACT) return@Canvas
        val band = spots.filterKeys { it < Battle.BAND }.values.map { it - corner }
        if (band.isEmpty()) return@Canvas
        val dot = minOf(size.width * (if (size.width > size.height) 0.6f else 0.96f) / 162f, size.height * 0.8f / 118f).toInt().coerceAtLeast(1)
        // It grows in three steps, and trembles
        val grown = if (!moves) dot else if (now < 0.04f) (dot / 2).coerceAtLeast(1) else if (now < 0.08f) (dot * 3 / 4).coerceAtLeast(1) else dot
        val shake = if (moves) (if ((now * 60).toInt() % 2 == 0) 1 else -1) * dot else 0
        val x = (band.map { it.x }.average().toFloat()).coerceAtLeast(79f * dot)
        val y = (band.minOf { it.y } + band.maxOf { it.y }) / 2
        // Without an edge, as it doesn't fill the screen
        if (moves && now < 0.1f) size.maxDimension.times(0.42f).let { far -> Offset(x, y).let { at -> drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0.5f), Color.Transparent), at, far), far, at, alpha = 0.75f * (1f - now / 0.1f)) } }
        with(figure) { drawMoment(played.power, Moment.IMPACT, x + shake, y + 45f * grown, grown) }
    }
}

/** After what part of its time who was looking runs away. */
private const val RUNS = 0.62f

/** After what part of its time who was hit by the boss gets angry. */
private const val FEELS = 0.3f

/** Until what part of its time the impact is seen. */
private const val IMPACT = 0.6f

/** What is seen around those it is for. */
internal fun Played.element(): Element? = when (val act = act) {
    is Act.Spell -> act.magic.element
    is Act.Fifth -> act.element
    is Act.Summon -> Element.SACRED
    is Act.Bones -> Element.EARTH
    is Act.Rise -> Element.FIRE
    else -> null
}

/** What changed, going up over who it happened to. */
@Composable
private fun BoxScope.Floating(run: BattleRun, id: Int) {
    val played = run.played
    val judged = run.judged?.takeIf { id in it.targets }
    if (judged == null && (played == null || !run.hasLanded)) return
    // A parry already says it
    val how = judged?.takeIf { !(run.hasLanded && played?.act == Act.Wrath) }?.takeIf { !run.hasLanded || !(it.isParry && it.timing == Timing.PERFECT && played?.counter != null) }?.let { stringResource(it.label) to it.color }
    val texts = listOfNotNull(how) + if (played == null || !run.hasLanded) emptyList() else played.effects.filter { it.who == id && (it as? Effect.Healed)?.amount != 0 }.map { effect ->
        when (effect) {
            is Effect.Hurt -> if (effect.isCritical) "${stringResource(R.string.battle_critical)} −${effect.amount}" to Neon.Solar else if (effect.isWeak) "${stringResource(R.string.battle_weak)} −${effect.amount}" to (((played.act as? Act.Summon)?.blast?.element ?: played.element())?.color ?: Neon.Solar) else "−${effect.amount}" to if (effect.isBurn) Element.FIRE.color else Color(0xFFFF6B6B)
            is Effect.Healed -> "+${effect.amount}" to Neon.Green
            is Effect.Raised -> "+${effect.amount}" to Neon.Green
            is Effect.Burning -> stringResource(R.string.battle_burning) to Element.FIRE.color
            is Effect.Fervent -> stringResource(R.string.battle_fervent) to Neon.Crimson
            is Effect.Energized -> stringResource(R.string.battle_energized, effect.amount) to Neon.Turquoise
            is Effect.Guarded -> stringResource(R.string.battle_guarded) to Neon.Green
            is Effect.Calmed -> stringResource(R.string.battle_calmed) to Neon.Marigold
            is Effect.Delayed -> stringResource(R.string.battle_delayed) to Neon.Turquoise
            is Effect.Left -> stringResource(R.string.battle_scared) to Neon.Turquoise
            is Effect.Enraged -> stringResource(R.string.battle_enraged) to Neon.Solar
            is Effect.Parried -> stringResource(R.string.battle_parry) to Neon.Green
        }
    }
    val rise = remember(run.count) { Animatable(0f) }
    val moves = LocalMoves.current
    LaunchedEffect(run.count) { if (moves) rise.animateTo(1f, tween(900)) }
    // The words can be wider than who they are for
    Column(Modifier.align(Alignment.TopCenter).wrapContentWidth(unbounded = true).padding(top = 12.dp).graphicsLayer { translationY = -rise.value * 12.dp.toPx() }, horizontalAlignment = Alignment.CenterHorizontally) {
        SmallerText(1.25f) { for ((text, color) in texts) Text(text, color = color, style = MaterialTheme.typography.titleLarge.onStage(), textAlign = TextAlign.Center, maxLines = 1, softWrap = false) }
    }
}

private val Struck = ColorFilter.tint(Color(0xFFFFE0E0), BlendMode.SrcAtop)
private val Fallen = dimmed(0.55f)
