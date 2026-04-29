package com.deltatime.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable data object CardsTab : Screen()
    @Serializable data object TimelineTab : Screen()
    @Serializable data object MinimalTab : Screen()
    @Serializable data object DashboardTab : Screen()
    @Serializable data object GesturalTab : Screen()

    @Serializable data class TrackerDetail(val trackerId: Long) : Screen()
    @Serializable data class CreateTracker(val suggestedName: String? = null) : Screen()
}
