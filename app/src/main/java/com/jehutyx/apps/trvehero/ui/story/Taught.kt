package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Known
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Skill
import com.jehutyx.apps.trvehero.core.battle.Teaching
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.ui.components.Choice
import com.jehutyx.apps.trvehero.ui.components.neonCard
import com.jehutyx.apps.trvehero.ui.game.color
import com.jehutyx.apps.trvehero.ui.game.icon
import com.jehutyx.apps.trvehero.ui.theme.Neon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset

/** Something that one of the band can do now. */
internal class Lesson(val who: String, val name: String, val hint: String, val icon: ImageVector, val color: Color)

internal fun Known.has(teaching: Teaching): Boolean = teaching.step?.let { it in steps } ?: hasFifth

/** What the boss of this battle teaches, when the band didn't know it. */
internal fun StoryState.teachingOf(battle: Battle): Teaching? = battle.others.firstNotNullOfOrNull { Teaching.of(bossOf(battle, it.id)) }?.takeIf { !battle.known.has(it) }

/** What each one does with what a boss taught to all. */
@Composable
internal fun lessonsOf(band: Band, teaching: Teaching): List<Lesson> {
    val magics = stringArrayResource(R.array.magic_names)
    val hints = stringArrayResource(R.array.magic_hints)
    val fifths = stringArrayResource(R.array.fifth_names)
    return Post.entries.map { post ->
        val member = band.lineup.of(post)
        val magic = Magic.of(member.element).find { it.step == teaching.step }
        Lesson(member.name, magic?.let { magics[it.ordinal] } ?: fifths[member.element.ordinal], magic?.let { hints[it.ordinal] }.orEmpty(), member.element.icon, member.element.color)
    }
}

@Composable
internal fun lessonsOf(band: Band, skills: List<Pair<Post, Skill>>): List<Lesson> {
    val names = stringArrayResource(R.array.skill_names)
    val hints = stringArrayResource(R.array.skill_hints)
    return skills.map { (post, skill) -> Lesson(band.lineup.of(post).name, names[skill.ordinal], hints[skill.ordinal], SkillIcon, Neon.Solar) }
}

/** What the band has just learned, over all the rest. @param from why */
@Composable
internal fun Taught(from: String, lessons: List<Lesson>, more: String? = null, modifier: Modifier = Modifier, onNext: () -> Unit) = Box(modifier.fillMaxSize().drawBehind { drawRect(Neon.Obsidian, Offset(-size.width, -size.height), size * 3f, 0.88f) }.pointerInput(Unit) { detectTapGestures { } }.safeDrawingPadding().padding(16.dp), Alignment.Center) {
    Column(Modifier.widthIn(max = 560.dp).neonCard(), Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.taught_title), Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, Neon.Solar, style = MaterialTheme.typography.titleLarge)
        Text(from, color = Neon.QuietText)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
            if (more != null) Text(more, color = Neon.Text)
            for (one in lessons) Row(Modifier.semantics(mergeDescendants = true) { }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Icon(one.icon, null, Modifier.size(26.dp), one.color)
                Column(Modifier.weight(1f)) {
                    Text(one.name, color = one.color, style = MaterialTheme.typography.titleMedium)
                    Text(if (one.hint.isEmpty()) one.who else "${one.who} · ${one.hint}", color = Neon.Text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Choice(stringResource(R.string.story_next), isMain = true, icon = Icons.Outlined.PlayArrow, onClick = onNext)
    }
}
