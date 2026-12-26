package com.happypuppy.simpletimelog.ui.screens.timeline

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.TimelineDayGroup
import com.happypuppy.simpletimelog.domain.model.TimelineEvent
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.ui.components.formatDuration
import com.happypuppy.simpletimelog.ui.screens.cards.AddTrackerDialog
import com.happypuppy.simpletimelog.ui.screens.records.RecordEditorDialog
import com.happypuppy.simpletimelog.ui.shared.AppEmptyState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.cachedFormatter
import com.happypuppy.simpletimelog.ui.util.formatSpanRange
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import com.happypuppy.simpletimelog.ui.util.parseColorHex
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val SPINE_X = 24.dp
private val SPINE_WIDTH = 3.dp
private val NODE_SIZE_CIRCLE = 14.dp
private val NODE_SIZE_SQUARE = 12.dp
private val CONTENT_START = 56.dp

private fun formatRecentDate(date: LocalDate): String =
    date.format(cachedFormatter("EEE, MMM d"))

private fun formatAbsoluteDate(date: LocalDate): String =
    date.format(cachedFormatter("EEE, MMM d, yyyy"))

private enum class TimelineRange(val days: Long?) {
    ALL(null),
    WEEK(7L),
    MONTH(30L),
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    use24Hour: Boolean,
    searchVisible: Boolean,
    onDismissSearch: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val dayGroups by viewModel.timelineEvents.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val hasLoadedTrackers by viewModel.hasLoadedTrackers.collectAsStateWithLifecycle()
    val hasLoadedTimeline by viewModel.hasLoadedTimeline.collectAsStateWithLifecycle()
    val today by viewModel.currentDate.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingRecordId by rememberSaveable { mutableStateOf<Long?>(null) }
    var filterTrackerIds by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var selectedRange by rememberSaveable { mutableStateOf(TimelineRange.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(searchVisible) {
        if (!searchVisible && searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }

    // W1-O2 / F-16: prune stale filter/edit IDs only after Room has delivered initial data.
    val activeTrackerIds = remember(trackers) { trackers.map { it.id }.toSet() }
    LaunchedEffect(hasLoadedTrackers, activeTrackerIds, filterTrackerIds) {
        if (!hasLoadedTrackers) return@LaunchedEffect
        val pruned = filterTrackerIds.filter { it in activeTrackerIds }.toSet()
        if (pruned != filterTrackerIds) filterTrackerIds = pruned
    }

    val allEventsFlat = remember(dayGroups) { dayGroups.flatMap { it.events } }
    LaunchedEffect(hasLoadedTimeline, allEventsFlat, editingRecordId) {
        if (!hasLoadedTimeline) return@LaunchedEffect
        if (editingRecordId != null && allEventsFlat.none { it.record.id == editingRecordId }) {
            editingRecordId = null
        }
    }

    val totalUnfilteredRecords = allEventsFlat.size
    val filteredGroups = remember(dayGroups, filterTrackerIds, selectedRange, searchQuery, today) {
        val cutoffDate = selectedRange.days?.let { today.minusDays(it - 1) }
        val q = searchQuery.trim()
        dayGroups.mapNotNull { group ->
            if (cutoffDate != null && group.date.isBefore(cutoffDate)) return@mapNotNull null
            val kept = group.events.filter { event ->
                val matchesTracker = filterTrackerIds.isEmpty() || event.record.trackerId in filterTrackerIds
                val matchesQuery = q.isEmpty() ||
                    event.trackerName.contains(q, ignoreCase = true) ||
                    (event.record.note?.contains(q, ignoreCase = true) == true)
                matchesTracker && matchesQuery
            }
            if (kept.isEmpty()) null else group.copy(events = kept)
        }
    }
    val shownRecords = remember(filteredGroups) { filteredGroups.sumOf { it.events.size } }
    val isFiltered = filterTrackerIds.isNotEmpty() || selectedRange != TimelineRange.ALL || searchQuery.isNotBlank()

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
            Column(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxSize()
                    .imePadding(),
            ) {
                if (searchVisible) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.timeline_search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (searchQuery.isNotEmpty()) searchQuery = ""
                                    else onDismissSearch()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
                    )
                }

                when {
                    !hasLoadedTimeline -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }

                    dayGroups.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppEmptyState(
                                icon = Icons.Rounded.Timeline,
                                title = stringResource(R.string.timeline_empty_title),
                                subtitle = stringResource(R.string.timeline_empty_subtitle),
                                primaryActionLabel = stringResource(R.string.action_create_first_tracker),
                                onPrimaryAction = { showAddDialog = true },
                            )
                        }
                    }

                    else -> {
                        TimelineContent(
                            dayGroups = filteredGroups,
                            today = today,
                            shownRecords = shownRecords,
                            totalRecords = totalUnfilteredRecords,
                            isFiltered = isFiltered,
                            trackers = trackers,
                            selectedTrackerIds = filterTrackerIds,
                            selectedRange = selectedRange,
                            use24Hour = use24Hour,
                            onSelectRange = { selectedRange = it },
                            onToggleFilter = { id ->
                                filterTrackerIds = if (id in filterTrackerIds) {
                                    filterTrackerIds - id
                                } else {
                                    filterTrackerIds + id
                                }
                            },
                            onClearFilter = { filterTrackerIds = emptySet() },
                            onClearAllFilters = {
                                filterTrackerIds = emptySet()
                                selectedRange = TimelineRange.ALL
                                searchQuery = ""
                            },
                            onRowTap = { event -> editingRecordId = event.record.id },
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

        val editingEvent = editingRecordId?.let { id -> allEventsFlat.find { it.record.id == id } }
        if (editingEvent != null) {
            RecordEditorDialog(
                title = stringResource(R.string.dialog_edit_record_title),
                initialRecord = editingEvent.record,
                defaultMode = editingEvent.trackerMode,
                use24Hour = use24Hour,
                onDismiss = { editingRecordId = null },
                onConfirm = { startMs, endMs, note ->
                    viewModel.updateRecord(editingEvent.record.id, startMs, endMs, note)
                    editingRecordId = null
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineContent(
    dayGroups: List<TimelineDayGroup>,
    today: LocalDate,
    shownRecords: Int,
    totalRecords: Int,
    isFiltered: Boolean,
    trackers: List<Tracker>,
    selectedTrackerIds: Set<Long>,
    selectedRange: TimelineRange,
    use24Hour: Boolean,
    onSelectRange: (TimelineRange) -> Unit,
    onToggleFilter: (Long) -> Unit,
    onClearFilter: () -> Unit,
    onClearAllFilters: () -> Unit,
    onRowTap: (TimelineEvent) -> Unit,
) {
    val spineColor = MaterialTheme.colorScheme.outlineVariant
    val reducedMotion = LocalReducedMotion.current
    val hasRunning = remember(dayGroups) {
        dayGroups.any { group -> group.events.any { it.record.isRunning } }
    }
    val runningAlphaState = if (reducedMotion || !hasRunning) {
        null
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "running_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "running_alpha",
        )
    }
    val runningAlphaProvider: () -> Float = remember(runningAlphaState) {
        { runningAlphaState?.value ?: 1f }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 88.dp, top = AppSpacing.sm),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "timeline_caption") {
            val caption = if (isFiltered) {
                stringResource(R.string.timeline_caption_filtered, shownRecords, totalRecords)
            } else {
                stringResource(R.string.timeline_caption_all, totalRecords)
            }
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = CONTENT_START,
                    top = AppSpacing.sm,
                    bottom = AppSpacing.xs,
                    end = AppSpacing.lg,
                ),
            )
        }

        item(key = "timeline_range_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val ranges = listOf(
                    TimelineRange.ALL to R.string.insights_range_all,
                    TimelineRange.WEEK to R.string.insights_range_7d,
                    TimelineRange.MONTH to R.string.insights_range_30d,
                )
                items(ranges, key = { it.first.name }) { (range, labelRes) ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { onSelectRange(range) },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }
        }

        if (trackers.size > 1) {
            item(key = "timeline_filter_chips") {
                FilterChipRow(
                    trackers = trackers,
                    selectedIds = selectedTrackerIds,
                    onToggle = onToggleFilter,
                    onClear = onClearFilter,
                )
            }
        }

        if (dayGroups.isEmpty()) {
            item(key = "timeline_filtered_empty") {
                AppEmptyState(
                    icon = Icons.Rounded.Search,
                    title = stringResource(R.string.timeline_filter_empty_title),
                    subtitle = stringResource(R.string.timeline_filter_empty_subtitle),
                    primaryActionLabel = stringResource(R.string.cd_clear_search),
                    onPrimaryAction = onClearAllFilters,
                    modifier = Modifier.padding(vertical = AppSpacing.xl),
                )
            }
        } else {
            dayGroups.forEach { group ->
                stickyHeader(key = "header_${group.date}") {
                    DayHeader(
                        date = group.date,
                        today = today,
                        spineColor = spineColor,
                    )
                }

                items(
                    items = group.events,
                    key = { "event_${it.record.id}" },
                ) { event ->
                    TimelineEventRow(
                        event = event,
                        today = today,
                        spineColor = spineColor,
                        runningAlphaProvider = runningAlphaProvider,
                        use24Hour = use24Hour,
                        onClick = { onRowTap(event) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipRow(
    trackers: List<Tracker>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
    onClear: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        item(key = "filter_all") {
            FilterChip(
                selected = selectedIds.isEmpty(),
                onClick = onClear,
                label = { Text(stringResource(R.string.action_all)) },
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
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    ),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (tracker.emoji != null) {
                            Text(
                                text = tracker.emoji,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clearAndSetSemantics {},
                            )
                        }
                        Text(text = tracker.name)
                    }
                },
            )
        }
    }
}

@Composable
private fun DayHeader(
    date: LocalDate,
    today: LocalDate,
    spineColor: Color,
) {
    val daysAgo = ChronoUnit.DAYS.between(date, today).toInt()
    val headerLabel = when {
        daysAgo == 0 -> stringResource(R.string.day_today)
        daysAgo == 1 -> stringResource(R.string.day_yesterday)
        daysAgo in 2..30 -> stringResource(R.string.day_days_ago, daysAgo, formatRecentDate(date))
        date.year == today.year -> formatRecentDate(date)
        else -> formatAbsoluteDate(date)
    }

    val density = LocalDensity.current
    val spineXPx = with(density) { SPINE_X.toPx() }
    val spineWidthPx = with(density) { SPINE_WIDTH.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(
                    color = spineColor,
                    topLeft = Offset(spineXPx - spineWidthPx / 2, 0f),
                    size = Size(spineWidthPx, size.height),
                )
            }
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            .padding(start = CONTENT_START, top = AppSpacing.lg, bottom = AppSpacing.sm, end = AppSpacing.lg),
    ) {
        Text(
            text = headerLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun TimelineEventRow(
    event: TimelineEvent,
    today: LocalDate,
    spineColor: Color,
    runningAlphaProvider: () -> Float,
    use24Hour: Boolean,
    onClick: () -> Unit,
) {
    val isRunning = event.record.isRunning
    val isCompleted = !isRunning
    val nodeColor = parseColorHex(event.trackerColorHex) ?: MaterialTheme.colorScheme.primary
    val zone = remember(today) { ZoneId.systemDefault() }

    val density = LocalDensity.current
    val spineXPx = with(density) { SPINE_X.toPx() }
    val spineWidthPx = with(density) { SPINE_WIDTH.toPx() }
    val nodeCircleRadiusPx = with(density) { NODE_SIZE_CIRCLE.toPx() / 2 }
    val nodeSquareHalfPx = with(density) { NODE_SIZE_SQUARE.toPx() / 2 }
    val nodeStrokePx = with(density) { 1.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(
                    color = spineColor,
                    topLeft = Offset(spineXPx - spineWidthPx / 2, 0f),
                    size = Size(spineWidthPx, size.height),
                )
                val centerY = size.height / 2
                if (isCompleted && !event.record.isInstant) {
                    val topLeft = Offset(spineXPx - nodeSquareHalfPx, centerY - nodeSquareHalfPx)
                    val nodeSize = Size(nodeSquareHalfPx * 2, nodeSquareHalfPx * 2)
                    drawRect(
                        color = nodeColor,
                        topLeft = topLeft,
                        size = nodeSize,
                    )
                    drawRect(
                        color = spineColor,
                        topLeft = topLeft,
                        size = nodeSize,
                        style = Stroke(width = nodeStrokePx),
                    )
                } else {
                    val center = Offset(spineXPx, centerY)
                    drawCircle(
                        color = nodeColor,
                        radius = nodeCircleRadiusPx,
                        center = center,
                    )
                    drawCircle(
                        color = spineColor,
                        radius = nodeCircleRadiusPx,
                        center = center,
                        style = Stroke(width = nodeStrokePx),
                    )
                }
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = CONTENT_START, end = AppSpacing.lg, top = 10.dp, bottom = 10.dp),
    ) {
        EventContent(
            event = event,
            isRunning = isRunning,
            runningAlphaProvider = runningAlphaProvider,
            zone = zone,
            use24Hour = use24Hour,
        )
    }
}

@Composable
private fun EventContent(
    event: TimelineEvent,
    isRunning: Boolean,
    runningAlphaProvider: () -> Float,
    zone: ZoneId,
    use24Hour: Boolean,
) {
    val startTime = remember(event.record.startTimestamp, use24Hour) {
        formatStartTime(event.record.startTimestamp, zone, use24Hour)
    }
    val spanRange = remember(event.record.startTimestamp, event.record.endTimestamp, use24Hour) {
        event.record.endTimestamp?.let { end ->
            formatSpanRange(
                start = event.record.startTimestamp,
                end = end,
                zone = zone,
                use24Hour = use24Hour,
                today = event.record.startTimestamp.atZone(zone).toLocalDate(),
            )
        }
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (event.trackerEmoji != null) {
                    Text(
                        text = event.trackerEmoji,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .padding(end = AppSpacing.sm)
                            .clearAndSetSemantics {},
                    )
                }
                Text(
                    text = event.trackerName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when {
                isRunning -> {
                    val badgeContainer = MaterialTheme.colorScheme.primaryContainer
                    Box(
                        modifier = Modifier
                            .drawBehind {
                                drawRoundRect(
                                    color = badgeContainer.copy(alpha = runningAlphaProvider()),
                                    cornerRadius = CornerRadius(8.dp.toPx()),
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.state_running),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                event.record.isInstant -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(R.string.record_badge_stamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                event.record.deltaDuration != null -> {
                    Text(
                        text = formatDuration(event.record.deltaDuration),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = when {
                isRunning || event.record.isInstant -> startTime
                else -> spanRange ?: startTime
            },
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!event.record.note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = event.record.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
