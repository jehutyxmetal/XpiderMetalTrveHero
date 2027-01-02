package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.game.BattleSounds
import com.jehutyx.apps.trvehero.ui.game.pixelPlayers
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** An old man of the town: a hat of palm, a white mustache and a red scarf. His arms are apart, for they work. */
private val Healer = listOf(
    "......KKKKKK......",
    ".....KhhhhhhK.....",
    ".....KhhhhhhK.....",
    ".KKKKKRRRRRRKKKKK.",
    "KhhhhhhhhhhhhhhhhK",
    ".KKdddddddddddKKK.",
    "....KSSSSSSSSK....",
    "....KWWSSSSWWK....",
    "....KSKSSSSKSK....",
    "....KSSSNNSSSK....",
    "....KWWWWWWWWK....",
    "....KWWKKKKWWK....",
    ".....KSWWWWSK.....",
    "....KKRRRRRRKK....",
    "...KCCCRRRRCCCK...",
    "..KCCCCCRRCCCCCK..",
    "..KCCCCCRCCCCCCK..",
    "..KCCCCCCCCCCCCK..",
    "..KgCCCCCCCCCCgK..",
    "...KBBBBBBBBBBK...",
    "...KPPPPPPPPPPK...",
    "...KPPPPKKPPPPK...",
    "...KPPPKKKKPPPK...",
    "...KOOOK..KOOOK...",
    "...KKKKK..KKKKK..."
)
private val Ink = Color(0xFF0D0A12)
private val Skin = Color(0xFFB9744A)
private val Shirt = Color(0xFFF3ECDC)
private val Cloth = mapOf(
    'K' to Ink, 'h' to Color(0xFFE9C46A), 'd' to Color(0xFFA97B30), 'R' to Color(0xFFD62839), 'S' to Skin, 'N' to Color(0xFF8F5433), 'W' to Color.White,
    'C' to Shirt, 'g' to Color(0xFFC9BFA8), 'B' to Color(0xFF7A3E12), 'P' to Color(0xFFD9CFBB), 'O' to Color(0xFF6B3F1D)
)

/** One bone of a back, as it is seen from behind. */
private val Bone = listOf(
    "....bwwb....",
    "bb..bwwb..bb",
    "bwwwwwwwwwwb",
    ".bbwwwwwwbb.",
    "...bwwwwb...",
    "....bbbb...."
)
private val Ray = Color(0xFF7FE8FF)

/** In seconds, when he pushes. The last one is when the bone goes back. */
private val Pushes = listOf(0.45f, 0.85f, 1.25f, BattleSounds.BONE_AT - 0.1f)

/** In dots: how big all that is seen is, and how wide the picture of the bones is. */
private const val WIDE = 54
private const val TALL = 47
private const val PLATE = 32

/** A bonesetter puts a bone of somebody in its place, and beside them is what happens inside. */
@Composable
internal fun Bonesetter(run: BattleRun, state: StoryState, spots: Spots, modifier: Modifier) {
    val played = run.played ?: return
    val act = played.act as? Act.Bones ?: return
    val who = state.band.lineup.of(Post.entries[act.patient]).who
    val players = pixelPlayers()
    val moves = LocalMoves.current
    val clock by effectClock(run)
    val since = remember(run.count, run.hasLanded) { clock }
    val crack = stringResource(R.string.battle_crack)
    val writer = rememberTextMeasurer()
    val style = MaterialTheme.typography.headlineLarge
    var corner by remember { mutableStateOf(Offset.Zero) }
    val hasLanded = run.hasLanded
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        // Without moves it is already done
        val time = if (hasLanded) BattleSounds.BONE_AT + 1f + clock - since else if (moves) clock - since else BattleSounds.BONE_AT + 0.5f
        val isSet = time >= BattleSounds.BONE_AT
        val after = time - BattleSounds.BONE_AT
        val goes = act.landMs / 1000f
        val light = if (!moves) 1f else if (hasLanded) ((goes - clock + since) / 0.4f).coerceIn(0f, 1f) else (time / 0.25f).coerceIn(0f, 1f)
        val tall = ((spots.card?.top ?: size.height) - corner.y).coerceIn(size.height * 0.4f, size.height)
        // One over the other, or side by side
        val isBeside = size.width > tall * 1.2f
        val whole = if (isBeside) Size(WIDE + PLATE + 6f, TALL + 6f) else Size(WIDE + 4f, TALL + PLATE + 10f)
        // Even, for who is hurt is drawn in halves of them
        val half = (minOf(size.width * 0.92f / whole.width, tall * 0.92f / whole.height) / 2).toInt().coerceAtLeast(1)
        val dot = half * 2f
        drawRect(Ink, Offset(-size.width, -size.height), size * 3f, 0.82f * light)
        if (light < 0.5f) return@Canvas
        val left = ((size.width - whole.width * dot) / 2).roundToInt().toFloat()
        val top = ((tall - whole.height * dot) / 2).roundToInt().toFloat()
        val middle = left + (if (isBeside) WIDE / 2f else whole.width / 2) * dot
        val floor = top + (if (isBeside) TALL + 3f else PLATE + TALL + 7f) * dot
        // From 0 to 1 each time that he leans on it
        val push = if (!moves) 1f else Pushes.maxOf { at -> (1f - abs(time - at - 0.1f) / 0.16f).coerceIn(0f, 1f) }
        val shake = if (moves && after in 0f..0.35f) (if ((time * 40).toInt() % 2 == 0) dot else -dot) else 0f
        withTransform({ translate(shake, 0f) }) {
            Offset(middle, floor - 14 * dot).let { at -> drawCircle(Brush.radialGradient(listOf(Neon.Marigold.copy(alpha = 0.5f), Color.Transparent), at, 34 * dot), 34 * dot, at) }
            drawMat(middle, floor, dot)
            drawHealer(middle, floor - 17 * dot + (push * 2).roundToInt() * dot, dot)
            // It lies on its face, and jumps when it cracks. Then it feels so well that it lifts its arms
            val jump = if (moves && after in 0f..0.3f) (sin(after / 0.3f * PI.toFloat()) * 4).roundToInt() * dot else 0f
            val back = floor - 15 * dot + (push * 1.4f).roundToInt() * dot - jump
            withTransform({ rotate(-90f, Offset(middle, floor - 3 * dot)) }) { with(players) { drawWho(who, middle + 6 * dot + jump, floor - 3 * dot + 24 * half, half, isHappy = isSet) } }
            drawArms(middle, floor - 25 * dot + (push * 2).roundToInt() * dot, back + dot, dot)
            if (moves && push > 0.3f && !isSet) for (side in intArrayOf(-1, 1)) for (line in 0 until 3) drawRect(Color.White, Offset(middle + side * (13 + line * 2) * dot, back - (6 - line * 3) * dot), Size(3 * dot, dot), push)
        }
        val plate = if (isBeside) Offset(left + (WIDE + 6) * dot, top + 4 * dot) else Offset(((size.width - PLATE * dot) / 2).roundToInt().toFloat(), top)
        drawPlate(plate, dot, if (isSet) 0f else 1f - push * 0.35f, clock, after.takeIf { moves && isSet })
        if (isSet && moves && after < 0.22f) drawRect(Color.White, Offset(-size.width, -size.height), size * 3f, 0.75f * (1f - after / 0.22f))
        if (isSet && (!hasLanded || !moves)) {
            val grown = if (moves && after < 0.1f) 0.6f + 4f * after else 1f
            val told = writer.measure(crack, style.copy(fontSize = (9 * dot * grown).toSp(), letterSpacing = 0.sp))
            val at = Offset((middle - told.size.width / 2f).coerceIn(0f, (size.width - told.size.width).coerceAtLeast(0f)), if (isBeside) top - dot else plate.y + PLATE * dot - told.size.height * 0.35f)
            drawText(told, Ink, at, drawStyle = Stroke(3 * dot))
            // Or it would also be only the edge
            drawText(told, Neon.Solar, at, drawStyle = Fill)
        }
    }
}

/** A mat of palm, in squares. */
private fun DrawScope.drawMat(middle: Float, floor: Float, dot: Float) {
    drawRect(Ink, Offset(middle - 27 * dot, floor - 5 * dot), Size(54 * dot, 7 * dot))
    for (row in 0 until 5) for (column in 0 until 26) {
        val color = if (row == 0 || row == 4) Color(0xFFC2185B) else if ((row + column) % 2 == 0) Color(0xFFE2B95B) else Color(0xFFB9853A)
        drawRect(color, Offset(middle + (column * 2 - 26) * dot, floor + (row - 4) * dot), Size(2 * dot, dot))
    }
}

private fun DrawScope.drawDots(rows: List<String>, colors: Map<Char, Color>, x: Float, top: Float, dot: Float, edge: Color? = null) {
    fun each(draw: (Offset, Color) -> Unit) = rows.forEachIndexed { row, dots -> dots.forEachIndexed { column, name -> colors[name]?.let { draw(Offset(x + (column - dots.length / 2f) * dot, top + row * dot), it) } } }
    if (edge != null) each { at, _ -> drawRect(edge, at - Offset(dot, dot), Size(3 * dot, 3 * dot)) }
    each { at, color -> drawRect(color, at, Size(dot, dot)) }
}

private fun DrawScope.drawHealer(middle: Float, floor: Float, dot: Float) = drawDots(Healer, Cloth, middle, floor - Healer.size * dot, dot, Color.White)

/** From his shoulders to the back of who lies, with both hands together. */
private fun DrawScope.drawArms(middle: Float, shoulders: Float, back: Float, dot: Float) {
    for (isEdge in listOf(true, false)) for (side in intArrayOf(-1, 1)) for (step in 0..10) {
        val share = step / 10f
        val x = middle + (side * (7f - 5.5f * share)).roundToInt() * dot
        val y = shoulders + ((back - shoulders) * share / dot).roundToInt() * dot
        val color = if (share < 0.6f) Shirt else Skin
        if (isEdge) drawRect(Ink, Offset(x - 2 * dot, y - 2 * dot), Size(5 * dot, 4 * dot)) else drawRect(color, Offset(x - dot, y - dot), Size(3 * dot, 2 * dot))
    }
}

/** A picture of the bones of the back, with one that is [off] its place, from 0 to 1. @param after since when it is in it */
private fun DrawScope.drawPlate(at: Offset, dot: Float, off: Float, clock: Float, after: Float?) {
    val side = PLATE * dot
    drawRect(Color.White, at - Offset(dot, dot), Size(side + 2 * dot, side + 2 * dot))
    drawRect(Color(0xFF06222E), at, Size(side, side))
    drawRect(Brush.radialGradient(listOf(Ray.copy(alpha = 0.3f), Color.Transparent), at + Offset(side / 2, side / 2), side * 0.6f), at, Size(side, side))
    val colors = mapOf('b' to Color(0xFF3FA9C4), 'w' to Color(0xFFE6FBFF))
    for (bone in 0 until 5) {
        val isBad = bone == 2
        val x = at.x + side / 2 + if (isBad) (off * 5).roundToInt() * dot else 0f
        val hurts = mapOf('b' to Color(0xFFB3122E), 'w' to Color(0xFFFF8A8A))
        drawDots(Bone, if (isBad && off > 0f) hurts else colors, x, at.y + (1 + bone * 6) * dot, dot)
        if (isBad && off > 0f) for (push in 0 until 3) {
            // To where it has to go
            val tip = Offset(x + (7 + push) * dot, at.y + (15 - push) * dot)
            drawRect(Neon.Solar, tip, Size(dot, (1 + push * 2) * dot))
        }
    }
    if (after != null && after < 0.8f) for (ray in 0 until 12) {
        val turn = ray / 12f * 2f * PI.toFloat()
        val far = (7 + after * 16) * dot
        val spot = at + Offset(side / 2 + kotlin.math.cos(turn) * far, side / 2 + sin(turn) * far)
        drawRect(if (ray % 2 == 0) Neon.Solar else Color.White, spot, Size(2 * dot, 2 * dot), 1f - after / 0.8f)
    }
    // A line that goes down, as in a screen
    val line = (clock * 20).toInt() % PLATE
    drawRect(Ray, at + Offset(0f, line * dot), Size(side, dot), 0.25f)
}
