package com.jehutyx.apps.trvehero.data.game

import com.jehutyx.apps.trvehero.core.game.Frets
import com.jehutyx.apps.trvehero.core.game.GameLevel
import com.jehutyx.apps.trvehero.core.game.GameResult
import com.jehutyx.apps.trvehero.core.game.Instrument
import com.jehutyx.apps.trvehero.core.game.PlayStyle
import com.jehutyx.apps.trvehero.core.game.Row
import com.jehutyx.apps.trvehero.core.model.Track
import com.jehutyx.apps.trvehero.data.db.GameRecordDao
import com.jehutyx.apps.trvehero.data.db.GameRecordEntity
import com.jehutyx.apps.trvehero.data.library.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @property frets only if they are not the ones of the level
 * @property style how it was played
 * @property isEdited whether its notes were changed by hand: its points can't be compared with those of the others
 */
data class SongRecord(val track: Track, val instrument: Instrument, val level: GameLevel, val isEdited: Boolean, val best: GameRecordEntity, val frets: Frets = Frets.AUTO, val style: PlayStyle = PlayStyle.TAPS)

@Singleton
class GameRecordsRepository @Inject constructor(private val dao: GameRecordDao, library: LibraryRepository) {
    private data class Part(val instrument: Instrument, val level: GameLevel, val frets: Frets, val style: PlayStyle, val isEdited: Boolean) {
        /** The guitar was the first one, and its records have only the level. */
        val name: String = (if (instrument == Instrument.GUITAR) "" else "${instrument.name}_") + frets.keyOf(instrument, level) + style.suffix + if (isEdited) "_EDITED" else ""
    }

    private val parts: Map<String, Part> = Instrument.entries
        .flatMap { instrument ->
            GameLevel.entries.flatMap { level ->
                Frets.entries.map { it.on(instrument, level) }.distinct().flatMap { frets ->
                    PlayStyle.entries.map { it.on(instrument) }.distinct().flatMap { style -> listOf(false, true).map { Part(instrument, level, frets, style, it) } }
                }
            }
        }
        .associateBy { it.name }

    /** Of the songs that are still here, the last one that was played first. */
    val songs: Flow<List<SongRecord>> = combine(dao.observe(), library.all.filterNotNull()) { rows, tracks ->
        val byId = tracks.associateBy { it.id }
        rows.mapNotNull { row -> byId[row.trackId]?.let { track -> parts[row.level]?.let { SongRecord(track, it.instrument, it.level, it.isEdited, row, it.frets, it.style) } } }
    }.flowOn(Dispatchers.Default)

    /** @param edited the levels whose notes were changed by hand */
    fun ofSong(trackId: Long, instrument: Instrument, frets: Frets, style: PlayStyle, edited: Set<GameLevel>): Flow<Map<GameLevel, GameRecordEntity>> = dao.observe().map { rows ->
        rows.filter { it.trackId == trackId }
            .mapNotNull { row -> parts[row.level]?.takeIf { it.instrument == instrument && it.frets == frets.on(instrument, it.level) && it.style == style.on(instrument) && it.isEdited == it.level in edited }?.let { it.level to row } }.toMap()
    }.distinctUntilChanged()

    /** Keeps the best of each one and of what was here. Returns how many there were. */
    suspend fun restore(rows: List<Row>): Int = rows.mapNotNull { row ->
        GameRecordEntity(
            row["trackId"]?.toLongOrNull() ?: return@mapNotNull null, row["level"] ?: return@mapNotNull null, row["score"]?.toLongOrNull() ?: return@mapNotNull null,
            row["accuracy"]?.toFloatOrNull() ?: 0f, row["bestCombo"]?.toIntOrNull() ?: 0, row["playedAtMs"]?.toLongOrNull() ?: 0L
        )
    }.onEach { dao.save(it) }.size

    /** Returns whether it is the highest score of the song in this level. */
    suspend fun save(track: Track, instrument: Instrument, level: GameLevel, frets: Frets, style: PlayStyle, isEdited: Boolean, result: GameResult): Boolean {
        // Nothing was touched
        if (result.score == 0L) return false
        val part = Part(instrument, level, frets.on(instrument, level), style.on(instrument), isEdited)
        val before = dao.save(GameRecordEntity(track.id, part.name, result.score, result.accuracy, result.bestCombo, System.currentTimeMillis()))
        return before == null || result.score > before.score
    }
}
