package com.jehutyx.apps.trvehero.ui.story

import kotlin.math.roundToInt
import com.jehutyx.apps.trvehero.core.career.Cast
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.story.Speaker
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves

/** Where the feet of each one are, [rooms], how big its place is, and [card], where it is told what happens. */
internal class Spots(private val feet: MutableMap<Int, Offset> = HashMap()) : MutableMap<Int, Offset> by feet {
    val rooms = HashMap<Int, Size>()
    var card: Rect? by mutableStateOf(null)

    /** How big the dots of somebody are. All are as tall as the band, and only the bosses are bigger: those of the towns have fewer dots, and each one is bigger. */
    fun dotOf(id: Int, who: Int): Int {
        val dot = bandDot(id)
        return if (who < Cast.HERO || who in Cast.FOLK until Cast.BOSSES) (dot * BAND_TALL / TOWN_TALL).roundToInt() else dot
    }

    /** The same with the dots of the band, which the place of a rival doesn't change. */
    fun bandDot(id: Int): Int = rooms[if (id < Battle.BAND) id else 0]?.let(::personDot) ?: 1

    private companion object {
        /** In dots, standing. */
        const val BAND_TALL = 54f
        const val TOWN_TALL = 40f
    }
}

/** What fills the screen goes behind what is told, for it to be read. */
@Composable
internal fun Modifier.behindCard(spots: Spots): Modifier {
    var corner by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { corner = it.positionInRoot() }.drawWithContent {
        val card = spots.card ?: return@drawWithContent drawContent()
        clipPath(Path().apply { addRoundRect(RoundRect(card.translate(-corner), CornerRadius(16.dp.toPx()))) }, ClipOp.Difference) { this@drawWithContent.drawContent() }
    }
}

/** How big the dots of a boss are in its place. Its cell is wider than it, and can go out. */
internal fun bossDot(room: Size): Int = minOf(room.width / 88f, room.height / 128f).toInt().coerceAtLeast(1)

/** The same for all the others. What they play can go out a little. */
internal fun personDot(room: Size): Int = minOf(room.width / 40f, room.height / 55f).toInt().coerceAtLeast(1)

/** The boss that is a rival, or null if it is somebody else. */
internal fun StoryState.bossOf(battle: Battle, id: Int): Boss? = if (id < Battle.BAND) null else Boss.of(rivalFigure(battle, id))

/** Who is drawn for a rival: one of the story, or who only came to look. */
internal fun StoryState.rivalFigure(battle: Battle, id: Int): Int? = battle.rival(id).let { it.meddler?.figure ?: it.foe?.figure ?: figureOf(Speaker.Other(it.id)) }

/** What flies around the bosses while they get ready, when they attack and where they hit. */
@Composable
internal fun BossEffects(run: BattleRun, state: StoryState, spots: Spots, modifier: Modifier) {
    if (!LocalMoves.current) return
    val battle = run.battle
    val played = run.played
    val acting = played?.let { state.bossOf(battle, it.who) }
    val ready = battle.others.filter { (it.isReady || it.isFull) && it.isUp && it.id != played?.who }.mapNotNull { one -> state.bossOf(battle, one.id)?.let { one.id to it } }
    if (acting == null && ready.isEmpty()) return
    val clock by effectClock(run)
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
            for ((id, boss) in ready) middleOf(id)?.let { (at, reach) ->
                // Full, it changes from one to another
                drawCharge(boss.blasts[if (battle[id].isFull) (clock / 0.8f).toInt() % boss.blasts.size else battle.powerOf(id)], at, reach, dot, clock, 0.6f)
            }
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
                else -> Unit
            }
        }
    }
}
