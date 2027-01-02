package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Blast
import com.jehutyx.apps.trvehero.core.battle.Effect
import com.jehutyx.apps.trvehero.core.career.Element
import com.jehutyx.apps.trvehero.ui.game.picture
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import kotlin.math.roundToInt

/** Seconds since the battle is seen. */
@Composable
internal fun effectClock(run: BattleRun): State<Float> {
    val clock = remember(run) { mutableFloatStateOf(0f) }
    LaunchedEffect(run) {
        val begun = withFrameNanos { it }
        while (true) withFrameNanos { clock.floatValue = (it - begun) / 1e9f }
    }
    return clock
}

/** What is seen where the magic of each element arrives. */
private val Element.blast: Blast
    get() = when (this) {
        Element.FIRE -> Blast.FIRE
        Element.WATER -> Blast.WATER
        Element.EARTH -> Blast.STONES
        Element.AIR -> Blast.WIND
        Element.SACRED -> Blast.LIGHT
    }

private const val USUAL_S = 0.5f
private const val CRITICAL_S = 0.95f
private const val SPELL_S = 1f
private const val FIFTH_S = 2f

/** Between the blows of a skill with several, and where each one is. */
private const val EACH_S = 0.1f
private val Around = floatArrayOf(-0.9f, 0.6f, 0f, 0.9f, -0.4f, -0.8f, 0.7f, 0.2f)

/** The impact of each blow, a big one for the critical ones, and the one of each element for the magic. */
@Composable
internal fun HitEffects(run: BattleRun, state: StoryState, spots: Spots, modifier: Modifier) {
    val played = run.played ?: return
    val moves = LocalMoves.current
    val isFifth = played.act is Act.Fifth
    if (!run.hasLanded && !isFifth) return
    val usual = picture(R.drawable.impact_usual)
    val critical = picture(R.drawable.impact_critical)
    val clock by effectClock(run)
    val since = remember(run.count, run.hasLanded) { clock }
    var corner by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        val time = clock - since
        val dot = (size.minDimension / 180f).toInt().coerceAtLeast(2)
        // In the middle of the body, and half of how tall it is
        fun bodyOf(id: Int): Pair<Offset, Float>? {
            val feet = (spots[id] ?: return null) - corner
            val room = spots.rooms[id] ?: return null
            val isBoss = state.bossOf(run.battle, id) != null
            val half = if (isBoss) 52f * bossDot(room) else 25f * spots.bandDot(id)
            return feet - Offset(0f, half) to half
        }
        val element = played.element()
        val skill = (played.act as? Act.Performance)?.skill
        val blast = skill?.blast ?: element?.blast
        if (!run.hasLanded) {
            if (!moves || blast == null) return@Canvas
            if (played.act.isRun) return@Canvas
            val (from, half) = bodyOf(played.who) ?: return@Canvas
            if (skill?.isBlow == false) return@Canvas with(Blasts) { drawCharge(blast, from, half * 1.6f, dot, clock, (time / (played.act.actMs / 1000f) * 2f).coerceIn(0f, 1f)) }
            val to = played.effects.filter { if (skill == null) it is Effect.Hurt else it.who >= Battle.BAND }.distinctBy { it.who }.mapNotNull { bodyOf(it.who)?.first }.ifEmpty { return@Canvas }.let { all -> Offset(all.map { it.x }.average().toFloat(), all.map { it.y }.average().toFloat()) }
            val part = time / (played.act.actMs / 1000f)
            with(Blasts) { if (part < 0.5f) drawCharge(blast, from, half * 1.6f, dot, clock, (part * 3f).coerceIn(0f, 1f)) else drawStream(blast, from, to, half * 1.5f, dot, clock, (part - 0.5f) * 2f) }
            return@Canvas
        }
        for ((id, effects) in played.effects.groupBy { it.who }) {
            val (home, half) = bodyOf(id) ?: continue
            // A blow that goes back finds it where it hit
            val at = if (played.counter != null && id == played.who) home + (spots.standOf(played, this)!! - spots.getValue(id)) else home
            val hurts = effects.filterIsInstance<Effect.Hurt>()
            val burn = hurts.find { it.isBurn }
            val isRival = id >= Battle.BAND
            if (burn != null && moves) with(Blasts) { drawBurst(Blast.FIRE, at, half, dot, time, 0.8f, isBig = false) }
            // What a boss does at the end has its own
            val isCounter = id == played.who && played.counter != null
            if (played.act == Act.Strike || played.act == Act.Rampage || played.act == Act.Recruit || isCounter) {
                val blow = hurts.find { !it.isBurn }
                if (blow == null && effects.none { it is Effect.Left }) continue
                // What hit was full of an element, and it bursts too
                val edge = played.edge?.takeIf { isRival }
                if (edge != null && moves) with(Blasts) { drawBurst(edge.blast, at, half * 1.5f, dot, time, SPELL_S) }
                if (blow?.isCritical == true) drawImpact(critical, at, time, CRITICAL_S, moves) else drawImpact(usual, at, time, USUAL_S, moves)
            } else if (skill != null && hurts.any { !it.isBurn }) {
                if (moves) with(Blasts) {
                    played.edge?.takeIf { isRival }?.let { drawBurst(it.blast, at, half * 1.5f, dot, time, SPELL_S) }
                    drawBurst(skill.blast, at, half * 1.35f, dot, time, SPELL_S)
                }
                // One after another, around it
                val blows = hurts.filter { !it.isBurn }
                for ((index, blow) in blows.withIndex()) {
                    val since = time - index * EACH_S
                    if (since < 0f || !moves && index > 0) continue
                    val place = if (blows.size == 1) at else at + Offset(Around[index % Around.size] * half * 0.5f, Around[(index + 3) % Around.size] * half * 0.5f)
                    if (blow.isCritical) drawImpact(critical, place, since, CRITICAL_S, moves) else drawImpact(usual, place, since, USUAL_S, moves)
                }
            } else if (blast != null && moves && played.act !is Act.Summon) with(Blasts) {
                val isHurt = hurts.any { !it.isBurn }
                when {
                    isFifth && isRival -> drawBurst(blast, at, size.minDimension * 0.42f, dot, time, FIFTH_S)
                    isHurt || isRival -> drawBurst(blast, at, half * 1.35f, dot, time, SPELL_S)
                    // For who it helps it is only a light
                    else -> drawBurst(blast, at, half * 1.1f, dot, time, SPELL_S, isBig = false)
                }
            }
        }
    }
}

/** It grows at once, trembles and goes out. Always in whole dots. */
private fun DrawScope.drawImpact(image: ImageBitmap, at: Offset, time: Float, whole: Float, moves: Boolean) {
    if (moves && time > whole) return
    val part = if (moves) time / whole else 0.5f
    val full = (size.minDimension / 270f).roundToInt().coerceAtLeast(2)
    val dot = if (part < 0.1f) (full / 2).coerceAtLeast(1) else if (part < 0.2f) (full * 3 / 4).coerceAtLeast(1) else full
    val shake = if (moves && part < 0.5f) (if ((time * 30).toInt() % 2 == 0) dot else -dot) else 0
    val side = IntSize(image.width * dot, image.height * dot)
    drawImage(
        image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(at.x.roundToInt() - side.width / 2 + shake, at.y.roundToInt() - side.height / 2), side,
        alpha = if (part < 0.6f) 1f else ((1f - part) / 0.4f).coerceIn(0f, 1f), filterQuality = FilterQuality.None
    )
}
