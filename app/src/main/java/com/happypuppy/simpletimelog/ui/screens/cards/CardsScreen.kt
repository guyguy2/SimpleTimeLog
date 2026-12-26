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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerSortOrder
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.domain.model.TrackerViewMode
import com.happypuppy.simpletimelog.ui.components.TrackerCard
import com.happypuppy.simpletimelog.ui.screens.gestural.SwipeTrackersContent
import com.happypuppy.simpletimelog.ui.screens.minimal.FocusTrackersContent
import com.happypuppy.simpletimelog.ui.screens.records.RecordEditorDialog
import com.happypuppy.simpletimelog.ui.screens.records.RecordHistorySheet
import com.happypuppy.simpletimelog.ui.shared.AppConfirmationDialog
import com.happypuppy.simpletimelog.ui.shared.AppEmptyState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalHapticsEnabled
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.parseColorHex
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackersScreen(
    use24Hour: Boolean,
    searchVisible: Boolean,
    onDismissSearch: () -> Unit,
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val selectionMode = selectedIds.isNotEmpty()

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTrackerId by rememberSaveable { mutableStateOf<Long?>(null) }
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

    LaunchedEffect(trackers, selectedTrackerId) {
        if (selectedTrackerId != null && trackers.none { it.id == selectedTrackerId }) {
            selectedTrackerId = null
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

    val runningCount = remember(trackers) {
        trackers.count { it.state is TrackerState.Running }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        floatingActionButton = {
            if (prefs.trackerViewMode == TrackerViewMode.SWIPE && runningCount > 0) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                ) {
                    QuickStartFab(
                        visible = trackers.isNotEmpty(),
                        onClick = { triggerQuickStart() },
                    )
                    FloatingActionButton(onClick = { showStopAllDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = stringResource(R.string.cd_stop_all_running, runningCount),
                        )
                    }
                }
            } else {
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
                    .fillMaxSize(),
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
                    TrackersControlsBar(
                        viewMode = prefs.trackerViewMode,
                        sortOrder = prefs.sortOrder,
                        sortMenuExpanded = sortMenuExpanded,
                        onViewModeSelected = { mode ->
                            if (selectionMode) viewModel.clearSelection()
                            viewModel.setTrackerViewMode(mode)
                        },
                        onToggleSortMenu = { sortMenuExpanded = !sortMenuExpanded },
                        onDismissSortMenu = { sortMenuExpanded = false },
                        onSortOrderSelected = { order ->
                            viewModel.setSortOrder(order)
                            sortMenuExpanded = false
                        },
                    )
                }

                when {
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
                            modifier = Modifier.fillMaxSize(),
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

                    prefs.trackerViewMode == TrackerViewMode.FOCUS -> {
                        FocusTrackersContent(
                            trackers = filteredTrackers,
                            use24Hour = use24Hour,
                            onToggle = { id -> viewModel.toggleTracker(id) },
                            onOpenOptions = { id -> selectedTrackerId = id },
                            onRequestAdd = { showAddDialog = true },
                            onAssignQuickLog = { id -> viewModel.openQuickLogAssign(id) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    prefs.trackerViewMode == TrackerViewMode.SWIPE -> {
                        SwipeTrackersContent(
                            trackers = filteredTrackers,
                            use24Hour = use24Hour,
                            onStartOrStamp = { id -> viewModel.toggleTracker(id) },
                            onStop = { id -> viewModel.stopTracker(id) },
                            onArchive = { id -> viewModel.archiveTracker(id) },
                            onOpenOptions = { id -> selectedTrackerId = id },
                            onAssignQuickLog = { id -> viewModel.openQuickLogAssign(id) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        val pulseAlpha = if (reducedMotion) {
                            1f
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
                            ).value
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
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(key = "__cards_header__") {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.trackers_header_count,
                                        filteredTrackers.size,
                                        filteredTrackers.size,
                                        filteredTrackers.count { it.state is TrackerState.Running },
                                    ),
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = AppSpacing.xs),
                                )
                            }

                            itemsIndexed(filteredTrackers, key = { _, item -> item.id }) { index, tracker ->
                                val isRunning = tracker.state is TrackerState.Running
                                val itemAlpha = if (isRunning) pulseAlpha else 1f
                                val isSelected = tracker.id in selectedIds

                                val cardModifier = Modifier
                                    .animateItem()
                                    .graphicsLayer { alpha = itemAlpha }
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

                                TrackerCard(
                                    tracker = tracker,
                                    use24Hour = use24Hour,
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
                message = stringResource(R.string.dialog_stop_all_message, runningCount),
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
private fun TrackersControlsBar(
    viewMode: TrackerViewMode,
    sortOrder: TrackerSortOrder,
    sortMenuExpanded: Boolean,
    onViewModeSelected: (TrackerViewMode) -> Unit,
    onToggleSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSortOrderSelected: (TrackerSortOrder) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val modes = listOf(
            Triple(TrackerViewMode.CARDS, Icons.Rounded.ViewAgenda, stringResource(R.string.view_mode_cards)),
            Triple(TrackerViewMode.FOCUS, Icons.Rounded.Adjust, stringResource(R.string.view_mode_focus)),
            Triple(TrackerViewMode.SWIPE, Icons.Rounded.TouchApp, stringResource(R.string.view_mode_swipe)),
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
            modes.forEachIndexed { index, (mode, icon, label) ->
                SegmentedButton(
                    selected = viewMode == mode,
                    onClick = { onViewModeSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                    icon = {},
                    label = {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }

        Box(modifier = Modifier.padding(start = AppSpacing.sm)) {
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
                    DropdownMenuItem(
                        text = { Text(label) },
                        trailingIcon = if (sortOrder == order) {
                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                        } else {
                            null
                        },
                        onClick = { onSortOrderSelected(order) },
                    )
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
        enter = if (reducedMotion) EnterTransition.None else scaleIn() + fadeIn(),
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
            enter = fadeIn(),
            exit = fadeOut(),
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

        FloatingActionButton(onClick = onToggle) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_tracker),
                modifier = Modifier.rotate(if (reducedMotion) targetRotation else rotation),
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
        enter = if (reducedMotion) EnterTransition.None else scaleIn() + fadeIn(),
        exit = if (reducedMotion) ExitTransition.None else scaleOut() + fadeOut(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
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
            SmallFloatingActionButton(
                onClick = onClick,
                modifier = Modifier.defaultMinSize(
                    minWidth = AppSpacing.minTouchTarget,
                    minHeight = AppSpacing.minTouchTarget,
                ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                )
            }
        }
    }
}

internal val TRACKER_COLOR_OPTIONS: List<Pair<String?, Int>> = listOf(
    null to R.string.color_default,
    "#F44336" to R.string.color_red,
    "#E91E63" to R.string.color_pink,
    "#9C27B0" to R.string.color_purple,
    "#3F51B5" to R.string.color_indigo,
    "#2196F3" to R.string.color_blue,
    "#00BCD4" to R.string.color_cyan,
    "#009688" to R.string.color_teal,
    "#4CAF50" to R.string.color_green,
    "#FF9800" to R.string.color_orange,
    "#FF5722" to R.string.color_deep_orange,
)

private val EMOJI_OPTIONS: List<String> = listOf(
    "\uD83C\uDFC3", "\uD83D\uDEB6", "\uD83D\uDE97", "\u2615",
    "\uD83D\uDCA7", "\uD83C\uDF7D", "\uD83D\uDC8A", "\uD83D\uDCDA",
    "\uD83D\uDCBC", "\uD83D\uDECF", "\uD83D\uDEBF", "\uD83E\uDDD8",
)

@Composable
fun AddTrackerDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
) {
    TrackerFormDialog(
        title = stringResource(R.string.dialog_create_tracker_title),
        confirmLabel = stringResource(R.string.action_create),
        initialName = "",
        initialEmoji = null,
        initialColorHex = null,
        initialMode = TrackerMode.SPAN,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
fun EditTrackerDialog(
    initialName: String,
    initialEmoji: String?,
    initialColorHex: String?,
    initialMode: TrackerMode,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
) {
    TrackerFormDialog(
        title = stringResource(R.string.dialog_edit_tracker_title),
        confirmLabel = stringResource(R.string.action_save),
        initialName = initialName,
        initialEmoji = initialEmoji,
        initialColorHex = initialColorHex,
        initialMode = initialMode,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
private fun TrackerFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialEmoji: String?,
    initialColorHex: String?,
    initialMode: TrackerMode,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var emoji by rememberSaveable { mutableStateOf(initialEmoji ?: "") }
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var selectedColorIndex by rememberSaveable {
        mutableIntStateOf(
            initialColorHex?.let { hex ->
                TRACKER_COLOR_OPTIONS.indexOfFirst { (chipHex, _) ->
                    chipHex != null && chipHex.equals(hex, ignoreCase = true)
                }.takeIf { it >= 0 } ?: 0
            } ?: 0,
        )
    }
    val nameFocusRequester = remember { FocusRequester() }
    val emojiFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    fun submitIfValid() {
        if (name.isBlank()) return
        val colorHex = TRACKER_COLOR_OPTIONS.getOrNull(selectedColorIndex)?.first
        onConfirm(name.trim(), emoji.ifBlank { null }, colorHex, mode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { emojiFocusRequester.requestFocus() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester),
                )

                Text(
                    text = stringResource(R.string.field_mode_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(modifier = Modifier.selectableGroup()) {
                    val modeItems = listOf(
                        Triple(
                            TrackerMode.SPAN,
                            stringResource(R.string.mode_span_label),
                            stringResource(R.string.mode_span_subtitle),
                        ),
                        Triple(
                            TrackerMode.INSTANT,
                            stringResource(R.string.mode_instant_label),
                            stringResource(R.string.mode_instant_subtitle),
                        ),
                    )
                    modeItems.forEach { (itemMode, label, subtitle) ->
                        val isSelected = mode == itemMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSpacing.minTouchTarget)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { mode = itemMode },
                                )
                                .padding(vertical = AppSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.field_emoji_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EmojiChipStrip(
                    selected = emoji.takeIf { it.isNotBlank() },
                    onSelect = { picked ->
                        emoji = if (emoji == picked) "" else (picked ?: "")
                    },
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text(stringResource(R.string.field_custom_emoji)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitIfValid() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(emojiFocusRequester),
                )

                Text(
                    text = stringResource(R.string.field_color_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ColorChipGrid(
                    selectedIndex = selectedColorIndex,
                    onSelect = { index -> selectedColorIndex = index },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { submitIfValid() },
                enabled = name.isNotBlank(),
            ) {
                Text(confirmLabel)
            }
        },
    )
}

@Composable
internal fun EmojiChipStrip(
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        EMOJI_OPTIONS.forEach { glyph ->
            val isSelected = selected == glyph
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) null else glyph) },
                label = { Text(glyph, style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}

@Composable
private fun ColorChipGrid(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        listOf(0 to 4, 4 to 8, 8 to 11).forEach { (start, end) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                for (index in start until end) {
                    val (hex, labelRes) = TRACKER_COLOR_OPTIONS[index]
                    ColorChip(
                        colorHex = hex,
                        colorName = stringResource(labelRes),
                        isSelected = selectedIndex == index,
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
    }
}

internal fun colorChipCheckTint(swatchColor: Color): Color =
    if (swatchColor.luminance() > 0.179f) Color.Black else Color.White

@Composable
fun ColorChip(
    colorHex: String?,
    colorName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val isDefault = colorHex == null
    val color = parseColorHex(colorHex) ?: MaterialTheme.colorScheme.primary
    val checkTint = if (isDefault) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        colorChipCheckTint(color)
    }
    val description = if (isSelected) {
        stringResource(R.string.cd_color_selected, colorName)
    } else {
        colorName
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = color,
        border = if (isSelected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
        modifier = Modifier
            .size(AppSpacing.minTouchTarget)
            .semantics { contentDescription = description },
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerManagementSheet(
    tracker: Tracker,
    viewModel: TrackerViewModel = hiltViewModel(),
    use24Hour: Boolean = true,
    onDismiss: () -> Unit,
    onAssignQuickLog: (() -> Unit)? = null,
    onEdit: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
    onAddNote: (note: String) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var showManualRecordDialog by rememberSaveable { mutableStateOf(false) }
    var requestHistory by remember { mutableStateOf(false) }
    var showRecordHistory by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    LaunchedEffect(requestHistory) {
        if (requestHistory) {
            sheetState.hide()
            showRecordHistory = true
            requestHistory = false
        }
    }

    if (!showRecordHistory) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AppSpacing.xxl),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                ) {
                    if (tracker.emoji != null) {
                        Text(
                            text = tracker.emoji,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tracker.name,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.record_count_label,
                                tracker.totalRecords,
                                tracker.totalRecords,
                            ),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()

                if (tracker.isQuickLog && onAssignQuickLog != null) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.mgmt_name_or_assign)) },
                        leadingContent = {
                            Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null)
                        },
                        modifier = Modifier.clickable(role = Role.Button) { onAssignQuickLog() },
                    )
                }

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_edit_tracker)) },
                    leadingContent = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { showEditDialog = true },
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_log_manual)) },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.EventNote, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { showManualRecordDialog = true },
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_view_history)) },
                    supportingContent = {
                        Text(
                            pluralStringResource(
                                R.plurals.record_count_label,
                                tracker.totalRecords,
                                tracker.totalRecords,
                            ),
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { requestHistory = true },
                )

                if (tracker.totalRecords > 0) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.mgmt_add_note)) },
                        leadingContent = {
                            Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null)
                        },
                        modifier = Modifier.clickable(role = Role.Button) { showNoteDialog = true },
                    )
                }

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_archive_tracker)) },
                    leadingContent = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { onArchive() },
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_delete_tracker)) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        headlineColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier.clickable(role = Role.Button) {
                        showDeleteConfirmation = true
                    },
                )
            }
        }
    }

    if (showRecordHistory) {
        RecordHistorySheet(
            tracker = tracker,
            viewModel = viewModel,
            use24Hour = use24Hour,
            onDismiss = {
                showRecordHistory = false
                onDismiss()
            },
        )
    }

    if (showManualRecordDialog) {
        RecordEditorDialog(
            title = stringResource(R.string.dialog_manual_record_title),
            initialRecord = null,
            defaultMode = tracker.mode,
            use24Hour = use24Hour,
            onDismiss = { showManualRecordDialog = false },
            onConfirm = { startMs, endMs, note ->
                viewModel.addManualRecord(tracker.id, startMs, endMs, note)
                showManualRecordDialog = false
                onDismiss()
            },
        )
    }

    if (showNoteDialog) {
        AddNoteDialog(
            onDismiss = { showNoteDialog = false },
            onConfirm = { note ->
                onAddNote(note)
                showNoteDialog = false
            },
        )
    }

    if (showEditDialog) {
        EditTrackerDialog(
            initialName = tracker.name,
            initialEmoji = tracker.emoji,
            initialColorHex = tracker.colorHex,
            initialMode = tracker.mode,
            onDismiss = { showEditDialog = false },
            onConfirm = { name, emoji, colorHex, mode ->
                onEdit(name, emoji, colorHex, mode)
                showEditDialog = false
            },
        )
    }

    if (showDeleteConfirmation) {
        AppConfirmationDialog(
            title = stringResource(R.string.dialog_delete_tracker_title),
            message = stringResource(
                R.string.dialog_delete_tracker_message,
                tracker.name,
                tracker.totalRecords,
            ),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                onDelete()
                showDeleteConfirmation = false
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }
}

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var note by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.dialog_add_note_title)) },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.field_note)) },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (note.isNotBlank()) onConfirm(note)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(note) },
                enabled = note.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    )
}
