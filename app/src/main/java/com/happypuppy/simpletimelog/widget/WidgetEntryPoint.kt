package com.happypuppy.simpletimelog.widget

import com.happypuppy.simpletimelog.data.repository.ThemePreferencesRepository
import com.happypuppy.simpletimelog.data.repository.TrackerRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun trackerRepository(): TrackerRepository
    fun themePreferencesRepository(): ThemePreferencesRepository
}
