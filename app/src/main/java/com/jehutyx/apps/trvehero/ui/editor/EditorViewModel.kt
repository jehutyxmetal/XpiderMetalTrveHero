package com.jehutyx.apps.trvehero.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.editor.BeatGrid
import com.jehutyx.apps.trvehero.core.editor.ChartEditor
import com.jehutyx.apps.trvehero.core.editor.EditHistory
import com.jehutyx.apps.trvehero.core.editor.Snap
import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.GameClock
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.GameSound
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.SongHits
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.career.SongPreparer
import com.jehutyx.apps.trvehero.data.game.ChartRepository
import com.jehutyx.apps.trvehero.data.game.SongHitsRepository
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.player.GamePlayer
import com.jehutyx.apps.trvehero.player.GameSoundPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Changes the notes of a song by hand. Each change is kept at once, so there is nothing to save before leaving. */
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val gamePlayer: GamePlayer,
    private val sounds: GameSoundPlayer,
    private val songHits: SongHitsRepository,
    private val charts: ChartRepository,
    private val library: LibraryRepository,
    private val settings: GameSettingsRepository,
    private val preparer: SongPreparer,
    savedState: SavedStateHandle
) : ViewModel() {
    var track by mutableStateOf<Track?>(null)
        private set
    var instrument by mutableStateOf(Instrument.entries.find { it.name == savedState.get<String>(INSTRUMENT) } ?: Instrument.GUITAR)
        private set
    var level by mutableStateOf(GameLevel.entries.find { it.name == savedState.get<String>(LEVEL) } ?: GameLevel.NORMAL)
        private set

    /** The ones that were chosen to play: each number of them has its own notes. */
    private var chosenFrets by mutableStateOf(Frets.AUTO)
    val frets: Frets get() = chosenFrets.on(instrument, level)
    val lanes: Int get() = instrument.lanes(level, frets)

    /** From 0 to 1, while the song is listened to. */
    var progress by mutableFloatStateOf(0f)
        private set

    /** The song can't be read, or it is not in the phone any more. */
    var isUnreadable by mutableStateOf(false)
        private set

    /** Null until they are found. While one is moved, it is where the finger is. */
    var notes by mutableStateOf<List<GameNote>?>(null)
        private set
    var selected by mutableStateOf<GameNote?>(null)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    /** Whether the notes are the ones that were found by themselves. */
    var isAutomatic by mutableStateOf(true)
        private set
    var snap by mutableStateOf(Snap.HALF)
    var hearsNotes by mutableStateOf(true)
    var isPlaying by mutableStateOf(false)
        private set

    /** The time of the song under the line. It changes with each frame of the music: read it only while drawing. */
    var cursorMs by mutableFloatStateOf(0f)
        private set
    /** How big the time is drawn. */
    var dpPerMs by mutableFloatStateOf(0.14f)
        private set
    var wave: ByteArray = ByteArray(0)
        private set
    var grid = BeatGrid(emptyList())
        private set
    val songMs: Int get() = track?.durationMs?.toInt() ?: 0

    private var hits: SongHits? = null
    private var automatic: List<GameNote> = emptyList()
    private var history = EditHistory<List<GameNote>>(emptyList())
    private var openJob: Job? = null
    private var saveJob: Job? = null

    /** The note that is under the finger, as it was. */
    private var grabbed: GameNote? = null
    private val clock = GameClock()
    private var delayMs = 0

    /** Until where the notes were heard. */
    private var heardMs = 0f

    init {
        preparer.hold(this, isBusy = true)
        viewModelScope.launch { sounds.prepare() }
        viewModelScope.launch {
            val id = savedState.get<String>(TRACK)?.toLongOrNull()
            val song = library.tracks.filterNotNull().first().find { it.id == id }
            chosenFrets = settings.options.first().frets
            track = song
            hits = song?.let { found -> songHits.hitsOf(found) { progress = it } }
            hits?.let {
                wave = it.wave
                grid = BeatGrid(it.beats)
                if (grid.isEmpty) snap = Snap.FREE
            }
            isUnreadable = hits == null
            open(instrument, level)
        }
    }

    fun open(instrument: Instrument, level: GameLevel) {
        val song = track ?: return
        val found = hits ?: return
        stop()
        endDrag()
        openJob?.cancel()
        openJob = viewModelScope.launch {
            notes = null
            selected = null
            this@EditorViewModel.instrument = instrument
            this@EditorViewModel.level = level
            automatic = withContext(Dispatchers.Default) { found.notes(instrument, level, chosenFrets) }
            history = EditHistory(charts.notesOf(song, instrument, level, chosenFrets) ?: automatic)
            show()
        }
    }

    private fun show() {
        notes = history.current
        canUndo = history.canUndo
        canRedo = history.canRedo
        isAutomatic = history.current == automatic
        if (selected !in history.current) selected = null
    }

    private fun change(new: List<GameNote>, chosen: GameNote? = null) {
        history.add(new)
        selected = chosen
        show()
        save()
    }

    private fun save() {
        val song = track ?: return
        val new = history.current.takeIf { it != automatic }
        val (instrument, level) = instrument to level
        // Also if the editor is left at once
        saveJob = viewModelScope.launch { withContext(NonCancellable) { charts.save(song, instrument, level, chosenFrets, new) } }
    }

    fun undo() {
        endDrag()
        history.undo()
        show()
        save()
    }

    fun redo() {
        endDrag()
        history.redo()
        show()
        save()
    }

    /** Both can be undone. */
    fun backToAutomatic() = change(automatic)
    fun clear() = change(emptyList())

    fun select(note: GameNote?) {
        selected = note
    }

    /** Where there is already one, it is chosen. */
    fun put(timeMs: Float, lane: Int) {
        val current = notes ?: return
        val atMs = grid.snap(timeMs.toInt(), snap)
        if (timeMs < 0 || timeMs > songMs) return
        val placed = ChartEditor.put(current, GameNote(atMs, lane), songMs)
        if (placed != null) return change(placed.notes, placed.note)
        selected = current.filter { it.lane == lane }.minByOrNull { kotlin.math.abs(it.timeMs - atMs) }
    }

    fun delete() {
        val note = selected ?: return
        change(history.current - note)
    }

    /** To the next line, or to the one before. */
    fun nudge(isLater: Boolean) = replace { it.copy(timeMs = grid.step(it.timeMs, snap, isLater)) }
    fun changeLane(by: Int) = replace { it.copy(lane = (it.lane + by).coerceIn(0, lanes - 1)) }

    fun lengthen(isLonger: Boolean) = replace { note ->
        var end = grid.step(note.endMs, snap, isLonger)
        // A short one has no length until it is long enough
        while (isLonger && end - note.timeMs < ChartEditor.LEAST_LONG_MS) end = grid.step(end, snap, isForward = true)
        note.copy(lengthMs = maxOf(0, end - note.timeMs))
    }

    /** Drums are only hit. */
    val hasLongNotes: Boolean get() = instrument == Instrument.GUITAR

    private fun replace(how: (GameNote) -> GameNote) {
        val note = selected ?: return
        val placed = ChartEditor.put(history.current, how(note), songMs, instead = note) ?: return
        change(placed.notes, placed.note)
    }

    fun startDrag() {
        grabbed = selected
    }

    /** @param byMs how far the finger is from where it came down. 0 if it only goes to another lane */
    fun drag(byMs: Float, lane: Int) = preview { it.copy(timeMs = if (byMs == 0f) it.timeMs else grid.snap((it.timeMs + byMs).toInt(), snap), lane = lane) }

    fun stretch(endMs: Float) = preview { it.copy(lengthMs = maxOf(0, grid.snap(endMs.toInt(), snap) - it.timeMs)) }

    /** Always from the notes as they were, so that the ones that were in the way come back. */
    private fun preview(how: (GameNote) -> GameNote) {
        val note = grabbed ?: return
        val placed = ChartEditor.put(history.current, how(note), songMs, instead = note) ?: return
        notes = placed.notes
        selected = placed.note
    }

    fun endDrag() {
        if (grabbed == null) return
        grabbed = null
        notes?.let { change(it, selected) }
    }

    fun zoom(by: Float) {
        dpPerMs = (dpPerMs * by).coerceIn(0.03f, 0.7f)
    }

    fun moveTo(timeMs: Float) {
        cursorMs = timeMs.coerceIn(0f, songMs.toFloat())
    }

    /** To the next note of any lane, or to the one before, which is chosen. */
    fun goToNote(isNext: Boolean) {
        stop()
        val all = notes ?: return
        val from = selected?.takeIf { it.timeMs == cursorMs.toInt() }
        val note = if (isNext) {
            if (from != null) all.getOrNull(all.indexOf(from) + 1) else all.firstOrNull { it.timeMs >= cursorMs }
        } else {
            if (from != null) all.getOrNull(all.indexOf(from) - 1) else all.lastOrNull { it.timeMs <= cursorMs }
        } ?: return
        selected = note
        moveTo(note.timeMs.toFloat())
    }

    fun play() {
        val song = track ?: return
        if (isPlaying) return stop()
        // It goes out of the screen, and would be deleted without seeing it
        selected = null
        if (cursorMs >= songMs - ChartEditor.LAST_TOUCH_MS) moveTo(0f)
        viewModelScope.launch {
            delayMs = settings.delayMs(gamePlayer.isBluetooth()).first()
            heardMs = cursorMs
            // Always anew: a test may have used the player for itself
            gamePlayer.begin(song.contentUri, cursorMs.toLong())
            clock.start(cursorMs, System.nanoTime())
            gamePlayer.play()
            isPlaying = true
        }
    }

    fun stop() {
        if (!isPlaying) return
        isPlaying = false
        gamePlayer.release()
    }

    fun onFrame() {
        if (!isPlaying) return
        if (gamePlayer.hasFailed || gamePlayer.isAtEnd || !gamePlayer.isWanted) return stop()
        val playedMs = clock.update(gamePlayer.positionMs.toFloat(), System.nanoTime())
        // The sound of the note takes as long as the song to be heard
        if (hearsNotes && notes.orEmpty().any { it.timeMs > heardMs && it.timeMs <= playedMs }) sounds.play(GameSound.TICK)
        heardMs = playedMs
        moveTo(playedMs - delayMs)
    }

    /** Once all the changes are kept, which the game reads again. */
    fun test(open: (Track, Instrument, GameLevel, Int) -> Unit) {
        val song = track ?: return
        stop()
        endDrag()
        viewModelScope.launch {
            saveJob?.join()
            open(song, instrument, level, cursorMs.toInt())
        }
    }

    override fun onCleared() {
        preparer.hold(this, isBusy = false)
        stop()
        sounds.release()
    }

    companion object {
        const val TRACK = "track"
        const val INSTRUMENT = "instrument"
        const val LEVEL = "level"
    }
}
