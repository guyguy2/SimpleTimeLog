package com.deltatime.ui.screens.gestural

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import com.deltatime.ui.screens.cards.AddTrackerDialog
import com.deltatime.ui.util.formatStartTime
import com.deltatime.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GesturalScreen(
    viewModel: TrackerViewModel = hiltViewModel()
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var showStopAllDialog by remember { mutableStateOf(false) }
    val running = trackers.filter { it.state is TrackerState.Running }
    val idle = trackers.filter { it.state !is TrackerState.Running }

    Scaffold(
        floatingActionButton = {
            if (running.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showStopAllDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = "Stop all running trackers (${running.size})"
                    )
                }
            } else {
                FloatingActionButton(
                    onClick = { showAddDialog = true }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add tracker")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (trackers.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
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
            } else {
                // Hoisted above LazyColumn so the running-border animation doesn't
                // restart when rows recycle on scroll.
                val infiniteTransition = rememberInfiniteTransition(label = "running_border")
                val runningFraction by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1000),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "running_border_fraction"
                )

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Apply animateItem() to the section headers too so the layout
                    // glides instead of jumping when the last running tracker stops
                    // and the Running header collapses into the Ready list.
                    if (running.isNotEmpty()) {
                        item(key = "header_running") {
                            Text(
                                text = "Running",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(vertical = 8.dp)
                            )
                        }
                        items(running, key = { "running_${it.id}" }) { tracker ->
                            SwipeableTrackerRow(
                                tracker = tracker,
                                runningFraction = runningFraction,
                                onStart = { viewModel.startTracker(tracker.id) },
                                onStop = { viewModel.stopTracker(tracker.id) },
                                onArchive = { viewModel.archiveTracker(tracker.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    if (idle.isNotEmpty()) {
                        item(key = "header_ready") {
                            Text(
                                text = "Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(vertical = 8.dp)
                            )
                        }
                        items(idle, key = { "idle_${it.id}" }) { tracker ->
                            SwipeableTrackerRow(
                                tracker = tracker,
                                runningFraction = runningFraction,
                                onStart = { viewModel.startTracker(tracker.id) },
                                onStop = { viewModel.stopTracker(tracker.id) },
                                onArchive = { viewModel.archiveTracker(tracker.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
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

        if (showStopAllDialog) {
            AlertDialog(
                onDismissRequest = { showStopAllDialog = false },
                title = { Text("Stop all trackers?") },
                text = { Text("This will stop ${running.size} running tracker(s).") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.stopAll()
                            showStopAllDialog = false
                        }
                    ) {
                        Text("Stop all", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showStopAllDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTrackerRow(
    tracker: Tracker,
    runningFraction: Float,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onArchive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRunning = tracker.state is TrackerState.Running
    val haptics = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState()

    // Swipe routing:
    //   - Running row: swipe right = start (no-op, already running); swipe left = stop.
    //   - Idle row:    swipe right = start;                          swipe left = archive.
    // Both directions stay enabled so the idle row gains a destructive shortcut
    // (GS-6) without introducing a new gesture vocabulary.
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (!isRunning) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStart()
                }
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (isRunning) onStop() else onArchive()
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> { /* no-op */ }
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !isRunning,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            SwipeBackground(
                dismissDirection = dismissState.dismissDirection,
                isRunning = isRunning
            )
        },
        modifier = modifier
    ) {
        TrackerRowContent(tracker = tracker, runningFraction = runningFraction)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeBackground(
    dismissDirection: SwipeToDismissBoxValue,
    isRunning: Boolean
) {
    val backgroundColor = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Color(0xFF4CAF50) // green for start
        SwipeToDismissBoxValue.EndToStart ->
            if (isRunning) Color(0xFFF44336) // red for stop
            else Color(0xFFFF9800)            // orange for archive (idle row)
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }

    val alignment = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> Alignment.Center
    }

    val icon = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Icons.Rounded.PlayArrow
        SwipeToDismissBoxValue.EndToStart -> if (isRunning) Icons.Rounded.Stop else Icons.Rounded.Archive
        SwipeToDismissBoxValue.Settled -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor, MaterialTheme.shapes.medium)
            .padding(horizontal = 24.dp),
        contentAlignment = alignment
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White
            )
        }
    }
}

@Composable
fun TrackerRowContent(
    tracker: Tracker,
    runningFraction: Float
) {
    val isRunning = tracker.state is TrackerState.Running

    val borderColor = if (isRunning) {
        lerp(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            runningFraction
        )
    } else {
        Color.Transparent
    }

    val drawBorderModifier = if (isRunning) {
        Modifier.drawBehind {
            drawRect(
                color = borderColor,
                topLeft = Offset.Zero,
                size = Size(4.dp.toPx(), size.height)
            )
        }
    } else {
        Modifier
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(drawBorderModifier),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }

                Text(
                    text = tracker.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                when (val state = tracker.state) {
                    is TrackerState.Running -> {
                        Text(
                            text = "Running since ${formatStartTime(state.since)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    is TrackerState.Idle, is TrackerState.Completed -> {
                        if (tracker.totalRecords > 0) {
                            Text(
                                text = "${tracker.totalRecords} records",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Hint text for swipe direction. Was alpha-0.6 onSurfaceVariant which
            // washed out in light mode — drop the alpha so the hint reads cleanly.
            Text(
                text = if (isRunning) "Swipe left to stop"
                else "Swipe right to start · left to archive",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
