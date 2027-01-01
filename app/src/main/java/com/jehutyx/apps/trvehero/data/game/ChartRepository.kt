package com.jehutyx.apps.trvehero.data.game

import com.jehutyx.apps.trvehero.core.editor.SavedNotes
import com.jehutyx.apps.trvehero.core.game.EditedLevel
import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameNote
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.db.ChartDao
import com.jehutyx.apps.trvehero.data.db.ChartEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The notes that were changed by hand. The ones that are found by themselves are never written over. */
@Singleton
class ChartRepository @Inject constructor(private val dao: ChartDao) {
    /** The changes are written, and read, in the order in which they were made. */
    private val mutex = Mutex()

    /** Null if they were not changed. */
    suspend fun notesOf(track: Track, instrument: Instrument, level: GameLevel, frets: Frets): List<GameNote>? = mutex.withLock {
        find(track, instrument, level, frets)?.let { SavedNotes.read(it.notes, instrument.lanes(level, frets)) }
    }

    /** @param notes null to go back to the ones that are found by themselves */
    suspend fun save(track: Track, instrument: Instrument, level: GameLevel, frets: Frets, notes: List<GameNote>?) = mutex.withLock {
        val before = find(track, instrument, level, frets)
        if (notes == null) {
            before?.let { dao.delete(it.id) }
        } else {
            dao.put(ChartEntity(before?.id ?: 0, track.id, track.title, track.artist, track.durationMs, instrument.name, frets.keyOf(instrument, level), SavedNotes.write(notes)))
        }
    }

    suspend fun all(): List<EditedLevel> = mutex.withLock { dao.all().map { EditedLevel(it.title, it.artist, it.durationMs, it.instrument, it.level, it.notes) } }

    /** Returns false if the phone has its own notes for this level, which stay as they are. */
    suspend fun restore(edited: EditedLevel): Boolean = mutex.withLock {
        with(edited) {
            if (dao.find(NO_ID, title, artist, durationMs, instrument, level) != null) return@withLock false
            // The song is found by its name
            dao.put(ChartEntity(0, NO_ID, title, artist, durationMs, instrument, level, notes))
        }
        true
    }

    private suspend fun find(track: Track, instrument: Instrument, level: GameLevel, frets: Frets) =
        dao.find(track.id, track.title, track.artist, track.durationMs, instrument.name, frets.keyOf(instrument, level))

    /** Which levels are played with changed notes. */
    fun editedLevels(track: Track, instrument: Instrument, frets: Frets): Flow<Set<GameLevel>> =
        dao.observeLevels(track.id, track.title, track.artist, track.durationMs, instrument.name)
            .map { names -> GameLevel.entries.filterTo(HashSet()) { frets.keyOf(instrument, it) in names } }.distinctUntilChanged()

    private companion object {
        const val NO_ID = -1L
    }
}
