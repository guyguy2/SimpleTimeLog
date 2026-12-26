package com.happypuppy.simpletimelog.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.RoomDatabase
import com.happypuppy.simpletimelog.data.dao.TimestampRecordDao
import com.happypuppy.simpletimelog.data.dao.TrackerDao
import com.happypuppy.simpletimelog.data.database.SimpleTimeLogDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SimpleTimeLogDatabase {
        return Room.databaseBuilder(
            context,
            SimpleTimeLogDatabase::class.java,
            SimpleTimeLogDatabase.DATABASE_NAME,
        )
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .addMigrations(
                SimpleTimeLogDatabase.MIGRATION_1_2,
                SimpleTimeLogDatabase.MIGRATION_2_3,
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideTrackerDao(database: SimpleTimeLogDatabase): TrackerDao {
        return database.trackerDao()
    }

    @Provides
    @Singleton
    fun provideTimestampRecordDao(database: SimpleTimeLogDatabase): TimestampRecordDao {
        return database.timestampRecordDao()
    }

    @Provides
    @Singleton
    fun provideSettingsDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.settingsDataStore
}
