package com.jehutyx.apps.trvehero.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.jehutyx.apps.trvehero.core.career.Band
import kotlinx.coroutines.flow.Flow

/** Each one has its own career. */
@Entity(tableName = "band")
data class BandEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val logo: String,
    /** The name of its BandColor. */
    val color: String,
    val money: Long,
    val fans: Long,
    /** The names of its Gear, with commas. */
    val owned: String,
    val used: String,
    @ColumnInfo(defaultValue = "") val image: String = "",
    @ColumnInfo(defaultValue = "") val imageCredit: String = "",
    @ColumnInfo(defaultValue = "0") val picksSongs: Boolean = false,
    @ColumnInfo(defaultValue = "1") val hasStarted: Boolean = true,
    /** Who is in it and what they play, as Lineup writes it. */
    @ColumnInfo(defaultValue = "") val members: String = "",
    @ColumnInfo(defaultValue = "") val won: String = "",
    @ColumnInfo(defaultValue = "1") val isClassic: Boolean = true,
    /** The longest song that the chance can choose. 0 if there is no limit. */
    @ColumnInfo(defaultValue = "0") val maxMinutes: Int = 0,
    /** The one that was opened last is the one that is played. */
    @ColumnInfo(defaultValue = "0") val openedAtMs: Long = 0L,
    /** What each Post has learned in them. */
    @ColumnInfo(defaultValue = "") val experience: String = "",
    /** What raises those who fell. */
    @ColumnInfo(defaultValue = "2") val beers: Int = Band.FIRST_BEERS,
    /** The names of the Posts of those who fell, with commas. */
    @ColumnInfo(defaultValue = "") val fallen: String = "",
    /** What it carries to the battles, as Item writes it. */
    @ColumnInfo(defaultValue = "") val items: String = "",
    /** Where it is in the map. */
    @ColumnInfo(defaultValue = "") val spot: String = "",
    /** What its fights in the map left of each one, as Worn writes it. */
    @ColumnInfo(defaultValue = "") val worn: String = "",
    /** Where its concerts are in the map, as Stops writes them. */
    @ColumnInfo(defaultValue = "") val stops: String = "",
    /** Who has already helped it in the map, with commas. */
    @ColumnInfo(defaultValue = "") val helped: String = "",
    /** What it bought for those who look for trouble, as Good writes it. */
    @ColumnInfo(defaultValue = "") val goods: String = ""
)

data class BandStars(val bandId: Int, val stars: Int)

/** A concert of a band that was at least opened. */
@Entity(tableName = "gigs", primaryKeys = ["bandId", "gig"])
data class GigEntity(
    /** When there was only one band, it was the first. */
    @ColumnInfo(defaultValue = "1") val bandId: Int,
    /** The key of its Gig. */
    val gig: String,
    /** The ids of its songs, with commas. Some may not be in the phone any more. */
    val songs: String,
    /** The best ones. 0 if it was never finished. */
    val stars: Int = 0,
    val score: Long = 0L,
    /** Whether its songs were chosen by the player: nothing changes them by itself. */
    @ColumnInfo(defaultValue = "0") val isChosen: Boolean = false,
    /** The genre that it is about. Empty if it has none. */
    @ColumnInfo(defaultValue = "") val theme: String = ""
)

@Entity(tableName = "song_difficulties")
data class SongDifficultyEntity(
    @PrimaryKey val trackId: Long,
    /** The id can be of another song later. */
    val durationMs: Long,
    /** Null for a song that can't be played. */
    val difficulty: Float?,
    /** The one of Difficulty when it was measured. */
    @ColumnInfo(defaultValue = "0") val version: Int = 0
)

@Dao
interface CareerDao {
    /** The one that is played now. */
    @Query("SELECT * FROM band ORDER BY openedAtMs DESC, id DESC LIMIT 1")
    fun observeBand(): Flow<BandEntity?>

    @Query("SELECT * FROM band ORDER BY openedAtMs DESC, id DESC LIMIT 1")
    suspend fun band(): BandEntity?

    @Query("SELECT * FROM band ORDER BY openedAtMs DESC, id DESC")
    fun observeBands(): Flow<List<BandEntity>>

    @Query("SELECT * FROM band")
    suspend fun bands(): List<BandEntity>

    @Query("UPDATE band SET openedAtMs = :nowMs WHERE id = :id")
    suspend fun openBand(id: Int, nowMs: Long)

    @Query("DELETE FROM band WHERE id = :id")
    suspend fun deleteBand(id: Int)

    @Query("DELETE FROM gigs WHERE bandId = :bandId")
    suspend fun deleteGigs(bandId: Int)

    @Query("DELETE FROM gigs WHERE bandId = :bandId AND gig = :gig")
    suspend fun deleteGig(bandId: Int, gig: String)

    @Query("SELECT bandId, SUM(stars) AS stars FROM gigs GROUP BY bandId")
    fun observeStars(): Flow<List<BandStars>>

    @Upsert
    suspend fun putBand(band: BandEntity)

    /** Of the band that is played now. */
    @Query("SELECT * FROM gigs WHERE bandId = (SELECT id FROM band ORDER BY openedAtMs DESC, id DESC LIMIT 1)")
    fun observeGigs(): Flow<List<GigEntity>>

    @Query("SELECT * FROM gigs WHERE bandId = :bandId")
    suspend fun gigs(bandId: Int): List<GigEntity>

    @Upsert
    suspend fun putGig(gig: GigEntity)

    @Query("SELECT * FROM song_difficulties")
    fun observeDifficulties(): Flow<List<SongDifficultyEntity>>

    @Query("SELECT * FROM song_difficulties")
    suspend fun difficulties(): List<SongDifficultyEntity>

    @Upsert
    suspend fun putDifficulty(song: SongDifficultyEntity)
}
