package com.jehutyx.apps.trvehero.ui.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Boss
import com.jehutyx.apps.trvehero.core.battle.Meddler
import com.jehutyx.apps.trvehero.core.battle.Prize
import com.jehutyx.apps.trvehero.core.battle.Rival
import com.jehutyx.apps.trvehero.core.battle.Strength
import com.jehutyx.apps.trvehero.core.career.Band
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.Script
import com.jehutyx.apps.trvehero.core.story.Step
import com.jehutyx.apps.trvehero.core.story.StoryProgress
import com.jehutyx.apps.trvehero.data.career.CareerRepository
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.data.story.StoryRepository
import com.jehutyx.apps.trvehero.player.BattleMusic
import com.jehutyx.apps.trvehero.player.GameSoundPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.jehutyx.apps.trvehero.core.battle.Known

/** @property progress without a place once the chapter is over @property gigs the stars of each concert of the band */
data class StoryState(val band: Band, val script: Script, val progress: StoryProgress, val gigs: Map<Gig, Int>) {
    val stars: Int = gigs.values.sum()
    val beaten: List<Boss> by lazy { progress.beaten(script) }

    /** What the band has learned. */
    val known: Known by lazy { Known.of(beaten, gigs, band.lineup) }
}

@HiltViewModel
class StoryViewModel @Inject constructor(
    private val stories: StoryRepository, private val career: CareerRepository, private val settings: GameSettingsRepository,
    private val music: BattleMusic, private val sounds: GameSoundPlayer, savedState: SavedStateHandle
) : ViewModel() {
    /** Null until it is read. */
    var state by mutableStateOf<StoryState?>(null)
        private set

    /** Whether there is nothing more to tell, and all is kept. */
    var isOver by mutableStateOf(false)
        private set

    /** The one that is fought now. */
    var battle by mutableStateOf<BattleRun?>(null)
        private set

    /** The bosses that the player has to know before fighting. Empty when it is not time for it. */
    var bosses by mutableStateOf<List<Pair<Boss, Rival>>>(emptyList())
        private set

    /** The concert that the player wants to play. Null to go on with what comes now. */
    private val wanted: Gig? = savedState.get<String>(GIG)?.let(Gig::of)
    private var options = GameOptions()
    private var musicJob: Job? = null

    init {
        viewModelScope.launch {
            options = settings.options.first()
            val band = career.band.first()
            val story = stories.current.first()?.takeIf { it.bandId == band?.id }
            val stars = career.stars.first()
            val chapter = if (wanted != null) story?.before(wanted) else story?.due(stars)
            if (band == null || story == null || chapter == null) isOver = true
            else go(StoryState(band, story.script, story.progress, stars)) { it.open(story.script, chapter) }
        }
    }

    /** The language of the phone may have changed. */
    fun readAgain() {
        viewModelScope.launch {
            val script = stories.script()
            state = state?.copy(script = script)
        }
    }

    fun advance() = change { advance(it) }

    /** What was won in it is kept, only once. */
    fun finishBattle(ending: Ending) {
        val fought = battle
        val spoils = fought?.spoils
        if (spoils == null) return change { finishBattle(it, ending) }
        state = state?.let { it.copy(band = it.band.after(spoils)) }
        viewModelScope.launch { career.finishBattle(spoils) }
        change { finishBattle(it, ending) }
    }

    /** One that is already over was not skipped. */
    fun skip() {
        val ending = battle?.battle?.ending
        if (ending != null) finishBattle(ending) else change { skip(it) }
    }

    /** Nothing sounds while the app is not seen. */
    fun setSeen(isSeen: Boolean) {
        viewModelScope.launch { music.setSeen(isSeen) }
    }

    override fun onCleared() {
        music.end()
        sounds.release()
    }

    private fun change(how: StoryProgress.(Script) -> StoryProgress) {
        val now = state ?: return
        if (now.progress.place != null) go(now) { it.how(now.script) }
    }

    private fun go(from: StoryState, how: (StoryProgress) -> StoryProgress) {
        val next = from.copy(progress = how(from.progress))
        state = next
        // One that was left behind stops
        battle?.stop()
        musicJob?.cancel()
        music.end()
        battle = null
        val rivals = (next.progress.place?.let(next.script::stepAt) as? Step.Battle)?.rivals?.mapNotNull(next.script.rivals::get).orEmpty()
        bosses = rivals.mapNotNull { rival -> Boss.of(next.script.guests[rival.id]?.figure)?.let { it to rival } }
        if (rivals.isNotEmpty() && bosses.isEmpty()) fight(next, rivals)
        viewModelScope.launch {
            stories.save(next.band.id, next.progress)
            if (next.progress.place == null) isOver = true
        }
    }

    /** They were seen, and now they fight. */
    fun meetBosses() {
        val now = state ?: return
        if (bosses.isEmpty()) return
        bosses = emptyList()
        val step = now.progress.place?.let(now.script::stepAt) as? Step.Battle ?: return
        fight(now, step.rivals.mapNotNull(now.script.rivals::get))
    }

    private fun fight(now: StoryState, rivals: List<Rival>) {
        // Somebody may come to look, in the first places
        val venue = now.progress.place?.let { place -> now.script.chapters.find { it.key == place.chapter } }?.gig?.venue
        val isBoss = rivals.any { it.hasFifth }
        val prize = if (venue == null) Prize() else if (isBoss) Prize.ofBoss(venue, Random.Default) else Prize.ofRival(venue, Random.Default)
        battle = BattleRun(viewModelScope, Battle.begin(rivals, Strength(now.stars, now.band.lineup, now.band.experience, now.band.fans), now.band.lineup.elements, now.beaten, canMeddle = venue != null && Meddler.comesTo(venue), bag = now.band.items, known = now.known), options.battlesToTheBeat, music::heardMs, { if (options.hears(it)) sounds.play(it) }, prize = prize, isHigher = { now.band.levelsUp(it).isNotEmpty() }, onWon = music::end)
        musicJob = viewModelScope.launch {
            if (options.hasSounds) sounds.prepare(isForBattle = true)
            if (options.hearsBattleMusic) music.begin()
        }
    }

    companion object {
        const val GIG = "gig"
    }
}
