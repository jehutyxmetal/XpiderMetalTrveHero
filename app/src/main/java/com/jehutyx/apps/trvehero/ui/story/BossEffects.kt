package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.story.Speaker
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves

/** Where the feet of each one are, and [rooms], how big its place is. */
internal class Spots(private val feet: MutableMap<Int, Offset> = HashMap()) : MutableMap<Int, Offset> by feet {
    val rooms = HashMap<Int, Size>()
}

/** How big the dots of a boss are in its place. Its cell is wider than it, and can go out. */
internal fun bossDot(room: Size): Int = minOf(room.width / 88f, room.height / 128f).toInt().coerceAtLeast(1)

/** The boss that is a rival, or null if it is somebody else. */
internal fun StoryState.bossOf(battle: Battle, id: Int): Boss? = if (id < Battle.BAND) null else Boss.of(figureOf(Speaker.Other(battle.rival(id).id)))

/** What flies around the bosses while they get ready, when they attack and where they hit. */
@Composable
internal fun BossEffects(run: BattleRun, state: StoryState, spots: Spots, modifier: Modifier) {
    if (!LocalMoves.current) return
    val battle = run.battle
    val played = run.played
    val acting = played?.let { state.bossOf(battle, it.who) }
    val ready = battle.others.filter { it.isReady && it.isUp && it.id != played?.who }.mapNotNull { one -> state.bossOf(battle, one.id)?.let { one.id to it } }
    if (acting == null && ready.isEmpty()) return
    var clock by remember(run) { mutableFloatStateOf(0f) }
    LaunchedEffect(run) {
        val begun = withFrameNanos { it }
        while (true) withFrameNanos { clock = (it - begun) / 1e9f }
    }
    // Each turn begins twice: when it is seen who acts, and when it lands
    val since = remember(run.count, run.hasLanded) { clock }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val dot = (size.minDimension / 180f).toInt().coerceAtLeast(2)
        fun middleOf(id: Int): Pair<Offset, Float>? {
            val feet = spots[id] ?: return null
            val body = bossDot(spots.rooms[id] ?: return null)
            return feet - corner - Offset(0f, 54f * body) to 52f * body
        }
        with(Blasts) {
            for ((id, boss) in ready) middleOf(id)?.let { (at, reach) -> drawCharge(boss.blasts[battle.powerOf(id)], at, reach, dot, clock, 0.6f) }
            if (played == null || acting == null) return@Canvas
            val time = clock - since
            val blast = acting.blasts[played.power]
            val (from, body) = middleOf(played.who) ?: return@Canvas
            val band = spots.filterKeys { it < Battle.BAND }.values.map { it - corner }
            if (band.isEmpty()) return@Canvas
            val middle = Offset(band.map { it.x }.average().toFloat(), (band.minOf { it.y } + band.maxOf { it.y }) / 2f - 24f * dot)
            val reach = minOf(size.width * 0.36f, size.height * 0.34f)
            when (played.act) {
                Act.Prepare -> drawCharge(blast, from, body, dot, clock, (time / 0.5f).coerceIn(0f, 1f))
                Act.Final -> if (!run.hasLanded) drawStream(blast, from, middle, body, dot, clock, time / (Act.Final.actMs / 1000f)) else drawBurst(blast, middle, reach, dot, time, 2.1f)
                Act.Strike, Act.Rampage -> if (run.hasLanded) for (hurt in played.effects) if (hurt is Effect.Hurt && hurt.who < Battle.BAND) spots[hurt.who]?.let {
                    drawBurst(acting.blasts.first(), it - corner - Offset(0f, 18f * dot), 24f * dot, dot, time, 0.8f, isBig = false)
                }
                else -> Unit
            }
        }
    }
}
