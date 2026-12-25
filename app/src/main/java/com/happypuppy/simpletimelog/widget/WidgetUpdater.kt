package com.happypuppy.simpletimelog.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface WidgetUpdater {
    suspend fun refresh()
}

@Singleton
class GlanceWidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : WidgetUpdater {
    override suspend fun refresh() {
        try {
            TimeLogWidget().updateAll(context)
        } catch (_: Exception) {
            // No-op when launcher/widget manager is unavailable (for example in tests).
        }
    }
}
