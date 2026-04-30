package com.deltatime.ui.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import com.deltatime.ui.components.AnimatedCounter
import com.deltatime.ui.components.formatDuration
import com.deltatime.ui.screens.cards.AddTrackerDialog
import com.deltatime.ui.util.parseColorHex
import com.deltatime.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TrackerViewModel = hiltViewModel()
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val timelineEvents by viewModel.timelineEvents.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var expandedTrackerId by remember { mutableStateOf<Long?>(null) }
    var chartRange by remember { mutableStateOf(DashboardRange.All) }

    val totalRecords = trackers.sumOf { it.totalRecords }
    val todayRecords = trackers.sumOf { it.todayRecords }
    val averages = trackers.mapNotNull { it.averageDelta }
    val overallAverage = if (averages.isNotEmpty()) {
        averages.reduce { acc, duration -> acc + duration } / averages.size
    } else null

    // Per-tracker counts inside the selected window. Computed from the timeline
    // snapshot so this stays a pure UI filter — the underlying Tracker.totalRecords
    // is still the all-time count from the SQL aggregation.
    val rangedCounts = remember(timelineEvents, chartRange) {
        val cutoffMs = chartRange.cutoffMillis()
        if (cutoffMs == null) {
            // All-time: just use Tracker.totalRecords directly
            null
        } else {
            buildMap<Long, Int> {
                timelineEvents.forEach { group ->
                    group.events.forEach { event ->
                        val startMs = event.record.startTimestamp.toEpochMilli()
                        if (startMs >= cutoffMs) {
                            merge(event.record.trackerId, 1, Int::plus)
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add tracker")
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(padding)
        ) {
            // The Dashboard H1 was dropped — bottom-nav already names this tab,
            // and the heading was eating ~150dp of vertical space. The summary
            // cards below now ride at the top.

            // Summary cards: equal-weight 3-up row instead of fixed 160dp width
            // (which previously orphaned the third card on small screens).
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        title = "Today",
                        subtitle = "records",
                        icon = Icons.Rounded.CalendarToday,
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCounter(
                            value = todayRecords,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    SummaryCard(
                        title = "All Time",
                        subtitle = "total",
                        icon = Icons.Rounded.AllInclusive,
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCounter(
                            value = totalRecords,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    SummaryCard(
                        title = "Average",
                        subtitle = "across trackers",
                        icon = Icons.Rounded.TrendingUp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = overallAverage?.let { formatDuration(it) } ?: "-",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Time-range segmented control + activity chart.
            val trackersForChart = if (rangedCounts == null) {
                trackers.filter { it.totalRecords > 0 }
            } else {
                trackers.filter { (rangedCounts[it.id] ?: 0) > 0 }
            }
            if (trackers.any { it.totalRecords > 0 }) {
                item(key = "dashboard_range_selector") {
                    DashboardRangeSelector(
                        selected = chartRange,
                        onSelect = { chartRange = it }
                    )
                }
                if (trackersForChart.isNotEmpty()) {
                    item(key = "dashboard_activity_chart") {
                        ActivityBarChart(
                            trackers = trackersForChart,
                            rangedCounts = rangedCounts
                        )
                    }
                } else {
                    item(key = "dashboard_activity_empty") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No activity in this range",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }

            // Tracker list header
            item {
                Text(
                    text = "Trackers",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (trackers.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No trackers yet",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(onClick = { showAddDialog = true }) {
                            Text("Create your first tracker")
                        }
                    }
                }
            } else {
                items(trackers, key = { it.id }) { tracker ->
                    ExpandableTrackerRow(
                        tracker = tracker,
                        isExpanded = expandedTrackerId == tracker.id,
                        onToggleExpand = {
                            expandedTrackerId = if (expandedTrackerId == tracker.id) null else tracker.id
                        },
                        onToggleTimer = { viewModel.toggleTracker(tracker.id) }
                    )
                }
            }
        }

        if (showAddDialog) {
            AddTrackerDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { name, emoji, colorHex ->
                    viewModel.createTracker(name, emoji, colorHex)
                    showAddDialog = false
                }
            )
        }
    }
}

// -- Summary Card --

@Composable
fun SummaryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit,
) {
    ElevatedCard(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            value()
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

// -- Activity Bar Chart --

@Composable
fun ActivityBarChart(
    trackers: List<Tracker>,
    rangedCounts: Map<Long, Int>? = null
) {
    val countFor: (Tracker) -> Int = { t -> rangedCounts?.get(t.id) ?: t.totalRecords }
    val maxRecords = trackers.maxOf(countFor).coerceAtLeast(1)

    // Animate bars appearing
    var animationTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationTriggered = true }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Activity",
                style = MaterialTheme.typography.titleMedium
            )

            trackers.forEach { tracker ->
                key(tracker.id) {
                    val rowCount = countFor(tracker)
                    val targetFraction = rowCount.toFloat() / maxRecords.toFloat()

                    val animatedFraction by animateFloatAsState(
                        targetValue = if (animationTriggered) targetFraction else 0f,
                        animationSpec = tween(durationMillis = 600),
                        label = "bar_${tracker.id}"
                    )

                    val barColor = parseColorHex(tracker.colorHex) ?: MaterialTheme.colorScheme.primary
                    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
                    val textMeasurer = rememberTextMeasurer()
                    val countStyle = MaterialTheme.typography.labelSmall

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = buildString {
                                if (tracker.emoji != null) append(tracker.emoji).append(" ")
                                append(tracker.name)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.width(100.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val barWidth = size.width * animatedFraction
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(barWidth.coerceAtLeast(4f), size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx())
                                )

                                val countText = rowCount.toString()
                                val measuredText = textMeasurer.measure(
                                    text = countText,
                                    style = countStyle
                                )
                                val padPx = 6.dp.toPx()
                                val textY = (size.height - measuredText.size.height) / 2f
                                val outsideTextX = barWidth + padPx
                                val outsideFits = outsideTextX + measuredText.size.width <= size.width

                                if (outsideFits) {
                                    drawText(
                                        textLayoutResult = measuredText,
                                        color = onSurfaceVariant,
                                        topLeft = Offset(outsideTextX, textY)
                                    )
                                } else {
                                    // Bar fills the row — render the count inside the bar with
                                    // contrasting color so it stays readable.
                                    val insideTextX = barWidth - measuredText.size.width - padPx
                                    val onBarColor = if (barColor.luminance() > 0.5f) Color.Black else Color.White
                                    drawText(
                                        textLayoutResult = measuredText,
                                        color = onBarColor,
                                        topLeft = Offset(insideTextX.coerceAtLeast(padPx), textY)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -- Expandable Tracker Row --

@Composable
fun ExpandableTrackerRow(
    tracker: Tracker,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTimer: () -> Unit
) {
    val isRunning = tracker.state is TrackerState.Running

    // Determine performance comparison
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
        } else null
    }

    // Color the average text based on performance
    val averageColor = when (performanceInfo) {
        is PerformanceInfo.Faster -> MaterialTheme.colorScheme.tertiary
        is PerformanceInfo.Slower -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column {
            // Collapsed row - always visible
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Color dot — surfaces the tracker's hue at a glance even when no
                // emoji is set. Falls back to primary if no custom color picked.
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = parseColorHex(tracker.colorHex) ?: MaterialTheme.colorScheme.primary,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(12.dp))

                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tracker.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        // State chip — replaces the bare totals row with an at-a-glance
                        // status indicator (Idle / Running / Completed).
                        val (stateLabel, stateColor, onStateColor) = when (tracker.state) {
                            is TrackerState.Idle -> Triple(
                                "Idle",
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            is TrackerState.Running -> Triple(
                                "Running",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            is TrackerState.Completed -> Triple(
                                "Completed",
                                MaterialTheme.colorScheme.tertiaryContainer,
                                MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Surface(
                            color = stateColor,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = stateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = onStateColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCounter(
                                value = tracker.totalRecords,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = " total",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (tracker.lastDelta != null) {
                            Text(
                                text = "Last: ${formatDuration(tracker.lastDelta)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (tracker.averageDelta != null) {
                            Text(
                                text = "Avg: ${formatDuration(tracker.averageDelta)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = averageColor
                            )
                        }
                    }
                }

                // Start/stop button
                IconButton(
                    onClick = onToggleTimer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Stop" else "Start",
                        tint = if (isRunning) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            // Expanded details
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider()

                    // Last delta
                    if (tracker.lastDelta != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Last duration",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDuration(tracker.lastDelta),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    // Today's count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedCounter(
                                value = tracker.todayRecords,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = " records",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    // Performance comparison
                    if (performanceInfo != null) {
                        val comparisonColor = when (performanceInfo) {
                            is PerformanceInfo.Faster -> MaterialTheme.colorScheme.tertiary
                            is PerformanceInfo.Slower -> MaterialTheme.colorScheme.error
                        }
                        val comparisonText = when (performanceInfo) {
                            is PerformanceInfo.Faster -> "${performanceInfo.percent}% faster than average"
                            is PerformanceInfo.Slower -> "${performanceInfo.percent}% slower than average"
                        }
                        Text(
                            text = comparisonText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = comparisonColor
                        )
                    }
                }
            }
        }
    }
}

private sealed interface PerformanceInfo {
    data class Faster(val percent: Int) : PerformanceInfo
    data class Slower(val percent: Int) : PerformanceInfo
}

// -- Dashboard time range --

private enum class DashboardRange(val label: String, private val days: Int?) {
    Week("7D", 7),
    Month("30D", 30),
    All("All", null);

    fun cutoffMillis(): Long? = days?.let {
        System.currentTimeMillis() - it.toLong() * 24L * 60L * 60L * 1000L
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardRangeSelector(
    selected: DashboardRange,
    onSelect: (DashboardRange) -> Unit
) {
    val options = DashboardRange.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, range ->
            SegmentedButton(
                selected = range == selected,
                onClick = { onSelect(range) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
            ) {
                Text(range.label)
            }
        }
    }
}
