package com.jehutyx.apps.trvehero.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The notes of a song that were changed by hand. */
@Entity(tableName = "charts", indices = [Index("trackId")])
data class ChartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The phone can give another one to the same song, so its name and artist are kept too. */
    val trackId: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val instrument: String,
    /** The name of its GameLevel, with the number of frets if it is not the usual one. */
    val level: String,
    /** As SavedNotes writes them. */
    val notes: String
)

@Dao
interface ChartDao {
    /** The levels that have notes. */
    @Query("SELECT DISTINCT level FROM charts WHERE instrument = :instrument AND notes != '' AND $OF_SONG")
    fun observeLevels(trackId: Long, title: String, artist: String, durationMs: Long, instrument: String): Flow<List<String>>

    @Query("SELECT * FROM charts WHERE instrument = :instrument AND level = :level AND $OF_SONG ORDER BY trackId = :trackId DESC LIMIT 1")
    suspend fun find(trackId: Long, title: String, artist: String, durationMs: Long, instrument: String, level: String): ChartEntity?

    @Query("SELECT * FROM charts ORDER BY title, instrument, level")
    suspend fun all(): List<ChartEntity>

    @Upsert
    suspend fun put(chart: ChartEntity)

    @Query("DELETE FROM charts WHERE id = :id")
    suspend fun delete(id: Long)

    private companion object {
        /** An id can be of another song later. */
        const val OF_SONG = "ABS(durationMs - :durationMs) < 1000 AND (trackId = :trackId OR (title = :title AND artist = :artist))"
    }
}
