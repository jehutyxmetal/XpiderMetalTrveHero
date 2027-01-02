package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.game.color
import com.jehutyx.apps.trvehero.ui.game.icon
import com.jehutyx.apps.trvehero.ui.game.said
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** Who some bosses are and what they can do. @param onFight null when they are only read about */
@Composable
internal fun BossCards(bosses: List<Pair<Boss, Rival>>, onFight: (() -> Unit)?) = BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
    val isWide = maxWidth > maxHeight
    Column(Modifier.widthIn(max = if (isWide) 960.dp else 640.dp).fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
            for ((boss, rival) in bosses) if (isWide) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                WhoItIs(boss, rival, Modifier.weight(1f))
                Attacks(boss, Modifier.weight(1f))
            } else {
                WhoItIs(boss, rival, Modifier)
                Attacks(boss, Modifier)
            }
        }
        if (onFight != null) {
            Choice(stringResource(R.string.boss_fight), isMain = true, icon = Icons.Outlined.SportsMma, onClick = onFight)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** In seconds, since it is seen. Still for who doesn't want things to move. */
@Composable
private fun clock(): () -> Float {
    if (!LocalMoves.current) return { -1f }
    var now by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val begun = withFrameNanos { it }
        while (true) withFrameNanos { now = (it - begun) / 1e9f }
    }
    return { now }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhoItIs(boss: Boss, rival: Rival, modifier: Modifier) = Column(modifier.neonCard(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
    Text(stringArrayResource(R.array.boss_names)[boss.ordinal], Modifier.semantics { heading() }, Neon.Crimson, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Text(stringArrayResource(R.array.boss_titles)[boss.ordinal], color = Neon.Solar, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    val figure = bossFigure(boss)
    val time = clock()
    val states = stringArrayResource(R.array.boss_states)
    Canvas(Modifier.fillMaxWidth().height(244.dp).clipToBounds().clearAndSetSemantics {}) {
        val now = time()
        val state = BossState.entries[if (now < 0f) 0 else (now / STATE_SECONDS).toInt() % BossState.entries.size]
        val dot = minOf(size.width / 112f, size.height / 138f).toInt().coerceAtLeast(1)
        drawOval(Color.Black, Offset(size.width / 2 - 34f * dot, size.height - 8f * dot), Size(68f * dot, 8f * dot), 0.4f)
        with(figure) { drawState(state, size.width / 2, size.height - 3 * dot, dot, dip = if (now > 0f && (now * 3f).toInt() % 2 == 0) 1 else 0) }
    }
    // Only its name follows the drawing, and nothing of it is read aloud
    StateName(states, time)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
        Text(stringResource(R.string.strength_life, rival.stats.life), color = Neon.Green, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.strength_attack, rival.stats.attack), color = Neon.Marigold, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.boss_speed, rival.stats.speed), color = Neon.Turquoise, style = MaterialTheme.typography.labelLarge)
    }
    Text(stringArrayResource(R.array.boss_about)[boss.ordinal], Modifier.fillMaxWidth(), Neon.Text)
    Hint(stringResource(R.string.boss_weapon, stringArrayResource(R.array.boss_weapons)[boss.ordinal]), Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth().neonPanel().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(boss.weakness.icon, null, Modifier.size(28.dp), boss.weakness.color)
        Column {
            Text(stringResource(R.string.boss_weakness, boss.weakness.said()), color = boss.weakness.color, style = MaterialTheme.typography.titleMedium)
            Hint(stringArrayResource(R.array.boss_weaknesses)[boss.ordinal])
        }
    }
}

@Composable
private fun StateName(states: Array<String>, time: () -> Float) {
    val which by remember(states) { derivedStateOf { (time().coerceAtLeast(0f) / STATE_SECONDS).toInt() % states.size } }
    Text(states[which], Modifier.clearAndSetSemantics {}, Neon.Turquoise, style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun Attacks(boss: Boss, modifier: Modifier) = Column(modifier.neonCard(), Arrangement.spacedBy(10.dp)) {
    Text(stringResource(R.string.boss_attacks), Modifier.semantics { heading() }, Neon.Solar, style = MaterialTheme.typography.titleLarge)
    val names = stringArrayResource(R.array.boss_attack_names)
    val hints = stringArrayResource(R.array.boss_attack_hints)
    val figure = bossFigure(boss)
    val time = clock()
    for (attack in 0 until Boss.ATTACKS) Column(Modifier.neonPanel().semantics(mergeDescendants = true) {}) {
        val at = boss.ordinal * Boss.ATTACKS + attack
        Text(names[at], color = Neon.Text, style = MaterialTheme.typography.titleMedium)
        Hint(hints[at])
        Canvas(Modifier.fillMaxWidth().height(150.dp).padding(top = 6.dp).clipToBounds()) {
            // They don't go all at once
            val now = time().let { if (it < 0f) -1f else (it + attack * 0.9f) % MOMENTS.last() }
            val moment = if (now < 0f) Moment.UNLEASH else Moment.entries[MOMENTS.indexOfFirst { now < it }]
            val begun = if (moment == Moment.PREPARE) 0f else MOMENTS[moment.ordinal - 1]
            val dot = minOf(size.width / 162f, size.height / 118f).toInt().coerceAtLeast(1)
            val middle = Offset(size.width / 2, size.height / 2)
            val small = dot
            with(Blasts) {
                if (now >= 0f && moment == Moment.PREPARE) drawCharge(boss.blasts[attack], middle + Offset(20f * dot, 0f), 46f * dot, small, now, 0.8f)
                with(figure) { drawMoment(attack, moment, middle.x, size.height, dot) }
                if (now >= 0f && moment == Moment.UNLEASH) drawStream(boss.blasts[attack], middle + Offset(20f * dot, 0f), Offset(0f, middle.y), 40f * dot, small, now, (now - begun) / 0.5f)
                if (now >= 0f && moment == Moment.IMPACT) drawBurst(boss.blasts[attack], middle, 58f * dot, small, now - begun, MOMENTS[2] - begun)
            }
        }
    }
}

private const val STATE_SECONDS = 1.1f

/** When each moment of an attack ends, in seconds. */
private val MOMENTS = floatArrayOf(1f, 1.9f, 3.3f, 4.3f)
