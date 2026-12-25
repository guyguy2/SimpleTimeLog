package com.happypuppy.simpletimelog

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.screens.gestural.SwipeableTrackerRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class SwipeableTrackerRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val idleTracker = Tracker(
        id = 1L,
        name = "Idle Test Tracker",
        emoji = null,
        colorHex = null,
        state = TrackerState.Idle,
        currentStartTime = null,
        lastDelta = null,
        averageDelta = null,
        totalRecords = 0,
        todayRecords = 0,
    )

    private val runningTracker = idleTracker.copy(
        id = 2L,
        name = "Running Test Tracker",
        state = TrackerState.Running(since = Instant.parse("2026-04-29T07:00:00Z")),
        currentStartTime = Instant.parse("2026-04-29T07:00:00Z"),
    )

    @Test
    fun idleRow_swipeRight_invokesOnStart() {
        var startCount = 0
        var stopCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SwipeableTrackerRow(
                tracker = idleTracker,
                runningFraction = 0f,
                onStart = { startCount++ },
                onStop = { stopCount++ },
                onArchive = { archiveCount++ },
            )
        }

        composeTestRule.onNodeWithText("Idle Test Tracker").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        assertEquals(1, startCount)
        assertEquals(0, stopCount)
        assertEquals(0, archiveCount)
    }

    @Test
    fun idleRow_swipeLeft_invokesOnArchive() {
        var startCount = 0
        var stopCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SwipeableTrackerRow(
                tracker = idleTracker,
                runningFraction = 0f,
                onStart = { startCount++ },
                onStop = { stopCount++ },
                onArchive = { archiveCount++ },
            )
        }

        composeTestRule.onNodeWithText("Idle Test Tracker").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(0, startCount)
        assertEquals(0, stopCount)
        assertEquals(1, archiveCount)
    }

    @Test
    fun runningRow_swipeLeft_invokesOnStop() {
        var startCount = 0
        var stopCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SwipeableTrackerRow(
                tracker = runningTracker,
                runningFraction = 1f,
                onStart = { startCount++ },
                onStop = { stopCount++ },
                onArchive = { archiveCount++ },
            )
        }

        composeTestRule.onNodeWithText("Running Test Tracker").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(0, startCount)
        assertEquals(1, stopCount)
        assertEquals(0, archiveCount)
    }

    @Test
    fun runningRow_swipeRight_doesNotInvokeOnStart() {
        var startCount = 0
        var stopCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SwipeableTrackerRow(
                tracker = runningTracker,
                runningFraction = 1f,
                onStart = { startCount++ },
                onStop = { stopCount++ },
                onArchive = { archiveCount++ },
            )
        }

        // Running row disables StartToEnd; swipeRight should be a no-op for callbacks.
        composeTestRule.onNodeWithText("Running Test Tracker").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        assertEquals(0, startCount)
        assertEquals(0, stopCount)
        assertEquals(0, archiveCount)
    }
}
