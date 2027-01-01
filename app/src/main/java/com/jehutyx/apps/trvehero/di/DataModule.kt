package com.jehutyx.apps.trvehero.di

import android.content.Context
import androidx.room.Room
import com.jehutyx.apps.trvehero.data.db.CareerDao
import com.jehutyx.apps.trvehero.data.db.ChartDao
import com.jehutyx.apps.trvehero.data.db.GameDatabase
import com.jehutyx.apps.trvehero.data.db.GameRecordDao
import com.jehutyx.apps.trvehero.data.db.StoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): GameDatabase =
        Room.databaseBuilder(context, GameDatabase::class.java, "game.db").build()

    @Provides
    fun records(database: GameDatabase): GameRecordDao = database.records()

    @Provides
    fun career(database: GameDatabase): CareerDao = database.career()

    @Provides
    fun charts(database: GameDatabase): ChartDao = database.charts()

    @Provides
    fun stories(database: GameDatabase): StoryDao = database.stories()
}
