package com.happypuppy.simpletimelog

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
                ) { a11yActions ->
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        extraCustomActions = a11yActions,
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
                ) { a11yActions ->
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        extraCustomActions = a11yActions,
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
    fun consecutiveSwipes_bothInvokeCallbacksAndReset() {
        var historyCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SimpleTimeLogTheme {
                SwipeableTrackerCard(
                    enabled = true,
                    onOpenHistory = { historyCount++ },
                    onArchive = { archiveCount++ },
                ) { a11yActions ->
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        extraCustomActions = a11yActions,
                        onClick = {},
                        onLongClick = {},
                        onOpenOptions = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(1, historyCount)
        assertEquals(1, archiveCount)
    }

    @Test
    fun customAccessibilityActions_attachedToTrackerCardNodeAndInvokeCallbacks() {
        var historyCount = 0
        var archiveCount = 0

        composeTestRule.setContent {
            SimpleTimeLogTheme {
                SwipeableTrackerCard(
                    enabled = true,
                    onOpenHistory = { historyCount++ },
                    onArchive = { archiveCount++ },
                ) { a11yActions ->
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        extraCustomActions = a11yActions,
                        onClick = {},
                        onLongClick = {},
                        onOpenOptions = {},
                    )
                }
            }
        }

        val cardNode = composeTestRule
            .onNode(hasClickAction() and hasText("Commute Swipe Test"))
            .fetchSemanticsNode()
        val actions = cardNode.config.getOrNull(SemanticsActions.CustomActions)
        assertNotNull(actions)
        assertEquals(2, actions!!.size)

        assertTrue(actions[0].action())
        assertTrue(actions[1].action())
        assertEquals(1, historyCount)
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
                ) { a11yActions ->
                    TrackerCard(
                        tracker = sampleTracker,
                        use24Hour = true,
                        extraCustomActions = a11yActions,
                        onClick = {},
                        onLongClick = {},
                        onOpenOptions = {},
                    )
                }
            }
        }

        val cardNode = composeTestRule
            .onNode(hasClickAction() and hasText("Commute Swipe Test"))
            .fetchSemanticsNode()
        val actions = cardNode.config.getOrNull(SemanticsActions.CustomActions)
        assertTrue(actions.isNullOrEmpty())

        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeRight() }
        composeTestRule.onNodeWithText("Commute Swipe Test").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertEquals(0, historyCount)
        assertEquals(0, archiveCount)
    }

    @Test
    fun trackerCard_exposesNamedOnClickLabelWithoutDuplicateToggleSemantics() {
        composeTestRule.setContent {
            SimpleTimeLogTheme {
                TrackerCard(
                    tracker = sampleTracker,
                    use24Hour = true,
                    onClick = {},
                    onLongClick = {},
                    onOpenOptions = {},
                )
            }
        }

        val cardNode = composeTestRule
            .onNode(hasClickAction() and hasText("Commute Swipe Test"))
            .fetchSemanticsNode()
        val clickAction = cardNode.config.getOrNull(SemanticsActions.OnClick)
        assertEquals("Start Commute Swipe Test", clickAction?.label)

        // Inner circular toggle button is cleared from TalkBack semantics to prevent a duplicate focus stop.
        val duplicateToggleNodes = composeTestRule
            .onAllNodesWithContentDescription("Start Commute Swipe Test")
            .fetchSemanticsNodes()
        assertEquals(0, duplicateToggleNodes.size)
    }
}
