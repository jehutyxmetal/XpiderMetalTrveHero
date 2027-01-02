package com.jehutyx.apps.trvehero.data.db

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.Entity
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.AutoMigrationSpec
import kotlinx.coroutines.flow.Flow

/** The best of a song in each level. Each number can be of another time that it was played. */
@Entity(tableName = "game_records", primaryKeys = ["trackId", "level"])
data class GameRecordEntity(
    val trackId: Long,
    /** The name of its GameLevel, after the one of its Instrument if it is not the guitar, and with more if it has other frets, if a finger slides or if the notes were changed by hand. */
    val level: String,
    val score: Long,
    /** From 0 to 1. */
    val accuracy: Float,
    val bestCombo: Int,
    val playedAtMs: Long
) {
    fun bestWith(other: GameRecordEntity?): GameRecordEntity = if (other == null) this else copy(
        score = maxOf(score, other.score),
        accuracy = maxOf(accuracy, other.accuracy),
        bestCombo = maxOf(bestCombo, other.bestCombo),
        playedAtMs = maxOf(playedAtMs, other.playedAtMs)
    )
}

@Dao
interface GameRecordDao {
    @Query("SELECT * FROM game_records ORDER BY playedAtMs DESC")
    fun observe(): Flow<List<GameRecordEntity>>

    @Query("SELECT * FROM game_records WHERE trackId = :trackId AND level = :level")
    suspend fun get(trackId: Long, level: String): GameRecordEntity?

    @Upsert
    suspend fun put(record: GameRecordEntity)

    /** Keeps the best of [record] and of what was there, which is returned. */
    @Transaction
    suspend fun save(record: GameRecordEntity): GameRecordEntity? {
        val before = get(record.trackId, record.level)
        put(record.bestWith(before))
        return before
    }
}

/** There are no gifts in the battles any more. */
@DeleteColumn(tableName = "band", columnName = "gifts")
class WithoutGifts : AutoMigrationSpec

@Database(
    entities = [GameRecordEntity::class, BandEntity::class, GigEntity::class, SongDifficultyEntity::class, ChartEntity::class, StoryEntity::class],
    version = 13, autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7), AutoMigration(from = 7, to = 8), AutoMigration(from = 8, to = 9), AutoMigration(from = 9, to = 10), AutoMigration(from = 10, to = 11, spec = WithoutGifts::class), AutoMigration(from = 11, to = 12), AutoMigration(from = 12, to = 13)]
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun records(): GameRecordDao
    abstract fun career(): CareerDao
    abstract fun charts(): ChartDao
    abstract fun stories(): StoryDao
}
