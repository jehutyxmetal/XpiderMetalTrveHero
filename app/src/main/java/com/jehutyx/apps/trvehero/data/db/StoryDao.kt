package com.jehutyx.apps.trvehero.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The story of a band. The ones that only give concerts have none. */
@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val bandId: Int,
    /** Where it stopped. All empty between two chapters. */
    val chapter: String = "",
    val scene: String = "",
    val line: Int = 0,
    /** The chapters that are over, with commas. */
    val done: String = "",
    /** How each battle ended, as StoryProgress writes it. */
    val endings: String = ""
)

@Dao
interface StoryDao {
    /** Of the band that is played now. */
    @Query("SELECT * FROM stories WHERE bandId = (SELECT id FROM band ORDER BY openedAtMs DESC, id DESC LIMIT 1)")
    fun observe(): Flow<StoryEntity?>

    @Query("SELECT * FROM stories")
    fun observeAll(): Flow<List<StoryEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM stories WHERE bandId = :bandId)")
    suspend fun hasStory(bandId: Int): Boolean

    @Upsert
    suspend fun put(story: StoryEntity)

    @Query("DELETE FROM stories WHERE bandId = :bandId")
    suspend fun delete(bandId: Int)
}
