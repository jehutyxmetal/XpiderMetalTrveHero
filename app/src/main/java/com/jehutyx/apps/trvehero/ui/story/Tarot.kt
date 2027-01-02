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
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Act
import com.jehutyx.apps.trvehero.core.battle.Card
import com.jehutyx.apps.trvehero.core.battle.Roulette
import com.jehutyx.apps.trvehero.core.game.BattleSounds
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** The lady, behind her table: a purple scarf with coins, big earrings, a shawl and many rings. Her hands are apart, for they move. */
private val Lady = listOf(
    "........KKKKKKKK........",
    "......KKvvvvvvvvKK......",
    ".....KvvvpvvvvpvvvK.....",
    "....KvvpvvvyyvvvpvvK....",
    "....KvvvvvyrryvvvvvK....",
    "...KvyyyyyyyyyyyyyyvK...",
    "...KHHSSSSSSSSSSSSHHK...",
    "..KHHSSSSSSSSSSSSSSHHK..",
    "..KHHSSKKKSSSSKKKSSHHK..",
    "..KHHSSeWKSSSSKWeSSHHK..",
    "..KHHSSeeeSSSSeeeSSHHK..",
    "..KHySSSSSSNNSSSSSSyHK..",
    "..KyKyScSSSNNSSScSyKyK..",
    "..KHySSSSSSSSSSSSSSyHK..",
    "..KHHKSSSRRRRRRSSSKHHK..",
    "..KHHHKSSSRRRRSSSKHHHK..",
    "..KHHHHKKSSSSSSKKHHHHK..",
    "..KKHHHKyyyyyyyyKHHHKK..",
    ".KggKKKggSyRRySggKKKggK.",
    "KggGggGggggyyggggGggGggK",
    "KgGggGggGggggggGggGggGgK",
    "KggGggGggGggggGggGggGggK",
    "KgGggGggGggggggGggGggGgK",
    "KGyGyGyGyGyGGyGyGyGyGyGK"
)
private val Ink = Color(0xFF0D0A12)
private val Skin = Color(0xFFC98556)
private val Gold = Color(0xFFFFC933)
private val Cloth = mapOf(
    'K' to Ink, 'v' to Color(0xFF7B2CBF), 'p' to Color(0xFFE0AAFF), 'y' to Gold, 'r' to Color(0xFFD62839), 'H' to Color(0xFF3B2A36), 'S' to Skin, 'e' to Color(0xFF2EC4B6),
    'W' to Color.White, 'N' to Color(0xFF9C5F38), 'c' to Color(0xFFE76F72), 'R' to Color(0xFFC1121F), 'g' to Color(0xFF0B7A75), 'G' to Color(0xFF19B5A5)
)

/** In dots: how wide and tall all of it is, and a card. */
private const val WIDE = 58
private const val TALL = 46
private const val CARD_W = 25
private const val CARD_H = 37

/** Half of how wide the wheel is, and what part of that its cards take. */
private const val WHEEL = 25
private const val CARD_SHARE = 0.5f

/** A lady reads the tarot: her cards turn in a wheel until the player touches the screen, and one comes out. What it says is what those who fell get back. */
@Composable
internal fun Tarot(run: BattleRun, spots: Spots, modifier: Modifier) {
    val isSpinning = run.spinningMs != null
    val act = run.played?.act as? Act.Rise
    if (!isSpinning && act == null) return
    val moves = LocalMoves.current
    val clock by effectClock(run)
    val since = remember(isSpinning, run.hasLanded) { clock }
    val names = stringArrayResource(R.array.card_names)
    val touch = stringResource(R.string.battle_tap)
    val writer = rememberTextMeasurer()
    val style = MaterialTheme.typography.headlineLarge
    var corner by remember { mutableStateOf(Offset.Zero) }
    val hasLanded = run.hasLanded && act != null
    Canvas(modifier.onGloballyPositioned { corner = it.positionInRoot() }) {
        // Since it began to turn, or since it stopped
        val time = clock - since
        val after = if (isSpinning) -1f else if (hasLanded) BattleSounds.CARD_AT + 1.8f + time else if (moves) time else BattleSounds.CARD_AT + 0.6f
        // It goes out soon, for those who get up to be seen
        val light = if (hasLanded) (if (moves) 1f - (time / 0.45f).coerceIn(0f, 1f) else 0f) else if (moves && isSpinning) (time / 0.25f).coerceIn(0f, 1f) else 1f
        drawRect(Color(0xFF12061F), Offset(-size.width, -size.height), size * 3f, 0.86f * light)
        if (light < 0.5f) return@Canvas
        val tall = ((spots.card?.top ?: size.height) - corner.y).coerceIn(size.height * 0.4f, size.height)
        // One over the other, or side by side. What the card says goes under it
        val isBeside = size.width > tall * 1.2f
        val whole = if (isBeside) Size(WIDE + 2 * WHEEL + 4f, TALL + 8f) else Size(WIDE + 4f, TALL + 2 * WHEEL + 10f)
        val dot = minOf(size.width * 0.94f / whole.width, tall * 0.94f / whole.height).toInt().coerceAtLeast(1).toFloat()
        val left = ((size.width - whole.width * dot) / 2).roundToInt().toFloat()
        val top = ((tall - whole.height * dot) / 2).roundToInt().toFloat()
        val middle = (if (isBeside) left + WIDE / 2 * dot else size.width / 2).roundToInt().toFloat()
        val floor = top + whole.height * dot
        val hub = Offset((if (isBeside) left + (WIDE + 4 + WHEEL) * dot else size.width / 2).roundToInt().toFloat(), top + (WHEEL + 1) * dot)
        drawNight(clock, dot, light)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF9D4EDD).copy(alpha = 0.55f), Color.Transparent), Offset(middle, floor - 24 * dot), 36 * dot), 36 * dot, Offset(middle, floor - 24 * dot))
        // She leans a little over her table while it turns
        val lean = if (moves && isSpinning) (sin(clock * 5f) * 1.2f).roundToInt() * dot else 0f
        drawDots(Lady, Cloth, middle, floor - 42 * dot + lean.coerceAtLeast(0f), dot, Color.White)
        drawTable(middle, floor, dot, if (moves) clock else 0f)
        drawHands(middle, floor - 15 * dot, dot, if (moves && isSpinning) clock else null)
        // How many cards have gone by. Once it stops, the one that comes out is right under the hand
        val turned = run.spinningMs?.let { if (moves) (run.nowMs - it).coerceAtLeast(0f) / Roulette.EACH_MS else 0.5f } ?: (run.slot + 0.5f)
        val come = (after / BattleSounds.CARD_AT).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        // Without moves it can't be seen which one goes by
        drawWheel(hub, WHEEL * dot, dot, turned, isHidden = isSpinning && !moves, without = run.slot.takeIf { !isSpinning }, light = 1f - 0.75f * come)
        if (isSpinning) {
            val beat = if (moves) abs(sin(clock * 6f)) else 1f
            val told = writer.measure(touch, style.copy(fontSize = ((6f + 0.8f * beat) * dot).toSp(), letterSpacing = 0.sp), softWrap = false, maxLines = 1)
            val at = hub - Offset(told.size.width / 2f, told.size.height / 2f)
            drawText(told, Ink, at, drawStyle = Stroke(2.5f * dot))
            drawText(told, Neon.Solar, at, drawStyle = Fill)
            return@Canvas
        }
        val card = act!!.card
        // It leaves the wheel and grows before it
        val from = hub - Offset(0f, WHEEL * dot * (1f - CARD_SHARE / 2))
        val at = from + (hub - Offset(0f, 5 * dot) - from) * come
        val small = WHEEL * CARD_SHARE / CARD_H
        if (moves && come >= 1f) drawRays(at, dot, after - BattleSounds.CARD_AT, card)
        drawCard(at, small + (1f - small) * come, card, dot, if (moves) clock else 0f)
        if (come >= 1f) {
            val what = "${names[card.ordinal]} ${(card.life * 100).roundToInt()} %"
            val wide = if (isBeside) 2 * WHEEL * dot else size.width * 0.94f
            var told = writer.measure(what, style.copy(fontSize = (8 * dot).toSp(), letterSpacing = 0.sp), softWrap = false, maxLines = 1)
            if (told.size.width > wide) told = writer.measure(what, style.copy(fontSize = (8 * dot * wide / told.size.width).toSp(), letterSpacing = 0.sp), softWrap = false, maxLines = 1)
            val place = Offset(at.x - told.size.width / 2f, at.y + (CARD_H / 2f) * dot)
            drawText(told, Ink, place, drawStyle = Stroke(2.5f * dot))
            drawText(told, card.color, place, drawStyle = Fill)
        }
        val flash = after - BattleSounds.CARD_AT
        if (moves && flash in 0f..0.2f) drawRect(Color.White, Offset(-size.width, -size.height), size * 3f, 0.5f * (1f - flash / 0.2f))
    }
}

/** All the cards around, and the hand that points to one of them. @param turned how many of them have gone by @param without the one that left it */
private fun DrawScope.drawWheel(hub: Offset, reach: Float, dot: Float, turned: Float, isHidden: Boolean, without: Int?, light: Float) {
    drawCircle(Color(0xFF240046), reach + dot, hub, alpha = light)
    drawCircle(Gold, reach, hub, alpha = light, style = Stroke(1.5f * dot))
    drawCircle(Gold, reach * (1f - CARD_SHARE) - dot, hub, alpha = light, style = Stroke(dot))
    val slots = Roulette.slots
    val each = 360f / slots.size
    // Smaller than its dots, as they go round
    val grown = reach * (CARD_SHARE - 0.05f) / (CARD_H * dot)
    for ((index, card) in slots.withIndex()) if (index != without) {
        val at = hub - Offset(0f, reach * (1f - CARD_SHARE / 2))
        withTransform({
            rotate((index + 0.5f - turned) * each, hub)
            scale(grown, grown, at)
        }) { drawCard(at, 1f, card.takeIf { !isHidden }, dot, 0f) }
    }
    if (light < 1f) drawCircle(Color(0xFF12061F), reach + 2 * dot, hub, alpha = 1f - light)
    // It points down, from over the wheel
    for (row in 0 until 5) {
        val half = 5 - row
        drawRect(Ink, Offset(hub.x - (half + 1) * dot, hub.y - reach + (row - 3) * dot), Size((half * 2 + 2) * dot, 2 * dot))
        drawRect(Color(0xFFD62839), Offset(hub.x - half * dot, hub.y - reach + (row - 3) * dot), Size(half * 2 * dot, dot))
    }
}

private val Card.color: Color
    get() = when (this) {
        Card.MOON -> Color(0xFFB8C6FF)
        Card.WHEEL -> Color(0xFFFF9F43)
        Card.STAR -> Color(0xFF7FE8FF)
        Card.SUN -> Color(0xFFFFD84A)
    }

private fun DrawScope.drawDots(rows: List<String>, colors: Map<Char, Color>, x: Float, top: Float, dot: Float, edge: Color) {
    fun each(draw: (Offset, Color) -> Unit) = rows.forEachIndexed { row, dots -> dots.forEachIndexed { column, name -> colors[name]?.let { draw(Offset(x + (column - dots.length / 2) * dot, top + row * dot), it) } } }
    each { at, _ -> drawRect(edge, at - Offset(dot, dot), Size(3 * dot, 3 * dot)) }
    each { at, color -> drawRect(color, at, Size(dot, dot)) }
}

/** Little stars that go out and come back. */
private fun DrawScope.drawNight(time: Float, dot: Float, light: Float) {
    for (star in 0 until 34) {
        val at = Offset((star * 0.618034f % 1f) * size.width, (star * 0.381966f * 1.7f % 1f) * size.height)
        drawRect(if (star % 3 == 0) Gold else Color(0xFFE0AAFF), at, Size(dot, dot), (0.35f + 0.35f * sin(time * 3f + star * 1.9f)) * light)
    }
}

/** With a cloth of moons, a candle at each side and a glass ball. */
private fun DrawScope.drawTable(middle: Float, floor: Float, dot: Float, time: Float) {
    fun box(x: Int, y: Int, wide: Int, tall: Int, color: Color) = drawRect(color, Offset(middle + x * dot, floor - y * dot), Size(wide * dot, tall * dot))
    box(-29, 18, 58, 18, Ink)
    box(-28, 17, 56, 4, Color(0xFFB5179E))
    box(-28, 13, 56, 13, Color(0xFF7209B7))
    for (fringe in 0 until 28) box(-28 + fringe * 2, 13, 1, 1, Gold)
    for (moon in -2..2) {
        for ((row, line) in listOf(".mmm.", "mm...", "m....", "mm...", ".mmm.").withIndex()) for ((column, what) in line.withIndex()) if (what == 'm') box(moon * 11 - 2 + column, 9 - row, 1, 1, Gold)
    }
    for (side in intArrayOf(-1, 1)) {
        val x = side * 24 - 1
        box(x - 1, 26, 5, 10, Ink)
        box(x, 25, 3, 9, Color(0xFFFFF3D6))
        val flame = if ((time * 9).toInt() % 2 == 0) 0 else 1
        drawCircle(Brush.radialGradient(listOf(Neon.Marigold.copy(alpha = 0.5f), Color.Transparent), Offset(middle + (x + 1.5f) * dot, floor - 29 * dot), 8 * dot), 8 * dot, Offset(middle + (x + 1.5f) * dot, floor - 29 * dot))
        box(x, 29, 3, 3, Neon.Marigold)
        box(x + flame, 31, 2, 3, Gold)
        box(x + 1, 28, 1, 2, Color.White)
    }
}

/** Over the table, going round while the cards are in the air. */
private fun DrawScope.drawHands(middle: Float, y: Float, dot: Float, time: Float?) {
    for (side in intArrayOf(-1, 1)) {
        val turn = (time ?: 0f) * 7f + side
        val x = middle + (side * 11 + if (time == null) 0 else (cos(turn) * 3).roundToInt()) * dot
        val at = y + if (time == null) 0f else (sin(turn) * 2).roundToInt() * dot
        drawRect(Ink, Offset(x - 4 * dot, at - 3 * dot), Size(8 * dot, 6 * dot))
        drawRect(Color(0xFF19B5A5), Offset(x - (if (side < 0) 3 else -1) * dot, at - 2 * dot), Size(2 * dot, 4 * dot))
        drawRect(Skin, Offset(x - (if (side < 0) 1 else 3) * dot, at - 2 * dot), Size(4 * dot, 4 * dot))
        drawRect(Gold, Offset(x - dot * if (side < 0) 0 else 2, at - 2 * dot), Size(dot, 4 * dot))
    }
}

private fun DrawScope.drawRays(at: Offset, dot: Float, after: Float, card: Card) {
    for (ray in 0 until 16) {
        val turn = ray / 16f * 2f * PI.toFloat() + after * 0.5f
        for (step in 0 until 9) {
            val far = (16 + step * 4) * dot * (after / 0.25f).coerceAtMost(1f)
            drawRect(if (ray % 2 == 0) card.color else Color.White, at + Offset(cos(turn) * far, sin(turn) * far * 1.25f), Size(2 * dot, 2 * dot), (1f - step / 9f) * 0.6f)
        }
    }
}

/** @param face null for its back */
private fun DrawScope.drawCard(at: Offset, grown: Float, face: Card?, dot: Float, time: Float) {
    val small = (dot * grown).roundToInt().coerceAtLeast(1).toFloat()
    val wide = CARD_W * small
    val corner = Offset((at.x - wide / 2).roundToInt().toFloat(), (at.y - CARD_H * small / 2).roundToInt().toFloat())
    fun box(x: Int, y: Int, w: Int, h: Int, color: Color) = drawRect(color, corner + Offset(x * small, y * small), Size(w * small, h * small))
    drawRect(Ink, corner - Offset(small, small), Size(wide + 2 * small, (CARD_H + 2) * small))
    box(0, 0, CARD_W, CARD_H, Gold)
    box(1, 1, CARD_W - 2, CARD_H - 2, if (face == null) Color(0xFF3C096C) else Color(0xFF10123A))
    fun each(color: (Int, Int) -> Color?) {
        for (y in 2 until CARD_H - 2) for (x in 2 until CARD_W - 2) color(x - CARD_W / 2, y - CARD_H / 2)?.let { box(x, y, 1, 1, it) }
    }
    val spin = time * 0.8f
    when (face) {
        null -> each { x, y -> if (abs(x) + abs(y) in 4..5) Gold else if (abs(x) + abs(y) < 3) Color(0xFFE0AAFF) else if ((abs(x) + abs(y)) % 6 == 0) Color(0xFF7B2CBF) else null }
        Card.MOON -> each { x, y ->
            val far = hypot(x.toFloat(), y + 4f)
            when {
                far < 8.6f && hypot(x - 4f, y + 6f) > 7.2f -> if (far > 7.4f) Color(0xFF8FA0E8) else Color(0xFFE8ECFF)
                // Water, and where it shines
                y > 9 -> if ((x + y * 3) % 5 == 0) Color(0xFFB8C6FF) else Color(0xFF274690)
                (x * 7 + y * 13) % 41 == 0 -> Color.White
                else -> null
            }
        }
        Card.WHEEL -> each { x, y ->
            val far = hypot(x.toFloat(), y.toFloat())
            val turn = ((kotlin.math.atan2(y.toFloat(), x.toFloat()) + spin) / (PI.toFloat() / 4)).let { abs(it - it.roundToInt()) } * far
            when {
                far < 2.2f -> Gold
                far in 8.6f..10.6f -> if (((kotlin.math.atan2(y.toFloat(), x.toFloat()) + spin) * 8 / PI.toFloat()).roundToInt() % 2 == 0) Color(0xFFD62839) else Color(0xFFFF9F43)
                far < 8.6f && turn < 0.75f -> Color(0xFFFFE0B0)
                abs(x) == 9 && abs(y) in 13..14 -> Color(0xFFFF9F43)
                else -> null
            }
        }
        Card.STAR -> each { x, y ->
            val up = y + 2
            val isStar = abs(x) * abs(up) < 6 && abs(x) < 10 && abs(up) < 13
            when {
                isStar -> if (abs(x) + abs(up) < 5) Color.White else Color(0xFF7FE8FF)
                abs(x) == abs(up) && abs(x) < 6 -> Color(0xFFBDF4FF)
                (x * 5 + y * 11) % 37 == 0 -> Gold
                y > 13 -> Color(0xFF2A9D8F)
                else -> null
            }
        }
        Card.SUN -> each { x, y ->
            val far = hypot(x.toFloat(), y.toFloat())
            val ray = ((kotlin.math.atan2(y.toFloat(), x.toFloat()) + spin * 0.5f) / (PI.toFloat() / 6)).let { abs(it - it.roundToInt()) }
            when {
                far < 6.6f && abs(x) in 2..3 && y in -2..-1 || y == 3 && abs(x) < 3 || y == 2 && abs(x) == 3 -> Color(0xFF8A3A00)
                far < 6.6f -> if (far > 5.6f) Color(0xFFFF9F1C) else Color(0xFFFFE066)
                far in 7.6f..15f && ray < 0.24f * (16f - far) / 8f -> if (far > 11f) Color(0xFFFF7B00) else Color(0xFFFFC933)
                else -> Color(0xFF7A1E3A)
            }
        }
    }
}
