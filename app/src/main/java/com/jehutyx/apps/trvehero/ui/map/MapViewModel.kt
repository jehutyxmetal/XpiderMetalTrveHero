package com.jehutyx.apps.trvehero.ui.map

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import com.jehutyx.apps.trvehero.core.map.Stops
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.Band
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.battle.Battle
import com.jehutyx.apps.trvehero.core.battle.Foe
import com.jehutyx.apps.trvehero.core.battle.Prize
import com.jehutyx.apps.trvehero.core.battle.Strength
import com.jehutyx.apps.trvehero.core.battle.Worn
import com.jehutyx.apps.trvehero.core.career.Venue
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameSound
import com.jehutyx.apps.trvehero.core.map.Person
import com.jehutyx.apps.trvehero.core.map.Spot
import com.jehutyx.apps.trvehero.core.map.Walk
import com.jehutyx.apps.trvehero.core.map.World
import com.jehutyx.apps.trvehero.core.story.Ending
import com.jehutyx.apps.trvehero.core.story.Script
import com.jehutyx.apps.trvehero.core.story.StoryProgress
import com.jehutyx.apps.trvehero.data.career.CareerRepository
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.data.story.StoryRepository
import com.jehutyx.apps.trvehero.player.BattleMusic
import com.jehutyx.apps.trvehero.player.GameSoundPlayer
import com.jehutyx.apps.trvehero.ui.story.BattleRun
import com.jehutyx.apps.trvehero.ui.story.StoryState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.jehutyx.apps.trvehero.core.battle.Fan
import com.jehutyx.apps.trvehero.core.battle.Item
import com.jehutyx.apps.trvehero.core.battle.Meddler
import com.jehutyx.apps.trvehero.core.battle.Skill
import com.jehutyx.apps.trvehero.core.battle.Spoils
import com.jehutyx.apps.trvehero.core.career.Post
import com.jehutyx.apps.trvehero.core.map.Fans
import com.jehutyx.apps.trvehero.core.map.Help
import com.jehutyx.apps.trvehero.core.map.Waiting
import com.jehutyx.apps.trvehero.core.story.Encounter
import com.jehutyx.apps.trvehero.data.story.BandStory
import com.jehutyx.apps.trvehero.core.career.Tour
import com.jehutyx.apps.trvehero.core.battle.Deal
import com.jehutyx.apps.trvehero.core.battle.Good
import com.jehutyx.apps.trvehero.core.battle.deals

/** What somebody who likes the band did for it. */
data class Thanks(val help: Help, val item: Item?, val experience: Int)

/** The town, with who leads the band walking in it, and the fights that begin there. */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val career: CareerRepository, private val stories: StoryRepository, private val settings: GameSettingsRepository, private val music: BattleMusic, private val sounds: GameSoundPlayer
) : ViewModel() {
    /** The band as the fights need it. Null until it is read. */
    var state by mutableStateOf<StoryState?>(null)
        private set

    /** Null until the band is read. */
    var walk by mutableStateOf<Walk?>(null)
        private set

    /** The one that is fought now, and where. */
    var battle by mutableStateOf<BattleRun?>(null)
        private set
    var quarter by mutableStateOf(Venue.GARAGE)
        private set

    /** Who has just reached the band: the curtain closes, and then they fight. */
    var rival by mutableStateOf<Person?>(null)
        private set

    /** Who has reached the band and would leave it alone for something that it has. The map waits for the answer. */
    var asking by mutableStateOf<Person?>(null)
        private set

    /** Who has just taken it, for it to be told. */
    var settled by mutableStateOf<Foe?>(null)
        private set

    /** Each fight is seen in another way. */
    var sight = 0
        private set

    /** The boss that the band goes to fight again. */
    var challenged by mutableStateOf<Encounter?>(null)
        private set

    /** Whether the curtain has to close, or is closed. */
    val isMet: Boolean get() = rival != null || challenged != null

    /** What somebody has just done for the band, for it to be told. */
    var thanks by mutableStateOf<Thanks?>(null)
        private set

    /** What the band has just learned in its concerts. Empty once it was read. */
    var lessons by mutableStateOf<List<Pair<Post, Skill>>>(emptyList())
        private set
    var isMaster by mutableStateOf(false)
        private set

    /** How many times the band has eaten here, for it to be seen. */
    var meals by mutableIntStateOf(0)
        private set

    /** The concert that has just been played, which is somewhere else now, and the place that has just opened. Null once they are told. */
    var moved by mutableStateOf<Gig?>(null)
        private set
    var opened by mutableStateOf<Venue?>(null)
        private set
    private var isEating = false
    private var musicJob: Job? = null
    private var options = GameOptions()

    init {
        viewModelScope.launch {
            combine(career.band, career.stars, settings.options, stories.current) { band, stars, options, story ->
                Now(band, stars, options, story?.takeIf { it.bandId == band?.id }, // Those of the street give what only the fights need
                    band?.let { Stops.of(it.stops, it.id) }.orEmpty().filterKeys { it.isMain || story?.bandId == band?.id })
            }.flowOn(Dispatchers.Default).collect { (band, gigs, options, story, stops) ->
                val hasFoes = story != null
                this@MapViewModel.options = options
                if (band == null) return@collect
                // Another career has its own town
                val isSame = walk != null && state?.band?.id == band.id && hasFoes == hadFoes
                hadFoes = hasFoes
                val known = state?.takeIf { isSame }?.known
                state = StoryState(band, story?.script ?: Nothing, story?.progress ?: StoryProgress(), gigs)
                if (known != null && hasFoes) state?.known?.let { now ->
                    // With another instrument they are others, but not more
                    val more = now.skills.flatMap { (post, skills) -> skills.drop(known.skills[post].orEmpty().size).map { post to it } }
                    if (more.isNotEmpty()) lessons = more
                    if (now.isMaster && !known.isMaster) isMaster = true
                }
                val open = Tour.open(gigs, hasFoes)
                val before = walk?.takeIf { isSame }
                if (before != null) {
                    if (open > before.open) opened = Venue.entries[open - 1]
                    before.openUpTo(open)
                    stops.keys.find { stops[it] != before.stops[it] }?.let {
                        moved = it
                        before.renew()
                    }
                    before.stops = stops
                } else {
                    moved = null
                    opened = null
                    walk = Walk(Spot.of(band.spot), open, hasFoes, Random.Default).also { it.stops = stops }
                    // They take a while to be made, and the first one is heard at once
                    if (hasFoes && options.hasSounds) launch { sounds.prepare(isForBattle = true) }
                }
                walk?.like(Fans.of(band.fans, Stops.textOf(stops).hashCode(), hasFoes), band.helped)
                walk?.waiting = state?.waiting(stops).orEmpty()
            }
        }
    }

    /** The bosses that were not beaten, each one in its place. */
    private fun StoryState.waiting(stops: Map<Gig, Spot>): List<Waiting> {
        val all = ArrayList<Waiting>()
        for (encounter in progress.waiting(script)) if (encounter.boss !in beaten) all += Waiting(encounter, Stops.waitingAt(encounter.venue, stops, all.map { it.spot }, band.id * 31 + encounter.boss.ordinal))
        return all
    }

    private var hadFoes = false

    private data class Now(val band: Band?, val gigs: Map<Gig, Int>, val options: GameOptions, val story: BandStory?, val stops: Map<Gig, Spot>)

    fun onTold() {
        moved = null
        opened = null
    }

    fun onThanked() {
        thanks = null
    }

    fun onLearned() {
        lessons = emptyList()
        isMaster = false
    }

    /** In each frame, while nothing is over the map. */
    fun pass(ms: Float) {
        if (battle != null || isMet || asking != null || lessons.isNotEmpty() || isMaster) return
        walk?.pass(ms)?.let(::meet)
        walk?.takeThanks()?.let(::thank)
        if (walk?.isAtStand == true) eat()
    }

    /** Somebody that likes the band did what it does, and it is kept. */
    private fun thank(who: Person) {
        val help = who.help ?: return
        val slot = who.slot ?: return
        val item = if (help == Help.GIFT) Prize.gift(Random.Default) else null
        val experience = if (help == Help.LESSON) Fans.lessonAt(who.quarter) else 0
        thanks = Thanks(help, item, experience)
        if (options.hears(GameSound.SACRED)) sounds.play(GameSound.SACRED)
        val gift = if (item == null && experience == 0) null else Spoils(if (experience == 0) emptyMap() else Post.entries.associateWith { experience }, item = item)
        viewModelScope.launch { career.saveHelp(listOf(slot), gift) }
    }

    /** Who sells quesadillas gives back all that the fights took, and doesn't charge for it: they like the band. */
    private fun eat() {
        if (isEating || state?.band?.worn.isNullOrEmpty()) return
        isEating = true
        meals++
        if (options.hears(GameSound.SACRED)) sounds.play(GameSound.SACRED)
        viewModelScope.launch {
            career.saveWorn(emptyMap())
            career.band.first { it?.worn.isNullOrEmpty() }
            isEating = false
        }
    }

    /** For who can't look for one. */
    fun lookForFight() {
        walk?.people?.filter { it.foe != null && it.isHere && it.quarter == World.quarterOf(walk!!.spot) }?.randomOrNull()?.let(::meet)
    }

    /** The band wants to fight again with who beat it. */
    fun challenge(boss: Waiting) {
        if (battle != null || isMet) return
        walk?.stop()
        challenged = boss.encounter
        if (options.hears(GameSound.CRITICAL)) sounds.play(GameSound.CRITICAL)
    }

    /** What the band can give to somebody. */
    fun dealsWith(who: Person): List<Deal> = who.foe?.deals.orEmpty().filter { state?.band?.canGive(it) == true }

    fun give(deal: Deal) {
        val who = asking ?: return
        if (deal !in dealsWith(who)) return
        asking = null
        settled = who.foe
        if (options.hears(GameSound.SACRED)) sounds.play(GameSound.SACRED)
        viewModelScope.launch { career.give(deal) }
        walk?.finish(who, isWon = true)
    }

    fun refuse() {
        val who = asking ?: return
        asking = null
        begin(who)
    }

    fun onSettled() {
        settled = null
    }

    fun buy(good: Good) {
        viewModelScope.launch { career.buy(good) }
    }

    private fun meet(who: Person) {
        if (battle != null || isMet || asking != null) return
        walk?.stop()
        if (dealsWith(who).isEmpty()) begin(who) else asking = who
    }

    private fun begin(who: Person) {
        rival = who
        if (options.hears(GameSound.CRITICAL)) sounds.play(GameSound.CRITICAL)
    }

    /** Once the curtain hides the map. */
    fun fight() {
        val now = state ?: return
        challenged?.let { return fight(now, it) }
        val who = rival ?: return
        val foe = who.foe ?: return
        if (battle != null) return
        quarter = who.quarter
        val rivals = Foe.gang(foe, quarter, Random.Default)
        // Those who like the band and are near don't leave it alone
        val backers = walk?.backers().orEmpty()
        val near = generateSequence { walk?.takeThanks() }.toList()
        if (near.isNotEmpty()) viewModelScope.launch { career.saveHelp(near.mapNotNull { it.slot }) }
        begin(
            now, Battle.begin(
                rivals, now.strength, now.band.lineup.elements, now.beaten, bag = now.band.items, worn = now.band.worn, known = now.known,
                fan = near.find { it.help == Help.JOIN }?.let { Fan(it.figure) }, hurt = if (Help.AMBUSH in backers) Fans.AMBUSH else 0f
            ), Prize.ofStreet(quarter, rivals.size, Random.Default)
        )
    }

    /** All the band is rested for it, as in the story. */
    private fun fight(now: StoryState, boss: Encounter) {
        if (battle != null) return
        quarter = boss.venue
        begin(now, Battle.begin(listOf(boss.rival), now.strength, now.band.lineup.elements, now.beaten, canMeddle = Meddler.comesTo(quarter), bag = now.band.items, known = now.known), Prize.ofBoss(quarter, Random.Default).copy(isRematch = true))
    }

    private val StoryState.strength: Strength get() = Strength(stars, band.lineup, band.experience, band.fans)

    private fun begin(now: StoryState, begun: Battle, prize: Prize) {
        sight = Random.nextInt()
        battle = BattleRun(viewModelScope, begun, options.battlesToTheBeat, music::heardMs, { if (options.hears(it)) sounds.play(it) }, prize = prize, isHigher = { now.band.levelsUp(it).isNotEmpty() }, onWon = music::end)
        musicJob = viewModelScope.launch {
            if (options.hasSounds) sounds.prepare(isForBattle = true)
            if (options.hearsBattleMusic) music.begin()
        }
    }

    /** What was won in it is kept, only once. */
    fun finishBattle(ending: Ending) {
        val fought = battle ?: return
        val who = rival
        val boss = challenged
        val now = state
        end()
        if (boss != null && now != null) {
            fought.spoils?.let { spoils -> viewModelScope.launch { career.finishBattle(spoils) } }
            if (ending == Ending.WON) viewModelScope.launch { stories.save(now.band.id, now.progress.avenge(boss.scene)) }
            walk?.flee()
            return
        }
        fought.spoils?.let { spoils -> viewModelScope.launch { career.finishBattle(spoils) } }
        walk?.finish(who, isWon = ending == Ending.WON)
    }

    /** Nothing is won, but what it took is not given back. */
    fun flee() {
        val fought = battle ?: return
        // It was already over
        fought.battle.ending?.let { return finishBattle(it) }
        val isBoss = challenged != null
        end()
        if (!isBoss) viewModelScope.launch { career.saveWorn(Worn.of(fought.battle)) }
        walk?.flee()
    }

    private fun end() {
        battle?.stop()
        battle = null
        rival = null
        challenged = null
        musicJob?.cancel()
        music.end()
    }

    /** Nothing sounds while the app is not seen, and where the band is can't be lost. */
    fun setSeen(isSeen: Boolean) {
        viewModelScope.launch { music.setSeen(isSeen) }
        if (!isSeen) walk?.let { now ->
            now.stop()
            val spot = now.spot.text
            viewModelScope.launch { career.saveSpot(spot) }
        }
    }

    override fun onCleared() {
        music.end()
        sounds.release()
    }

    private companion object {
        /** Nobody of the story is here. */
        val Nothing = Script(emptyList(), emptyMap(), emptyMap())
    }
}
