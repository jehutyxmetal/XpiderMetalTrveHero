package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntSize
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.career.Cast
import com.jehutyx.apps.trvehero.core.career.Member
import com.jehutyx.apps.trvehero.core.game.CrowdPose
import com.jehutyx.apps.trvehero.ui.game.Edge
import com.jehutyx.apps.trvehero.ui.game.PixelCrowd
import com.jehutyx.apps.trvehero.ui.game.PixelPlayers
import com.jehutyx.apps.trvehero.ui.game.PixelSheet
import com.jehutyx.apps.trvehero.ui.game.column
import com.jehutyx.apps.trvehero.ui.game.picture
import com.jehutyx.apps.trvehero.ui.game.pixelCrowd
import com.jehutyx.apps.trvehero.ui.game.pixelPlayers
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import com.jehutyx.apps.trvehero.core.career.BandColor

/** What somebody does in a battle. */
internal enum class Mood { WAIT, WEAK, RUN, STRIKE, RAMPAGE, CAST, HURT, HAPPY, DOWN, FURY, PREPARE, UNLEASH, FINISH, SCARED }

/** The poses of the template for the battles, in the order of its columns. */
private enum class FightPose { DOWN, HURT, KNEEL, PRAY, SURPRISED, SCARED, FURY, STAND }

/** The states of those of the towns, in the order of their template. */
private enum class FolkPose { QUIET, WALK, RUN, FURY, TIRED, FAST, DRUNK, ASLEEP, FEAR, CONFUSED, SAD, EXCITED, EUPHORIC }

/** Everybody in a battle, with the poses that the template of the author has for each one. */
internal class FightFigures(private val fights: PixelSheet, private val folk: PixelSheet, private val heroes: PixelSheet, private val crowd: PixelCrowd, private val players: PixelPlayers, private val shirts: PixelSheet) {
    /** Somebody of the towns with the shirt of the band, which was drawn over some of the poses. */
    fun DrawScope.drawFan(who: Int, shirt: BandColor, mood: Mood, looksRight: Boolean, beat: Float, x: Float, floor: Float, dot: Int) {
        val pose = if (mood == Mood.RUN) FolkPose.FAST else if (mood == Mood.STRIKE) FolkPose.FURY else FolkPose.QUIET
        val dip = if (mood == Mood.WAIT && beat.toInt() % 2 != 0) 1 else 0
        with(folk) { draw(who - Cast.FOLK, pose.ordinal, x, floor, dot, isMirrored = !looksRight, dip = dip) }
        with(shirts) { draw(who - Cast.FOLK, pose.ordinal, x, floor, dot, isMirrored = !looksRight, filter = shirt.cloth, dip = dip) }
    }

    /**
     * @param member who it is in the band, to play what it plays. Null for a rival
     * @param looksRight to where the others are
     * @param blow how far its blow is, with what it plays. Only for who is in the band
     * @param edge what it plays is full of. It is seen with it in its hands, also who would leave it aside
     * @param beat counts slowly while they wait, for each one to breathe
     */
    fun DrawScope.drawFigure(who: Int, member: Member?, mood: Mood, looksRight: Boolean, beat: Float, x: Float, floor: Float, dot: Int, filter: ColorFilter?, blow: Float? = null, edge: Edge? = null) {
        if (blow != null && member != null) return with(players) { drawBlow(member, x, floor - dot * 3, dot, blow, isLeft = !looksRight, filter = filter, edge = edge) }
        if (edge != null && member != null && mood in Playing) return with(players) {
            drawPlayer(member, x, floor - dot * 3, dot, beat, energy = if (mood == Mood.FURY) 1f else 0.3f, isLeft = !looksRight, filter = filter, edge = edge)
        }
        val isOdd = beat.toInt() % 2 != 0
        val dip = if (isOdd && (mood == Mood.WAIT || mood == Mood.WEAK)) 1 else 0
        fun fight(pose: FightPose, isToRight: Boolean) = with(fights) { draw(who, pose.ordinal, x, floor, dot, isMirrored = isToRight != looksRight, filter = filter, dip = dip) }
        when {
            who >= Cast.FOLK -> {
                val pose = when (mood) {
                    Mood.WAIT, Mood.FINISH -> FolkPose.QUIET
                    Mood.WEAK -> FolkPose.TIRED
                    Mood.RUN -> FolkPose.FAST
                    Mood.STRIKE, Mood.RAMPAGE, Mood.PREPARE, Mood.UNLEASH, Mood.FURY -> FolkPose.FURY
                    Mood.CAST -> FolkPose.EUPHORIC
                    Mood.HURT, Mood.SCARED -> FolkPose.FEAR
                    Mood.HAPPY -> FolkPose.EXCITED
                    Mood.DOWN -> FolkPose.ASLEEP
                }
                with(folk) { draw(who - Cast.FOLK, pose.ordinal, x, floor, dot, isMirrored = !looksRight, filter = filter, dip = dip) }
            }
            who < Cast.PEOPLE -> {
                fun person(pose: CrowdPose, isToRight: Boolean) = with(crowd.people) { draw(who, pose.column, x, floor, dot, isMirrored = isToRight != looksRight, filter = filter, dip = dip) }
                when (mood) {
                    Mood.WAIT, Mood.FINISH -> person(CrowdPose.WALK, false)
                    Mood.RUN -> person(if (isOdd) CrowdPose.RUN else CrowdPose.WALK, false)
                    Mood.STRIKE -> person(CrowdPose.STICK, true)
                    Mood.HAPPY -> person(CrowdPose.ARMS_UP, false)
                    Mood.WEAK -> fight(FightPose.KNEEL, false)
                    Mood.RAMPAGE, Mood.PREPARE, Mood.UNLEASH, Mood.FURY -> fight(FightPose.FURY, true)
                    Mood.CAST -> fight(FightPose.PRAY, false)
                    Mood.HURT -> fight(FightPose.HURT, false)
                    Mood.SCARED -> fight(FightPose.SCARED, false)
                    Mood.DOWN -> fight(FightPose.DOWN, false)
                }
            }
            who < Cast.HERO -> {
                val isTurtle = who == Cast.HERO - 1
                when (mood) {
                    Mood.WAIT, Mood.RUN, Mood.HAPPY, Mood.FINISH -> animal(who, if (mood == Mood.RUN && isOdd) 1 else 0, x, floor, dot, looksRight, filter, dip)
                    // The template has no other pose for it
                    Mood.DOWN -> if (isTurtle) withTransform({ scale(1f, -1f, Offset(x, floor - 12f * dot)) }) { animal(who, 0, x, floor, dot, looksRight, filter, 0) } else fight(FightPose.DOWN, false)
                    else -> if (isTurtle) animal(who, 2, x, floor, dot, looksRight, filter, dip) else when (mood) {
                        Mood.WEAK -> fight(FightPose.KNEEL, false)
                        Mood.CAST -> fight(FightPose.PRAY, false)
                        Mood.HURT -> fight(FightPose.HURT, false)
                        else -> fight(FightPose.FURY, true)
                    }
                }
            }
            who < Cast.GUITARIST -> when (mood) {
                Mood.WAIT, Mood.RUN, Mood.HAPPY, Mood.FINISH -> fight(FightPose.STAND, who != Cast.AXOLOTL)
                Mood.WEAK -> fight(FightPose.KNEEL, true)
                Mood.STRIKE, Mood.RAMPAGE, Mood.PREPARE, Mood.UNLEASH, Mood.FURY -> fight(FightPose.FURY, true)
                Mood.CAST -> fight(FightPose.PRAY, true)
                Mood.HURT -> fight(FightPose.HURT, true)
                Mood.SCARED -> fight(FightPose.SCARED, true)
                Mood.DOWN -> fight(FightPose.DOWN, true)
            }
            // The musicians of the game are not in the template: they play, lift their arms and fall
            else -> {
                fun hero(column: Int) = with(heroes) { draw(who - Cast.HERO, column, x, floor, dot, isMirrored = !looksRight, filter = filter) }
                when (mood) {
                    Mood.CAST, Mood.HAPPY -> hero(2)
                    Mood.DOWN -> withTransform({ rotate(if (looksRight) -90f else 90f, Offset(x, floor - 14f * dot)) }) { with(players) { drawWho(who, x, floor, dot, filter) } }
                    Mood.HURT -> hero(1)
                    else -> if (member != null) with(players) {
                        drawPlayer(member, x, floor - dot * 3, dot, beat, energy = if (mood == Mood.FURY) 1f else if (mood == Mood.STRIKE) 0.6f else 0.3f, isLeft = !looksRight, filter = filter)
                    } else hero(if (mood == Mood.STRIKE || mood == Mood.RAMPAGE) 3 + beat.toInt() % 2 else beat.toInt() % 2)
                }
            }
        }
    }

    private companion object {
        private val Cloths = BandColor.entries.associateWith { color ->
            ColorFilter.tint(Color(when (color) {
                BandColor.RED -> 0xFFE01B26
                BandColor.WHITE -> 0xFFF4F4F4
                BandColor.YELLOW -> 0xFFFFC414
                BandColor.GREEN -> 0xFF22A850
                BandColor.BLUE -> 0xFF2F6BEA
            }), BlendMode.Modulate)
        }
        val BandColor.cloth: ColorFilter get() = Cloths.getValue(this)

        /** When who has something full of an element holds it. */
        val Playing = setOf(Mood.WAIT, Mood.WEAK, Mood.RUN, Mood.FURY)
    }

    private fun DrawScope.animal(who: Int, column: Int, x: Float, floor: Float, dot: Int, looksRight: Boolean, filter: ColorFilter?, dip: Int) =
        with(crowd.animals) { draw(who - Cast.PEOPLE, column, x, floor, dot, isMirrored = looksRight, filter = filter, dip = dip) }
}

@Composable
internal fun fightFigures(): FightFigures {
    val fights = picture(R.drawable.pixel_fight)
    val folk = picture(R.drawable.pixel_folk)
    val heroes = picture(R.drawable.pixel_heroes)
    val shirts = picture(R.drawable.pixel_shirts)
    val crowd = pixelCrowd()
    val players = pixelPlayers()
    return remember(fights, folk, heroes, crowd, players, shirts) { FightFigures(PixelSheet(fights, IntSize(72, 60)), PixelSheet(folk, IntSize(72, 60)), PixelSheet(heroes, IntSize(80, 56)), crowd, players, PixelSheet(shirts, IntSize(72, 60))) }
}
