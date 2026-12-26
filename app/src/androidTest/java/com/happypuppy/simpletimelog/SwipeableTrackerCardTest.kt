package com.happypuppy.simpletimelog

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.components.SwipeableTrackerCard
import com.happypuppy.simpletimelog.ui.components.TrackerCard
import com.happypuppy.simpletimelog.ui.theme.SimpleTimeLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SwipeableTrackerCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleTracker = Tracker(
        id = 1L,
        name = "Commute Swipe Test",
        emoji = null,
        colorHex = null,
        state = TrackerState.Idle,
        currentStartTime = null,
        lastDelta = null,
        averageDelta = null,
        totalRecords = 2,
        todayRecords = 1,
    )

    @Test
    fun swipeRight_invokesOnOpenHistory() {
        var historyCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SimpleTimeLogTheme {
                SwipeableTrackerCard(
                    enabled = true,
                    onOpenHistory = { historyCount++ },
                    onArchive = { archiveCount++ },
                ) {
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        onClick = {},
                        onLongClick = {},
                        onOpenOptions = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()

        assertEquals(1, historyCount)
        assertEquals(0, archiveCount)
    }

    @Test
    fun swipeLeft_invokesOnArchive() {
        var historyCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SimpleTimeLogTheme {
                SwipeableTrackerCard(
                    enabled = true,
                    onOpenHistory = { historyCount++ },
                    onArchive = { archiveCount++ },
                ) {
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        onClick = {},
                        onLongClick = {},
                        onOpenOptions = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(0, historyCount)
        assertEquals(1, archiveCount)
    }

    @Test
    fun whenDisabled_swipesDoNotInvokeCallbacks() {
        var historyCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SimpleTimeLogTheme {
                SwipeableTrackerCard(
                    enabled = false,
                    onOpenHistory = { historyCount++ },
                    onArchive = { archiveCount++ },
                ) {
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        onClick = {},
                        onLongClick = {},
                        onOpenOptions = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeRight() }
        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(0, historyCount)
        assertEquals(0, archiveCount)
    }
}
