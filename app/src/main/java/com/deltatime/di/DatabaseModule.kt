package com.deltatime.di

import android.content.Context
import androidx.room.Room
import com.deltatime.data.dao.TimestampRecordDao
import com.deltatime.data.dao.TrackerDao
import com.deltatime.data.database.DeltaTimeDatabase
import com.deltatime.data.repository.ThemePreferencesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DeltaTimeDatabase {
        return Room.databaseBuilder(
            context,
            DeltaTimeDatabase::class.java,
            "deltatime_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideTrackerDao(database: DeltaTimeDatabase): TrackerDao {
        return database.trackerDao()
    }

    @Provides
    @Singleton
    fun provideTimestampRecordDao(database: DeltaTimeDatabase): TimestampRecordDao {
        return database.timestampRecordDao()
    }

    @Provides
    @Singleton
    fun provideThemePreferencesRepository(
        @ApplicationContext context: Context
    ): ThemePreferencesRepository {
        return ThemePreferencesRepository(context)
    }
}
