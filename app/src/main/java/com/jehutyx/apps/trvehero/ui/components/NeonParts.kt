package com.jehutyx.apps.trvehero.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.ui.theme.FillGradient
import com.jehutyx.apps.trvehero.ui.theme.LocalBackstage
import com.jehutyx.apps.trvehero.ui.theme.LocalMoves
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Neon
import com.jehutyx.apps.trvehero.ui.theme.Sprite
import com.jehutyx.apps.trvehero.ui.theme.WarmGradient
import com.jehutyx.apps.trvehero.ui.theme.drawMotifDetail
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/* What the menus are made of: glass beads and light over obsidian. */

/** The colors of the beads around a frame, in their order. */
internal val Beads = listOf(Neon.Turquoise, Neon.Peyote, Neon.Solar, Neon.Marigold, Neon.Cobalt, Neon.Crimson)

/** One for each figure. */
private val BadgeColors = listOf(Neon.Peyote, Neon.Marigold, Neon.Solar, Neon.Turquoise, Neon.Green, Neon.Crimson)

/** The edge of what is off. A little lighter than in the skill, to be seen over obsidian. */
private val Quiet = Color(0xFF6B7280)

/** Inside of what is off. */
private val Track = Color(0xFF0D0614)

private const val TURN_MS = 120_000

/**
 * Goes from 0 to 1 again and again, slowly. What moves with it goes a whole number of times faster, so it never jumps.
 * It stands still when the user wants no movement, or there is a window over it.
 */
@Composable
private fun rememberTurn(): State<Float> {
    if (!LocalMoves.current || LocalBackstage.current.windows > 0) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "neon").animateFloat(0f, 1f, infiniteRepeatable(tween(TURN_MS, easing = LinearEasing)), label = "turn")
}

/** A title with the colors of the fire, and its light around it. */
fun TextStyle.lit(): TextStyle = copy(brush = WarmGradient, shadow = Shadow(Neon.Peyote.copy(alpha = 0.7f), blurRadius = 24f))

/** Light around a line. Cheaper than a blur, because it may be drawn in every frame. */
internal fun DrawScope.drawGlow(path: Path, color: Color, power: Float = 1f) {
    for ((width, alpha) in listOf(12f to 0.07f, 8f to 0.1f, 5f to 0.18f)) drawPath(path, color, alpha = alpha * power, style = Stroke(width.dp.toPx(), join = StrokeJoin.Round))
}

/** A bead of glass, with the light on it. */
internal fun DrawScope.drawBead(center: Offset, radius: Float, color: Color, alpha: Float = 1f) {
    drawCircle(color, radius, center, alpha)
    drawCircle(Color.White, radius * 0.32f, center - Offset(radius * 0.32f, radius * 0.36f), alpha * 0.85f)
}

/** Beads one after another over an edge. Slow, so it belongs in a [Sprite]. */
internal fun DrawScope.drawBeadEdge(path: Path, color: Color, bead: Float) {
    val around = PathMeasure().apply { setPath(path, true) }.length
    val every = around / (around / (bead * 1.12f)).toInt().coerceAtLeast(1)
    val row = PathEffect.dashPathEffect(floatArrayOf(0.01f, every - 0.01f))
    drawPath(path, Neon.Obsidian, style = Stroke(bead * 1.35f, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(bead, cap = StrokeCap.Round, pathEffect = row))
    drawContext.canvas.save()
    drawContext.canvas.translate(-bead * 0.15f, -bead * 0.17f)
    drawPath(path, Color.White, alpha = 0.85f, style = Stroke(bead * 0.34f, cap = StrokeCap.Round, pathEffect = row))
    drawContext.canvas.restore()
}

/** Leans to the right, as the buttons of a menu. */
private val Leaning = GenericShape { size, direction ->
    // The most it leans, unless it is a tall one with a big text
    val lean = minOf(size.height * 0.3f, size.width * 0.1f)
    moveTo(lean, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - lean, size.height)
    lineTo(0f, size.height)
    close()
}

/** A button with its gem. When it is touched it moves and shines, as it would under a mouse. */
@Composable
internal fun NeonButton(text: String, color: Color, isMain: Boolean, detail: String?, icon: ImageVector?, modifier: Modifier, onClick: () -> Unit) {
    val touches = remember { MutableInteractionSource() }
    val isPressed by touches.collectIsPressedAsState()
    val push by animateFloatAsState(if (isPressed) 1f else 0f, tween(120), label = "push")
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).graphicsLayer {
            translationX = push * 8.dp.toPx()
            scaleX = 1f + 0.02f * push
            scaleY = 1f + 0.02f * push
        }.drawWithCache {
            val path = Path().apply { addOutline(Leaning.createOutline(size, layoutDirection, this@drawWithCache)) }
            val back = if (isMain) Brush.horizontalGradient(listOf(lerp(color, Color.White, 0.35f), color)) else Brush.horizontalGradient(listOf(lerp(Neon.Obsidian, color, 0.3f), Color(0xFF0B0612)))
            onDrawBehind {
                drawGlow(path, color, if (isMain) 1f + push else 0.5f + 1.5f * push)
                drawPath(path, back)
                drawPath(path, if (isMain) Color.White else color, alpha = if (isMain) 0.7f else 0.6f + 0.4f * push, style = Stroke(1.5.dp.toPx()))
            }
        }.clip(Leaning).clickable(touches, LocalIndication.current, role = Role.Button, onClick = onClick).padding(start = 24.dp, end = 28.dp, top = 8.dp, bottom = 8.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically
    ) {
        val ink = if (isMain) Neon.Obsidian else if (isPressed) lerp(color, Color.White, 0.5f) else Neon.Text
        if (icon != null) Icon(icon, contentDescription = null, tint = if (isMain) ink else color, modifier = Modifier.size(28.dp)) else Canvas(Modifier.size(24.dp)) {
            val radius = size.minDimension / 2
            drawCircle(Color.White, radius)
            drawCircle(Neon.Obsidian, radius - 2.dp.toPx())
            drawCircle(Brush.radialGradient(listOf(lerp(color, Color.White, 0.3f), color, lerp(color, Color.Black, 0.45f)), center, radius), radius - 3.dp.toPx())
            drawOval(Color.White, Offset(size.width * 0.28f, size.height * 0.2f), Size(size.width * 0.34f, size.height * 0.2f), alpha = 0.8f)
        }
        Text(text.uppercase(), Modifier.weight(1f), ink, style = MaterialTheme.typography.titleMedium.copy(letterSpacing = MaterialTheme.typography.labelLarge.letterSpacing))
        if (!detail.isNullOrEmpty()) Text(detail.uppercase(), color = if (isMain) ink else Neon.Solar, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
    }
}

/** Beads around it, over its edge. They go around slowly. What is inside needs some room. */
@Composable
fun Modifier.beadFrame(corner: Dp = 16.dp): Modifier {
    val turn = rememberTurn()
    return drawWithCache {
        val bead = 5.dp.toPx()
        val edge = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(bead / 2), CornerRadius(corner.toPx() - bead / 2))) }
        val around = PathMeasure().apply { setPath(edge, true) }.length
        // A whole number of them, or two would be one over the other where it ends
        val every = around / (around / (bead * 1.25f)).toInt().coerceAtLeast(1)
        val row = Stroke(bead, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, every - 0.01f)))
        val shine = Stroke(bead * 0.32f, cap = StrokeCap.Round, pathEffect = row.pathEffect)
        val stripes = bead * 1.6f * Beads.size
        onDrawWithContent {
            drawContent()
            val from = stripes * 15 * turn.value
            drawPath(edge, Neon.Obsidian, style = Stroke(bead * 1.5f))
            drawPath(edge, Brush.linearGradient(Beads + Beads.first(), Offset(from, from), Offset(from + stripes, from + stripes), TileMode.Repeated), style = row)
            drawContext.canvas.save()
            drawContext.canvas.translate(-bead * 0.14f, -bead * 0.16f)
            drawPath(edge, Color.White, alpha = 0.75f, style = shine)
            drawContext.canvas.restore()
        }
    }
}

/** A row of beads as wide as it can be. Only the first ones are lit, from cold to hot if they have no [color]. */
fun DrawScope.drawBeadRow(fraction: Float, color: Color? = null) {
    val radius = size.height * 0.42f
    val count = (size.width / (size.height * 1.02f)).toInt().coerceAtLeast(2)
    val every = (size.width - 2 * radius) / (count - 1)
    // Neither empty nor full before it is
    val lit = if (fraction <= 0f) 0 else if (fraction >= 1f) count else (fraction * count).roundToInt().coerceIn(1, count - 1)
    for (at in 0 until count) {
        val center = Offset(radius + every * at, size.height / 2)
        if (at < lit) drawBead(center, radius, color ?: fillColor(at / (count - 1f)))
        else {
            drawCircle(Color(0xFF1C1028), radius, center)
            drawCircle(Quiet, radius, center, style = Stroke(1.dp.toPx()))
        }
    }
}

/** The color of [FillGradient] there, from 0 to 1. The first one is too dark alone. */
private fun fillColor(part: Float): Color {
    val place = part.coerceIn(0f, 1f) * (FillGradient.size - 2) + 1
    val from = place.toInt().coerceAtMost(FillGradient.size - 2)
    return lerp(FillGradient[from], FillGradient[from + 1], place - from)
}

/** Each row of a list that can be touched. */
@Composable
fun Modifier.neonRow(isEnabled: Boolean = true, onClick: () -> Unit): Modifier {
    val touches = remember { MutableInteractionSource() }
    val isPressed by touches.collectIsPressedAsState()
    val light by animateFloatAsState(if (isPressed) 1f else 0f, tween(150), label = "row")
    val shape = RoundedCornerShape(12.dp)
    return fillMaxWidth().clip(shape).drawBehind { drawRow(light) }.clickable(touches, LocalIndication.current, isEnabled, role = Role.Button, onClick = onClick)
}

/** A bead that goes from one side to the other. */
@Composable
internal fun NeonSwitch(isOn: Boolean) {
    val part by animateFloatAsState(if (isOn) 1f else 0f, tween(180), label = "switch")
    Canvas(Modifier.size(54.dp, 28.dp)) {
        val line = 2.dp.toPx()
        val corner = CornerRadius(size.height / 2)
        val edge = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(line / 2), corner)) }
        if (part > 0f) drawGlow(edge, Neon.Turquoise, part)
        drawPath(edge, Track)
        drawPath(edge, lerp(Quiet, Neon.Turquoise, part), style = Stroke(line))
        val radius = 10.dp.toPx()
        val center = Offset(size.height / 2 + (size.width - size.height) * part, size.height / 2)
        if (part > 0f) drawCircle(Brush.radialGradient(listOf(Neon.Green.copy(alpha = 0.6f * part), Color.Transparent), center, radius * 1.6f), radius * 1.6f, center)
        drawCircle(Color.White, radius, center)
        drawBead(center, radius - line, lerp(Neon.Crimson, Neon.Green, part))
    }
}

internal fun DrawScope.drawNeonThumb() {
    val radius = 11.dp.toPx()
    for ((more, alpha) in listOf(6f to 0.12f, 4f to 0.18f, 2f to 0.3f)) drawCircle(Neon.Turquoise, radius + more.dp.toPx(), alpha = alpha)
    drawCircle(Neon.Peyote, radius)
    drawCircle(Color.White, radius - 3.dp.toPx())
}

/** @param lit which part of it, from 0 to 1 */
internal fun DrawScope.drawNeonTrack(lit: ClosedFloatingPointRange<Float>) {
    val tall = 8.dp.toPx()
    val brush = Brush.horizontalGradient(FillGradient, 0f, size.width)
    val top = center.y - tall / 2
    drawRoundRect(Color(0xFF1C1028), Offset(0f, top), Size(size.width, tall), CornerRadius(tall / 2))
    drawRoundRect(Quiet, Offset(0f, top), Size(size.width, tall), CornerRadius(tall / 2), style = Stroke(1.dp.toPx()))
    drawRoundRect(brush, Offset(size.width * lit.start, top), Size(size.width * (lit.endInclusive - lit.start), tall), CornerRadius(tall / 2))
}

/** The figure of something in a ring of beads. */
internal fun DrawScope.drawNeonBadge(which: Int, isQuiet: Boolean) {
    val color = if (isQuiet) Quiet else BadgeColors[which % BadgeColors.size]
    val radius = size.minDimension / 2
    val bead = radius * 0.13f
    drawCircle(Neon.Obsidian, radius)
    if (!isQuiet) drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.4f), Color.Transparent), center, radius), radius)
    for (at in 0 until 18) {
        val angle = at * 2f * PI.toFloat() / 18
        drawBead(center + Offset(cos(angle), sin(angle)) * (radius - bead), bead, if (isQuiet || at % 3 != 0) color else Color.White)
    }
    val motif = Motif.of(which)
    val side = size.minDimension * 0.5f
    drawPath(motif.path(side).apply { translate(center) }, lerp(color, Color.White, 0.25f))
    drawMotifDetail(motif, center, side, Neon.Obsidian)
}

/** Counts it while it is open, so what is behind is blurred. */
@Composable
fun WindowOver() {
    val backstage = LocalBackstage.current
    DisposableEffect(backstage) {
        backstage.windows++
        onDispose { backstage.windows-- }
    }
}

val WindowShade = Color(0xD105020A)

/** What comes from under the screen, in any of the styles. Only this one has a [title], in the [color] of what it is for. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, color: Color, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    WindowOver()
    ModalBottomSheet(
        onDismiss, sheetState = state, scrimColor = WindowShade, containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(Modifier.fillMaxWidth(), Alignment.TopCenter) {
                BeadLine()
                BottomSheetDefaults.DragHandle(Modifier.padding(top = 8.dp), color = Neon.Turquoise)
            }
        }
    ) {
        val scope = rememberCoroutineScope()
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            val style = MaterialTheme.typography.headlineMedium.copy(shadow = Shadow(color.copy(alpha = 0.7f), blurRadius = 24f))
            Text(title.uppercase(), Modifier.weight(1f).semantics { heading() }, color, style = style)
            RoundButton(Icons.Outlined.Close, stringResource(R.string.close)) { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
        }
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(color.copy(alpha = 0.4f)))
        content()
    }
}

/** Behind a whole screen: a sacred web that turns, the eye of god in its middle, and beads that float. With less [power] where there is more to read. */
@Composable
fun SacredBackground(power: Float = 1f) = BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
    val turn = rememberTurn()
    val wide = maxOf(maxWidth, maxHeight) * 0.95f
    // It is drawn once, and then only turned
    Canvas(Modifier.requiredSize(wide).graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        rotationZ = turn.value * 360f
        alpha = 0.34f * power
    }) { drawWeb() }
    Canvas(Modifier.requiredSize(wide).graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        alpha = 0.22f * power
    }) { drawEyeOfGod() }
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val shade = Brush.radialGradient(0.3f to Color.Transparent, 0.85f to Neon.Obsidian.copy(alpha = 0.85f), 1f to Neon.Obsidian, center = size.run { Offset(width / 2, height / 2) }, radius = size.maxDimension * 0.62f)
        onDrawBehind {
            drawRect(shade)
            drawFloating(turn.value)
        }
    })
}

private const val SPOKES = 16

private fun DrawScope.drawWeb() {
    val radius = size.minDimension / 2
    fun at(spoke: Int, part: Float) = (spoke * 2f * PI.toFloat() / SPOKES).let { center + Offset(cos(it), sin(it)) * (radius * part) }
    for (spoke in 0 until SPOKES) drawLine(Brush.radialGradient(listOf(Neon.Peyote, Neon.Turquoise), center, radius), center, at(spoke, 1f), 1.dp.toPx())
    val path = Path()
    for (ring in 1..9) {
        path.reset()
        val part = ring / 9f
        for (spoke in 0..SPOKES) {
            val to = at(spoke, part)
            // Each thread hangs a little to the middle
            val between = ((spoke - 0.5f) * 2f * PI.toFloat() / SPOKES).let { center + Offset(cos(it), sin(it)) * (radius * part * 0.88f) }
            if (spoke == 0) path.moveTo(to.x, to.y) else path.quadraticTo(between.x, between.y, to.x, to.y)
        }
        drawPath(path, listOf(Neon.Turquoise, Neon.Peyote, Neon.Solar)[ring % 3], style = Stroke(1.2.dp.toPx()))
        for (spoke in 0 until SPOKES step 2) drawBead(at(spoke, part), 2.4.dp.toPx(), Beads[(spoke / 2 + ring) % Beads.size])
    }
}

private fun DrawScope.drawEyeOfGod() {
    val path = Path()
    for (ring in 1..7) {
        val part = size.minDimension / 2 * ring / 7f
        path.reset()
        path.moveTo(center.x, center.y - part)
        path.lineTo(center.x + part, center.y)
        path.lineTo(center.x, center.y + part)
        path.lineTo(center.x - part, center.y)
        path.close()
        drawPath(path, Beads[ring % Beads.size], style = Stroke(2.dp.toPx(), pathEffect = if (ring % 2 == 0) PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())) else null))
    }
}

private const val FLOATING = 26

/** @param turn from 0 to 1. Each bead goes up a whole number of times in it */
private fun DrawScope.drawFloating(turn: Float) {
    for (bead in 0 until FLOATING) {
        // Scattered, but always the same
        val x = (bead * 0.618f) % 1f
        val y = ((bead * 0.377f) % 1f - turn * (2 + bead % 4)).mod(1f)
        val sway = sin((turn * (6 + bead % 5) + x) * 2f * PI.toFloat()) * 10.dp.toPx()
        drawBead(Offset(x * size.width + sway, y * size.height), (1.4f + bead % 3 * 0.7f).dp.toPx(), Beads[bead % Beads.size], alpha = 0.55f * sin(y * PI.toFloat()))
    }
}

/** Behind one of a few that can be chosen: lit in gold when it is the one. */
@Composable
internal fun Modifier.neonOption(isOn: Boolean, corner: Dp): Modifier {
    val light by animateFloatAsState(if (isOn) 1f else 0f, tween(200), label = "option")
    return drawWithCache {
        val line = 2.dp.toPx()
        val edge = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(line / 2), CornerRadius(minOf(corner.toPx(), size.minDimension / 2)))) }
        onDrawBehind {
            if (light > 0f) drawGlow(edge, Neon.Solar, light)
            drawPath(edge, Neon.Obsidian)
            drawPath(edge, lerp(Color.White.copy(alpha = 0.05f), Neon.Solar.copy(alpha = 0.2f), light))
            drawPath(edge, lerp(Quiet, Neon.Solar, light), style = Stroke(line))
        }
    }
}

/** A square of beads, with its mark when it is on, or a line when only a part is, which is [isPart]. What it is for is said beside it. */
@Composable
fun NeonCheck(isOn: Boolean, modifier: Modifier = Modifier, isPart: Boolean = false) {
    val part by animateFloatAsState(if (isOn) 1f else 0f, tween(150), label = "check")
    Canvas(modifier.size(22.dp)) {
        val line = 2.dp.toPx()
        val edge = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(line / 2), CornerRadius(4.dp.toPx()))) }
        if (part > 0f) drawGlow(edge, Neon.Green, part)
        drawPath(edge, lerp(Track, Neon.Green, part))
        drawPath(edge, lerp(Neon.Solar.copy(alpha = 0.6f), Color.White, part), style = Stroke(line))
        val mark = Path().apply {
            moveTo(center.x - size.width * 0.24f * part, center.y + size.height * 0.02f * part)
            lineTo(center.x - size.width * 0.06f * part, center.y + size.height * 0.2f * part)
            lineTo(center.x + size.width * 0.25f * part, center.y - size.height * 0.19f * part)
        }
        if (isPart) drawLine(Neon.Obsidian, center - Offset(size.width * 0.24f * part, 0f), center + Offset(size.width * 0.24f * part, 0f), 3.dp.toPx(), StrokeCap.Round)
        else if (part > 0f) drawPath(mark, Neon.Obsidian, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** One bead inside another, when it is the one that is chosen. */
@Composable
fun NeonRadio(isOn: Boolean, modifier: Modifier = Modifier) {
    val part by animateFloatAsState(if (isOn) 1f else 0f, tween(150), label = "radio")
    Canvas(modifier.size(22.dp)) {
        val line = 2.dp.toPx()
        val radius = (size.minDimension - line) / 2
        if (part > 0f) drawGlow(Path().apply { addOval(Rect(center, radius)) }, Neon.Turquoise, part)
        drawCircle(Track, radius)
        drawCircle(lerp(Neon.Turquoise.copy(alpha = 0.6f), Color.White, part), radius, style = Stroke(line))
        if (part > 0f) drawBead(center, 5.dp.toPx() * part, Neon.Solar)
    }
}

/** Behind what is written. Its edge shines while it has the focus. */
@Composable
internal fun Modifier.neonField(isFocused: Boolean): Modifier {
    val light by animateFloatAsState(if (isFocused) 1f else 0f, tween(200), label = "field")
    return drawWithCache {
        val line = 2.dp.toPx()
        fun edge(inset: Float) = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(inset), CornerRadius(10.dp.toPx() - inset))) }
        val outer = edge(line / 2)
        val inner = edge(line * 2)
        onDrawBehind {
            if (light > 0f) drawGlow(outer, Neon.Turquoise, light)
            drawPath(outer, Neon.Obsidian)
            if (light > 0f) drawPath(inner, Neon.Peyote, alpha = 0.2f * light, style = Stroke(line * 2))
            drawPath(outer, lerp(Neon.Solar.copy(alpha = 0.35f), Neon.Turquoise, light), style = Stroke(line))
        }
    }
}

private fun DrawScope.drawRow(light: Float) {
    val corner = CornerRadius(12.dp.toPx())
    drawRoundRect(Neon.Panel, cornerRadius = corner)
    drawRoundRect(Color.White, cornerRadius = corner, alpha = 0.05f)
    drawRoundRect(lerp(Color.White.copy(alpha = 0.14f), Neon.Turquoise, light), cornerRadius = corner, style = Stroke(2.dp.toPx()))
}

/** As a [neonRow], for what can't be touched. */
@Composable
fun Modifier.neonPanel(): Modifier = fillMaxWidth().drawBehind { drawRow(0f) }.padding(horizontal = 12.dp, vertical = 10.dp)

/** Around what goes together, with stitches of gold. */
@Composable
fun Modifier.neonCard(): Modifier = fillMaxWidth().drawWithCache {
    val line = 2.dp.toPx()
    val corner = CornerRadius(16.dp.toPx())
    val stitches = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())))
    onDrawBehind {
        drawRoundRect(Neon.Panel, cornerRadius = corner)
        drawRoundRect(Neon.Solar, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), corner, alpha = 0.5f, style = stitches)
    }
}.padding(16.dp)

/** For what is less than a [Choice]. The color of its edge fills it while it is touched. */
@Composable
fun SmallButton(text: String, modifier: Modifier = Modifier, color: Color = Neon.Turquoise, isEnabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    val touches = remember { MutableInteractionSource() }
    val isPressed by touches.collectIsPressedAsState()
    val edge = if (isEnabled) color else Quiet
    val ink = if (isPressed) Neon.Obsidian else if (isEnabled) Neon.Text else Neon.QuietText
    Row(
        modifier.heightIn(min = 48.dp).clip(CircleShape).background(if (isPressed) edge else Neon.Panel).border(2.dp, edge, CircleShape)
            .clickable(touches, LocalIndication.current, isEnabled, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp),
        Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically
    ) {
        Text(text, color = ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        if (icon != null) Icon(icon, contentDescription = null, tint = ink)
    }
}

/** Something that is known, as in the scoreboard of a game. */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) = Text(
    text.uppercase(), modifier.background(Neon.Panel, CircleShape).border(2.dp, color, CircleShape).padding(horizontal = 14.dp, vertical = 6.dp), color, style = MaterialTheme.typography.labelLarge
)

/** A gem as big as its place, in a ring of beads. */
fun Modifier.bigGem(color: Color): Modifier = drawWithCache {
    val sprite = Sprite.of(this, size) {
        val radius = size.minDimension / 2
        val bead = radius * 0.05f
        for (at in 0 until 48) (at * 2f * PI.toFloat() / 48).let { drawBead(center + Offset(cos(it), sin(it)) * (radius - bead * 1.2f), bead, Beads[at % Beads.size]) }
        drawCircle(Color.White, radius * 0.88f)
        drawCircle(Neon.Obsidian, radius * 0.86f)
        drawCircle(Brush.radialGradient(0f to lerp(color, Color.White, 0.35f), 0.75f to color, 1f to lerp(color, Color.Black, 0.35f), center = center, radius = radius * 0.83f), radius * 0.83f)
        drawOval(Color.White, Offset(center.x - radius * 0.42f, center.y - radius * 0.72f), Size(radius * 0.84f, radius * 0.24f), alpha = 0.45f)
    }
    onDrawBehind { with(sprite) { draw(center) } }
}

/** Between two rows: light that goes out at its end. */
@Composable
fun Divider() {
    Spacer(Modifier.fillMaxWidth().height(1.5.dp).drawBehind {
        drawRect(Brush.horizontalGradient(listOf(Neon.Turquoise.copy(alpha = 0.7f), Neon.Peyote.copy(alpha = 0.5f), Color.Transparent)))
    })
}

/** A row of beads that parts a screen. */
@Composable
fun BeadLine(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(6.dp).drawBehind { drawBeadRow(1f) })
}

/** The figure of something, to find it at a glance. It says nothing that isn't written beside it. */
@Composable
fun Badge(which: Int, size: Dp, modifier: Modifier = Modifier, isQuiet: Boolean = false) {
    Spacer(modifier.size(size).drawWithCache {
        val sprite = Sprite.of(this, this.size) { drawNeonBadge(which, isQuiet) }
        onDrawBehind { with(sprite) { draw(center) } }
    })
}
