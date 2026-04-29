package com.deltatime.ui.screens.timeline

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.TimelineDayGroup
import com.deltatime.domain.model.TimelineEvent
import com.deltatime.domain.model.Tracker
import com.deltatime.ui.components.formatDuration
import com.deltatime.ui.screens.cards.AddTrackerDialog
import com.deltatime.ui.screens.cards.TrackerManagementSheet
import com.deltatime.ui.util.parseColorHex
import com.deltatime.ui.viewmodel.TrackerViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val SPINE_X = 24.dp
// Spine and nodes were previously near-invisible at 2dp/12dp/10dp — bump for legibility.
private val SPINE_WIDTH = 3.dp
private val NODE_SIZE_CIRCLE = 14.dp
private val NODE_SIZE_SQUARE = 12.dp
private val CONTENT_START = 56.dp

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private val recentDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val absoluteDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

private fun formatDayHeader(date: LocalDate): String {
    val today = LocalDate.now()
    val daysAgo = ChronoUnit.DAYS.between(date, today).toInt()
    return when {
        daysAgo == 0 -> "Today"
        daysAgo == 1 -> "Yesterday"
        daysAgo in 2..6 -> "$daysAgo days ago · ${date.format(recentDateFormatter)}"
        daysAgo in 7..30 -> "$daysAgo days ago · ${date.format(recentDateFormatter)}"
        date.year == today.year -> date.format(recentDateFormatter)
        else -> date.format(absoluteDateFormatter)
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    viewModel: TrackerViewModel = hiltViewModel()
) {
    val dayGroups by viewModel.timelineEvents.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTrackerId by remember { mutableStateOf<Long?>(null) }
    var filterTrackerIds by remember { mutableStateOf(setOf<Long>()) }

    // Drop filter ids that point at trackers that have since disappeared, so the
    // chip row can't show stale selections after a delete.
    val activeTrackerIds = remember(trackers) { trackers.map { it.id }.toSet() }
    LaunchedEffect(activeTrackerIds, filterTrackerIds) {
        val pruned = filterTrackerIds.filter { it in activeTrackerIds }.toSet()
        if (pruned != filterTrackerIds) filterTrackerIds = pruned
    }

    val filteredGroups = remember(dayGroups, filterTrackerIds) {
        if (filterTrackerIds.isEmpty()) {
            dayGroups
        } else {
            dayGroups.mapNotNull { group ->
                val kept = group.events.filter { it.record.trackerId in filterTrackerIds }
                if (kept.isEmpty()) null else group.copy(events = kept)
            }
        }
    }
    val totalRecords = remember(filteredGroups) { filteredGroups.sumOf { it.events.size } }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add tracker")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            if (dayGroups.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No events yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    FilledTonalButton(onClick = { showAddDialog = true }) {
                        Text("Create your first tracker")
                    }
                }
            } else {
                TimelineContent(
                    dayGroups = filteredGroups,
                    totalRecords = totalRecords,
                    trackers = trackers,
                    selectedTrackerIds = filterTrackerIds,
                    onToggleFilter = { id ->
                        filterTrackerIds = if (id in filterTrackerIds) filterTrackerIds - id else filterTrackerIds + id
                    },
                    onClearFilter = { filterTrackerIds = emptySet() },
                    onRowTap = { trackerId -> selectedTrackerId = trackerId }
                )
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

        selectedTrackerId?.let { trackerId ->
            val tracker = trackers.find { it.id == trackerId }
            if (tracker != null) {
                TrackerManagementSheet(
                    tracker = tracker,
                    viewModel = viewModel,
                    onDismiss = { selectedTrackerId = null },
                    onEdit = { name, emoji, colorHex ->
                        viewModel.updateTracker(trackerId, name, emoji, colorHex)
                        selectedTrackerId = null
                    },
                    onAddNote = { note ->
                        viewModel.addNoteToLastRecord(trackerId, note)
                        selectedTrackerId = null
                    },
                    onArchive = {
                        viewModel.archiveTracker(trackerId)
                        selectedTrackerId = null
                    },
                    onDelete = {
                        viewModel.deleteTracker(trackerId)
                        selectedTrackerId = null
                    }
                )
            } else {
                // Tracker disappeared — drop the selection.
                selectedTrackerId = null
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineContent(
    dayGroups: List<TimelineDayGroup>,
    totalRecords: Int,
    trackers: List<Tracker>,
    selectedTrackerIds: Set<Long>,
    onToggleFilter: (Long) -> Unit,
    onClearFilter: () -> Unit,
    onRowTap: (Long) -> Unit
) {
    val spineColor = MaterialTheme.colorScheme.outlineVariant

    // Hoisted above LazyColumn so RunningBadge alpha doesn't restart when rows
    // recycle on scroll.
    val infiniteTransition = rememberInfiniteTransition(label = "running_pulse")
    val runningAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "running_alpha"
    )

    LazyColumn(
        contentPadding = PaddingValues(bottom = 88.dp, top = 8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "timeline_caption") {
            val captionSuffix = if (selectedTrackerIds.isEmpty()) "records" else
                "of ${dayGroups.sumOf { it.events.size }} filtered"
            Text(
                text = "Timeline · $totalRecords $captionSuffix",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = CONTENT_START, top = 8.dp, bottom = 8.dp, end = 16.dp)
            )
        }

        if (trackers.size > 1) {
            item(key = "timeline_filter_chips") {
                FilterChipRow(
                    trackers = trackers,
                    selectedIds = selectedTrackerIds,
                    onToggle = onToggleFilter,
                    onClear = onClearFilter
                )
            }
        }

        dayGroups.forEach { group ->
            stickyHeader(key = "header_${group.date}") {
                DayHeader(
                    date = group.date,
                    spineColor = spineColor
                )
            }

            items(
                items = group.events,
                key = { "event_${it.record.id}" }
            ) { event ->
                TimelineEventRow(
                    event = event,
                    spineColor = spineColor,
                    runningAlpha = runningAlpha,
                    onClick = { onRowTap(event.record.trackerId) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipRow(
    trackers: List<Tracker>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
    onClear: () -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "filter_all") {
            FilterChip(
                selected = selectedIds.isEmpty(),
                onClick = onClear,
                label = { Text("All") }
            )
        }
        items(trackers, key = { it.id }) { tracker ->
            val dot = parseColorHex(tracker.colorHex)
            FilterChip(
                selected = tracker.id in selectedIds,
                onClick = { onToggle(tracker.id) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (dot != null) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(dot, CircleShape)
                                    .padding(end = 6.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (tracker.emoji != null) {
                            Text(text = tracker.emoji, modifier = Modifier.padding(end = 4.dp))
                        }
                        Text(text = tracker.name)
                    }
                }
            )
        }
    }
}

@Composable
private fun DayHeader(
    date: LocalDate,
    spineColor: Color
) {
    val spineXPx = with(androidx.compose.ui.platform.LocalDensity.current) { SPINE_X.toPx() }
    val spineWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { SPINE_WIDTH.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Draw spine segment behind the header
                drawRect(
                    color = spineColor,
                    topLeft = Offset(spineXPx - spineWidthPx / 2, 0f),
                    size = Size(spineWidthPx, size.height)
                )
            }
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            .padding(start = CONTENT_START, top = 16.dp, bottom = 8.dp, end = 16.dp)
    ) {
        Text(
            text = formatDayHeader(date),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimelineEventRow(
    event: TimelineEvent,
    spineColor: Color,
    runningAlpha: Float,
    onClick: () -> Unit
) {
    val isRunning = event.record.endTimestamp == null
    val isCompleted = event.record.endTimestamp != null
    val nodeColor = parseColorHex(event.trackerColorHex) ?: MaterialTheme.colorScheme.primaryContainer
    val zone = remember { ZoneId.systemDefault() }

    val spineXPx = with(androidx.compose.ui.platform.LocalDensity.current) { SPINE_X.toPx() }
    val spineWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { SPINE_WIDTH.toPx() }
    val nodeCircleRadiusPx = with(androidx.compose.ui.platform.LocalDensity.current) { NODE_SIZE_CIRCLE.toPx() / 2 }
    val nodeSquareHalfPx = with(androidx.compose.ui.platform.LocalDensity.current) { NODE_SIZE_SQUARE.toPx() / 2 }

    // Cache the resolved node color for drawBehind (needs non-composable color)
    val resolvedNodeColor = nodeColor

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Draw spine segment
                drawRect(
                    color = spineColor,
                    topLeft = Offset(spineXPx - spineWidthPx / 2, 0f),
                    size = Size(spineWidthPx, size.height)
                )

                // Draw node centered on spine, vertically centered in the row
                val centerY = size.height / 2

                if (isCompleted) {
                    // Square node for completed events
                    drawRect(
                        color = resolvedNodeColor,
                        topLeft = Offset(
                            spineXPx - nodeSquareHalfPx,
                            centerY - nodeSquareHalfPx
                        ),
                        size = Size(nodeSquareHalfPx * 2, nodeSquareHalfPx * 2)
                    )
                } else {
                    // Circle node for running/start events
                    drawCircle(
                        color = resolvedNodeColor,
                        radius = nodeCircleRadiusPx,
                        center = Offset(spineXPx, centerY)
                    )
                }
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = CONTENT_START, end = 16.dp, top = 10.dp, bottom = 10.dp)
    ) {
        EventContent(
            event = event,
            isRunning = isRunning,
            runningAlpha = runningAlpha,
            zone = zone
        )
    }
}

@Composable
private fun EventContent(
    event: TimelineEvent,
    isRunning: Boolean,
    runningAlpha: Float,
    zone: ZoneId
) {
    val startTime = remember(event.record.startTimestamp) {
        event.record.startTimestamp
            .atZone(zone)
            .toLocalTime()
            .format(timeFormatter)
    }

    val endTime = remember(event.record.endTimestamp) {
        event.record.endTimestamp?.let {
            it.atZone(zone).toLocalTime().format(timeFormatter)
        }
    }

    // If start and end fall in the same wall-clock minute, the `19:20 - 19:20`
    // range is pure noise — collapse to a single timestamp.
    val collapseRange = endTime != null && endTime == startTime

    Column {
        // Tracker name row with emoji
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (event.trackerEmoji != null) {
                Text(
                    text = event.trackerEmoji,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            Text(
                text = event.trackerName,
                style = MaterialTheme.typography.titleSmall
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Time info row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = startTime,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (endTime != null && !collapseRange) {
                Text(
                    text = "-",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = endTime,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (event.record.deltaDuration != null) {
                Text(
                    text = formatDuration(event.record.deltaDuration),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (isRunning) {
                RunningBadge(alpha = runningAlpha)
            }
        }

        // Note if present
        if (!event.record.note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = event.record.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RunningBadge(alpha: Float) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = "Running",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
