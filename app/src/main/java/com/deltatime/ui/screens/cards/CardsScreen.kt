package com.deltatime.ui.screens.cards

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.TrackerState
import com.deltatime.ui.components.EmptyState
import com.deltatime.ui.components.TrackerCard
import com.deltatime.ui.screens.records.RecordHistorySheet
import com.deltatime.ui.util.parseColorHex
import com.deltatime.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(
    viewModel: TrackerViewModel = hiltViewModel(),
    onNavigateToDetail: (Long) -> Unit = {}
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val selectionMode = selectedIds.isNotEmpty()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTrackerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var fabExpanded by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = fabExpanded) {
        fabExpanded = false
    }

    Scaffold(
        floatingActionButton = {
            FabMenu(
                expanded = fabExpanded,
                onToggle = { fabExpanded = !fabExpanded },
                onPresetClick = { name ->
                    viewModel.createAndStart(name)
                    fabExpanded = false
                },
                onCustomClick = {
                    showAddDialog = true
                    fabExpanded = false
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            if (trackers.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.HourglassEmpty,
                    title = "No trackers yet",
                    actionLabel = "Create your first tracker",
                    onAction = { showAddDialog = true },
                )
            } else {
                // Hoisted above LazyColumn so the transition isn't recreated when items
                // scroll out and back in (which restarted the pulse mid-cycle).
                val infiniteTransition = rememberInfiniteTransition(label = "cards_pulse")
                val pulseAlpha by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.85f,
                    animationSpec = InfiniteRepeatableSpec(
                        animation = tween(durationMillis = 1000),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "cards_pulse_alpha"
                )

                val runningCount = trackers.count { it.state is TrackerState.Running }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "__cards_header__") {
                        CardsHeader(
                            trackerCount = trackers.size,
                            runningCount = runningCount
                        )
                    }
                    items(trackers, key = { it.id }) { tracker ->
                        val isRunning = tracker.state is TrackerState.Running
                        val itemAlpha = if (isRunning) pulseAlpha else 1f
                        val isSelected = tracker.id in selectedIds

                        // CD-8: long-press always enters/extends multi-select.
                        // While in selection mode, plain tap toggles selection
                        // instead of toggling the tracker.
                        // ElevatedCard paints an opaque container, so a
                        // background-color modifier wouldn't show — use a
                        // 2 dp primary border to mark selected rows.
                        val cardModifier = Modifier
                            .animateItem()
                            .graphicsLayer { alpha = itemAlpha }
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = MaterialTheme.shapes.medium
                                    )
                                } else Modifier
                            )

                        TrackerCard(
                            tracker = tracker,
                            onClick = {
                                if (selectionMode) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleSelection(tracker.id)
                                } else {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleTracker(tracker.id)
                                }
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleSelection(tracker.id)
                            },
                            modifier = cardModifier
                        )
                    }
                }
            }

            // Scrim overlay when FAB menu is expanded
            AnimatedVisibility(
                visible = fabExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { fabExpanded = false }
                        )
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
            }
        }
    }
}

@Composable
private fun CardsHeader(trackerCount: Int, runningCount: Int) {
    val trackerLabel = if (trackerCount == 1) "tracker" else "trackers"
    val caption = "$trackerCount $trackerLabel · $runningCount running"
    Text(
        text = caption,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
    )
}

@Composable
private fun FabMenu(
    expanded: Boolean,
    onToggle: () -> Unit,
    onPresetClick: (String) -> Unit,
    onCustomClick: () -> Unit
) {
    val rotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        label = "fab_rotation"
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Custom is a different action class (opens a dialog) than the one-tap-and-start
        // presets, so it lives at the top with extra spacing to set it apart.
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.Edit,
            label = "Custom...",
            onClick = onCustomClick
        )
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Spacer(modifier = Modifier.height(4.dp))
        }
        // Preset rows: tap creates and immediately starts a tracker.
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.HourglassEmpty,
            label = "Wait",
            onClick = { onPresetClick("Wait") }
        )
        FabMenuItem(
            visible = expanded,
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
            label = "Run",
            onClick = { onPresetClick("Run") }
        )
        FabMenuItem(
            visible = expanded,
            icon = Icons.Rounded.DirectionsCar,
            label = "Commute",
            onClick = { onPresetClick("Commute") }
        )

        // Main FAB
        FloatingActionButton(onClick = onToggle) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add tracker",
                modifier = Modifier.rotate(rotation)
            )
        }
    }
}

@Composable
private fun FabMenuItem(
    visible: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            SmallFloatingActionButton(onClick = onClick) {
                Icon(
                    imageVector = icon,
                    contentDescription = label
                )
            }
        }
    }
}

// Index 0 is the "Default" sentinel — colorHex is null in the DB and
// the chip renders MaterialTheme.colorScheme.primary at draw time, so
// the swatch follows the active theme (light/dark + Material You dynamic
// scheme on Android 12+).
private val TRACKER_COLOR_OPTIONS: List<Pair<String?, String>> = listOf(
    null to "Default",
    "#F44336" to "Red",
    "#E91E63" to "Pink",
    "#9C27B0" to "Purple",
    "#3F51B5" to "Indigo",
    "#2196F3" to "Blue",
    "#00BCD4" to "Cyan",
    "#009688" to "Teal",
    "#4CAF50" to "Green",
    "#FF9800" to "Orange",
    "#FF5722" to "Deep Orange"
)

private val EMOJI_OPTIONS: List<String> = listOf(
    "🏃", "🚶", "🚗", "☕", "💧", "🍽", "💊", "📚", "💼", "🛏", "🚿", "🧘"
)

@Composable
fun AddTrackerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String?, String?) -> Unit
) {
    TrackerFormDialog(
        title = "Create Tracker",
        confirmLabel = "Create",
        initialName = "",
        initialEmoji = null,
        initialColorHex = null,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}

@Composable
private fun TrackerFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialEmoji: String?,
    initialColorHex: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, String?) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var emoji by rememberSaveable { mutableStateOf(initialEmoji ?: "") }
    var selectedColorIndex by rememberSaveable {
        mutableIntStateOf(
            initialColorHex?.let { hex ->
                TRACKER_COLOR_OPTIONS.indexOfFirst { (chipHex, _) ->
                    chipHex != null && chipHex.equals(hex, ignoreCase = true)
                }.takeIf { it >= 0 } ?: 0
            } ?: 0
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
        onConfirm(name, emoji.ifBlank { null }, colorHex)
    }
    // selectedColorIndex == 0 → "Default" sentinel → colorHex is null,
    // so the tracker renders MaterialTheme.colorScheme.primary downstream.

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { emojiFocusRequester.requestFocus() }
                    ),
                    modifier = Modifier.focusRequester(nameFocusRequester)
                )
                Text(
                    text = "Emoji (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EmojiChipStrip(
                    selected = emoji.takeIf { it.isNotBlank() },
                    onSelect = { picked ->
                        emoji = if (emoji == picked) "" else (picked ?: "")
                    }
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("Custom emoji") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitIfValid() }),
                    modifier = Modifier.focusRequester(emojiFocusRequester)
                )

                Text(
                    text = "Color (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ColorChipGrid(
                    selectedIndex = selectedColorIndex,
                    onSelect = { index -> selectedColorIndex = index }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { submitIfValid() },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EmojiChipStrip(
    selected: String?,
    onSelect: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        EMOJI_OPTIONS.forEach { glyph ->
            val isSelected = selected == glyph
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) null else glyph) },
                label = { Text(glyph, style = MaterialTheme.typography.titleMedium) }
            )
        }
    }
}

@Composable
private fun ColorChipGrid(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    // 11 chips total (Default + 10 named hues) → render as 6 + 5.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to 6, 6 to 11).forEach { (start, end) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (index in start until end) {
                    val (hex, label) = TRACKER_COLOR_OPTIONS[index]
                    ColorChip(
                        colorHex = hex,
                        colorName = label,
                        isSelected = selectedIndex == index,
                        onClick = { onSelect(index) }
                    )
                }
            }
        }
    }
}

@Composable
fun ColorChip(
    colorHex: String?,
    colorName: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val color = parseColorHex(colorHex) ?: MaterialTheme.colorScheme.primary

    val description = if (isSelected) "$colorName, selected" else colorName

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = color,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(
            2.dp,
            MaterialTheme.colorScheme.primary
        ) else null,
        modifier = Modifier
            .size(40.dp)
            .semantics { contentDescription = description }
    ) {}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerManagementSheet(
    tracker: com.deltatime.domain.model.Tracker,
    viewModel: TrackerViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
    onEdit: (name: String, emoji: String?, colorHex: String?) -> Unit,
    onAddNote: (note: String) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    // History opens AFTER this sheet animates away — see LaunchedEffect below — to
    // avoid the dual-sheet stack.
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tracker.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${tracker.totalRecords} records",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            ListItem(
                headlineContent = { Text("Edit tracker") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { showEditDialog = true }
            )

            if (tracker.totalRecords > 0) {
                ListItem(
                    headlineContent = { Text("View history") },
                    supportingContent = { Text("${tracker.totalRecords} records") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.clickable { requestHistory = true }
                )

                ListItem(
                    headlineContent = { Text("Add note to last record") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NoteAdd,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.clickable { showNoteDialog = true }
                )
            }

            ListItem(
                headlineContent = { Text("Archive tracker") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { onArchive() }
            )

            ListItem(
                headlineContent = { Text("Delete tracker") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                colors = ListItemDefaults.colors(
                    headlineColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.clickable {
                    showDeleteConfirmation = true
                }
            )
        }
    }

    if (showRecordHistory) {
        RecordHistorySheet(
            tracker = tracker,
            viewModel = viewModel,
            onDismiss = {
                showRecordHistory = false
                onDismiss()
            }
        )
    }

    if (showNoteDialog) {
        AddNoteDialog(
            onDismiss = { showNoteDialog = false },
            onConfirm = { note ->
                onAddNote(note)
                showNoteDialog = false
            }
        )
    }

    if (showEditDialog) {
        EditTrackerDialog(
            initialName = tracker.name,
            initialEmoji = tracker.emoji,
            initialColorHex = tracker.colorHex,
            onDismiss = { showEditDialog = false },
            onConfirm = { name, emoji, colorHex ->
                onEdit(name, emoji, colorHex)
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete tracker?") },
            text = { Text("This will permanently delete \"${tracker.name}\" and all ${tracker.totalRecords} record(s). This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteConfirmation = false
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun EditTrackerDialog(
    initialName: String,
    initialEmoji: String?,
    initialColorHex: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, String?) -> Unit
) {
    TrackerFormDialog(
        title = "Edit Tracker",
        confirmLabel = "Save",
        initialName = initialName,
        initialEmoji = initialEmoji,
        initialColorHex = initialColorHex,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Note") },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note") },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (note.isNotBlank()) onConfirm(note)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(note) },
                enabled = note.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
