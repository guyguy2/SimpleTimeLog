package com.happypuppy.simpletimelog.ui.screens.cards

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.components.SwipeableTrackerCard
import com.happypuppy.simpletimelog.ui.components.TrackerCard
import com.happypuppy.simpletimelog.ui.screens.records.RecordHistorySheet
import com.happypuppy.simpletimelog.ui.shared.AppConfirmationDialog
import com.happypuppy.simpletimelog.ui.shared.AppEmptyState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalHapticsEnabled
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.MotionTokens
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackersScreen(
    use24Hour: Boolean,
    searchVisible: Boolean,
    onDismissSearch: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val hasLoadedTrackers by viewModel.hasLoadedTrackers.collectAsStateWithLifecycle()
    val today by viewModel.currentDate.collectAsStateWithLifecycle()
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val highlightedTrackerId by viewModel.highlightedTrackerId.collectAsStateWithLifecycle()
    val selectionMode = selectedIds.isNotEmpty()

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTrackerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyTrackerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var fabExpanded by rememberSaveable { mutableStateOf(false) }
    var showStopAllDialog by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val reducedMotion = LocalReducedMotion.current
    val quickLogDefaultName = stringResource(R.string.quick_log_default_name)

    fun triggerQuickStart() {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        viewModel.quickStart(quickLogDefaultName)
    }

    LaunchedEffect(searchVisible) {
        if (!searchVisible && searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }

    LaunchedEffect(hasLoadedTrackers, trackers, selectedTrackerId) {
        if (hasLoadedTrackers && selectedTrackerId != null && trackers.none { it.id == selectedTrackerId }) {
            selectedTrackerId = null
        }
    }

    LaunchedEffect(hasLoadedTrackers, trackers, historyTrackerId) {
        if (hasLoadedTrackers && historyTrackerId != null && trackers.none { it.id == historyTrackerId }) {
            historyTrackerId = null
        }
    }

    LaunchedEffect(highlightedTrackerId) {
        if (highlightedTrackerId != null) {
            delay(MotionTokens.ARRIVAL_HIGHLIGHT_MS.toLong() + 100L)
            viewModel.clearHighlightedTracker()
        }
    }

    BackHandler(enabled = fabExpanded) {
        fabExpanded = false
    }

    val filteredTrackers = remember(trackers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) trackers
        else trackers.filter { it.name.contains(q, ignoreCase = true) }
    }

    val runningCount = remember(filteredTrackers) {
        filteredTrackers.count { it.state is TrackerState.Running }
    }

    val totalRunningCount = remember(trackers) {
        trackers.count { it.state is TrackerState.Running }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        floatingActionButton = {
            FabMenu(
                expanded = fabExpanded,
                showQuickStart = trackers.isNotEmpty() && !fabExpanded,
                onQuickStart = { triggerQuickStart() },
                onToggle = { fabExpanded = !fabExpanded },
                onPresetClick = { name, emoji, mode ->
                    viewModel.createAndStart(name = name, emoji = emoji, mode = mode)
                    fabExpanded = false
                },
                onCustomClick = {
                    showAddDialog = true
                    fabExpanded = false
                },
            )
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
                        placeholder = { Text(stringResource(R.string.trackers_search_hint)) },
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

                if (trackers.isNotEmpty()) {
                    TrackersHeaderBar(
                        trackerCount = filteredTrackers.size,
                        runningCount = runningCount,
                        totalRunningCount = totalRunningCount,
                        sortOrder = prefs.sortOrder,
                        sortMenuExpanded = sortMenuExpanded,
                        onStopAllClick = { showStopAllDialog = true },
                        onToggleSortMenu = { sortMenuExpanded = !sortMenuExpanded },
                        onDismissSortMenu = { sortMenuExpanded = false },
                        onSortOrderSelected = { order ->
                            viewModel.setSortOrder(order)
                            sortMenuExpanded = false
                        },
                    )
                }

                when {
                    !hasLoadedTrackers -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }

                    trackers.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppEmptyState(
                                icon = Icons.Rounded.HourglassEmpty,
                                title = stringResource(R.string.trackers_empty_title),
                                subtitle = stringResource(R.string.trackers_empty_subtitle),
                                primaryActionLabel = stringResource(R.string.action_quick_start),
                                primaryActionIcon = Icons.Rounded.PlayArrow,
                                onPrimaryAction = { triggerQuickStart() },
                                secondaryActionLabel = stringResource(R.string.action_create_tracker),
                                onSecondaryAction = { showAddDialog = true },
                            )
                        }
                    }

                    filteredTrackers.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppEmptyState(
                                icon = Icons.Rounded.Search,
                                title = stringResource(R.string.trackers_search_empty_title),
                                subtitle = stringResource(R.string.trackers_search_empty_subtitle),
                                primaryActionLabel = stringResource(R.string.cd_clear_search),
                                onPrimaryAction = { searchQuery = "" },
                            )
                        }
                    }

                    else -> {
                        val hasRunning = runningCount > 0
                        val pulseAlphaState = if (reducedMotion || !hasRunning) {
                            null
                        } else {
                            val infiniteTransition = rememberInfiniteTransition(label = "cards_pulse")
                            infiniteTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = 0.88f,
                                animationSpec = InfiniteRepeatableSpec(
                                    animation = tween(durationMillis = 1000),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "cards_pulse_alpha",
                            )
                        }

                        val allowReorder = prefs.sortOrder == TrackerSortOrder.MANUAL &&
                            searchQuery.isBlank() &&
                            !selectionMode &&
                            filteredTrackers.size > 1

                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = AppSpacing.lg,
                                top = AppSpacing.xs,
                                end = AppSpacing.lg,
                                bottom = 128.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(filteredTrackers, key = { _, item -> item.id }) { index, tracker ->
                                val isRunning = tracker.state is TrackerState.Running
                                val isSelected = tracker.id in selectedIds

                                val cardModifier = Modifier
                                    .graphicsLayer {
                                        alpha = if (isRunning) pulseAlphaState?.value ?: 1f else 1f
                                    }
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = MaterialTheme.shapes.large,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )

                                SwipeableTrackerCard(
                                    enabled = !selectionMode,
                                    onOpenHistory = { historyTrackerId = tracker.id },
                                    onArchive = { viewModel.archiveTracker(tracker.id) },
                                    modifier = Modifier.animateItem(),
                                ) { a11yActions ->
                                    TrackerCard(
                                        tracker = tracker,
                                        use24Hour = use24Hour,
                                        isHighlighted = highlightedTrackerId == tracker.id,
                                        selectionMode = selectionMode,
                                        isSelected = isSelected,
                                        extraCustomActions = a11yActions,
                                        today = today,
                                        onClick = {
                                            if (selectionMode) {
                                                if (hapticsEnabled) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                viewModel.toggleSelection(tracker.id)
                                            } else {
                                                if (hapticsEnabled) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                viewModel.toggleTracker(tracker.id)
                                            }
                                        },
                                        onLongClick = {
                                            if (hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            viewModel.toggleSelection(tracker.id)
                                        },
                                        onOpenOptions = { selectedTrackerId = tracker.id },
                                        onAssignQuickLog = if (tracker.isQuickLog && !selectionMode) {
                                            { viewModel.openQuickLogAssign(tracker.id) }
                                        } else {
                                            null
                                        },
                                        showReorderButtons = allowReorder,
                                        canMoveUp = index > 0,
                                        canMoveDown = index < filteredTrackers.lastIndex,
                                        onMoveUp = { viewModel.moveTracker(tracker.id, -1) },
                                        onMoveDown = { viewModel.moveTracker(tracker.id, 1) },
                                        modifier = cardModifier,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = fabExpanded,
                enter = if (reducedMotion) EnterTransition.None else fadeIn(),
                exit = if (reducedMotion) ExitTransition.None else fadeOut(),
            ) {
                val closeMenuLabel = stringResource(R.string.action_close)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f))
                        .semantics { contentDescription = closeMenuLabel }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = closeMenuLabel,
                            onClick = { fabExpanded = false },
                        ),
                )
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

        if (showStopAllDialog) {
            AppConfirmationDialog(
                title = stringResource(R.string.dialog_stop_all_title),
                message = pluralStringResource(
                    R.plurals.dialog_stop_all_message,
                    totalRunningCount,
                    totalRunningCount,
                ),
                confirmLabel = stringResource(R.string.action_stop_all),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    viewModel.stopAll()
                    showStopAllDialog = false
                },
                onDismiss = { showStopAllDialog = false },
            )
        }

        historyTrackerId?.let { trackerId ->
            val tracker = trackers.find { it.id == trackerId }
            if (tracker != null) {
                RecordHistorySheet(
                    tracker = tracker,
                    viewModel = viewModel,
                    use24Hour = use24Hour,
                    onDismiss = { historyTrackerId = null },
                )
            }
        }

        selectedTrackerId?.let { trackerId ->
            val tracker = trackers.find { it.id == trackerId }
            if (tracker != null) {
                TrackerManagementSheet(
                    tracker = tracker,
                    viewModel = viewModel,
                    use24Hour = use24Hour,
                    onDismiss = { selectedTrackerId = null },
                    onAssignQuickLog = if (tracker.isQuickLog) {
                        {
                            selectedTrackerId = null
                            viewModel.openQuickLogAssign(trackerId)
                        }
                    } else {
                        null
                    },
                    onEdit = { name, emoji, colorHex, mode ->
                        viewModel.updateTracker(trackerId, name, emoji, colorHex, mode)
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
                    },
                )
            }
        }
    }
}

@Composable
private fun TrackersHeaderBar(
    trackerCount: Int,
    runningCount: Int,
    totalRunningCount: Int,
    sortOrder: TrackerSortOrder,
    sortMenuExpanded: Boolean,
    onStopAllClick: () -> Unit,
    onToggleSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSortOrderSelected: (TrackerSortOrder) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = AppSpacing.lg, end = AppSpacing.sm, top = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = pluralStringResource(
                R.plurals.trackers_header_count,
                trackerCount,
                trackerCount,
                runningCount,
            ),
            style = MaterialTheme.typography.labelLarge.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (totalRunningCount > 1) {
                IconButton(
                    onClick = onStopAllClick,
                    modifier = Modifier.defaultMinSize(
                        minWidth = AppSpacing.minTouchTarget,
                        minHeight = AppSpacing.minTouchTarget,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = stringResource(R.string.cd_stop_all_running, totalRunningCount),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Box {
                IconButton(
                    onClick = onToggleSortMenu,
                    modifier = Modifier.defaultMinSize(
                        minWidth = AppSpacing.minTouchTarget,
                        minHeight = AppSpacing.minTouchTarget,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(R.string.cd_sort_trackers),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = onDismissSortMenu,
                ) {
                    val options = listOf(
                        TrackerSortOrder.MANUAL to stringResource(R.string.sort_manual),
                        TrackerSortOrder.RECENT to stringResource(R.string.sort_recent),
                        TrackerSortOrder.NAME to stringResource(R.string.sort_name),
                        TrackerSortOrder.MOST_USED to stringResource(R.string.sort_most_used),
                    )
                    options.forEach { (order, label) ->
                        val isOptionSelected = sortOrder == order
                        DropdownMenuItem(
                            text = { Text(label) },
                            trailingIcon = if (isOptionSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else {
                                null
                            },
                            onClick = { onSortOrderSelected(order) },
                            modifier = Modifier.semantics {
                                selected = isOptionSelected
                                role = Role.RadioButton
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStartFab(
    visible: Boolean,
    onClick: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) EnterTransition.None else scaleIn(MotionTokens.snappySpring()) + fadeIn(),
        exit = if (reducedMotion) ExitTransition.None else scaleOut() + fadeOut(),
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.defaultMinSize(
                minWidth = AppSpacing.minTouchTarget,
                minHeight = AppSpacing.minTouchTarget,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_quick_start),
            )
        }
    }
}

@Composable
private fun FabMenu(
    expanded: Boolean,
    showQuickStart: Boolean,
    onQuickStart: () -> Unit,
    onToggle: () -> Unit,
    onPresetClick: (name: String, emoji: String, mode: TrackerMode) -> Unit,
    onCustomClick: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val targetRotation = if (expanded) 45f else 0f
    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = MotionTokens.snappySpring(),
        label = "fab_rotation",
    )

    val customLabel = stringResource(R.string.preset_custom)
    val waitLabel = stringResource(R.string.preset_wait)
    val runLabel = stringResource(R.string.preset_run)
    val commuteLabel = stringResource(R.string.preset_commute)
    val waterLabel = stringResource(R.string.preset_water)

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
    ) {
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.Edit,
            label = customLabel,
            onClick = onCustomClick,
        )
        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(),
            exit = if (reducedMotion) ExitTransition.None else fadeOut(),
        ) {
            Spacer(modifier = Modifier.height(AppSpacing.xs))
        }
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.WaterDrop,
            label = waterLabel,
            onClick = { onPresetClick(waterLabel, "\uD83D\uDCA7", TrackerMode.INSTANT) },
        )
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.HourglassEmpty,
            label = waitLabel,
            onClick = { onPresetClick(waitLabel, "\u23F3", TrackerMode.SPAN) },
        )
        FabMenuItem(
            visible = expanded,
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
            label = runLabel,
            onClick = { onPresetClick(runLabel, "\uD83C\uDFC3", TrackerMode.SPAN) },
        )
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.DirectionsCar,
            label = commuteLabel,
            onClick = { onPresetClick(commuteLabel, "\uD83D\uDE97", TrackerMode.SPAN) },
        )

        QuickStartFab(
            visible = showQuickStart,
            onClick = onQuickStart,
        )

        val fabStateDesc = stringResource(
            if (expanded) R.string.state_expanded else R.string.state_collapsed,
        )
        FloatingActionButton(
            onClick = onToggle,
            modifier = Modifier.semantics { stateDescription = fabStateDesc },
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(
                    if (expanded) R.string.action_close else R.string.cd_add_tracker,
                ),
                modifier = Modifier.graphicsLayer {
                    rotationZ = if (reducedMotion) targetRotation else rotation
                },
            )
        }
    }
}

@Composable
private fun FabMenuItem(
    visible: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) EnterTransition.None else scaleIn(MotionTokens.snappySpring()) + fadeIn(),
        exit = if (reducedMotion) ExitTransition.None else scaleOut() + fadeOut(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            modifier = Modifier
                .defaultMinSize(minHeight = AppSpacing.minTouchTarget)
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {},
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                shadowElevation = 2.dp,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = 6.dp),
                )
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = 3.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                    )
                }
            }
        }
    }
}
