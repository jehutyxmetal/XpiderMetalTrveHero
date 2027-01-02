package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.core.battle.Level
import com.jehutyx.apps.trvehero.core.battle.Strength
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.SegmentBar
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.components.neonPanel
import com.jehutyx.apps.trvehero.ui.game.said
import com.jehutyx.apps.trvehero.ui.theme.Neon
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringArrayResource
import com.jehutyx.apps.trvehero.core.battle.Known
import com.jehutyx.apps.trvehero.core.battle.Magic
import com.jehutyx.apps.trvehero.core.battle.Skill
import com.jehutyx.apps.trvehero.core.battle.Teaching
import com.jehutyx.apps.trvehero.ui.story.has

/** How each one of the band fights, and where it comes from. @param known what they have learned. Null without battles */
@Composable
internal fun StrengthSheet(band: Band, stars: Int, known: Known?, onDismiss: () -> Unit) = Sheet(stringResource(R.string.strength), Neon.Crimson, onDismiss) {
    val strength = Strength(stars, band.lineup, band.experience, band.fans)
    Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(24.dp), Arrangement.spacedBy(12.dp)) {
        Hint(stringResource(R.string.strength_why))
        if (known != null) Taught(known)
        for (post in Post.entries) MemberStrength(band, post, strength, known)
        val share = (strength.cheer * 100).roundToInt()
        Hint(if (share > 0) stringResource(R.string.strength_fans, share) else stringResource(R.string.strength_no_fans, Strength.FEWEST_FANS.toInt()))
    }
}

/** What the bosses teach to all, and who teaches what is missing. */
@Composable
private fun Taught(known: Known) = Column(Modifier.neonPanel().padding(vertical = 4.dp), Arrangement.spacedBy(6.dp)) {
    val bosses = stringArrayResource(R.array.boss_names)
    Text(stringResource(R.string.strength_learned), color = Neon.Text, style = MaterialTheme.typography.titleMedium)
    for (one in Teaching.entries) {
        val name = stringResource(when (one) {
            Teaching.SECOND -> R.string.strength_step_2
            Teaching.FIFTH -> R.string.strength_fifth
            Teaching.THIRD -> R.string.strength_step_3
            Teaching.EDGE -> R.string.strength_step_4
        })
        if (known.has(one)) Text(stringResource(R.string.strength_known, name), color = Neon.Green, style = MaterialTheme.typography.bodyMedium) else Hint(stringResource(R.string.strength_taught_by, name, bosses[one.boss.ordinal]))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberStrength(band: Band, post: Post, strength: Strength, known: Known?) = Column(Modifier.neonPanel().padding(vertical = 4.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp)) {
    val stats = strength.of(post)
    val member = band.lineup.of(post)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(member.name, Modifier.weight(1f), color = Neon.Text, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.strength_level, strength.level(post)), color = Neon.Solar, style = MaterialTheme.typography.labelLarge)
    }
    Hint("${post.said()} · ${member.tool.said(member.evolution)} · ${member.element.said()}")
    SegmentBar({ Level.progress(band.experience[post] ?: 0) }, blocks = 20, color = Neon.Solar)
    val level = strength.level(post)
    Hint(if (level == Level.LAST) stringResource(R.string.strength_last) else stringResource(R.string.strength_next, Level.from(level + 1) - (band.experience[post] ?: 0)))
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.strength_life, stats.life), color = Neon.Green, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.strength_attack, stats.attack), color = Neon.Marigold, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.strength_energy, stats.energy), color = Neon.Peyote, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.strength_magic, stats.magic), color = Neon.Turquoise, style = MaterialTheme.typography.labelLarge)
    }
    if (known == null) return@Column
    val magics = stringArrayResource(R.array.magic_names)
    val skills = stringArrayResource(R.array.skill_names)
    Hint(stringResource(R.string.strength_magics, Magic.of(member.element).filter(known::has).sortedBy { it.step }.joinToString(", ") { magics[it.ordinal] }))
    val learned = known.skills[post].orEmpty()
    if (learned.isNotEmpty()) Hint(stringResource(R.string.strength_skills, learned.joinToString(", ") { skills[it.ordinal] }))
    Skill.of(member.tool).firstOrNull { it !in learned }?.let { Hint(stringResource(R.string.strength_next_skill, stringResource(Skill.placeOf(post, it.step).label))) }
}
