package com.jehutyx.apps.trvehero.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.ui.game.label
import com.jehutyx.apps.trvehero.ui.theme.Motif
import com.jehutyx.apps.trvehero.ui.theme.Yarns
import com.jehutyx.apps.trvehero.ui.theme.drawGreca
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.map

/** A round button with only an icon, as the one that goes back. */
@Composable
fun RoundButton(icon: ImageVector, name: String, modifier: Modifier = Modifier, isEnabled: Boolean = true, onClick: () -> Unit) = IconButton(
    onClick, modifier.size(48.dp).then(if (isYarn) Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape) else Modifier), isEnabled,
    IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer, disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer)
) { Icon(icon, contentDescription = name, modifier = Modifier.size(20.dp)) }

/** What is at the top of each screen. It says where one is, and leaves the size to what is under it. */
@Composable
fun PageTop(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack, end: @Composable () -> Unit = {}) = Row(
    modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically
) {
    RoundButton(icon, stringResource(if (icon == Icons.AutoMirrored.Outlined.ArrowBack) R.string.back else R.string.close), onClick = onBack)
    Text(title.uppercase(), Modifier.weight(1f).semantics { heading() }, MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
    end()
}

/** A page with its top. It is not wider than what is read well. */
@Composable
fun Page(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) = Column(
    Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally
) {
    PageTop(title, onBack)
    GrecaLine(Modifier.widthIn(max = 640.dp).padding(horizontal = 24.dp, vertical = 4.dp))
    LazyColumn(Modifier.widthIn(max = 640.dp).weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp), content = content)
}

/** The one thing that is seen first in a screen, in dots. As big as it fits. */
@Composable
fun Hero(text: String, modifier: Modifier = Modifier, unit: String? = null, size: Int = 72, color: Color = MaterialTheme.colorScheme.primary) = BoxWithConstraints(modifier) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.displayLarge.copy(fontSize = size.sp, lineHeight = (size * 0.9f).sp)
    val room = constraints.maxWidth
    // With a big text it could be cut
    val fit = remember(text, style, room) { (room / measurer.measure(text, style, softWrap = false).size.width.coerceAtLeast(1).toFloat()).coerceAtMost(1f) }
    Column {
        Text(text, color = color, softWrap = false, style = style.copy(fontSize = style.fontSize * fit, lineHeight = style.lineHeight * fit))
        if (unit != null) Label(unit, Modifier.padding(top = 4.dp))
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Text(text.uppercase(), modifier, color, style = MaterialTheme.typography.labelMedium)

@Composable
fun Label(@StringRes text: Int, modifier: Modifier = Modifier) = Label(stringResource(text), modifier)

/** What explains something, under it. */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) = Text(text, modifier, MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

/** A button as wide as the screen. [detail] is at its other end. */
@Composable
fun Choice(text: String, modifier: Modifier = Modifier, isMain: Boolean = false, detail: String? = null, onClick: () -> Unit) {
    val wide = modifier.fillMaxWidth().heightIn(min = 52.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (detail == null) Text(text.uppercase(), textAlign = TextAlign.Center)
        else {
            Text(text.uppercase(), Modifier.weight(1f))
            Text(detail.uppercase(), Modifier.padding(start = 12.dp), LocalContentColor.current.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
        }
    }
    if (isYarn) {
        val colors = MaterialTheme.colorScheme
        return Button(
            onClick, wide.yarnPill(if (isMain) MainBands else OtherBands, if (isMain) colors.primary else colors.surfaceContainer),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = if (isMain) colors.onPrimary else colors.onSurface), content = content
        )
    }
    if (isMain) Button(onClick, wide, content = content) else OutlinedButton(onClick, wide, content = content)
}

/** Goes somewhere else. Less than a [Choice]. */
@Composable
fun LinkRow(text: String, modifier: Modifier = Modifier, detail: String? = null, onClick: () -> Unit) = Column(modifier.clickable(role = Role.Button, onClick = onClick)) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        if (detail != null) Text(detail, style = MaterialTheme.typography.labelLarge)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
    Divider()
}

/** A name and its value. */
@Composable
fun Figure(name: String, value: String, modifier: Modifier = Modifier) = Column(modifier) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Label(name, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
    Divider()
}

/** One of a few. One over the other when they don't fit side by side. */
@Composable
fun <T> Segments(all: List<T>, chosen: T, labelOf: @Composable (T) -> String, modifier: Modifier = Modifier, onChoose: (T) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val labels = all.map { labelOf(it).uppercase() }
    val room = constraints.maxWidth / all.size - with(LocalDensity.current) { 12.dp.roundToPx() }
    val fits = remember(labels, style, room) { labels.all { measurer.measure(it, style, softWrap = false).size.width <= room } }
    val shape = RoundedCornerShape(if (fits) 24.dp else 16.dp)
    val frame = Modifier.fillMaxWidth().clip(shape).border(1.dp, MaterialTheme.colorScheme.outline, shape).selectableGroup()
    val each: @Composable (Int, Modifier) -> Unit = { index, place ->
        val isOn = all[index] == chosen
        val back by animateColorAsState(if (isOn) MaterialTheme.colorScheme.primary else Color.Transparent, tween(200), label = "segment")
        Box(place.drawBehind { drawRect(back) }.selectable(isOn, role = Role.RadioButton) { onChoose(all[index]) }.heightIn(min = 48.dp).padding(horizontal = 6.dp), Alignment.Center) {
            Text(labels[index], color = if (isOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, style = style, textAlign = TextAlign.Center)
        }
    }
    if (fits) Row(frame) { all.indices.forEach { each(it, Modifier.weight(1f)) } } else Column(frame) { all.indices.forEach { each(it, Modifier.fillMaxWidth()) } }
}

/** One of many, which go on in the next line. */
@Composable
fun SelectableChip(isSelected: Boolean, label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.heightIn(min = 48.dp).selectable(isSelected, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = onClick), Alignment.Center
    ) {
        Text(
            label.uppercase(),
            Modifier.clip(CircleShape).background(if (isSelected) colors.primary else Color.Transparent).border(1.dp, if (isSelected) colors.primary else colors.outline, CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            if (isSelected) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, maxLines = 1
        )
    }
}

/** On or off, with what it does. */
@Composable
fun Toggle(title: String, explanation: String, isOn: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(isOn, role = Role.Switch, onValueChange = onChange).heightIn(min = 56.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically
) {
    Column(Modifier.weight(1f)) {
        Text(title)
        Hint(explanation)
    }
    val colors = MaterialTheme.colorScheme
    Switch(
        isOn, onCheckedChange = null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onPrimary, checkedTrackColor = colors.primary, checkedBorderColor = colors.primary,
            uncheckedThumbColor = colors.onSurfaceVariant, uncheckedTrackColor = Color.Transparent, uncheckedBorderColor = colors.outline
        )
    )
}

/** How much of the whole, in blocks. With [said] for a screen reader, unless a number beside it says it. */
@Composable
fun SegmentBar(fraction: () -> Float, modifier: Modifier = Modifier, blocks: Int = 32, color: Color? = null, said: String? = null) {
    val rest = MaterialTheme.colorScheme.outline
    val usual = MaterialTheme.colorScheme.primary
    // One with its own color says something with it
    val hasGreca = isYarn && color == null
    val path = remember { Path() }
    val reading = if (said == null) Modifier.clearAndSetSemantics {} else Modifier.semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(fraction().coerceIn(0f, 1f), 0f..1f)
        contentDescription = said
    }
    Spacer(modifier.then(reading).fillMaxWidth().height(if (hasGreca) 14.dp else 8.dp).drawBehind {
        if (hasGreca) drawGreca(path, fraction(), Offset.Zero, size, Yarns.heat, Yarns.Purple.deep) else drawBlocks(fraction(), blocks, color ?: usual, rest)
    })
}

fun DrawScope.drawBlocks(fraction: Float, blocks: Int, color: Color, rest: Color) {
    val gap = 2.dp.toPx()
    val width = (size.width - gap * (blocks - 1)) / blocks
    // Neither empty nor full before it is
    val lit = if (fraction <= 0f) 0 else if (fraction >= 1f) blocks else (fraction * blocks).roundToInt().coerceIn(1, blocks - 1)
    for (block in 0 until blocks) drawRect(if (block < lit) color else rest, Offset(block * (width + gap), 0f), Size(width, size.height))
}

/** What is being done, how much of it, and nothing else. */
@Composable
fun Working(text: String, progress: () -> Float, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Hero("${(progress() * 100).roundToInt().coerceIn(0, 100)}", unit = "%")
    SegmentBar(progress, said = text)
    Label(text)
}

/** A thin line and a round thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineSlider(value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier) = Slider(
    value, onChange, modifier, valueRange = range, thumb = { LineThumb() },
    track = { state -> Line { 0f..(state.value - range.start) / (range.endInclusive - range.start) } }
)

@Composable
fun LineThumb(modifier: Modifier = Modifier) = Box(modifier.size(20.dp).background(MaterialTheme.colorScheme.primary, CircleShape).then(if (isYarn) Modifier.border(4.dp, Yarns.Pink.base, CircleShape) else Modifier))

/** @param lit which part of it, from 0 to 1 */
@Composable
fun Line(lit: () -> ClosedFloatingPointRange<Float>) {
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        val part = lit()
        drawLine(off, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx())
        drawLine(on, Offset(size.width * part.start, center.y), Offset(size.width * part.endInclusive, center.y), 2.dp.toPx())
    }
}

/** Stars that were won, of five. */
@Composable
fun Stars(count: Int, said: String, modifier: Modifier = Modifier, size: Dp = 16.dp) = OfFive(count, said, modifier, size) { center, isOn, color, isYarn ->
    if (isYarn) {
        // One inside another, or only the edge of one that is not won
        if (isOn) for ((part, yarn) in listOf(1f to Yarns.Pink.base, 0.74f to Yarns.Yellow.base, 0.36f to Yarns.Cream)) drawPath(Motif.STAR.path(size.toPx() * part).apply { translate(center) }, yarn)
        else drawPath(Motif.STAR.path(size.toPx() * 0.9f).apply { translate(center) }, Yarns.Purple.base, style = Stroke(1.dp.toPx()))
        return@OfFive
    }
    val path = Path()
    for (corner in 0 until 10) {
        val reach = size.toPx() * if (corner % 2 == 0) 0.5f else 0.22f
        val angle = (corner * 36 - 90) * PI.toFloat() / 180
        val x = center.x + cos(angle) * reach
        val y = center.y + sin(angle) * reach
        if (corner == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, style = if (isOn) Fill else Stroke(1.dp.toPx()))
}

/** How hard it is, of five. */
@Composable
fun Level(count: Int, said: String, modifier: Modifier = Modifier) = OfFive(count, said, modifier, 8.dp) { center, isOn, color, _ ->
    drawCircle(color, if (isOn) 4.dp.toPx() else 1.5.dp.toPx(), center)
}

@Composable
private fun OfFive(count: Int, said: String, modifier: Modifier, size: Dp, draw: DrawScope.(Offset, Boolean, Color, Boolean) -> Unit) {
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.onSurfaceVariant
    val isYarn = isYarn
    Canvas(modifier.size(size * 5 + 4.dp * 4, size).clearAndSetSemantics { contentDescription = said }) {
        for (place in 0 until 5) draw(Offset(place * (size + 4.dp).toPx() + size.toPx() / 2, center.y), place < count, if (place < count) on else off, isYarn)
    }
}

/** Where the places have a fixed size, or what is drawn matters more, the text grows only up to [most]. */
@Composable
fun SmallerText(most: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(most)), content)
}
