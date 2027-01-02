package com.jehutyx.apps.trvehero.ui.career

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.core.career.Evolution
import com.jehutyx.apps.trvehero.core.career.Lineup
import com.jehutyx.apps.trvehero.core.career.Member
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.career.Tool
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.Label
import com.jehutyx.apps.trvehero.ui.components.LineField
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Segments
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.components.neonOption
import com.jehutyx.apps.trvehero.ui.game.Unknown
import com.jehutyx.apps.trvehero.ui.game.color
import com.jehutyx.apps.trvehero.ui.game.icon
import com.jehutyx.apps.trvehero.ui.game.pixelPlayers
import com.jehutyx.apps.trvehero.ui.game.said
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
internal fun Post.said(): String = stringArrayResource(R.array.post_names)[ordinal]

@Composable
internal fun Evolution.said(): String = stringArrayResource(R.array.evolution_names)[ordinal]

@Composable
internal fun Tool.said(evolution: Evolution): String = stringArrayResource(R.array.tool_names)[ordinal * Evolution.entries.size + evolution.ordinal]

@Composable
private fun whoSaid(who: Int): String = stringArrayResource(R.array.cast_names)[who]

/** The beats of a song that nobody hears, for the ones that play in the menus. A few drawings each second, as in the old games. */
@Composable
private fun menuBeat(): Float {
    var now by remember { mutableLongStateOf(0L) }
    val isStill = !LocalMoves.current
    LaunchedEffect(isStill) {
        val start = withFrameMillis { it }
        while (!isStill) {
            delay(60)
            withFrameMillis { now = it - start }
        }
    }
    return now / 560f
}

/** One of the band, playing. */
@Composable
internal fun PlayerView(member: Member, modifier: Modifier = Modifier, isLeft: Boolean = false, isLeader: Boolean = false, hasElement: Boolean = false) {
    val players = pixelPlayers()
    val beat = menuBeat()
    Canvas(modifier) {
        val half = minOf(size.width / 72f, size.height / 64f).toInt().coerceAtLeast(1)
        // With more of it, what they play would be the sacred one
        with(players) { drawPlayer(member, size.width / 2 + half * if (isLeft) 8 else -8, size.height - half * 5, half, beat, energy = 0.5f, isLeft = isLeft, fury = if (hasElement) 0.49f else 0f, element = member.element, timeMs = beat * 560f, isLeader = isLeader) }
    }
}

/** An instrument alone. */
@Composable
internal fun ToolView(tool: Tool, evolution: Evolution, modifier: Modifier = Modifier) {
    val players = pixelPlayers()
    Canvas(modifier.clipToBounds()) {
        val dot = minOf(size.width / 68f, size.height / 46f).toInt().coerceAtLeast(1)
        with(players) { drawTool(tool, evolution, size.width / 2, size.height, dot) }
    }
}

/** The five of the band together, as on a stage, without the ones that are [absent]. */
@Composable
internal fun BandOnStage(lineup: Lineup, modifier: Modifier = Modifier, absent: Set<Post> = emptySet()) {
    val players = pixelPlayers()
    val beat = menuBeat()
    val said = (Post.entries - absent).map { post -> lineup.of(post).let { stringResource(R.string.lineup_said, post.said(), it.name, whoSaid(it.who), it.tool.said(it.evolution)) } }.joinToString(". ")
    Canvas(modifier.fillMaxWidth().semantics { contentDescription = said }) {
        val half = minOf(size.width / 184f, size.height / 78f).toInt().coerceAtLeast(1)
        // The one of the drums behind, and the singer before all
        for ((post, x, floor) in Places) if (post !in absent) with(players) {
            drawPlayer(lineup.of(post), size.width / 2 + x * half, size.height - (5 + floor) * half, half, beat, energy = 0.5f, isLeft = post == Post.BASSIST, isLeader = post == lineup.leader)
        }
    }
}

/** From the middle and from the floor, in half dots. */
private val Places = listOf(Triple(Post.DRUMMER, 30, 16), Triple(Post.WINDS, -40, 16), Triple(Post.GUITARIST, -74, 2), Triple(Post.BASSIST, 76, 2), Triple(Post.SINGER, -6, 0))

/** The singer, and then the four that play. */
private val Rows = listOf(listOf(Post.SINGER), listOf(Post.GUITARIST, Post.BASSIST), listOf(Post.DRUMMER, Post.WINDS))

/** The five of the band, each one with its name. */
@Composable
internal fun LineupView(lineup: Lineup, modifier: Modifier = Modifier, onPick: (Post) -> Unit) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    for (pair in Rows) Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (post in pair) {
            val member = lineup.of(post)
            val isLeader = post == lineup.leader
            val title = if (isLeader) "${post.said()} · ${stringResource(R.string.lineup_leader)}" else post.said()
            val said = stringResource(R.string.lineup_said, title, member.name, whoSaid(member.who), "${member.tool.said(member.evolution)}, ${member.element.said()}")
            Column(Modifier.weight(1f).fillMaxHeight().neonOption(isOn = false, corner = 14.dp).clickable(role = Role.Button) { onPick(post) }.padding(8.dp).clearAndSetSemantics { contentDescription = said; role = Role.Button; onClick { onPick(post); true } }, horizontalAlignment = Alignment.CenterHorizontally) {
                PlayerView(member, Modifier.fillMaxWidth().height(116.dp), isLeft = post == Post.BASSIST, isLeader)
                Label(title, Modifier.padding(top = 6.dp), if (isLeader) Neon.Solar else Neon.Turquoise)
                Text(member.name, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                SmallText("${whoSaid(member.who)} · ${member.tool.said(member.evolution)} · ${member.element.said()}")
            }
        }
    }
}

/** What somebody of the band is called. Another name by chance with the die, which is what is used too if it is left empty. */
@Composable
internal fun NameField(post: Post, lineup: Lineup, more: @Composable () -> Unit = {}, onChange: (Lineup) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    Label(stringResource(R.string.lineup_name, post.said()))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        LineField(lineup.of(post).name, { onChange(lineup.call(post, it)) }, stringResource(R.string.lineup_name, post.said()), Modifier.weight(1f))
        RoundButton(Icons.Outlined.Casino, stringResource(R.string.lineup_other_name)) { onChange(lineup.rename(post, Random.Default)) }
        more()
    }
}

/** To choose who is in a place of the band, what it plays and its element. */
@Composable
internal fun MemberSheet(post: Post, lineup: Lineup, stars: Int, onChange: (Lineup) -> Unit, onDismiss: () -> Unit) {
    var part by rememberSaveable { mutableStateOf(MemberPart.WHO) }
    val member = lineup.of(post)
    Sheet(post.said(), Neon.Turquoise, onDismiss) {
        Column(Modifier.fillMaxHeight().imePadding().navigationBarsPadding().padding(horizontal = 20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            PlayerView(member, Modifier.fillMaxWidth().height(150.dp), isLeader = post == lineup.leader, hasElement = part == MemberPart.ELEMENT)
            Text("${whoSaid(member.who)} · ${member.tool.said(member.evolution)} · ${member.element.said()}", color = Neon.Solar, textAlign = TextAlign.Center)
            NameField(post, lineup, more = {
                if (post != lineup.leader) RoundButton(Icons.Outlined.Star, stringResource(R.string.lineup_make_leader), color = Neon.Solar) { onChange(lineup.copy(leader = post)) }
            }, onChange)
            if (post == lineup.leader) Hint(stringResource(R.string.lineup_leads))
            Segments(MemberPart.entries, part, { stringResource(it.title) }) { part = it }
            when (part) {
                MemberPart.TOOL -> ToolGrid(post, lineup, stars, Modifier.weight(1f)) { tool, evolution -> onChange(lineup.play(post, tool, evolution, stars)) }
                MemberPart.ELEMENT -> ElementList(member.element, Modifier.weight(1f)) { onChange(lineup.give(post, it)) }
                MemberPart.WHO -> LazyVerticalGrid(GridCells.Adaptive(88.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Cast.order, key = { it }) { who ->
                        val players = pixelPlayers()
                        Tile(isOn = who == member.who, whoSaid(who), onClick = { onChange(lineup.cast(post, who)) }) {
                            val dot = (size.height / 58f).toInt().coerceAtLeast(1)
                            with(players) { drawWho(who, size.width / 2, size.height - dot / 2f, dot) }
                        }
                    }
                }
            }
        }
    }
}

private enum class MemberPart(@StringRes val title: Int) { WHO(R.string.lineup_who), TOOL(R.string.lineup_plays), ELEMENT(R.string.lineup_element) }

/** To choose an element, with all that can be done with each one. */
@Composable
private fun ElementList(chosen: Element, modifier: Modifier, onPick: (Element) -> Unit) {
    val magics = stringArrayResource(R.array.magic_names)
    val hints = stringArrayResource(R.array.magic_hints)
    val fifths = stringArrayResource(R.array.fifth_names)
    val leaves = stringArrayResource(R.array.fifth_hints)
    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Hint(stringResource(R.string.lineup_element_why)) }
        items(Element.entries, key = { it.name }) { element ->
            Column(Modifier.fillMaxWidth().neonOption(element == chosen, 12.dp).selectable(element == chosen, role = Role.RadioButton) { onPick(element) }.padding(12.dp), Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(element.icon, null, Modifier.size(24.dp), element.color)
                    Text(element.said(), color = element.color, style = MaterialTheme.typography.titleMedium)
                }
                for (magic in Magic.of(element)) Told(magics[magic.ordinal], hints[magic.ordinal], Neon.Text)
                Told("${stringResource(R.string.battle_fifth)}: ${fifths[element.ordinal]}", leaves[element.ordinal], Neon.Marigold)
                if (element == Element.EARTH) Told(stringResource(R.string.battle_bones), stringResource(R.string.battle_bones_hint), Neon.Marigold)
                if (element == Element.FIRE) Told(stringResource(R.string.battle_rise), stringResource(R.string.battle_rise_hint), Neon.Marigold)
                if (element == Element.SACRED) Told(stringResource(R.string.battle_summon), stringResource(R.string.battle_summon_hint), Neon.Marigold)
            }
        }
    }
}

@Composable
private fun Told(name: String, what: String, color: Color) = Text(buildAnnotatedString {
    withStyle(SpanStyle(color)) { append(name) }
    append(". $what")
}, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

@Composable
private fun ToolGrid(post: Post, lineup: Lineup, stars: Int, modifier: Modifier, onPick: (Tool, Evolution) -> Unit) {
    val member = lineup.of(post)
    val players = pixelPlayers()
    LazyVerticalGrid(GridCells.Adaptive(104.dp), modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { Hint(stringResource(R.string.lineup_why)) }
        for (tool in Tool.of(post)) {
            val isOpen = tool.isOpen(stars)
            val best = lineup.best(tool)
            val won = lineup.won[tool] ?: 0
            item(key = tool.name, span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 12.dp)) {
                    Label(tool.said(Evolution.COMMON), color = if (isOpen) Neon.Solar else Neon.Text)
                    val next = best.next
                    Hint(
                        if (!isOpen) stringResource(R.string.lineup_locked, tool.from.stars)
                        else if (next == null) stringResource(R.string.lineup_full) else stringResource(R.string.lineup_evolves, won, next.stars)
                    )
                }
            }
            items(Evolution.entries, key = { "${tool.name}-${it.name}" }) { evolution ->
                val isHere = isOpen && evolution <= best
                val name = when {
                    isHere -> tool.said(evolution)
                    isOpen -> "${evolution.said()} · ${stringResource(R.string.lineup_missing, evolution.stars - won)}"
                    else -> evolution.said()
                }
                Tile(isOn = member.tool == tool && member.evolution == evolution, name, isEnabled = isHere, detail = if (isHere && evolution.bonus > 0) stringResource(R.string.lineup_bonus, evolution.bonus) else null, onClick = { onPick(tool, evolution) }) {
                    val dot = minOf(size.width / 68f, size.height / 46f).toInt().coerceAtLeast(1)
                    with(players) { drawTool(tool, evolution, size.width / 2, size.height, dot, if (isHere) null else Unknown) }
                }
            }
        }
    }
}

@Composable
private fun Tile(isOn: Boolean, name: String, isEnabled: Boolean = true, detail: String? = null, height: Dp = 64.dp, onClick: () -> Unit, draw: DrawScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().neonOption(isOn, 12.dp).selectable(isOn, isEnabled, Role.RadioButton, onClick).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally
) {
    Canvas(Modifier.fillMaxWidth().height(height).clipToBounds(), draw)
    SmallText(name, Modifier.padding(top = 4.dp))
    if (detail != null) Label(detail, color = Neon.Green)
}

@Composable
private fun SmallText(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
