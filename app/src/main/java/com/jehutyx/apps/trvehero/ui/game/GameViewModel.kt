package com.jehutyx.apps.trvehero.ui.game

import com.jehutyx.apps.trvehero.core.battle.Lesson
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.career.Gig
import com.jehutyx.apps.trvehero.core.career.GigRun
import com.jehutyx.apps.trvehero.core.career.StageLook
import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.GameClock
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.GameResult
import com.jehutyx.apps.trvehero.core.game.GameSession
import com.jehutyx.apps.trvehero.core.game.GameSound
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.NoteChart
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.game.SlideChart
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.game.StageShow
import com.jehutyx.apps.trvehero.core.game.Touch
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.career.CareerRepository
import com.jehutyx.apps.trvehero.data.career.GigEnd
import com.jehutyx.apps.trvehero.data.career.GigSongs
import com.jehutyx.apps.trvehero.data.career.SongPreparer
import com.jehutyx.apps.trvehero.data.db.GameRecordEntity
import com.jehutyx.apps.trvehero.data.game.ChartRepository
import com.jehutyx.apps.trvehero.data.game.GameRecordsRepository
import com.jehutyx.apps.trvehero.data.game.SongHitsRepository
import com.jehutyx.apps.trvehero.data.game.SongRecord
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.library.SongRequests
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.player.GamePlayer
import com.jehutyx.apps.trvehero.player.GameSoundPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface GamePhase {
    data object Choosing : GamePhase
    data object Loading : GamePhase

    /** The song has no sound that can be read, or no hits. */
    data object Unreadable : GamePhase

    data object Countdown : GamePhase
    data object Playing : GamePhase
    data object Paused : GamePhase

    /** The song was left before its end. */
    data object Booed : GamePhase

    /** In a concert, the crowd had enough. */
    data object ThrownOut : GamePhase

    /** There is nothing to play in the part that was chosen. */
    data object EmptyPart : GamePhase

    /** @property gigEnd only after the last song of a concert, once it is paid */
    data class Finished(
        val result: GameResult, val isRecord: Boolean = false, val isPart: Boolean = false, val gigEnd: GigEnd? = null,
        /** The crowd had enough before the end of a song alone. */
        val isFailed: Boolean = false,
        /** The crowd had enough in a concert, but it went on. */
        val wasFedUp: Boolean = false,
        /** What the band learned with it, or with all the concert once it is over. Null if it doesn't learn. */
        val lesson: Lesson? = null
    ) : GamePhase
}

/** @property record of the last time that it was played. Null if it was never finished */
data class RecentGame(val track: Track, val record: SongRecord?)

/** What the numbers on the screen show. */
data class GameNumbers(
    val score: Long = 0L,
    val combo: Int = 0,
    val multiplier: Int = 1,
    val isFurious: Boolean = false,
    val canStartFury: Boolean = false,
    /** From 0 to 1, how much the crowd likes it. */
    val crowd: Float = 1f
)

/** The last thing that happened in a lane, for its flash. */
class LaneFlash(val touch: Touch, val atNs: Long)

/**
 * A note that falls to pieces.
 *
 * @property power how strong it is: 1 for a perfect one
 */
class NoteBurst(val lane: Int, val atNs: Long, val power: Float = PERFECT) {
    /** What makes each piece different from the others, from -1 to 1. The shards go first, then the sparks and the embers. */
    private val chances = FloatArray((SHARDS + SPARKS + EMBERS) * CHANCES) { Random.nextFloat() * 2f - 1f }

    fun chance(piece: Int, which: Int): Float = chances[piece * CHANCES + which]

    companion object {
        const val SHARDS = 30
        const val SPARKS = 20
        const val EMBERS = 14
        const val CHANCES = 6
        const val LASTS_NS = 950_000_000f

        const val GOOD = 0.65f
        const val PERFECT = 1f
        const val FURIOUS = 1.3f
    }
}

@HiltViewModel
class GameViewModel @Inject constructor(
    private val gamePlayer: GamePlayer,
    private val sounds: GameSoundPlayer,
    private val songHits: SongHitsRepository,
    private val records: GameRecordsRepository,
    private val library: LibraryRepository,
    private val requests: SongRequests,
    private val settings: GameSettingsRepository,
    private val career: CareerRepository,
    private val charts: ChartRepository,
    private val preparer: SongPreparer,
    savedState: SavedStateHandle
) : ViewModel() {

    var track by mutableStateOf<Track?>(null)
        private set
    var phase by mutableStateOf<GamePhase>(GamePhase.Choosing)
        private set

    /** From 0 to 1, while the notes are found. */
    var progress by mutableFloatStateOf(0f)
        private set
    var level by mutableStateOf(GameLevel.NORMAL)
        private set
    var numbers by mutableStateOf(GameNumbers())
        private set

    /** Of the song that is played, whatever is chosen for the next one. */
    var instrument by mutableStateOf(Instrument.GUITAR)
        private set
    private var chosenFrets by mutableStateOf(Frets.AUTO)
    val frets: Frets get() = chosenFrets.on(instrument, level)
    val lanes: Int get() = instrument.lanes(level, frets)
    var style by mutableStateOf(PlayStyle.TAPS)
        private set

    /** What the finger follows. Null if all the notes are touched. */
    var slides: SlideChart? = null
        private set

    /** It changes each time that the finger goes through a note, for the phone to be felt. */
    var slidNotes by mutableIntStateOf(0)
        private set

    /** What is counted before it begins. 0 once it is over. */
    var countdown by mutableStateOf(0)
        private set

    /** The time of the song that is heard now. It changes with each frame: read it only while drawing. */
    var timeMs by mutableFloatStateOf(0f)
        private set
    var session: GameSession? = null
        private set
    /** The concert that is played. Null for a song alone. */
    var gig by mutableStateOf<GigRun?>(null)
        private set

    /** How hard the songs that were listened to are, from 1 to 5. */
    val ratings: StateFlow<Map<Long, Int>> = career.ratings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** All the songs of the concert that is played. */
    var gigSongs by mutableStateOf<GigSongs?>(null)
        private set

    /** Whether it was opened for a concert, although its songs may not be there yet. */
    val isGig: Boolean = savedState.get<String>(GIG) != null

    /** Whether only the notes that were just changed are tried, to go back to the editor. */
    val isTest: Boolean = savedState.get<String>(FROM) != null

    /** What a test is played with, whatever is chosen for the other songs. */
    private val testedInstrument: Instrument? = savedState.get<String>(INSTRUMENT)?.let { name -> Instrument.entries.find { it.name == name } }

    /** Whether the notes of this game were changed by hand. */
    private var isEdited = false

    private var sight: Int? = null

    /** The band of the player plays always, also out of its concerts. */
    val look: StateFlow<StageLook> = career.band.map { band ->
        val gig = savedState.get<String>(GIG)?.let(Gig::of)
        // Once it is played it goes somewhere else, but what is seen doesn't change until the player leaves
        if (sight == null && band != null && gig != null) sight = band.sightOf(gig)
        StageLook(band, gig, sight ?: 0)
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StageLook())

    /** What the stage does with this song. */
    var show: StageShow? = null
        private set
    var flashes: Array<LaneFlash?> = emptyArray()
        private set

    /** Only the ones that are still falling. */
    val bursts = ArrayDeque<NoteBurst>()

    val options: StateFlow<GameOptions> = settings.options.stateIn(viewModelScope, SharingStarted.Eagerly, GameOptions())

    private val isBluetooth = MutableStateFlow(gamePlayer.isBluetooth())
    @OptIn(ExperimentalCoroutinesApi::class)
    private val delayMs: StateFlow<Int> = isBluetooth.flatMapLatest(settings::delayMs)
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** What is chosen now. [edited] are the levels whose notes were changed by hand. */
    private data class Chosen(val song: Track?, val instrument: Instrument, val frets: Frets, val style: PlayStyle, val edited: Set<GameLevel> = emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val chosen: Flow<Chosen> = combine(snapshotFlow { track }, options) { song, chosen -> Chosen(song, chosen.instrument, chosen.frets, chosen.style) }
        .distinctUntilChanged()
        .flatMapLatest { now -> if (now.song == null) flowOf(now) else charts.editedLevels(now.song, now.instrument, now.frets).map { now.copy(edited = it) } }

    /** The levels whose notes were changed by hand. */
    val editedLevels: StateFlow<Set<GameLevel>> = chosen.map { it.edited }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    val best: StateFlow<Map<GameLevel, GameRecordEntity>> = chosen
        .flatMapLatest { now -> if (now.song == null) flowOf(emptyMap()) else records.ofSong(now.song.id, now.instrument, now.frets, now.style, now.edited) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val songs: StateFlow<List<Track>> = library.tracks.filterNotNull()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The songs that were played last, to choose one at a glance. Null until they are read. */
    val recent: StateFlow<List<RecentGame>?> = combine(settings.recent, library.tracks.filterNotNull(), records.songs) { ids, tracks, played ->
        val byId = tracks.associateBy { it.id }
        // The last one of each song comes first
        val records = played.asReversed().associateBy { it.track.id }
        (ids + played.map { it.track.id }).distinct().mapNotNull(byId::get).take(MAX_RECENT).map { RecentGame(it, records[it.id]) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The part of the song that is played, in milliseconds. Null for the whole song. */
    var part by mutableStateOf<ClosedFloatingPointRange<Float>?>(null)
        private set

    /** Whether another app asked for a song that is not here. */
    var isSongMissing by mutableStateOf(false)
        private set

    /** When the last fury of this game began, for the rooster. 0 if there was none. */
    var furyAtNs = 0L
        private set

    /** When the song was finished, or the band thrown out, for the party and the hero. */
    var finishedAtNs = 0L
        private set

    private val clock = GameClock()
    private var hits = CompletableDeferred<SongHits?>()
    private var findJob: Job? = null

    /** Whether the notes of the song are still being found. */
    private var isFinding by mutableStateOf(false)
    private var startJob: Job? = null
    /** When the song begins, which is as soon as the last number is over. */
    private var songBeginsNs = 0L

    /** The first countdown brings the notes; after a pause they wait. */
    private var isResuming = false

    /** Where the song of this game begins and ends. */
    private var fromMs = 0
    private var toMs = WHOLE

    /** What the player takes to sound after it is told to play. It is told that much before. */
    private var leadMs = FIRST_LEAD_MS
    private var toldNs = 0L
    private var toldAtMs = 0L
    private var isLeadKnown = false

    /** The song that the game was opened with, if any. */
    private var openedWith by mutableStateOf<Long?>(null)

    /** Whether another app brought this song: leaving it goes back to that app. */
    val isFromApp: Boolean get() = !isTest && !isGig && openedWith != null && track?.id == openedWith

    /** Whether the crowd of this game can have enough, and is shown. */
    var hasCrowd by mutableStateOf(false)
        private set

    /** Whether the crowd already had enough of this song, in a concert that goes on. */
    private var wasFedUp = false
    private var booJob: Job? = null
    private var afterBoo: (() -> Unit)? = null

    init {
        viewModelScope.launch { sounds.prepare() }
        // The songs of the concerts can wait for the one that was chosen, and for all that is played
        viewModelScope.launch {
            snapshotFlow { isGig || isTest || isFinding || phase != GamePhase.Choosing }.collect { preparer.hold(this@GameViewModel, it) }
        }
        savedState.get<String>(TRACK)?.toLongOrNull()?.let { id ->
            openedWith = id
            viewModelScope.launch {
                val song = library.all.filterNotNull().first().find { it.id == id } ?: return@launch
                if (track == null) pick(song)
                if (!isTest) return@launch
                part = (savedState.get<String>(FROM)?.toFloatOrNull() ?: 0f).coerceIn(0f, song.durationMs.toFloat())..song.durationMs.toFloat()
                start(GameLevel.entries.find { it.name == savedState.get<String>(LEVEL) } ?: GameLevel.NORMAL)
            }
        }
        val concert = savedState.get<String>(GIG)?.let(Gig::of)
        if (concert != null) viewModelScope.launch {
            val chosen = GameLevel.entries.find { it.name == savedState.get<String>(LEVEL) } ?: GameLevel.NORMAL
            val setlist = career.setlist(concert)
            gigSongs = setlist
            gig = GigRun(concert, setlist.tracks.map { it.id }, chosen)
            playNext()
        }
    }

    /** Waits for the songs that other apps ask for. Only while its screen is seen: until then they are kept. */
    suspend fun takeRequests() {
        if (isGig || isTest) return
        requests.wanted.filterNotNull().collect { id ->
            requests.onTaken()
            open(id)
        }
    }

    /** For another app: going back returns to it. */
    private suspend fun open(id: Long) {
        // It may have been copied just now
        val song = withTimeoutOrNull(FIND_MS) { library.all.mapNotNull { tracks -> tracks?.find { it.id == id } }.first() }
        if (song == null) {
            leaveSong()
            isSongMissing = true
            return
        }
        pick(song)
        openedWith = id
    }

    fun pick(song: Track) {
        forget()
        track = song
        val found = hits
        // While the level is chosen
        isFinding = true
        findJob = viewModelScope.launch {
            val heard = songHits.hitsOf(song) { if (found === hits) progress = it }
            found.complete(heard)
            if (heard != null) career.keepDifficulty(song, heard)
            if (found === hits) isFinding = false
        }
    }

    /** The song of the concert that comes now. The ones that are not in the phone any more are left out. */
    fun playNext() {
        val run = gig ?: return
        viewModelScope.launch {
            val byId = library.all.filterNotNull().first().associateBy { it.id }
            while (!run.isOver) {
                val song = byId[run.songs[run.index]]
                if (song != null) {
                    pick(song)
                    return@launch start(run.level)
                }
                run.skipSong()
            }
            endGig()
        }
    }

    /** For a song that can't be read. */
    fun skipSong() {
        gig?.skipSong()
        playNext()
    }

    /** With all the songs of this concert. */
    private var gigLesson: Lesson? = null

    /** With its songs, and for having played it. */
    private val GigEnd.learned: Lesson? get() = listOfNotNull(gigLesson, lesson).reduceOrNull(Lesson::plus)

    /** After the last songs could not be played: what was played counts. */
    private suspend fun endGig() {
        val run = gig ?: return
        gamePlayer.release()
        val end = withContext(NonCancellable) { career.finish(run) }
        finishedAtNs = System.nanoTime()
        phase = GamePhase.Finished(GameResult(run.score, 0f, 0, 0, 0, 0, null), gigEnd = end, lesson = end.learned)
    }

    /** Goes back to the songs. */
    fun leaveSong() {
        forget()
        openedWith = null
    }

    private fun forget() {
        isSongMissing = false
        // They may still be booing the song before
        booJob?.cancel()
        afterBoo = null
        startJob?.cancel()
        findJob?.cancel()
        gamePlayer.release()
        sounds.stop()
        session = null
        track = null
        part = null
        progress = 0f
        isFinding = false
        hits = CompletableDeferred()
        phase = GamePhase.Choosing
    }

    /** Returns false if there is nothing before this, and the game has to be closed. */
    fun goBack(): Boolean {
        val song = track ?: return false
        if (isGig) return false
        if (song.id == openedWith) return false
        leaveSong()
        return true
    }

    fun choosePart(chosen: ClosedFloatingPointRange<Float>?) {
        part = chosen
    }

    fun start(chosen: GameLevel) {
        level = chosen
        phase = GamePhase.Loading
        startJob?.cancel()
        startJob = viewModelScope.launch {
            val song = track ?: return@launch
            // A concert begins before the options are here
            val chosenOptions = settings.options.first()
            instrument = testedInstrument ?: chosenOptions.instrument
            chosenFrets = chosenOptions.frets
            // What was changed by hand is tried as it was made
            style = if (isTest) PlayStyle.TAPS else chosenOptions.style.on(instrument)
            val chosenPart = part
            val found = hits.await()
            // All of them may have been taken out, to begin again some day
            val edited = charts.notesOf(song, instrument, chosen, frets)?.takeIf { it.isNotEmpty() }
            isEdited = edited != null
            val all = edited ?: withContext(Dispatchers.Default) { found?.notes(instrument, chosen, frets).orEmpty() }
            if (all.isEmpty()) {
                phase = GamePhase.Unreadable
                return@launch
            }
            fromMs = chosenPart?.start?.toInt() ?: 0
            toMs = chosenPart?.endInclusive?.toInt() ?: WHOLE
            val notes = if (chosenPart == null) all else NoteChart.part(all, fromMs, toMs)
            if (notes.isEmpty()) {
                phase = GamePhase.EmptyPart
                return@launch
            }
            show = withContext(Dispatchers.Default) { StageShow(found?.beats.orEmpty(), found?.hits.orEmpty()) }
            if (!isTest) settings.addRecent(song.id)
            bursts.clear()
            furyAtNs = 0L
            isBluetooth.value = gamePlayer.isBluetooth()
            val demand = gig?.gig?.venue?.demand ?: if (chosenOptions.endsSong && !isTest) 1f else 0f
            hasCrowd = demand > 0f
            wasFedUp = false
            slides = SlideChart.of(notes, style, chosen)
            session = GameSession(slides?.notes ?: notes, lanes, demand, chosenOptions.furyStart, slides)
            flashes = arrayOfNulls(lanes)
            numbers = GameNumbers()
            gamePlayer.begin(song.contentUri, fromMs.toLong(), chosenOptions.vibratesSong)
            isResuming = false
            beginCountdown()
        }
    }

    fun restart() = start(level)

    fun choose(level: GameLevel) {
        this.level = level
    }

    private fun hear(sound: GameSound) {
        if (options.value.hears(sound)) sounds.play(sound)
    }

    private fun dip() {
        if (options.value.dipsSong) gamePlayer.dip()
    }

    fun change(options: GameOptions) {
        viewModelScope.launch { settings.setOptions(options) }
    }

    /** Goes back to the levels of the same song. */
    fun chooseAgain() {
        gamePlayer.release()
        session = null
        phase = GamePhase.Choosing
    }

    private fun beginCountdown() {
        songBeginsNs = System.nanoTime() + COUNTDOWN_NS
        countdown = COUNTDOWN_SECONDS
        toldNs = 0L
        if (!isResuming) timeMs = fromMs - COUNTDOWN_NS / 1e6f - delayMs.value
        phase = GamePhase.Countdown
        hear(GameSound.COUNT)
    }

    fun pause() {
        if (phase != GamePhase.Playing && phase != GamePhase.Countdown) return
        // Stopped before the song began: it begins again
        isResuming = isResuming || phase == GamePhase.Playing
        gamePlayer.pause()
        session?.let { game ->
            // A finger that slides goes on with the same note when it comes back
            game.follow(null, timeMs)
            repeat(lanes) { game.release(it, timeMs) }
        }
        phase = GamePhase.Paused
    }

    fun resume() {
        if (phase != GamePhase.Paused) return
        isBluetooth.value = gamePlayer.isBluetooth()
        // It may have been told to play just before
        if (!isResuming) gamePlayer.seekTo(fromMs.toLong())
        beginCountdown()
    }

    /** Leaves a song that is not finished, which the crowd doesn't like, and then does [action]. */
    fun quit(action: () -> Unit) {
        if (phase != GamePhase.Paused || !isResuming || isTest) return action()
        afterBoo = action
        phase = GamePhase.Booed
        hear(GameSound.BOO)
        booJob = viewModelScope.launch {
            delay(BOO_MS)
            endBoo()
        }
    }

    fun endBoo() {
        val action = afterBoo ?: return
        afterBoo = null
        sounds.stop()
        action()
        booJob?.cancel()
    }

    fun onFrame() {
        val now = System.nanoTime()
        when (phase) {
            GamePhase.Countdown -> onCountdown(now)
            GamePhase.Playing -> onPlaying(now)
            else -> Unit
        }
    }

    private fun onCountdown(now: Long) {
        val leftNs = songBeginsNs - now
        if (toldNs == 0L && leftNs <= leadMs * 1e6f) {
            toldAtMs = gamePlayer.positionMs
            toldNs = now
            isLeadKnown = false
            gamePlayer.play()
        }
        learnLead(now)
        val left = ceil(leftNs / 1e9).toInt().coerceAtLeast(0)
        if (left != countdown) hear(if (left > 0) GameSound.COUNT else GameSound.GO)
        countdown = left
        if (leftNs > 0L) {
            if (!isResuming) timeMs = fromMs - leftNs / 1e6f - delayMs.value
            return
        }
        // The notes go on from where they are, although the song is a little late
        clock.start(toldAtMs.toFloat(), songBeginsNs, isFree = true)
        phase = GamePhase.Playing
        onPlaying(now)
    }

    /** The first time that the song moves tells what it took to begin. */
    private fun learnLead(now: Long) {
        if (toldNs == 0L || isLeadKnown) return
        val gone = gamePlayer.positionMs - toldAtMs
        if (gone <= 0L) return
        val took = (now - toldNs) / 1e6f - gone
        leadMs = ((leadMs + took) / 2f).coerceIn(0f, GameClock.LONGEST_WAIT_MS)
        isLeadKnown = true
    }

    private fun onPlaying(now: Long) {
        val game = session ?: return
        if (gamePlayer.hasFailed) {
            phase = GamePhase.Unreadable
            return
        }
        learnLead(now)
        if (gamePlayer.isAtEnd || timeMs >= toMs) {
            game.advance(Float.MAX_VALUE)
            gamePlayer.pause()
            finish(game.result())
            return
        }
        // A call, or somebody paused it from the headphones
        if (!gamePlayer.isWanted) return pause()
        timeMs = clock.update(gamePlayer.positionMs.toFloat(), now) - delayMs.value
        if (game.advance(timeMs) > 0) dip()
        for (note in game.takeSlid()) {
            breakNote(note.lane, isPerfect = note.touch == Touch.PERFECT)
            if (note.isEnd) continue
            flashes[note.lane] = LaneFlash(note.touch, now)
            slidNotes++
        }
        gamePlayer.vibrate(game.bend)
        showNumbers(game)
        if (game.isOut) onFedUp(game)
    }

    private fun onFedUp(game: GameSession) {
        if (gig == null) return fail(game)
        if (options.value.endsGig) return throwOut()
        // It is paid as if they had been thrown out, but only once for each song
        if (wasFedUp) return
        wasFedUp = true
        gig?.throwOut()
        hear(GameSound.BOO)
    }

    /** A song alone ends there, and what was played is not a record. */
    private fun fail(game: GameSession) {
        gamePlayer.pause()
        finishedAtNs = System.nanoTime()
        phase = GamePhase.Finished(game.result(), isPart = toMs != WHOLE, isFailed = true)
        hear(GameSound.BOO)
    }

    private fun throwOut() {
        gig?.throwOut()
        gamePlayer.pause()
        finishedAtNs = System.nanoTime()
        phase = GamePhase.ThrownOut
        hear(GameSound.BOO)
    }

    private fun finish(result: GameResult) {
        val finished = GamePhase.Finished(result, isPart = toMs != WHOLE, wasFedUp = wasFedUp)
        finishedAtNs = System.nanoTime()
        phase = finished
        hear(GameSound.CHEER)
        val song = track ?: return
        // A part of a song can't be compared with the whole of it
        if (finished.isPart) return
        val run = gig
        run?.finishSong(result)
        viewModelScope.launch {
            // Also if the player leaves at once
            val (isRecord, lesson, end) = withContext(NonCancellable) {
                val learned = if (isTest) null else career.learn(result.accuracy, level, isGig = run != null)
                if (run != null && learned != null) gigLesson = gigLesson?.plus(learned) ?: learned
                Triple(records.save(song, instrument, level, frets, style, isEdited, result), learned, run?.takeIf { it.isOver }?.let { career.finish(it) })
            }
            if (phase == finished) phase = finished.copy(isRecord = isRecord, gigEnd = end, lesson = if (end == null) lesson else end.learned)
        }
    }

    /** @param atNs when the finger touched, a little before it is known */
    fun press(lane: Int, atNs: Long): Touch? {
        val game = session ?: return null
        if (phase != GamePhase.Playing) return null
        val touch = game.press(lane, clock.timeAt(atNs) - delayMs.value) ?: return null
        flashes[lane] = LaneFlash(touch, System.nanoTime())
        if (touch == Touch.MISS) dip() else breakNote(lane, isPerfect = touch == Touch.PERFECT)
        showNumbers(game)
        return touch
    }

    private fun breakNote(lane: Int, isPerfect: Boolean) {
        if (!options.value.breaksNotes) return
        val now = System.nanoTime()
        while (bursts.isNotEmpty() && now - bursts.first().atNs > NoteBurst.LASTS_NS) bursts.removeFirst()
        val power = if (!isPerfect) NoteBurst.GOOD else if (session?.isFurious == true) NoteBurst.FURIOUS else NoteBurst.PERFECT
        bursts += NoteBurst(lane, now, power)
    }

    fun release(lane: Int, atNs: Long) {
        if (phase == GamePhase.Playing) session?.release(lane, clock.timeAt(atNs) - delayMs.value)
    }

    /** The finger of a lane has moved, which bends the note that it holds. */
    fun bend(lane: Int, byDp: Float) {
        if (phase == GamePhase.Playing) session?.bend(lane, byDp)
    }

    /**
     * The finger that slides is there. It can be in its place before the song begins.
     *
     * @param at in lanes from the left, or null if it was lifted
     * @param byDp how far it has moved, which bends the note that it holds
     */
    fun slide(at: Float?, byDp: Float, atNs: Long) {
        val game = session ?: return
        if (phase != GamePhase.Playing && phase != GamePhase.Countdown) return
        game.follow(at, if (phase == GamePhase.Playing) clock.timeAt(atNs) - delayMs.value else timeMs)
        if (phase == GamePhase.Playing) repeat(lanes) { game.bend(it, byDp) }
    }

    fun startFury(): Boolean {
        val game = session ?: return false
        if (phase != GamePhase.Playing || !beginFury(game)) return false
        showNumbers(game)
        return true
    }

    private fun beginFury(game: GameSession): Boolean {
        if (!game.startFury()) return false
        furyAtNs = System.nanoTime()
        hear(GameSound.CROW)
        return true
    }

    private fun showNumbers(game: GameSession) {
        if (options.value.startsFury) beginFury(game)
        numbers = GameNumbers(game.score, game.combo, game.multiplier, game.isFurious, game.canStartFury, game.crowd)
    }

    override fun onCleared() {
        preparer.hold(this, isBusy = false)
        gamePlayer.release()
        sounds.release()
    }

    companion object {
        /** The song to play, in the address of the screen. */
        const val TRACK = "track"

        /** The key of the concert to play, and the name of its level. */
        const val GIG = "gig"
        const val LEVEL = "level"

        /** For a test: from where, in milliseconds, and the name of its instrument. */
        const val FROM = "from"
        const val INSTRUMENT = "instrument"
        private const val MAX_RECENT = 60
        private const val WHOLE = Int.MAX_VALUE
        private const val FIRST_LEAD_MS = 90f
        private const val FIND_MS = 3_000L
        private const val BOO_MS = 1_900L

        private const val COUNTDOWN_SECONDS = 3
        private const val COUNTDOWN_NS = COUNTDOWN_SECONDS * 1_000_000_000L
    }
}
