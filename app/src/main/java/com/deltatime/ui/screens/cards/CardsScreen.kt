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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsRun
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.TrackerState
import com.deltatime.ui.components.TrackerCard
import com.deltatime.ui.screens.records.RecordHistorySheet
import com.deltatime.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(
    viewModel: TrackerViewModel = hiltViewModel(),
    onNavigateToDetail: (Long) -> Unit = {}
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTrackerId by remember { mutableStateOf<Long?>(null) }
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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No trackers yet. Tap + to create one!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trackers, key = { it.id }) { tracker ->
                        val isRunning = tracker.state is TrackerState.Running
                        val pulseAlpha = if (isRunning) {
                            val infiniteTransition = rememberInfiniteTransition(
                                label = "pulse_${tracker.id}"
                            )
                            val alpha by infiniteTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = 0.85f,
                                animationSpec = InfiniteRepeatableSpec(
                                    animation = tween(durationMillis = 1000),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "pulse_alpha_${tracker.id}"
                            )
                            alpha
                        } else {
                            1f
                        }

                        TrackerCard(
                            tracker = tracker,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleTracker(tracker.id)
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedTrackerId = tracker.id
                            },
                            modifier = Modifier
                                .animateItem()
                                .graphicsLayer { alpha = pulseAlpha }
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
            icon = Icons.Rounded.DirectionsRun,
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

@Composable
fun AddTrackerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String?, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }
    var selectedColorIndex by remember { mutableIntStateOf(-1) }
    val nameFocusRequester = remember { FocusRequester() }
    val emojiFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    val colorOptions = listOf(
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Tracker") },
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
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("Emoji (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (name.isNotBlank()) {
                                val colorHex = if (selectedColorIndex >= 0) colorOptions[selectedColorIndex].first else null
                                onConfirm(name, emoji.ifBlank { null }, colorHex)
                            }
                        }
                    ),
                    modifier = Modifier.focusRequester(emojiFocusRequester)
                )

                Text(
                    text = "Color (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    colorOptions.take(5).forEachIndexed { index, (hex, label) ->
                        ColorChip(
                            colorHex = hex,
                            colorName = label,
                            isSelected = selectedColorIndex == index,
                            onClick = {
                                selectedColorIndex = if (selectedColorIndex == index) -1 else index
                            }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    colorOptions.drop(5).forEachIndexed { index, (hex, label) ->
                        ColorChip(
                            colorHex = hex,
                            colorName = label,
                            isSelected = selectedColorIndex == index + 5,
                            onClick = {
                                selectedColorIndex = if (selectedColorIndex == index + 5) -1 else index + 5
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val colorHex = if (selectedColorIndex >= 0) colorOptions[selectedColorIndex].first else null
                    onConfirm(name, emoji.ifBlank { null }, colorHex)
                },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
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
fun ColorChip(
    colorHex: String,
    colorName: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val color = try {
        androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(colorHex))
    } catch (e: IllegalArgumentException) {
        MaterialTheme.colorScheme.primary
    }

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
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    // History opens AFTER this sheet animates away — see LaunchedEffect below — to
    // avoid the dual-sheet stack.
    var requestHistory by remember { mutableStateOf(false) }
    var showRecordHistory by remember { mutableStateOf(false) }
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
                            imageVector = Icons.Rounded.NoteAdd,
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
            initialColorHex = tracker.color?.let {
                // Convert Color back to hex string
                val r = (it.red * 255).toInt()
                val g = (it.green * 255).toInt()
                val b = (it.blue * 255).toInt()
                String.format("#%02X%02X%02X", r, g, b)
            },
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
    val colorOptions = listOf(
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

    var name by remember { mutableStateOf(initialName) }
    var emoji by remember { mutableStateOf(initialEmoji ?: "") }
    var selectedColorIndex by remember {
        mutableIntStateOf(
            initialColorHex?.let { hex ->
                colorOptions.indexOfFirst { it.first.equals(hex, ignoreCase = true) }
            } ?: -1
        )
    }
    val nameFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Tracker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (name.isNotBlank()) {
                                val colorHex = if (selectedColorIndex >= 0) colorOptions[selectedColorIndex].first else null
                                onConfirm(name, emoji.ifBlank { null }, colorHex)
                            }
                        }
                    ),
                    modifier = Modifier.focusRequester(nameFocusRequester)
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("Emoji (optional)") },
                    singleLine = true
                )

                Text(
                    text = "Color (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    colorOptions.take(5).forEachIndexed { index, (hex, label) ->
                        ColorChip(
                            colorHex = hex,
                            colorName = label,
                            isSelected = selectedColorIndex == index,
                            onClick = {
                                selectedColorIndex = if (selectedColorIndex == index) -1 else index
                            }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    colorOptions.drop(5).forEachIndexed { index, (hex, label) ->
                        ColorChip(
                            colorHex = hex,
                            colorName = label,
                            isSelected = selectedColorIndex == index + 5,
                            onClick = {
                                selectedColorIndex = if (selectedColorIndex == index + 5) -1 else index + 5
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val colorHex = if (selectedColorIndex >= 0) colorOptions[selectedColorIndex].first else null
                    onConfirm(name, emoji.ifBlank { null }, colorHex)
                },
                enabled = name.isNotBlank()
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

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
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
