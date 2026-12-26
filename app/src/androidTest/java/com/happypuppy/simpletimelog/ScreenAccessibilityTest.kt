package com.happypuppy.simpletimelog

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.espresso.Espresso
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
    fun seededTrackersCardsInsightsAndDialog_passAccessibilityChecks() {
        val addCd = composeRule.activity.getString(R.string.cd_add_tracker)
        val customLabel = composeRule.activity.getString(R.string.preset_custom)
        val fieldName = composeRule.activity.getString(R.string.field_name)
        val createLabel = composeRule.activity.getString(R.string.action_create)

        composeRule.onNodeWithContentDescription(addCd).performClick()
        composeRule.onNodeWithText(customLabel).performClick()
        checkAllWindows()

        composeRule.onNodeWithText(fieldName).performTextInput("Audit Run")
        composeRule.onNodeWithText(createLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Audit Run").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        val insightsTab = composeRule.activity.getString(R.string.nav_tab_insights)
        composeRule.onNodeWithText(insightsTab).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Audit Run").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        val trackersTab = composeRule.activity.getString(R.string.nav_tab_trackers)
        composeRule.onNode(hasText(trackersTab) and hasClickAction()).performClick()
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

    @Test
    fun managementSheetSortMenuAndSelection_exposeSemanticsAndPassAccessibilityChecks() {
        val addCd = composeRule.activity.getString(R.string.cd_add_tracker)
        val customLabel = composeRule.activity.getString(R.string.preset_custom)
        val fieldName = composeRule.activity.getString(R.string.field_name)
        val createLabel = composeRule.activity.getString(R.string.action_create)
        val optionsCd = composeRule.activity.getString(R.string.cd_tracker_options, "Mgmt Audit")
        val deleteTrackerLabel = composeRule.activity.getString(R.string.mgmt_delete_tracker)
        val sortCd = composeRule.activity.getString(R.string.cd_sort_trackers)
        val sortNameLabel = composeRule.activity.getString(R.string.sort_name)
        val exitSelectionCd = composeRule.activity.getString(R.string.cd_exit_selection)

        composeRule.onNodeWithContentDescription(addCd).performClick()
        composeRule.onNodeWithText(customLabel).performClick()
        composeRule.onNodeWithText(fieldName).performTextInput("Mgmt Audit")
        composeRule.onNodeWithText(createLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Mgmt Audit").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify TrackerManagementSheet is scrollable and Delete tracker is reachable.
        composeRule.onAllNodesWithContentDescription(optionsCd).onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(deleteTrackerLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(deleteTrackerLabel).performScrollTo().assertExists()
        checkAllWindows()
        Espresso.pressBack()
        composeRule.waitForIdle()

        // Verify sort menu items expose selected semantics.
        composeRule.onNodeWithContentDescription(sortCd).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(sortNameLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(sortCd).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(sortNameLabel).assertIsSelected()
        checkAllWindows()
        Espresso.pressBack()
        composeRule.waitForIdle()

        // Verify multi-select exposes selected semantics on the tracker card.
        composeRule.onNode(hasText("Mgmt Audit") and hasClickAction())
            .performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Mgmt Audit") and hasClickAction()).assertIsSelected()
        checkAllWindows()
        composeRule.onNodeWithContentDescription(exitSelectionCd).performClick()
    }

    @Test
    fun fabMenuManualRecordPopulatedTimelineAndExpandedInsights_passAccessibilityChecks() {
        val addCd = composeRule.activity.getString(R.string.cd_add_tracker)
        val presetRunLabel = composeRule.activity.getString(R.string.preset_run)
        val customLabel = composeRule.activity.getString(R.string.preset_custom)
        val fieldName = composeRule.activity.getString(R.string.field_name)
        val createLabel = composeRule.activity.getString(R.string.action_create)
        val historyLabel = composeRule.activity.getString(R.string.mgmt_view_history)
        val addManualCd = composeRule.activity.getString(R.string.cd_add_manual_record)
        val saveLabel = composeRule.activity.getString(R.string.action_save)
        val timelineTab = composeRule.activity.getString(R.string.nav_tab_timeline)
        val insightsTab = composeRule.activity.getString(R.string.nav_tab_insights)
        val streakLabel = composeRule.activity.getString(R.string.insights_current_streak)
        val trackersTab = composeRule.activity.getString(R.string.nav_tab_trackers)

        // Expanded FabMenu passes ATF checks.
        composeRule.onNodeWithContentDescription(addCd).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(presetRunLabel).fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        // Create a tracker via Custom dialog.
        composeRule.onNodeWithText(customLabel).performClick()
        composeRule.onNodeWithText(fieldName).performTextInput("Deep Work")
        composeRule.onNodeWithText(createLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Deep Work").fetchSemanticsNodes().isNotEmpty()
        }

        // Open management sheet -> View history -> Log manual entry -> RecordEditorDialog.
        val optionsCd = composeRule.activity.getString(R.string.cd_tracker_options, "Deep Work")
        composeRule.onNodeWithContentDescription(optionsCd).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(historyLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(historyLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(addManualCd).fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        composeRule.onNodeWithContentDescription(addManualCd).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(saveLabel).fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        // Save manual record and dismiss history sheet.
        composeRule.onNodeWithText(saveLabel).performClick()
        composeRule.waitForIdle()
        Espresso.pressBack()
        composeRule.waitForIdle()

        // Verify populated TimelineScreen passes ATF checks.
        composeRule.onNodeWithText(timelineTab).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Deep Work").fetchSemanticsNodes().isNotEmpty()
        }
        checkAllWindows()

        // Verify InsightsScreen with populated ActivityBarChart and expanded ExpandableTrackerRow passes ATF checks.
        composeRule.onNodeWithText(insightsTab).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Deep Work").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Deep Work") and hasClickAction())
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(streakLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(streakLabel).performScrollTo()
        checkAllWindows()

        composeRule.onNode(hasText(trackersTab) and hasClickAction()).performClick()
    }
}
