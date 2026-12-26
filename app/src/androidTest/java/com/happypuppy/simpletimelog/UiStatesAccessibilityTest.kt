package com.happypuppy.simpletimelog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.screens.dashboard.ActivityBarChart
import com.happypuppy.simpletimelog.ui.screens.dashboard.SummaryCard
import com.happypuppy.simpletimelog.ui.screens.records.RecordEditorDialog
import com.happypuppy.simpletimelog.ui.theme.SimpleTimeLogTheme
import com.happypuppy.simpletimelog.ui.theme.tabular
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class UiStatesAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        composeRule.enableAccessibilityChecks()
    }

    @Test
    fun recordEditorDialog_invalidRangeExposesPoliteLiveRegionAndPassesA11y() {
        val now = Instant.now()
        val invertedRecord = TimestampRecord(
            id = 1L,
            trackerId = 1L,
            startTimestamp = now,
            endTimestamp = now.minusSeconds(600),
            deltaDuration = null,
            note = "Check range",
        )

        composeRule.setContent {
            SimpleTimeLogTheme(darkTheme = false, dynamicColor = false) {
                RecordEditorDialog(
                    title = "Edit Record",
                    initialRecord = invertedRecord,
                    defaultMode = TrackerMode.SPAN,
                    use24Hour = true,
                    onDismiss = {},
                    onConfirm = { _, _, _ -> },
                )
            }
        }

        val errorNode = composeRule
            .onNodeWithText("End time must be at or after start time.")
            .fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, errorNode.config.getOrNull(SemanticsProperties.LiveRegion))

        composeRule.waitForIdle()
        composeRule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    @Test
    fun insightsSummaryAndChart_at2xFontScaleAndDarkThemePassA11y() {
        val sampleTrackers = listOf(
            Tracker(
                id = 1L,
                name = "Morning Commute",
                emoji = null,
                colorHex = "#FF9800",
                state = TrackerState.Idle,
                currentStartTime = null,
                lastDelta = null,
                averageDelta = null,
                totalRecords = 12,
                todayRecords = 2,
            ),
            Tracker(
                id = 2L,
                name = "Deep Reading",
                emoji = null,
                colorHex = "#3F51B5",
                state = TrackerState.Idle,
                currentStartTime = null,
                lastDelta = null,
                averageDelta = null,
                totalRecords = 7,
                todayRecords = 1,
            ),
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f),
            ) {
                SimpleTimeLogTheme(darkTheme = true, dynamicColor = false) {
                    Surface {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SummaryCard(
                                title = "Average",
                                subtitle = "across spans",
                                icon = Icons.Rounded.CalendarToday,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "12:34:56h",
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                )
                            }
                            ActivityBarChart(trackers = sampleTrackers)
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithText("12:34:56h").assertExists()
        composeRule.waitForIdle()
        composeRule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }
}
