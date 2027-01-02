package com.jehutyx.apps.trvehero.ui.story

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.ui.game.PixelSheet
import com.jehutyx.apps.trvehero.ui.game.picture

/** The states of a boss, in the order of its sheet. */
internal enum class BossState { QUIET, WALK, RUN, FURY, TIRED, FAST, DRUNK, ASLEEP, FEAR, CONFUSED, SAD, EXCITED, EUPHORIC, HIT }

/** The four moments of a final attack. */
internal enum class Moment { PREPARE, UNLEASH, IMPACT, FINISH }

/** One boss, with all that its sheet has. It looks to the left, where the band is, and what is written can be read. */
internal class BossFigure(private val states: PixelSheet, private val attacks: PixelSheet) {
    fun DrawScope.drawState(state: BossState, x: Float, floor: Float, dot: Int, filter: ColorFilter? = null, dip: Int = 0) =
        with(states) { draw(state.ordinal / IN_ROW, state.ordinal % IN_ROW, x, floor, dot, filter = filter, dip = dip) }

    fun DrawScope.drawMoment(attack: Int, moment: Moment, x: Float, floor: Float, dot: Int, filter: ColorFilter? = null) =
        with(attacks) { draw(attack, moment.ordinal, x, floor, dot, filter = filter) }

    private val heights = HashMap<BossState, Int>()

    /** How tall it is in a state, in dots. */
    fun heightOf(state: BossState): Int = heights.getOrPut(state) { states.heightOf(state.ordinal / IN_ROW, state.ordinal % IN_ROW) }

    companion object {
        private const val IN_ROW = 7
        val STATE = IntSize(112, 144)
        val ATTACK = IntSize(162, 118)
    }
}

/** Each one is in its own picture, for only those that are seen to take memory. */
@Composable
internal fun bossFigure(boss: Boss): BossFigure {
    val image = picture(boss.picture)
    return remember(image) { BossFigure(PixelSheet(image, BossFigure.STATE, legs = 26), PixelSheet(image, BossFigure.ATTACK, top = BossFigure.STATE.height * 2)) }
}

private val Boss.picture: Int
    @DrawableRes get() = when (this) {
        Boss.CHILAQUIL -> R.drawable.boss_chilaquil
        Boss.MOTOSIMIO -> R.drawable.boss_motosimio
        Boss.BRYAN -> R.drawable.boss_bryan
        Boss.NOTAS -> R.drawable.boss_notas
        Boss.KEKAS -> R.drawable.boss_kekas
        Boss.VIENE_VIENE -> R.drawable.boss_vieneviene
        Boss.ANASOFI -> R.drawable.boss_anasofi
        Boss.UBER -> R.drawable.boss_uber
        Boss.COBRON -> R.drawable.boss_cobron
        Boss.MADRE -> R.drawable.boss_madre
        Boss.ROMINA -> R.drawable.boss_romina
        Boss.IKER -> R.drawable.boss_iker
        Boss.IZQUIERDA -> R.drawable.boss_izquierda
        Boss.MORENO -> R.drawable.boss_moreno
    }
