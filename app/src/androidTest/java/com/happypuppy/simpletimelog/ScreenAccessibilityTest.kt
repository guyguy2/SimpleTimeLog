package com.happypuppy.simpletimelog

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ScreenAccessibilityTest {

    private val hiltRule = HiltAndroidRule(this)
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(hiltRule)
        .around(composeRule)

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.enableAccessibilityChecks()
    }

    private fun checkAllWindows() {
        composeRule.waitForIdle()
        composeRule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    @Test
    fun trackersScreen_passesAccessibilityChecks() {
        val appName = composeRule.activity.getString(R.string.app_name)
        composeRule.onNodeWithText(appName).assertExists()
        checkAllWindows()
    }

    @Test
    fun timelineScreen_passesAccessibilityChecks() {
        val label = composeRule.activity.getString(R.string.nav_tab_timeline)
        composeRule.onNodeWithText(label).performClick()
        checkAllWindows()
    }

    @Test
    fun insightsScreen_passesAccessibilityChecks() {
        val label = composeRule.activity.getString(R.string.nav_tab_insights)
        composeRule.onNodeWithText(label).performClick()
        val todayLabel = composeRule.activity.getString(R.string.insights_today)
        composeRule.onNodeWithText(todayLabel).assertExists()
        checkAllWindows()
    }

    @Test
    fun settingsAndArchivedAndAbout_passAccessibilityChecks() {
        val settingsCd = composeRule.activity.getString(R.string.cd_open_settings)
        composeRule.onNodeWithContentDescription(settingsCd).performClick()
        val themeTitle = composeRule.activity.getString(R.string.settings_theme_title)
        composeRule.onNodeWithText(themeTitle).assertExists()
        checkAllWindows()

        val archivedTitle = composeRule.activity.getString(R.string.settings_archived_title)
        composeRule.onNodeWithText(archivedTitle).performScrollTo().performClick()
        val archivedScreenTitle = composeRule.activity.getString(R.string.archived_title)
        composeRule.onNodeWithText(archivedScreenTitle).assertExists()
        checkAllWindows()

        val backCd = composeRule.activity.getString(R.string.nav_back)
        composeRule.onNodeWithContentDescription(backCd).performClick()

        val aboutRow = composeRule.activity.getString(
            R.string.settings_about_title,
            composeRule.activity.getString(R.string.app_name),
        )
        composeRule.onNodeWithText(aboutRow).performScrollTo().performClick()
        val trustBadge = composeRule.activity.getString(R.string.about_trust_badge)
        composeRule.onNodeWithText(trustBadge).assertExists()
        checkAllWindows()
    }

    @Test
    fun seededTrackersCardsFocusSwipeAndDialog_passAccessibilityChecks() {
        val addCd = composeRule.activity.getString(R.string.cd_add_tracker)
        val customLabel = composeRule.activity.getString(R.string.preset_custom)
        val fieldName = composeRule.activity.getString(R.string.field_name)
        val createLabel = composeRule.activity.getString(R.string.action_create)

        composeRule.onNodeWithContentDescription(addCd).performClick()
        composeRule.onNodeWithContentDescription(customLabel).performClick()
        checkAllWindows()

        composeRule.onNodeWithText(fieldName).performTextInput("Audit Run")
        composeRule.onNodeWithText(createLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Audit Run").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        val focusCd = composeRule.activity.getString(R.string.view_mode_focus)
        composeRule.onNodeWithContentDescription(focusCd).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Audit Run").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        val swipeCd = composeRule.activity.getString(R.string.view_mode_swipe)
        composeRule.onNodeWithContentDescription(swipeCd).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Audit Run").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        val cardsCd = composeRule.activity.getString(R.string.view_mode_cards)
        composeRule.onNodeWithContentDescription(cardsCd).performClick()
    }

    @Test
    fun quickStartAndAssignSheet_passAccessibilityChecks() {
        val quickStartCd = composeRule.activity.getString(R.string.cd_quick_start)
        val quickStartBtn = composeRule.activity.getString(R.string.action_quick_start)
        val assignLabel = composeRule.activity.getString(R.string.action_name_or_assign)
        val fieldName = composeRule.activity.getString(R.string.field_name)
        val saveAsNewLabel = composeRule.activity.getString(R.string.action_save_as_new_tracker)

        if (composeRule.onAllNodesWithText(quickStartBtn).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText(quickStartBtn).performClick()
        } else {
            composeRule.onNodeWithContentDescription(quickStartCd).performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(assignLabel).fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        composeRule.onNodeWithText(assignLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(saveAsNewLabel).fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        composeRule.onNodeWithText(fieldName).performTextInput("Errand")
        composeRule.onNodeWithText(saveAsNewLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Errand").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()
    }
}
