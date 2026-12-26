package com.happypuppy.simpletimelog.ui.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.data.repository.TrackerStatsCalculator
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.components.AnimatedCounter
import com.happypuppy.simpletimelog.ui.components.formatDuration
import com.happypuppy.simpletimelog.ui.screens.cards.AddTrackerDialog
import com.happypuppy.simpletimelog.ui.shared.AppEmptyState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalHapticsEnabled
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.darkModeCardBorder
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.contrastTintFor
import com.happypuppy.simpletimelog.ui.util.parseColorHex
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val hasLoadedTrackers by viewModel.hasLoadedTrackers.collectAsStateWithLifecycle()
    val timelineEvents by viewModel.timelineEvents.collectAsStateWithLifecycle()
    val today by viewModel.currentDate.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var expandedTrackerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var chartRange by rememberSaveable { mutableStateOf(DashboardRange.All) }
    var customStartEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var customEndEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCustomRangePicker by rememberSaveable { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f

    val totalRecords = remember(trackers) { trackers.sumOf { it.totalRecords } }
    val todayRecords = remember(trackers) { trackers.sumOf { it.todayRecords } }
    val overallAverage = remember(trackers) {
        val averages = trackers.mapNotNull { it.averageDelta }
        if (averages.isNotEmpty()) {
            averages.reduce { acc, duration -> acc + duration } / averages.size
        } else {
            null
        }
    }

    val overallStreak = remember(timelineEvents, today) {
        val activeDates = timelineEvents.map { it.date }.toSet()
        TrackerStatsCalculator.computeCurrentStreakDays(activeDates, today)
    }

    val perTrackerExtras = remember(timelineEvents, today) {
        val durationsByTracker = mutableMapOf<Long, MutableList<Duration>>()
        val datesByTracker = mutableMapOf<Long, MutableSet<LocalDate>>()
        timelineEvents.forEach { group ->
            group.events.forEach { event ->
                datesByTracker.getOrPut(event.record.trackerId) { mutableSetOf() }.add(group.date)
                val delta = event.record.deltaDuration
                if (delta != null && !event.record.isInstant) {
                    durationsByTracker.getOrPut(event.record.trackerId) { mutableListOf() }.add(delta)
                }
            }
        }
        val allIds = durationsByTracker.keys + datesByTracker.keys
        allIds.associateWith { id ->
            TrackerInsightExtras(
                medianDelta = TrackerStatsCalculator.computeMedianDuration(
                    durationsByTracker[id].orEmpty(),
                ),
                streakDays = TrackerStatsCalculator.computeCurrentStreakDays(
                    datesByTracker[id].orEmpty(),
                    today,
                ),
            )
        }
    }

    val rangedCounts = remember(timelineEvents, chartRange, customStartEpochDay, customEndEpochDay, today) {
        when (chartRange) {
            DashboardRange.All -> null
            DashboardRange.Week, DashboardRange.Month -> {
                val cutoffMs = chartRange.cutoffMillis() ?: return@remember null
                buildMap<Long, Int> {
                    timelineEvents.forEach { group ->
                        group.events.forEach { event ->
                            if (event.record.startTimestamp.toEpochMilli() >= cutoffMs) {
                                merge(event.record.trackerId, 1, Int::plus)
                            }
                        }
                    }
                }
            }
            DashboardRange.Custom -> {
                val startDay = customStartEpochDay?.let { LocalDate.ofEpochDay(it) }
                val endDay = customEndEpochDay?.let { LocalDate.ofEpochDay(it) }
                if (startDay == null || endDay == null) {
                    null
                } else {
                    buildMap<Long, Int> {
                        timelineEvents.forEach { group ->
                            if (!group.date.isBefore(startDay) && !group.date.isAfter(endDay)) {
                                group.events.forEach { event ->
                                    merge(event.record.trackerId, 1, Int::plus)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val trackersForChart = remember(trackers, rangedCounts) {
        if (rangedCounts == null) {
            trackers.filter { it.totalRecords > 0 }
        } else {
            trackers.filter { (rangedCounts[it.id] ?: 0) > 0 }
        }
    }
    val hasAnyRecords = remember(trackers) { trackers.any { it.totalRecords > 0 } }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_tracker))
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = AppSpacing.lg,
                    top = AppSpacing.md,
                    end = AppSpacing.lg,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                item(key = "insights_summary_row_1") {
                    if (isLargeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            SummaryCard(
                                title = stringResource(R.string.insights_today),
                                subtitle = stringResource(R.string.insights_records_subtitle),
                                icon = Icons.Rounded.CalendarToday,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AnimatedCounter(
                                    value = todayRecords,
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SummaryCard(
                                title = stringResource(R.string.insights_all_time),
                                subtitle = stringResource(R.string.insights_total_subtitle),
                                icon = Icons.Rounded.AllInclusive,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AnimatedCounter(
                                    value = totalRecords,
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            SummaryCard(
                                title = stringResource(R.string.insights_today),
                                subtitle = stringResource(R.string.insights_records_subtitle),
                                icon = Icons.Rounded.CalendarToday,
                                modifier = Modifier.weight(1f),
                            ) {
                                AnimatedCounter(
                                    value = todayRecords,
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SummaryCard(
                                title = stringResource(R.string.insights_all_time),
                                subtitle = stringResource(R.string.insights_total_subtitle),
                                icon = Icons.Rounded.AllInclusive,
                                modifier = Modifier.weight(1f),
                            ) {
                                AnimatedCounter(
                                    value = totalRecords,
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                item(key = "insights_summary_row_2") {
                    if (isLargeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            SummaryCard(
                                title = stringResource(R.string.insights_average),
                                subtitle = stringResource(R.string.insights_across_trackers),
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = overallAverage?.let { formatDuration(it) }
                                        ?: stringResource(R.string.insights_no_value),
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SummaryCard(
                                title = stringResource(R.string.insights_streak),
                                subtitle = pluralStringResource(
                                    R.plurals.insights_streak_days,
                                    overallStreak,
                                    overallStreak,
                                ),
                                icon = Icons.Rounded.LocalFireDepartment,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AnimatedCounter(
                                    value = overallStreak,
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            SummaryCard(
                                title = stringResource(R.string.insights_average),
                                subtitle = stringResource(R.string.insights_across_trackers),
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = overallAverage?.let { formatDuration(it) }
                                        ?: stringResource(R.string.insights_no_value),
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SummaryCard(
                                title = stringResource(R.string.insights_streak),
                                subtitle = pluralStringResource(
                                    R.plurals.insights_streak_days,
                                    overallStreak,
                                    overallStreak,
                                ),
                                icon = Icons.Rounded.LocalFireDepartment,
                                modifier = Modifier.weight(1f),
                            ) {
                                AnimatedCounter(
                                    value = overallStreak,
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (hasAnyRecords) {
                    item(key = "dashboard_range_selector") {
                        DashboardRangeSelector(
                            selected = chartRange,
                            onSelect = { picked ->
                                if (picked == DashboardRange.Custom) {
                                    showCustomRangePicker = true
                                } else {
                                    chartRange = picked
                                }
                            },
                        )
                    }
                    if (trackersForChart.isNotEmpty()) {
                        item(key = "dashboard_activity_chart") {
                            ActivityBarChart(
                                trackers = trackersForChart,
                                rangedCounts = rangedCounts,
                            )
                        }
                    } else {
                        item(key = "dashboard_activity_empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                                border = darkModeCardBorder(),
                            ) {
                                Text(
                                    text = stringResource(R.string.insights_no_activity),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(AppSpacing.lg),
                                )
                            }
                        }
                    }
                }

                item(key = "insights_trackers_header") {
                    Text(
                        text = stringResource(R.string.insights_trackers_heading),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .padding(top = AppSpacing.xs)
                            .semantics { heading() },
                    )
                }

                if (!hasLoadedTrackers) {
                    // Wait for Room's initial emission before rendering empty state.
                } else if (trackers.isEmpty()) {
                    item(key = "insights_empty") {
                        val quickLogDefaultName = stringResource(R.string.quick_log_default_name)
                        AppEmptyState(
                            icon = Icons.Rounded.HourglassEmpty,
                            title = stringResource(R.string.trackers_empty_title),
                            subtitle = stringResource(R.string.trackers_empty_subtitle),
                            primaryActionLabel = stringResource(R.string.action_quick_start),
                            primaryActionIcon = Icons.Rounded.PlayArrow,
                            onPrimaryAction = {
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                viewModel.quickStart(quickLogDefaultName)
                            },
                            secondaryActionLabel = stringResource(R.string.action_create_tracker),
                            onSecondaryAction = { showAddDialog = true },
                            modifier = Modifier.padding(vertical = AppSpacing.xl),
                        )
                    }
                } else {
                    items(trackers, key = { it.id }) { tracker ->
                        ExpandableTrackerRow(
                            tracker = tracker,
                            extras = perTrackerExtras[tracker.id] ?: TrackerInsightExtras(),
                            isExpanded = expandedTrackerId == tracker.id,
                            onToggleExpand = {
                                expandedTrackerId = if (expandedTrackerId == tracker.id) null else tracker.id
                            },
                            onToggleTimer = { viewModel.toggleTracker(tracker.id) },
                        )
                    }
                }
            }
        }

        if (showAddDialog) {
            AddTrackerDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { name, emoji, colorHex, mode ->
                    viewModel.createTracker(name, emoji, colorHex, mode)
                    showAddDialog = false
                },
            )
        }

        if (showCustomRangePicker) {
            val state = rememberDateRangePickerState()
            DatePickerDialog(
                onDismissRequest = { showCustomRangePicker = false },
                confirmButton = {
                    TextButton(
                        enabled = state.selectedStartDateMillis != null && state.selectedEndDateMillis != null,
                        onClick = {
                            val start = state.selectedStartDateMillis ?: return@TextButton
                            val end = state.selectedEndDateMillis ?: return@TextButton
                            customStartEpochDay = Instant.ofEpochMilli(start)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            customEndEpochDay = Instant.ofEpochMilli(end)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            chartRange = DashboardRange.Custom
                            showCustomRangePicker = false
                        },
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomRangePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) {
                DateRangePicker(
                    state = state,
                    title = {
                        Text(
                            text = stringResource(R.string.dialog_custom_range_title),
                            modifier = Modifier.padding(AppSpacing.lg),
                        )
                    },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 460.dp),
                )
            }
        }
    }
}

private data class TrackerInsightExtras(
    val medianDelta: Duration? = null,
    val streakDays: Int = 0,
)

@Composable
fun SummaryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = darkModeCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            value()
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ActivityBarChart(
    trackers: List<Tracker>,
    rangedCounts: Map<Long, Int>? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val isLargeFont = density.fontScale >= 1.5f
    val textMeasurer = rememberTextMeasurer()
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val countStyle = MaterialTheme.typography.labelSmall.tabular()
    val countFor: (Tracker) -> Int = { t -> rangedCounts?.get(t.id) ?: t.totalRecords }
    val maxRecords = remember(trackers, rangedCounts) {
        trackers.maxOf { t -> rangedCounts?.get(t.id) ?: t.totalRecords }.coerceAtLeast(1)
    }

    var animationTriggered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { animationTriggered = true }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = darkModeCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            Text(
                text = stringResource(R.string.insights_activity_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )

            trackers.forEach { tracker ->
                key(tracker.id) {
                    val rowCount = countFor(tracker)
                    val targetFraction = rowCount.toFloat() / maxRecords.toFloat()

                    val animatedFraction by animateFloatAsState(
                        targetValue = if (animationTriggered) targetFraction else 0f,
                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 500),
                        label = "bar_${tracker.id}",
                    )

                    val barColor = remember(tracker.colorHex, primaryColor) {
                        parseColorHex(tracker.colorHex) ?: primaryColor
                    }
                    val onBarColor = remember(barColor) { contrastTintFor(barColor) }
                    val measuredText = remember(rowCount, countStyle, textMeasurer) {
                        textMeasurer.measure(
                            text = rowCount.toString(),
                            style = countStyle,
                        )
                    }
                    val barHeight = with(density) {
                        maxOf(24.dp, measuredText.size.height.toDp() + 6.dp)
                    }
                    val barRowCd = stringResource(R.string.insights_bar_row_cd, tracker.name, rowCount)
                    val labelText = buildString {
                        if (tracker.emoji != null) append(tracker.emoji).append(' ')
                        append(tracker.name)
                    }
                    val barCanvas: @Composable (Modifier) -> Unit = { boxModifier ->
                        Box(
                            modifier = boxModifier
                                .heightIn(min = barHeight)
                                .height(barHeight),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val barWidth = (size.width * animatedFraction).coerceAtLeast(4f)
                                val corner = CornerRadius(4.dp.toPx())
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(barWidth, size.height),
                                    cornerRadius = corner,
                                )
                                val strokePx = 1.dp.toPx()
                                val halfStroke = strokePx / 2f
                                drawRoundRect(
                                    color = outlineVariantColor,
                                    topLeft = Offset(halfStroke, halfStroke),
                                    size = Size(
                                        (barWidth - strokePx).coerceAtLeast(1f),
                                        (size.height - strokePx).coerceAtLeast(1f),
                                    ),
                                    cornerRadius = corner,
                                    style = Stroke(width = strokePx),
                                )

                                val padPx = 6.dp.toPx()
                                val textY = (size.height - measuredText.size.height) / 2f
                                val outsideTextX = barWidth + padPx
                                val outsideFits = outsideTextX + measuredText.size.width <= size.width

                                if (outsideFits) {
                                    drawText(
                                        textLayoutResult = measuredText,
                                        color = onSurfaceVariant,
                                        topLeft = Offset(outsideTextX, textY),
                                    )
                                } else {
                                    val insideTextX = barWidth - measuredText.size.width - padPx
                                    drawText(
                                        textLayoutResult = measuredText,
                                        color = onBarColor,
                                        topLeft = Offset(insideTextX.coerceAtLeast(padPx), textY),
                                    )
                                }
                            }
                        }
                    }

                    if (isLargeFont) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {
                                    contentDescription = barRowCd
                                },
                        ) {
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            barCanvas(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {
                                    contentDescription = barRowCd
                                },
                        ) {
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(104.dp),
                            )

                            Spacer(modifier = Modifier.width(AppSpacing.sm))

                            barCanvas(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandableTrackerRow(
    tracker: Tracker,
    extras: TrackerInsightExtras,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTimer: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    val isRunning = tracker.state is TrackerState.Running
    val isInstant = tracker.mode == TrackerMode.INSTANT
    val expandStateDesc = stringResource(
        if (isExpanded) R.string.state_expanded else R.string.state_collapsed,
    )

    val performanceInfo = remember(tracker.lastDelta, tracker.averageDelta) {
        val lastDelta = tracker.lastDelta
        val avgDelta = tracker.averageDelta
        if (lastDelta != null && avgDelta != null && avgDelta.inWholeMilliseconds > 0) {
            val diffMs = lastDelta.inWholeMilliseconds - avgDelta.inWholeMilliseconds
            val percentDiff = (diffMs.toDouble() / avgDelta.inWholeMilliseconds * 100).toInt()
            when {
                percentDiff < 0 -> PerformanceInfo.Faster(kotlin.math.abs(percentDiff))
                percentDiff > 0 -> PerformanceInfo.Slower(percentDiff)
                else -> null
            }
        } else {
            null
        }
    }

    val averageColor = when (performanceInfo) {
        is PerformanceInfo.Faster -> MaterialTheme.colorScheme.secondary
        is PerformanceInfo.Slower -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val reducedMotion = LocalReducedMotion.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (reducedMotion) Modifier else Modifier.animateContentSize()),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = darkModeCardBorder(),
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { stateDescription = expandStateDesc }
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = parseColorHex(tracker.colorHex) ?: MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        ),
                )
                Spacer(modifier = Modifier.width(AppSpacing.md))

                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .padding(end = AppSpacing.md)
                            .clearAndSetSemantics {},
                    )
                }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        ) {
                            Text(
                                text = tracker.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            val (stateLabel, stateColor, onStateColor) = when (tracker.state) {
                                is TrackerState.Idle -> Triple(
                                    stringResource(R.string.state_idle),
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                is TrackerState.Running -> Triple(
                                    stringResource(R.string.state_running),
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                is TrackerState.Completed -> Triple(
                                    stringResource(R.string.state_completed),
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                is TrackerState.Stamped -> Triple(
                                    stringResource(R.string.record_badge_stamp),
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Surface(color = stateColor, shape = MaterialTheme.shapes.small) {
                                Text(
                                    text = stateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onStateColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(top = AppSpacing.xs),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedCounter(
                                    value = tracker.totalRecords,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.insights_total_suffix),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (tracker.lastDelta != null) {
                                Text(
                                    text = stringResource(R.string.insights_last_inline, formatDuration(tracker.lastDelta)),
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (tracker.averageDelta != null) {
                                Text(
                                    text = stringResource(R.string.insights_avg_inline, formatDuration(tracker.averageDelta)),
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = averageColor,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onToggleTimer()
                        },
                        modifier = Modifier.defaultMinSize(
                            minWidth = AppSpacing.minTouchTarget,
                            minHeight = AppSpacing.minTouchTarget,
                        ),
                    ) {
                        Icon(
                            imageVector = when {
                                isInstant -> Icons.Rounded.Bolt
                                isRunning -> Icons.Rounded.Stop
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = stringResource(
                                when {
                                    isInstant -> R.string.cd_stamp_tracker
                                    isRunning -> R.string.cd_stop_tracker
                                    else -> R.string.cd_start_tracker
                                },
                                tracker.name,
                            ),
                            tint = when {
                                isRunning -> MaterialTheme.colorScheme.error
                                isInstant -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = if (reducedMotion) EnterTransition.None else expandVertically(),
                    exit = if (reducedMotion) ExitTransition.None else shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = AppSpacing.lg, end = AppSpacing.lg, bottom = AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (tracker.lastDelta != null) {
                            StatDetailRow(
                                label = stringResource(R.string.insights_last_duration),
                                value = formatDuration(tracker.lastDelta),
                            )
                        }
                        if (tracker.minDelta != null) {
                            StatDetailRow(
                                label = stringResource(R.string.insights_min_duration),
                                value = formatDuration(tracker.minDelta),
                            )
                        }
                        if (extras.medianDelta != null) {
                            StatDetailRow(
                                label = stringResource(R.string.insights_median_duration),
                                value = formatDuration(extras.medianDelta),
                            )
                        }
                        if (tracker.maxDelta != null) {
                            StatDetailRow(
                                label = stringResource(R.string.insights_max_duration),
                                value = formatDuration(tracker.maxDelta),
                            )
                        }
                        StatDetailRow(
                            label = stringResource(R.string.insights_current_streak),
                            value = pluralStringResource(
                                R.plurals.insights_streak_days,
                                extras.streakDays,
                                extras.streakDays,
                            ),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.insights_today),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedCounter(
                                    value = tracker.todayRecords,
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                                Text(
                                    text = stringResource(R.string.insights_records_suffix),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        if (performanceInfo != null) {
                            val comparisonColor = when (performanceInfo) {
                                is PerformanceInfo.Faster -> MaterialTheme.colorScheme.secondary
                                is PerformanceInfo.Slower -> MaterialTheme.colorScheme.error
                            }
                            val comparisonText = when (performanceInfo) {
                                is PerformanceInfo.Faster -> stringResource(
                                    R.string.insights_faster_than_avg,
                                    performanceInfo.percent,
                                )
                                is PerformanceInfo.Slower -> stringResource(
                                    R.string.insights_slower_than_avg,
                                    performanceInfo.percent,
                                )
                            }
                            Text(
                                text = comparisonText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = comparisonColor,
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun StatDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabular(),
        )
    }
}

private sealed interface PerformanceInfo {
    data class Faster(val percent: Int) : PerformanceInfo
    data class Slower(val percent: Int) : PerformanceInfo
}

private enum class DashboardRange(val labelRes: Int, private val days: Int?) {
    Week(R.string.insights_range_7d, 7),
    Month(R.string.insights_range_30d, 30),
    All(R.string.insights_range_all, null),
    Custom(R.string.insights_range_custom, null);

    fun cutoffMillis(): Long? = days?.let {
        System.currentTimeMillis() - it.toLong() * 24L * 60L * 60L * 1000L
    }
}

@Composable
private fun DashboardRangeSelector(
    selected: DashboardRange,
    onSelect: (DashboardRange) -> Unit,
) {
    val options = DashboardRange.entries
    val fontScale = LocalDensity.current.fontScale
    if (fontScale >= 1.5f) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            options.forEach { range ->
                FilterChip(
                    selected = range == selected,
                    onClick = { onSelect(range) },
                    label = { Text(stringResource(range.labelRes)) },
                )
            }
        }
    } else {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, range ->
                SegmentedButton(
                    selected = range == selected,
                    onClick = { onSelect(range) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                ) {
                    Text(
                        text = stringResource(range.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
