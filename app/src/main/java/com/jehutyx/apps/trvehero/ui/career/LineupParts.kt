package com.jehutyx.apps.trvehero.ui.career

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Star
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Cast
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
import com.jehutyx.apps.trvehero.ui.game.pixelPlayers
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
internal fun PlayerView(member: Member, modifier: Modifier = Modifier, isLeft: Boolean = false, isLeader: Boolean = false) {
    val players = pixelPlayers()
    val beat = menuBeat()
    Canvas(modifier) {
        val half = minOf(size.width / 72f, size.height / 64f).toInt().coerceAtLeast(1)
        with(players) { drawPlayer(member, size.width / 2 + half * if (isLeft) 8 else -8, size.height - half * 5, half, beat, energy = 0.5f, isLeft = isLeft, isLeader = isLeader) }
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

/** The five of the band together, as on a stage. */
@Composable
internal fun BandOnStage(lineup: Lineup, modifier: Modifier = Modifier) {
    val players = pixelPlayers()
    val beat = menuBeat()
    val said = Post.entries.map { post -> lineup.of(post).let { stringResource(R.string.lineup_said, post.said(), it.name, whoSaid(it.who), it.tool.said(it.evolution)) } }.joinToString(". ")
    Canvas(modifier.fillMaxWidth().semantics { contentDescription = said }) {
        val half = minOf(size.width / 184f, size.height / 78f).toInt().coerceAtLeast(1)
        // The one of the drums behind, and the singer before all
        for ((post, x, floor) in Places) with(players) {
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
            val said = stringResource(R.string.lineup_said, title, member.name, whoSaid(member.who), member.tool.said(member.evolution))
            Column(Modifier.weight(1f).fillMaxHeight().neonOption(isOn = false, corner = 14.dp).clickable(role = Role.Button) { onPick(post) }.padding(8.dp).clearAndSetSemantics { contentDescription = said; role = Role.Button; onClick { onPick(post); true } }, horizontalAlignment = Alignment.CenterHorizontally) {
                PlayerView(member, Modifier.fillMaxWidth().height(116.dp), isLeft = post == Post.BASSIST, isLeader)
                Label(title, Modifier.padding(top = 6.dp), if (isLeader) Neon.Solar else Neon.Turquoise)
                Text(member.name, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                SmallText("${whoSaid(member.who)} · ${member.tool.said(member.evolution)}")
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

/** To choose who is in a place of the band, and what it plays. */
@Composable
internal fun MemberSheet(post: Post, lineup: Lineup, stars: Int, onChange: (Lineup) -> Unit, onDismiss: () -> Unit) {
    var isTool by rememberSaveable { mutableStateOf(false) }
    val member = lineup.of(post)
    Sheet(post.said(), Neon.Turquoise, onDismiss) {
        Column(Modifier.fillMaxHeight().imePadding().navigationBarsPadding().padding(horizontal = 20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            PlayerView(member, Modifier.fillMaxWidth().height(150.dp), isLeader = post == lineup.leader)
            Text("${whoSaid(member.who)} · ${member.tool.said(member.evolution)}", color = Neon.Solar, textAlign = TextAlign.Center)
            NameField(post, lineup, more = {
                if (post != lineup.leader) RoundButton(Icons.Outlined.Star, stringResource(R.string.lineup_make_leader), color = Neon.Solar) { onChange(lineup.copy(leader = post)) }
            }, onChange)
            if (post == lineup.leader) Hint(stringResource(R.string.lineup_leads))
            Segments(listOf(false, true), isTool, { stringResource(if (it) R.string.lineup_plays else R.string.lineup_who) }) { isTool = it }
            if (isTool) ToolGrid(post, lineup, stars, Modifier.weight(1f)) { tool, evolution -> onChange(lineup.play(post, tool, evolution, stars)) }
            else LazyVerticalGrid(GridCells.Adaptive(88.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
