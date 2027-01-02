package com.jehutyx.apps.trvehero.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.map

/** A round button with only an icon, as the one that goes back. Its [name] is seen when it is held. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundButton(icon: ImageVector, name: String, modifier: Modifier = Modifier, isEnabled: Boolean = true, color: Color = colorOf(icon), onClick: () -> Unit) {
    val back = color.copy(alpha = 0.2f).compositeOver(Neon.Obsidian)
    TooltipBox(TooltipDefaults.rememberPlainTooltipPositionProvider(), { PlainTooltip(containerColor = Neon.Panel, contentColor = Neon.Text) { Text(name) } }, rememberTooltipState(), modifier) { IconButton(
        onClick, Modifier.size(48.dp).then(Modifier.border(2.dp, color.copy(alpha = if (isEnabled) 1f else 0.4f), CircleShape)), isEnabled,
        IconButtonDefaults.iconButtonColors(containerColor = back, disabledContainerColor = back)
    ) { Icon(icon, contentDescription = name, modifier = Modifier.size(20.dp)) } }
}

/** Red is for leaving. */
private fun colorOf(icon: ImageVector) = if (icon == Icons.Outlined.Close || icon == Icons.AutoMirrored.Outlined.ArrowBack) Neon.Crimson else Neon.Turquoise

/** What is at the top of each screen. It says where one is, and leaves the size to what is under it. */
@Composable
fun PageTop(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack, end: @Composable () -> Unit = {}) = Row(
    modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically
) {
    RoundButton(icon, stringResource(if (icon == Icons.AutoMirrored.Outlined.ArrowBack) R.string.back else R.string.close), onClick = onBack)
    val style = MaterialTheme.typography.headlineMedium.lit()
    Text(title.uppercase(), Modifier.weight(1f).semantics { heading() }, style = style, maxLines = 2, overflow = TextOverflow.Ellipsis)
    end()
}

/** A page with its top. It is not wider than what is read well. The [footer] stays at the bottom, always in sight. */
@Composable
fun Page(title: String, onBack: () -> Unit, end: @Composable () -> Unit = {}, footer: (@Composable ColumnScope.() -> Unit)? = null, content: LazyListScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    SacredBackground(power = 0.6f)
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        PageTop(title, onBack, end = end)
        BeadLine(Modifier.widthIn(max = 640.dp).padding(horizontal = 24.dp, vertical = 4.dp))
        LazyColumn(Modifier.widthIn(max = 640.dp).weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp), content = content)
        if (footer != null) Footer(Modifier.widthIn(max = 640.dp).padding(horizontal = 24.dp), footer)
    }
}

/** What is always in sight under what is scrolled, parted from it with beads. */
@Composable
fun Footer(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
    BeadLine()
    content()
}

/** The one thing that is seen first in a screen. As big as it fits. */
@Composable
fun Hero(text: String, modifier: Modifier = Modifier, unit: String? = null, size: Int = 72) = BoxWithConstraints(modifier) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.displayLarge.copy(fontSize = size.sp, lineHeight = (size * 0.9f).sp).lit()
    val room = constraints.maxWidth
    // With a big text it could be cut
    val fit = remember(text, style, room) { (room / measurer.measure(text, style, softWrap = false).size.width.coerceAtLeast(1).toFloat()).coerceAtMost(1f) }
    Column {
        Text(text, softWrap = false, style = style.copy(fontSize = style.fontSize * fit, lineHeight = style.lineHeight * fit))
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

/** A button as wide as the screen. [detail] is at its other end, and [color] says what it is for: green to play or accept, unless it says otherwise. */
@Composable
fun Choice(
    text: String, modifier: Modifier = Modifier, isMain: Boolean = false, detail: String? = null, color: Color = if (isMain) Neon.Green else Neon.Turquoise,
    icon: ImageVector? = null, onClick: () -> Unit
) = NeonButton(text, color, isMain, detail, icon, modifier, onClick)

/** One of the things of an [ActionRow]. */
class Action(val icon: ImageVector, val name: String, val color: Color = Neon.Turquoise, val isEnabled: Boolean = true, val onClick: () -> Unit)

/** What can be done besides the main thing: an icon for each one, side by side, with its name under it. */
@Composable
fun ActionRow(actions: List<Action>, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
    for (action in actions) Column(
        Modifier.weight(1f).alpha(if (action.isEnabled) 1f else 0.5f).clip(RoundedCornerShape(12.dp)).clickable(action.isEnabled, role = Role.Button, onClick = action.onClick).padding(vertical = 6.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally
    ) {
        val back = action.color.copy(alpha = 0.2f).compositeOver(Neon.Obsidian)
        Box(Modifier.size(52.dp).background(back, CircleShape).border(2.dp, action.color, CircleShape), Alignment.Center) {
            Icon(action.icon, contentDescription = null, tint = Neon.Text, modifier = Modifier.size(26.dp))
        }
        // Five of them have to fit
        val style = MaterialTheme.typography.labelMedium.let { if (actions.size > 4) it.copy(fontSize = it.fontSize * 0.84f) else it }.copy(letterSpacing = 0.sp)
        SmallerText(1.3f) { Text(action.name, color = Neon.Text, style = style, textAlign = TextAlign.Center) }
    }
}

/** Goes somewhere else. Less than a [Choice]. */
@Composable
fun LinkRow(text: String, modifier: Modifier = Modifier, detail: String? = null, color: Color = Neon.Turquoise, onClick: () -> Unit) = Row(
    modifier.padding(vertical = 4.dp).neonRow(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically
) {
    Text(text, Modifier.weight(1f), Neon.Text)
    if (detail != null) Text(detail, color = Neon.Solar, style = MaterialTheme.typography.labelLarge)
    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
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
    val room = constraints.maxWidth / all.size - with(LocalDensity.current) { 14.dp.roundToPx() }
    val fits = remember(labels, style, room) { labels.all { measurer.measure(it, style, softWrap = false).size.width <= room } }
    val option: @Composable (Int, Modifier) -> Unit = { index, place ->
        val isOn = all[index] == chosen
        Box(
            place.neonOption(isOn, 10.dp).clip(RoundedCornerShape(10.dp)).selectable(isOn, role = Role.RadioButton) { onChoose(all[index]) }.heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 6.dp),
            Alignment.Center
        ) { Text(labels[index], color = if (isOn) Neon.Solar else Neon.QuietText, style = style, textAlign = TextAlign.Center) }
    }
    val group = Modifier.fillMaxWidth().selectableGroup()
    val gap = Arrangement.spacedBy(6.dp)
    if (fits) Row(group, gap) { all.indices.forEach { option(it, Modifier.weight(1f)) } } else Column(group, gap) { all.indices.forEach { option(it, Modifier.fillMaxWidth()) } }
}

/** One of many, which go on in the next line. */
@Composable
fun SelectableChip(isSelected: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).selectable(isSelected, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = onClick), Alignment.Center
    ) {
        Text(
            label.uppercase(),
            Modifier.neonOption(isSelected, 24.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            if (isSelected) Neon.Solar else Neon.QuietText, style = MaterialTheme.typography.labelMedium, maxLines = 1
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
    NeonSwitch(isOn)
}

/** How much of the whole, in beads, or in blocks if it has a [color]. With [said] for a screen reader, unless a number beside it says it. */
@Composable
fun SegmentBar(fraction: () -> Float, modifier: Modifier = Modifier, blocks: Int = 32, color: Color? = null, said: String? = null) {
    val rest = MaterialTheme.colorScheme.outline
    val usual = MaterialTheme.colorScheme.primary
    // One with its own color says something with it
    val hasBeads = color == null
    val reading = if (said == null) Modifier.clearAndSetSemantics {} else Modifier.semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(fraction().coerceIn(0f, 1f), 0f..1f)
        contentDescription = said
    }
    Spacer(modifier.then(reading).fillMaxWidth().height(if (hasBeads) 14.dp else 8.dp).drawBehind {
        if (hasBeads) drawBeadRow(fraction()) else drawBlocks(fraction(), blocks, color ?: usual, rest)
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

/** A line with the colors of the neon, and a round thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineSlider(value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier) = Slider(
    value, onChange, modifier, valueRange = range, thumb = { LineThumb() },
    track = { state -> Line { 0f..(state.value - range.start) / (range.endInclusive - range.start) } }
)

@Composable
fun LineThumb(modifier: Modifier = Modifier) = Spacer(modifier.size(22.dp).drawBehind { drawNeonThumb() })

/** @param lit which part of it, from 0 to 1 */
@Composable
fun Line(lit: () -> ClosedFloatingPointRange<Float>) = Canvas(Modifier.fillMaxWidth().height(20.dp)) { drawNeonTrack(lit()) }

/** Stars that were won, of five. */
@Composable
fun Stars(count: Int, said: String, modifier: Modifier = Modifier, size: Dp = 16.dp) = OfFive(count, said, modifier, size) { center, isOn, _ ->
    // One inside another, or only the edge of one that is not won
    if (isOn) for ((part, light) in listOf(1f to Neon.Marigold, 0.78f to Neon.Solar, 0.36f to Color.White)) drawPath(Motif.STAR.path(size.toPx() * part).apply { translate(center) }, light)
    else drawPath(Motif.STAR.path(size.toPx() * 0.9f).apply { translate(center) }, Color(0xFF6B7280), style = Stroke(1.dp.toPx()))
}

/** How hard it is, of five. */
@Composable
fun Level(count: Int, said: String, modifier: Modifier = Modifier) = OfFive(count, said, modifier, 8.dp) { center, isOn, color ->
    drawCircle(color, if (isOn) 4.dp.toPx() else 1.5.dp.toPx(), center)
}

@Composable
private fun OfFive(count: Int, said: String, modifier: Modifier, size: Dp, draw: DrawScope.(Offset, Boolean, Color) -> Unit) {
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.size(size * 5 + 4.dp * 4, size).clearAndSetSemantics { contentDescription = said }) {
        for (place in 0 until 5) draw(Offset(place * (size + 4.dp).toPx() + size.toPx() / 2, center.y), place < count, if (place < count) on else off)
    }
}

/** Where the places have a fixed size, or what is drawn matters more, the text grows only up to [most]. */
@Composable
fun SmallerText(most: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(most)), content)
}
