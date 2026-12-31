package com.jehutyx.apps.trvehero.ui.game

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.game.ArtStyle
import com.jehutyx.apps.trvehero.core.game.Ending
import com.jehutyx.apps.trvehero.ui.theme.LocalArt
import com.jehutyx.apps.trvehero.ui.theme.Signal
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The rooster crows behind the neck when the fury begins, and goes away. Nothing the rest of the time. */
@Composable
internal fun Rooster(viewModel: GameViewModel, isCalm: Boolean, modifier: Modifier = Modifier) {
    val image = picture(R.drawable.rooster)
    val isYarn = LocalArt.current == ArtStyle.HUICHOL
    val path = remember { Path() }
    Spacer(modifier.drawBehind {
        // Read with each frame, only while drawing
        viewModel.timeMs
        // The first time that a picture is drawn takes long: it is before the song, in a point that nobody sees
        if (viewModel.phase == GamePhase.Countdown) drawImage(image, dstSize = IntSize(1, 1), alpha = 0.02f)
        val since = viewModel.furyAtNs
        if (since == 0L) return@drawBehind
        val seconds = (System.nanoTime() - since) / 1e9f
        if (seconds in 0f..ROOSTER_SECONDS) drawRooster(image, path, seconds, isCalm, isYarn)
    })
}

private fun DrawScope.drawRooster(image: ImageBitmap, path: Path, seconds: Float, isCalm: Boolean, isYarn: Boolean) {
    val isWide = size.width > size.height
    // Behind the neck, where it hides no note
    val tall = if (isWide) size.height * 0.5f else minOf(size.height * 0.3f, size.width * 0.72f)
    val wide = tall * image.width / image.height
    // Lying down the neck begins at the top and would hide it: it is at its left
    val feet = if (isWide) Offset(size.width * 0.31f, size.height * 0.56f) else Offset(size.width / 2, size.height * 0.4f)
    val isLeaving = ((seconds - (ROOSTER_SECONDS - 0.3f)) / 0.3f).coerceIn(0f, 1f)
    val alpha = (seconds / 0.12f).coerceIn(0f, 1f) * (1f - isLeaving)
    val grown = if (isCalm) 1f else 0.5f + 0.5f * overshoot(seconds / 0.35f)
    // It stretches with its cry: a little for the short ones, and then for the long one
    val crow = if (isCalm) 0f else maxOf(0.4f * crowing(seconds, 0.42f), crowing(seconds - 0.42f, 0.8f))
    val middle = feet - Offset(0f, tall * 0.52f)

    if (isYarn) drawYarnSun(path, middle, tall * 0.5f * grown, if (isCalm) 0f else seconds * 0.5f, crow, alpha)
    else drawCircle(Signal, tall * 0.62f * grown, middle, alpha = 0.85f * alpha)
    if (!isCalm && !isYarn) for (ray in 0 until RAYS) {
        val angle = ray * 2f * PI.toFloat() / RAYS + seconds * 0.5f
        val way = Offset(cos(angle), sin(angle))
        val reach = if (ray % 2 == 0) 0.98f else 0.82f
        drawLine(
            Signal, middle + way * (tall * 0.68f * grown), middle + way * (tall * (0.72f + (reach - 0.72f) * (0.6f + 0.4f * crow)) * grown),
            strokeWidth = tall * 0.022f, cap = StrokeCap.Round, alpha = alpha
        )
    }
    withTransform({
        translate(feet.x - wide / 2, feet.y - tall)
        scale(grown * (1f - 0.04f * crow), grown * (1f + 0.09f * crow), Offset(wide / 2, tall))
        rotate(-9f * crow, Offset(wide * 0.6f, tall))
    }) {
        drawImage(image, dstSize = IntSize(wide.toInt(), tall.toInt()), alpha = alpha, filterQuality = FilterQuality.Medium)
        // The cry, out of its beak
        for (wave in 1..3) if (crow > 0.25f * wave) drawArc(
            Color.White, -40f, 60f, useCenter = false, topLeft = Offset(wide * 0.98f - tall * 0.09f * wave, tall * 0.24f - tall * 0.09f * wave),
            size = Size(tall * 0.18f * wave, tall * 0.18f * wave), alpha = alpha * crow, style = Stroke(tall * 0.016f, cap = StrokeCap.Round)
        )
    }
}

/** A sun of threads, whose rays are flames that grow with the cry. */
private fun DrawScope.drawYarnSun(path: Path, middle: Offset, radius: Float, turn: Float, crow: Float, alpha: Float) {
    for ((part, color) in listOf(1f to Yarns.Pink.base, 0.7f to Yarns.Yellow.base)) for (ray in 0 until SUN_RAYS) {
        val angle = turn + ray * 2f * PI.toFloat() / SUN_RAYS
        val long = radius * (0.24f + 0.16f * crow) * part
        path.petal(middle + Offset(cos(angle), sin(angle)) * (radius * 1.04f + long * 0.7f), long, angle)
        drawPath(path, color, alpha = alpha)
    }
    SunYarns.forEachIndexed { index, color -> drawCircle(color, radius * (1f - 0.09f * index), middle, alpha = alpha) }
}

private const val SUN_RAYS = 18
private val SunYarns = listOf(Yarns.Ink, Yarns.Red.deep, Yarns.Red.base, Yarns.Orange.base, Yarns.Yellow.base, Yarns.Orange.base, Yarns.Red.base, Yarns.Pink.deep)

private fun crowing(seconds: Float, lasts: Float): Float = if (seconds !in 0f..lasts) 0f else sin(seconds / lasts * PI.toFloat())

/** From 0 to 1, going a little too far before it stops. */
private fun overshoot(part: Float): Float {
    val left = part.coerceIn(0f, 1f) - 1f
    return 1f + 2.7f * left * left * left + 1.7f * left * left
}

/** The hero of the game, once a song is over. */
@Composable
internal fun HeroShow(ending: Ending, sinceNs: Long, isCalm: Boolean, height: Dp, modifier: Modifier = Modifier) {
    val pieces = HeroPieces(
        picture(R.drawable.hero_body), picture(R.drawable.hero_shoulders), picture(R.drawable.hero_head),
        picture(R.drawable.hero_broom), picture(R.drawable.hero_arm_strumming), picture(R.drawable.hero_arm_holding)
    )
    val path = remember { Path() }
    var now by remember(sinceNs) { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(sinceNs, isCalm) { while (!isCalm) withFrameNanos { now = System.nanoTime() } }
    val said = stringResource(
        when (ending) {
            Ending.ROCK -> R.string.hero_rocks
            Ending.RAISE -> R.string.hero_raises
            Ending.THROW -> R.string.hero_throws
        }
    )
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = said; role = Role.Image }) {
        val scale = minOf(size.width / SHEET.width, size.height / SHEET.height)
        val pose = HeroPose.of(ending, if (isCalm) STILL_SECONDS else (now - sinceNs) / 1e9f, isCalm)
        withTransform({
            translate((size.width - SHEET.width * scale) / 2, (size.height - SHEET.height * scale) / 2)
            scale(scale, scale, Offset.Zero)
            translate(-SHEET_CORNER.x, -SHEET_CORNER.y)
        }) {
            // His clothes are as dark as the screen
            drawCircle(if (ending == Ending.THROW) Color(0xFF999999) else Color(0xFFF4F3EE), HALO * pose.halo, Offset(FEET.x, 645f))
            withTransform({
                translate(0f, -pose.jump)
                scale(2f - pose.squash, pose.squash, FEET)
            }) { drawHero(pieces, path, pose) }
        }
    }
}

@Composable
internal fun picture(@DrawableRes id: Int): ImageBitmap = ImageBitmap.imageResource(id)

private class HeroPieces(
    val body: ImageBitmap,
    /** The fur, the cape and the hair that hang over the arms. */
    val shoulders: ImageBitmap,
    val head: ImageBitmap, val broom: ImageBitmap,
    /** From the elbow to the hand. The first one hangs, and the other is a fist that points to the right. */
    val strumming: ImageBitmap, val holding: ImageBitmap
)

/**
 * Where the pieces are, in the pixels of the drawing that they were cut from.
 *
 * @property gripY which part of the broom is at [broomAt], from its top at 310 to its end at 985
 */
internal class HeroPose(
    val leftElbow: Offset, val leftHand: Offset, val rightElbow: Offset, val rightHand: Offset,
    val gripY: Float, val broomAt: Offset, val broomTurn: Float,
    val nod: Float, val headTurn: Float, val jump: Float = 0f, val squash: Float = 1f, val halo: Float = 1f
) {
    companion object {
        private val HangingElbow = Offset(338f, 500f)
        private val HangingHand = Offset(331f, 640f)

        fun of(ending: Ending, seconds: Float, isCalm: Boolean = false): HeroPose = when (ending) {
            Ending.ROCK -> rock(seconds, isCalm)
            Ending.RAISE -> raise(seconds, isCalm)
            Ending.THROW -> throwIt(seconds, isCalm)
        }

        private fun rock(seconds: Float, isCalm: Boolean): HeroPose {
            val moves = if (isCalm) 0f else 1f
            val turn = seconds * 2f * PI.toFloat()
            // From holding the broom to playing it
            val ready = if (isCalm) 1f else ease(seconds / 0.45f)
            val strum = sin(turn * 4f) * moves * ready
            // Down with each beat, twice a second
            val beat = abs(sin(turn)) * moves * ready
            val sway = sin(turn * 0.5f) * moves * ready
            val hand = lerp(Offset(672f, 487f), Offset(645f, 455f - 10f * sway), ready)
            return HeroPose(
                leftElbow = lerp(HangingElbow, Offset(316f, 545f), ready),
                leftHand = lerp(HangingHand, Offset(424f + 9f * strum, 598f + 20f * strum), ready),
                rightElbow = lerp(Offset(592f, 492f), Offset(625f, 535f), ready), rightHand = hand,
                gripY = 487f + 153f * ready, broomAt = hand, broomTurn = 53f * ready - 4f * sway,
                nod = 22f * beat * beat, headTurn = -7f * sway,
                jump = if (isCalm) 0f else 60f * hop(seconds - 0.1f, 0.4f) + 10f * (1f - beat) * ready,
                squash = 1f - 0.025f * beat, halo = halo(seconds, isCalm)
            )
        }

        private fun raise(seconds: Float, isCalm: Boolean): HeroPose {
            val up = if (isCalm) 1f else overshoot((seconds - 0.25f) / 0.5f).coerceAtLeast(0f)
            val sway = if (isCalm) 0f else sin(seconds * PI.toFloat() * 1.5f)
            val hand = lerp(Offset(672f, 487f), Offset(674f, 296f - 9f * sway), up)
            return HeroPose(
                leftElbow = HangingElbow, leftHand = HangingHand,
                rightElbow = lerp(Offset(592f, 492f), Offset(654f, 402f - 5f * sway), up), rightHand = hand,
                gripY = 487f, broomAt = hand, broomTurn = 4f * sway * up,
                nod = 2f * sway, headTurn = 3f * up, squash = 1f - 0.006f * sway, halo = halo(seconds, isCalm)
            )
        }

        private fun throwIt(seconds: Float, isCalm: Boolean): HeroPose {
            val time = if (isCalm) STILL_SECONDS else seconds
            val lift = ease((time - 0.2f) / 0.3f)
            val swing = ease((time - 0.5f) / 0.18f)
            val fall = ease((time - 0.9f) / 0.5f)
            val sad = ease((time - 1.1f) / 0.6f)
            val raised = lerp(Offset(672f, 487f), Offset(674f, 330f), lift)
            val hand = lerp(lerp(raised, Offset(676f, 560f), swing), Offset(606f, 652f), fall)
            val elbow = lerp(lerp(lerp(Offset(592f, 492f), Offset(654f, 418f), lift), Offset(616f, 500f), swing), Offset(600f, 526f), fall)
            // It leaves the hand halfway down
            val flight = ((time - LET_GO_SECONDS) / 0.4f).coerceIn(0f, 1f)
            val isThrown = time > LET_GO_SECONDS
            val from = lerp(raised, Offset(676f, 560f), ease((LET_GO_SECONDS - 0.5f) / 0.18f))
            val lying = Offset(520f, 1000f)
            val bounce = 46f * hop(time - LET_GO_SECONDS - 0.4f, 0.26f) + 14f * hop(time - LET_GO_SECONDS - 0.66f, 0.16f)
            // The point that it turns around goes from the hand to its middle
            return HeroPose(
                leftElbow = HangingElbow, leftHand = HangingHand, rightElbow = elbow, rightHand = hand,
                gripY = if (isThrown) 487f + 163f * flight else 487f,
                broomAt = if (isThrown) lerp(from, lying, flight * flight) - Offset(0f, bounce) else hand,
                broomTurn = if (isThrown) 87f * flight + 6f * hop(time - LET_GO_SECONDS - 0.4f, 0.26f) else -10f * lift * (1f - swing),
                // Looks down, and says no slowly
                nod = 26f * sad, headTurn = 5f * sad + if (isCalm) 0f else 2.5f * sad * sin(time * 2.2f),
                squash = 1f - 0.02f * sad, halo = halo(seconds, isCalm)
            )
        }

        private fun halo(seconds: Float, isCalm: Boolean) = if (isCalm) 1f else overshoot(seconds / 0.4f).coerceAtLeast(0f)
    }
}

private fun ease(part: Float): Float = part.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** Up and down again in [lasts], from 0 to 1. */
private fun hop(seconds: Float, lasts: Float): Float = (seconds / lasts).let { if (it in 0f..1f) 4f * it * (1f - it) else 0f }

private fun lerp(from: Offset, to: Offset, part: Float) = from + (to - from) * part

private fun DrawScope.drawHero(pieces: HeroPieces, path: Path, pose: HeroPose) {
    drawImage(pieces.body, Offset(262f, 300f))
    drawSleeve(path, LEFT_SHOULDER, pose.leftElbow, pose.leftHand, HANGING_LENGTH)
    drawSleeve(path, RIGHT_SHOULDER, pose.rightElbow, pose.rightHand, HOLDING_LENGTH)
    drawImage(pieces.shoulders, Offset(262f, 300f))
    drawPiece(pieces.head, Offset(362f, 152f), Offset(FEET.x, 345f), Offset(FEET.x, 345f + pose.nod), pose.headTurn)
    // The stick is not quite upright in the drawing
    drawPiece(pieces.broom, Offset(586f, 300f), Offset(672f - (pose.gripY - 487f) * 0.0537f, pose.gripY), pose.broomAt, pose.broomTurn)
    drawOpenHand(pieces.strumming, pose.leftElbow, pose.leftHand)
    drawFist(pieces.holding, pose.rightElbow, pose.rightHand)
}

private fun angle(from: Offset, to: Offset): Float = atan2(to.y - from.y, to.x - from.x) * 180f / PI.toFloat()

/** Turns a piece whose corner is at [corner] around its point [pivot], which goes to [at]. */
internal fun DrawScope.drawPiece(image: ImageBitmap, corner: Offset, pivot: Offset, at: Offset, turn: Float, filter: ColorFilter? = null) = withTransform({
    translate(at.x - pivot.x, at.y - pivot.y)
    rotate(turn, pivot)
}) { drawImage(image, corner, colorFilter = filter) }

/** The hand that hangs in the drawing, with its bracer. */
internal fun DrawScope.drawOpenHand(image: ImageBitmap, elbow: Offset, hand: Offset, filter: ColorFilter? = null) =
    drawPiece(image, Offset(296f, 502f), Offset(331f, 640f), hand, angle(elbow, hand) - 90f, filter)

/** The fist that points to the right in the drawing, with its bracer. */
internal fun DrawScope.drawFist(image: ImageBitmap, elbow: Offset, hand: Offset, filter: ColorFilter? = null) =
    drawPiece(image, Offset(580f, 446f), Offset(672f, 487f), hand, angle(elbow, hand), filter)

/** From the shoulder to the elbow, and on to where the bracer begins, [length] before the hand. */
internal fun DrawScope.drawSleeve(path: Path, shoulder: Offset, elbow: Offset, hand: Offset, length: Float, light: Float = 1f) {
    val way = hand - elbow
    val end = hand - way * (length / hypot(way.x, way.y).coerceAtLeast(1f))
    path.reset()
    path.moveTo(shoulder.x, shoulder.y)
    path.lineTo(elbow.x, elbow.y)
    path.lineTo(end.x, end.y)
    drawPath(path, Color(0xFF060606), style = Stroke(58f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, lerp(Color.Black, Color(0xFF68676C), light), style = Stroke(47f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private const val ROOSTER_SECONDS = 2.1f
private const val RAYS = 24

/** What is seen of the drawing that the hero was cut from. */
private val SHEET_CORNER = Offset(100f, 85f)
private val SHEET = Size(840f, 980f)
internal val FEET = Offset(463.5f, 985f)
private const val HALO = 350f
internal val LEFT_SHOULDER = Offset(362f, 445f)
internal val RIGHT_SHOULDER = Offset(568f, 445f)
internal const val HANGING_LENGTH = 112f
internal const val HOLDING_LENGTH = 70f

/** Late enough for everything to be in its place. */
private const val STILL_SECONDS = 5f
private const val LET_GO_SECONDS = 0.6f
