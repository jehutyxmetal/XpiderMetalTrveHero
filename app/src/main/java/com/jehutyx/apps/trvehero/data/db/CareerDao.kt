package com.jehutyx.apps.trvehero.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** There is only one band. */
@Entity(tableName = "band")
data class BandEntity(
    @PrimaryKey val id: Int = ONLY,
    val name: String,
    val logo: String,
    /** The name of its BandColor. */
    val color: String,
    val money: Long,
    val fans: Long,
    /** The names of its Gear, with commas. */
    val owned: String,
    val used: String
) {
    companion object {
        const val ONLY = 1
    }
}

/** A concert that was at least opened. */
@Entity(tableName = "gigs")
data class GigEntity(
    /** The one of its Gig. */
    @PrimaryKey val gig: String,
    /** The ids of its songs, with commas. Some may not be in the phone any more. */
    val songs: String,
    /** The best ones. 0 if it was never finished. */
    val stars: Int = 0,
    val score: Long = 0L
)

@Entity(tableName = "song_difficulties")
data class SongDifficultyEntity(
    @PrimaryKey val trackId: Long,
    /** The id can be of another song later. */
    val durationMs: Long,
    /** Null for a song that can't be played. */
    val difficulty: Float?
)

@Dao
interface CareerDao {
    @Query("SELECT * FROM band WHERE id = ${BandEntity.ONLY}")
    fun observeBand(): Flow<BandEntity?>

    @Query("SELECT * FROM band WHERE id = ${BandEntity.ONLY}")
    suspend fun band(): BandEntity?

    @Upsert
    suspend fun putBand(band: BandEntity)

    @Query("SELECT * FROM gigs")
    fun observeGigs(): Flow<List<GigEntity>>

    @Query("SELECT * FROM gigs")
    suspend fun gigs(): List<GigEntity>

    @Upsert
    suspend fun putGig(gig: GigEntity)

    @Query("SELECT * FROM song_difficulties")
    fun observeDifficulties(): Flow<List<SongDifficultyEntity>>

    @Query("SELECT * FROM song_difficulties")
    suspend fun difficulties(): List<SongDifficultyEntity>

    @Upsert
    suspend fun putDifficulty(song: SongDifficultyEntity)
}
