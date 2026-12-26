package com.happypuppy.simpletimelog.widget

import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class TimeLogWidgetTest {

    private fun tracker(
        id: Long,
        name: String,
        sortOrder: Int,
        totalRecords: Int = 0,
        lastTimestamp: Instant? = null,
    ) = Tracker(
        id = id,
        name = name,
        sortOrder = sortOrder,
        state = TrackerState.Idle,
        lastTimestamp = lastTimestamp,
        totalRecords = totalRecords,
    )

    @Test
    fun selectWidgetTrackersAppliesSortOrderAndCapsAtThree() {
        val trackers = listOf(
            tracker(1, "Zulu", sortOrder = 0, totalRecords = 2, lastTimestamp = Instant.ofEpochSecond(100)),
            tracker(2, "Alpha", sortOrder = 1, totalRecords = 10, lastTimestamp = Instant.ofEpochSecond(500)),
            tracker(3, "Mike", sortOrder = 2, totalRecords = 5, lastTimestamp = Instant.ofEpochSecond(300)),
            tracker(4, "Bravo", sortOrder = 3, totalRecords = 20, lastTimestamp = Instant.ofEpochSecond(900)),
        )

        assertEquals(
            listOf("Zulu", "Alpha", "Mike"),
            selectWidgetTrackers(trackers, TrackerSortOrder.MANUAL).map { it.name },
        )
        assertEquals(
            listOf("Alpha", "Bravo", "Mike"),
            selectWidgetTrackers(trackers, TrackerSortOrder.NAME).map { it.name },
        )
        assertEquals(
            listOf("Bravo", "Alpha", "Mike"),
            selectWidgetTrackers(trackers, TrackerSortOrder.MOST_USED).map { it.name },
        )
        assertEquals(
            listOf("Bravo", "Alpha", "Mike"),
            selectWidgetTrackers(trackers, TrackerSortOrder.RECENT).map { it.name },
        )
    }

    @Test
    fun maxTrackersForWidgetHeightScalesUpWhenWidgetIsResizedTaller() {
        assertEquals(3, maxTrackersForWidgetHeight(110f))
        assertEquals(3, maxTrackersForWidgetHeight(179f))
        assertEquals(4, maxTrackersForWidgetHeight(180f))
        assertEquals(4, maxTrackersForWidgetHeight(249f))
        assertEquals(5, maxTrackersForWidgetHeight(250f))
        assertEquals(5, maxTrackersForWidgetHeight(340f))
    }

    @Test
    fun selectWidgetTrackersRespectsCustomMaxCount() {
        val trackers = (1..6).map { idx ->
            tracker(idx.toLong(), "Tracker $idx", sortOrder = idx)
        }

        assertEquals(
            listOf("Tracker 1", "Tracker 2", "Tracker 3", "Tracker 4", "Tracker 5"),
            selectWidgetTrackers(trackers, TrackerSortOrder.MANUAL, maxCount = 5).map { it.name },
        )
        assertEquals(
            listOf("Tracker 1", "Tracker 2"),
            selectWidgetTrackers(trackers, TrackerSortOrder.MANUAL, maxCount = 2).map { it.name },
        )
        assertEquals(
            emptyList<String>(),
            selectWidgetTrackers(trackers, TrackerSortOrder.MANUAL, maxCount = 0).map { it.name },
        )
    }
}
