package com.jehutyx.apps.trvehero.ui.story

import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Spoils
import androidx.compose.material.icons.outlined.Groups
import kotlin.math.abs
import com.jehutyx.apps.trvehero.core.battle.Timing
import com.jehutyx.apps.trvehero.core.battle.Aim
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.withFrameNanos
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Command
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.battle.Fighter
import com.jehutyx.apps.trvehero.core.battle.Gift
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Played
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.Speaker
import com.jehutyx.apps.trvehero.ui.components.Action
import com.jehutyx.apps.trvehero.ui.components.ActionRow
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.SegmentBar
import com.jehutyx.apps.trvehero.ui.components.SmallButton
import com.jehutyx.apps.trvehero.ui.components.SmallerText
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.game.Auras
import com.jehutyx.apps.trvehero.ui.game.dimmed
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** What is asked before a command is ready. */
private sealed interface Menu {
    data object Commands : Menu
    data object Gifts : Menu
    class Targets(val all: List<Int>, val before: Menu, val command: (Int) -> Command) : Menu
}

/** The band on the left and the rivals on the right, with what can be done under them, or beside them when the phone lies down. */
@Composable
internal fun BattleView(run: BattleRun, state: StoryState, names: Map<String, String>, onEnd: (Ending) -> Unit) {
    val battle = run.battle
    // A new turn begins with the commands
    var menu by remember(run, run.count, run.isWaiting) { mutableStateOf<Menu>(Menu.Commands) }
    val nameOf: (Int) -> String = { id -> if (id < Battle.BAND) state.band.lineup.of(Post.entries[id]).name else names[battle.rival(id).id].orEmpty() }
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
    // Where a boss hits all of them, the ground trembles
    val moves = LocalMoves.current
    val tremor = remember(run) { Animatable(0f) }
    LaunchedEffect(run.count, run.hasLanded) {
        val act = run.played?.act
        if (!moves || !run.hasLanded || act != Act.Final && act != Act.Rampage) return@LaunchedEffect
        tremor.snapTo(if (act == Act.Final) 1f else 0.4f)
        tremor.animateTo(0f, tween(if (act == Act.Final) 900 else 400, easing = LinearEasing))
    }
    val shaken = Modifier.graphicsLayer {
        translationX = sin(tremor.value * 46f) * tremor.value * 9.dp.toPx()
        translationY = sin(tremor.value * 61f) * tremor.value * 5.dp.toPx()
    }
    val view = LocalView.current
    LaunchedEffect(run) {
        run.isListened = isListened
        while (true) withFrameNanos { run.onFrame(System.nanoTime()) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(run) {
        // Before the buttons: while a blow is waited for, a touch anywhere is for it
        awaitPointerEventScope {
            while (true) for (change in awaitPointerEvent(PointerEventPass.Initial).changes) if (run.aim != null) {
                if (change.changedToDown() && run.tap(change.uptimeMillis * 1_000_000L) == Timing.PERFECT) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                change.consume()
            }
        }
    }, Alignment.Center) {
        val isWide = maxWidth > maxHeight
        val all = maxHeight
        var tallest by remember(run, maxWidth) { mutableIntStateOf(0) }
        val fighter: @Composable (Fighter, Modifier) -> Unit = { one, place ->
            FighterView(one, run, state, spots, nameOf(one.id), onPick = targets?.takeIf { one.id in it.all }?.let { { choose(it.command(one.id)) } }, place)
        }
        val line: @Composable (List<Post>, Modifier) -> Unit = { posts, place ->
            Column(place) {
                // The ones of a short line stand between those of the other
                val rest = (Behind.size - posts.size) / 2f
                if (isWide && rest > 0f) Spacer(Modifier.weight(rest))
                for (post in posts) fighter(battle[post.ordinal], Modifier.weight(1f).fillMaxWidth())
                if (isWide && rest > 0f) Spacer(Modifier.weight(rest))
            }
        }
        val rivals: @Composable (Modifier) -> Unit = { place ->
            Column(place, Arrangement.Center) { for (one in battle.others) fighter(one, Modifier.weight(1f, fill = false).heightIn(max = if (state.bossOf(battle, one.id) != null) 300.dp else 210.dp).fillMaxWidth()) }
        }
        val panel: @Composable (Modifier) -> Unit = { place ->
            Column(place.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                // As tall as it has been with the commands, or the ones that fight would jump in each turn
                val measured = if (menu == Menu.Gifts) Modifier else Modifier.onSizeChanged { if (it.height > tallest) tallest = it.height }
                Column(Modifier.heightIn(min = with(LocalDensity.current) { tallest.toDp() }.coerceAtLeast(200.dp)).then(measured).neonCard(), Arrangement.spacedBy(8.dp)) {
                    val ending = battle.ending
                    val played = run.played
                    val aim = run.aim
                    when {
                        aim != null -> Touching(aim, run.judged, nameOf)
                        played != null -> Told(played, run.hasLanded, if (played.who < Battle.BAND) "" else state.bossOf(battle, played.who)?.let { finals[it.ordinal * Boss.ATTACKS + played.power] } ?: battle.rival(played.who).final.orEmpty(), nameOf)
                        ending != null -> {
                            val said = when (ending) {
                                Ending.FRIENDS -> R.string.battle_friends
                                Ending.LOST -> R.string.battle_lost
                                else -> R.string.battle_won
                            }
                            Title(stringResource(said), if (ending == Ending.LOST) Neon.Marigold else Neon.Solar)
                            run.spoils?.let { Won(it, state.band) }
                            Choice(stringResource(R.string.story_next), isMain = true, icon = Icons.Outlined.PlayArrow) { onEnd(ending) }
                        }
                        !run.isWaiting -> Title(stringResource(R.string.battle_against, battle.others.joinToString(", ") { nameOf(it.id) }), Neon.Solar)
                        else -> when (val now = menu) {
                            Menu.Commands -> Commands(battle, nameOf(battle.turn!!.id), onFight = { aim(battle.targets) { Command.Fight(it) } }, onMagic = {
                                val whom = battle.magicTargets
                                if (whom.isEmpty()) choose(Command.Cast()) else aim(whom) { Command.Cast(it) }
                            }, onGift = { menu = Menu.Gifts }, onCheer = { choose(Command.Cheer) })
                            Menu.Gifts -> {
                                Asked(stringResource(R.string.battle_which)) { menu = Menu.Commands }
                                Gifts(battle) { gift -> battle.giftTargets(gift).let { whom -> if (whom.isEmpty()) choose(Command.Give(gift)) else aim(whom) { Command.Give(gift, it) } } }
                            }
                            is Menu.Targets -> {
                                Asked(stringResource(R.string.battle_whom)) { menu = now.before }
                                Whom(now.all.map { it to nameOf(it) }) { choose(now.command(it)) }
                            }
                        }
                    }
                }
            }
        }
        Impact(run, state, spots, Modifier.fillMaxSize().zIndex(2f))
        BossEffects(run, state, spots, Modifier.fillMaxSize().zIndex(2.5f))
        BeatRings(run, spots, Modifier.fillMaxSize().zIndex(3f))
        if (isWide) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
            Row(Modifier.weight(1.7f).fillMaxHeight().then(shaken).padding(start = 12.dp, bottom = 8.dp)) {
                line(Behind, Modifier.weight(1f).fillMaxHeight())
                line(InFront, Modifier.weight(1f).fillMaxHeight())
                rivals(Modifier.weight(1f).fillMaxHeight())
            }
            panel(Modifier.weight(1f))
        } else Column(Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth().then(shaken).padding(start = 12.dp, end = 4.dp, bottom = 8.dp)) {
                line(Post.entries, Modifier.weight(1.25f).fillMaxHeight())
                rivals(Modifier.weight(1f).fillMaxHeight())
            }
            panel(Modifier.heightIn(max = all * 0.5f))
        }
    }
}

/** How the band stands when the phone lies down: three behind, and two nearer the rivals. Else they are all in one line. */
private val Behind = listOf(Post.WINDS, Post.SINGER, Post.BASSIST)
private val InFront = listOf(Post.GUITARIST, Post.DRUMMER)

@Composable
private fun Title(text: String, color: Color) = Text(text, Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, color, style = MaterialTheme.typography.titleLarge)

/** What is asked, with the way back. */
@Composable
private fun Asked(text: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), onClick = onBack)
    Title(text, Neon.Solar)
}

@Composable
private fun Commands(battle: Battle, name: String, onFight: () -> Unit, onMagic: () -> Unit, onGift: () -> Unit, onCheer: () -> Unit) {
    val magic = battle.magic ?: return
    Title(stringResource(R.string.battle_turn, name), Neon.Solar)
    Hint(if (battle.canCast) stringArrayResource(R.array.magic_hints)[magic.ordinal].format(magic.cost) else stringResource(R.string.battle_no_energy))
    ActionRow(listOfNotNull(
        Action(Icons.Outlined.SportsMma, stringResource(R.string.battle_fight), Neon.Crimson, onClick = onFight),
        Action(Icons.Outlined.AutoAwesome, stringResource(R.string.battle_magic), Neon.Turquoise, battle.canCast, onMagic),
        Action(Icons.Outlined.CardGiftcard, stringResource(R.string.battle_gift), Neon.Solar, battle.gifts.values.any { it > 0 }, onGift),
        // Only once, and only for who has somebody to call
        if (battle.can(Command.Cheer)) Action(Icons.Outlined.Groups, stringResource(R.string.battle_cheer), Neon.Peyote, onClick = onCheer) else null
    ))
}

@Composable
private fun Gifts(battle: Battle, onPick: (Gift) -> Unit) {
    val names = stringArrayResource(R.array.gift_names)
    val hints = stringArrayResource(R.array.gift_hints)
    // Two in each row, for the ones that fight to have their place
    val isNarrow = LocalDensity.current.fontScale > 1.4f
    for (row in Gift.entries.filter { (battle.gifts[it] ?: 0) > 0 }.chunked(if (isNarrow) 1 else 2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
        for (gift in row) {
            val shape = RoundedCornerShape(12.dp)
            val count = battle.gifts[gift] ?: 0
            val left = stringResource(R.string.battle_gift_count, count)
            Column(Modifier.weight(1f).fillMaxHeight().clip(shape).border(2.dp, Neon.Solar.copy(alpha = 0.6f), shape).clickable(role = Role.Button) { onPick(gift) }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Row {
                    Text(names[gift.ordinal], Modifier.weight(1f), Neon.Text, style = MaterialTheme.typography.labelLarge)
                    Text("×$count", Modifier.semantics { contentDescription = left }, Neon.Solar, style = MaterialTheme.typography.labelLarge)
                }
                Text(hints[gift.ordinal], color = Neon.QuietText, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (row.size == 1 && !isNarrow) Spacer(Modifier.weight(1f))
    }
}

/** What the battle left. */
@Composable
private fun Won(spoils: Spoils, band: Band) {
    Text(stringResource(R.string.battle_learned, spoils.experience.values.max()), color = Neon.Text)
    // Those who are a level higher now
    val later = band.after(spoils, band.gifts)
    val higher = Post.entries.filter { Level.of(later.experience[it] ?: 0) > Level.of(band.experience[it] ?: 0) }.groupBy { Level.of(later.experience[it] ?: 0) }
    for ((level, posts) in higher) Text(stringResource(R.string.battle_level, level, posts.joinToString(", ") { band.lineup.of(it).name.substringBefore(' ') }), color = Neon.Green)
    if (spoils.gift != null) Text(stringResource(R.string.battle_prize, stringArrayResource(R.array.gift_names)[spoils.gift.ordinal]), color = Neon.Solar)
}

/** They can also be touched where they are. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Whom(all: List<Pair<Int, String>>, onPick: (Int) -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    for ((id, name) in all) SmallButton(name) { onPick(id) }
}

/** What to do while a blow comes. */
@Composable
private fun Touching(aim: Aim, judged: Judged?, nameOf: (Int) -> String) {
    val isOurs = aim.who < Battle.BAND
    Title(stringResource(if (isOurs) R.string.battle_strikes else R.string.battle_threatens, nameOf(aim.who)), if (isOurs) Neon.Turquoise else Neon.Marigold)
    Text(stringResource(if (isOurs) R.string.battle_touch else R.string.battle_touch_parry))
    if (judged != null) Text(stringResource(judged.label), color = judged.color, style = MaterialTheme.typography.titleLarge)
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
private fun Told(played: Played, hasLanded: Boolean, final: String, nameOf: (Int) -> String) {
    val who = nameOf(played.who)
    val act = when (val act = played.act) {
        Act.Strike -> stringResource(R.string.battle_strikes, who)
        Act.Rampage -> stringResource(R.string.battle_rampage, who)
        Act.Prepare -> stringResource(R.string.battle_prepares, who)
        Act.Final -> "$who: $final"
        Act.Cheer -> stringResource(R.string.battle_cheers, who)
        is Act.Spell -> stringResource(R.string.battle_casts, who, stringArrayResource(R.array.magic_names)[act.magic.ordinal])
        is Act.Present -> stringResource(R.string.battle_gives, who, stringArrayResource(R.array.gift_names)[act.gift.ordinal])
    }
    Title(act, if (played.who < Battle.BAND) Neon.Turquoise else Neon.Marigold)
    // There is time to think of something
    if (played.act == Act.Prepare && final.isNotEmpty()) Text(final, color = Neon.Solar, style = MaterialTheme.typography.titleMedium)
    if (!hasLanded) return
    val said = played.effects.mapNotNull { effect ->
        when {
            effect is Effect.Hurt && effect.falls -> stringResource(R.string.battle_falls, nameOf(effect.who))
            effect is Effect.Pleased -> stringResource(if (effect.isFriend) R.string.battle_is_friend else if (effect.isFavorite) R.string.battle_loves else R.string.battle_likes, nameOf(effect.who))
            else -> null
        }
    }
    val counter = played.counter?.let { stringResource(R.string.battle_counters, nameOf(it)) }
    val all = listOfNotNull(counter) + said
    if (all.isNotEmpty()) Text(all.joinToString(" "), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

/** Somebody that fights, with its name and what it has left. @param onPick when it can be chosen */
@Composable
private fun FighterView(one: Fighter, run: BattleRun, state: StoryState, spots: Spots, name: String, onPick: (() -> Unit)?, modifier: Modifier) {
    val battle = run.battle
    val isTurn = (run.played?.who ?: battle.turn?.id) == one.id
    val isGuarded = one.isUp && one.guarded >= battle.round
    val isCalm = one.isUp && one.calmed >= battle.round
    val pride = if (one.isOurs) 0 else battle.rival(one.id).pride
    val said = listOfNotNull(
        name, stringResource(R.string.battle_life_said, one.life, one.stats.life),
        if (one.isOurs) stringResource(R.string.battle_energy_said, one.energy, Battle.ENERGY) else stringResource(R.string.battle_sympathy_said, one.sympathy, pride),
        if (isGuarded) stringResource(R.string.battle_guarded) else null, if (isCalm) stringResource(R.string.battle_calmed) else null,
        if (one.isReady && one.isUp) stringResource(R.string.battle_ready) else null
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
            Floating(run, one.id)
        }
    }
    val known: @Composable (Modifier, Alignment.Horizontal) -> Unit = { where, side ->
        Column(where, horizontalAlignment = side) {
            // The places are small
            SmallerText(1.25f) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isTurn) Mark(Icons.Filled.PlayArrow, Neon.Solar)
                    if (isGuarded) Mark(Icons.Outlined.Shield, Neon.Green)
                    if (one.isReady && one.isUp) Mark(Icons.Filled.Bolt, Neon.Crimson)
                    if (isCalm) Mark(Icons.Outlined.LocalCafe, Neon.Marigold)
                    // The surname doesn't fit
                    Text(if (one.isOurs) name.substringBefore(' ') else name, Modifier.weight(1f, fill = false), if (isTurn) Neon.Solar else Neon.Text, style = MaterialTheme.typography.titleSmall.onStage(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(" ${one.life}", color = if (one.life * 4 <= one.stats.life) Neon.Marigold else Neon.QuietText, style = MaterialTheme.typography.titleSmall.onStage(), maxLines = 1)
                }
            }
            val bar = Modifier.widthIn(max = if (one.isOurs) 96.dp else 150.dp)
            val share = one.life.toFloat() / one.stats.life
            SegmentBar({ share }, bar, blocks = 10, color = if (share > 0.25f) Neon.Green else Neon.Crimson)
            SegmentBar({ if (one.isOurs) one.energy.toFloat() / Battle.ENERGY else one.sympathy.toFloat() / pride }, bar.padding(top = 3.dp), blocks = 10, color = if (one.isOurs) Neon.Turquoise else Neon.Peyote)
        }
    }
    // In a line there is more room beside them than under them
    if (one.isOurs) Row(place, Arrangement.spacedBy(4.dp), Alignment.Bottom) {
        known(Modifier.weight(1.15f).padding(bottom = 6.dp), Alignment.Start)
        figure(Modifier.weight(1f).fillMaxHeight())
    } else Column(place, horizontalAlignment = Alignment.CenterHorizontally) {
        figure(Modifier.weight(1f).fillMaxWidth())
        known(Modifier, Alignment.CenterHorizontally)
    }
}

/** To be read over the picture of the place. */
private fun androidx.compose.ui.text.TextStyle.onStage() = copy(shadow = Shadow(Neon.Obsidian, Offset(0f, 2f), 8f))

@Composable
private fun Mark(icon: ImageVector, color: Color) = Icon(icon, null, Modifier.padding(end = 2.dp).size(16.dp), color)

/** Who waits breathes, who acts runs to the others and comes back, and who is hit shakes and shines. */
@Composable
private fun Figure(one: Fighter, run: BattleRun, state: StoryState, spots: Map<Int, Offset>) {
    val figures = fightFigures()
    val moves = LocalMoves.current
    val played = run.played
    val isActing = played?.who == one.id
    val isTurn = played == null && run.battle.turn?.id == one.id
    val mine = if (run.hasLanded) played?.effects?.filter { it.who == one.id }.orEmpty() else emptyList()
    val isHit = mine.any { it is Effect.Hurt }
    val aura = played?.element()?.takeIf { mine.isNotEmpty() || isActing }
    val isBlow = isActing && (played.act == Act.Strike || played.act == Act.Rampage)
    val isAnswering = run.hasLanded && played?.counter == one.id
    // From 0 to 1 in each turn, and again when it lands
    val time = remember(run.count, run.hasLanded) { Animatable(if (moves && played != null) 0f else 1f) }
    LaunchedEffect(run.count, run.hasLanded) {
        if (!moves || played == null) return@LaunchedEffect
        time.snapTo(0f)
        time.animateTo(1f, tween(if (played.act == Act.Final || played.act == Act.Prepare) (if (run.hasLanded) played.act.landMs else played.act.actMs).toInt() else if (run.hasLanded) 1_000 else 450, easing = LinearEasing))
    }
    // Each one breathes at its own pace
    val waiting = if (moves) rememberInfiniteTransition(label = "waiting").animateFloat(0f, 8f, infiniteRepeatable(tween(4_400 + one.id * 370, easing = LinearEasing)), label = "breath") else null
    val who = if (one.isOurs) state.band.lineup.of(Post.entries[one.id]).who else state.figureOf(Speaker.Other(run.battle.rival(one.id).id)) ?: return
    val isWeak = one.life * 4 <= one.stats.life
    val boss = state.bossOf(run.battle, one.id)
    val drawn = boss?.let { bossFigure(it) }
    val isThreatened = !isActing && !run.hasLanded && played != null && played.who < Battle.BAND && played.act == Act.Strike && played.effects.any { it.who == one.id }
    Canvas(Modifier.fillMaxSize().graphicsLayer {
        alpha = if (one.isDown) 0.75f else 1f
        val now = time.value
        // It stays a moment where it hits
        val way = if (!isActing) 0f else if (run.hasLanded) 1f - ((now - 0.45f) / 0.55f).coerceIn(0f, 1f) else now
        val ahead = if (one.isOurs) 1f else -1f
        val aim = if (isBlow) played.effects.map { it.who }.filter { it != one.id }.distinct().singleOrNull()?.let { spots[it] } else null
        val from = spots[one.id]
        val goes = if (aim != null && from != null) aim - from - Offset(60.dp.toPx() * ahead, 0f) else Offset(ahead * if (isBlow) size.width * 0.6f else 14.dp.toPx(), 0f)
        translationX = (if (moves) way * goes.x else 0f) + if (isTurn) 10.dp.toPx() * ahead else 0f
        translationY = if (moves) way * goes.y else 0f
        // It jumps forward and stays there: it was not the blow yet
        val feint = run.aim?.takeIf { it.who == one.id }?.feintMs
        if (feint != null && moves) translationX += ahead * 44.dp.toPx() * (1f - abs(run.nowMs - feint + Aim.FEINT_SHOWS_MS) / 260f).coerceAtLeast(0f)
        if (isAnswering && moves) translationX += 24.dp.toPx() * sin(now.coerceAtMost(0.5f) * 2f * PI.toFloat())
        if (isHit && moves) translationX += sin(now * 8f * PI.toFloat()) * (1f - now) * 8.dp.toPx()
    }) {
        val now = time.value
        // Its final attack takes its place for a moment
        if (isActing && boss != null && played.act == Act.Final && run.hasLanded && now in 0f..IMPACT) return@Canvas
        // The bosses are taller, and have more dots
        val dot = if (boss != null) bossDot(size) else minOf(size.width / 46f, size.height / 58f).toInt().coerceAtLeast(1)
        val middle = size.width / 2
        val mood = when {
            one.isDown -> Mood.DOWN
            isHit -> Mood.HURT
            isAnswering && now < 0.6f -> Mood.STRIKE
            isActing -> when (played.act) {
                Act.Strike -> if (!run.hasLanded) Mood.RUN else if (now < 0.45f) Mood.STRIKE else Mood.WAIT
                Act.Rampage -> Mood.RAMPAGE
                Act.Prepare -> Mood.PREPARE
                // It looks at what it did when the impact is over
                Act.Final -> if (run.hasLanded && now > IMPACT) Mood.FINISH else Mood.UNLEASH
                is Act.Spell -> Mood.CAST
                Act.Cheer -> Mood.HAPPY
                // Three of them are for the spirits
                is Act.Present -> if (aura != null) Mood.CAST else Mood.GIVE
            }
            one.isFriend || mine.any { it is Effect.Pleased } || run.battle.ending.let { it == (if (one.isOurs) Ending.WON else Ending.LOST) || it == Ending.FRIENDS } -> Mood.HAPPY
            one.isReady -> Mood.PREPARE
            isWeak -> Mood.WEAK
            else -> Mood.WAIT
        }
        // The light goes with the blow
        val filter = when {
            one.isDown -> Fallen
            isHit && now < 0.18f && moves -> Struck
            else -> null
        }
        val beat = if (isActing) now * if (run.hasLanded) 6f else 4f else waiting?.value ?: 0f
        // Who is happy jumps
        val jump = if (mood == Mood.HAPPY && beat.toInt() % 2 != 0) 2 * dot else 0
        fun drawElement(isFront: Boolean) {
            if (aura != null) withTransform({ translate(middle.roundToInt().toFloat(), size.height.roundToInt().toFloat() - dot * 4) }) {
                with(Auras) { drawAura(aura, (dot * 3 / 4).coerceAtLeast(1), run.count * 1_000f + now * 900f, if (run.hasLanded && moves) (1f - now).coerceIn(0f, 1f) * 0.9f else 0.7f, isFront) }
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
        } else with(figures) { drawFigure(who, if (one.isOurs) state.band.lineup.of(Post.entries[one.id]) else null, mood, looksRight = one.isOurs, beat, middle, size.height - jump, dot, filter) }
        drawElement(isFront = true)
    }
}

/** What a boss looks like when it doesn't use its final attacks. */
private fun stateOf(mood: Mood, one: Fighter, battle: Battle, isThreatened: Boolean, isOdd: Boolean): BossState = when (mood) {
    Mood.RUN -> if (isOdd) BossState.FAST else BossState.RUN
    Mood.STRIKE, Mood.RAMPAGE -> BossState.FURY
    Mood.HURT -> BossState.HIT
    Mood.HAPPY -> if (one.isFriend || !isOdd) BossState.EXCITED else BossState.EUPHORIC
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

/** Until what part of its time the impact is seen. */
private const val IMPACT = 0.6f

/** What is seen around those it is for. */
private fun Played.element(): Element? = when (val act = act) {
    is Act.Spell -> when (act.magic) {
        Magic.FIRE -> Element.FIRE
        Magic.WATER -> Element.WATER
        Magic.EARTH -> Element.EARTH
        Magic.AIR -> Element.AIR
        Magic.SACRED -> Element.SACRED
    }
    is Act.Present -> when (act.gift) {
        Gift.CANDLE, Gift.COPAL -> Element.SACRED
        Gift.CORN -> Element.EARTH
        else -> null
    }
    else -> null
}

/** What changed, going up over who it happened to. */
@Composable
private fun BoxScope.Floating(run: BattleRun, id: Int) {
    val played = run.played
    val judged = run.judged?.takeIf { id in it.targets }
    if (judged == null && (played == null || !run.hasLanded)) return
    // A parry already says it
    val how = judged?.takeIf { !run.hasLanded || !(it.isParry && it.timing == Timing.PERFECT && played?.counter != null) }?.let { stringResource(it.label) to it.color }
    val texts = listOfNotNull(how) + if (played == null || !run.hasLanded) emptyList() else played.effects.filter { it.who == id && (it as? Effect.Healed)?.amount != 0 }.map { effect ->
        when (effect) {
            is Effect.Hurt -> "−${effect.amount}" to Color(0xFFFF6B6B)
            is Effect.Healed -> "+${effect.amount}" to Neon.Green
            is Effect.Raised -> "+${effect.amount}" to Neon.Green
            is Effect.Pleased -> "♥ +${effect.amount}" to Color(0xFFFF7DBE)
            is Effect.Guarded -> stringResource(R.string.battle_guarded) to Neon.Green
            is Effect.Calmed -> stringResource(R.string.battle_calmed) to Neon.Marigold
            is Effect.Delayed -> stringResource(R.string.battle_delayed) to Neon.Turquoise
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
