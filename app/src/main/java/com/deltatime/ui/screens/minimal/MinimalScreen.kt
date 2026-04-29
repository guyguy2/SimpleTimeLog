package com.deltatime.ui.screens.minimal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.TrackerState
import com.deltatime.ui.components.formatDuration
import com.deltatime.ui.screens.cards.AddTrackerDialog
import com.deltatime.ui.viewmodel.TrackerViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MinimalScreen(
    viewModel: TrackerViewModel = hiltViewModel()
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    Scaffold(
        floatingActionButton = {
            // Only show FAB when no trackers exist
            if (trackers.isEmpty()) {
                FloatingActionButton(
                    onClick = { showAddDialog = true }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add tracker")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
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
                val pagerState = rememberPagerState(pageCount = { trackers.size })

                Box(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val tracker = trackers[page]
                        val isRunning = tracker.state is TrackerState.Running

                        // Determine target background color based on state
                        val targetColor = when (tracker.state) {
                            is TrackerState.Running -> MaterialTheme.colorScheme.primaryContainer
                            is TrackerState.Completed -> MaterialTheme.colorScheme.tertiaryContainer
                            TrackerState.Idle -> MaterialTheme.colorScheme.surfaceVariant
                        }

                        // Animated background color with spring
                        val animatedColor by animateColorAsState(
                            targetValue = targetColor,
                            animationSpec = spring(dampingRatio = 0.7f),
                            label = "bg_color"
                        )

                        // Emoji scale animation - pulse on state change
                        val stateKey = when (tracker.state) {
                            is TrackerState.Idle -> "idle"
                            is TrackerState.Running -> "running"
                            is TrackerState.Completed -> "completed"
                        }
                        var emojiScaleTarget by remember { mutableFloatStateOf(1f) }
                        LaunchedEffect(stateKey) {
                            emojiScaleTarget = 1.2f
                            delay(150)
                            emojiScaleTarget = 1f
                        }
                        val emojiScale by animateFloatAsState(
                            targetValue = emojiScaleTarget,
                            animationSpec = spring(dampingRatio = 0.4f),
                            label = "emoji_scale"
                        )

                        // Live elapsed time for running state
                        var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                        LaunchedEffect(isRunning) {
                            if (isRunning) {
                                while (true) {
                                    delay(1.seconds)
                                    currentTimeMs = System.currentTimeMillis()
                                }
                            }
                        }

                        // History panel toggle
                        var showHistory by rememberSaveable { mutableStateOf(false) }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(animatedColor.copy(alpha = 0.1f))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 2000.dp),
                                    onClick = {
                                        // Haptic feedback: heavier for start, lighter for stop
                                        if (isRunning) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } else {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        viewModel.toggleTracker(tracker.id)
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showAddDialog = true
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = tracker.emoji ?: "\u23F1",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 80.sp),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = emojiScale
                                        scaleY = emojiScale
                                    }
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = tracker.name,
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Spacer(modifier = Modifier.height(24.dp))

                                val stateText = when (tracker.state) {
                                    is TrackerState.Running -> "Running"
                                    is TrackerState.Completed -> "Completed"
                                    TrackerState.Idle -> "Tap to start"
                                }

                                Surface(
                                    color = animatedColor,
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = stateText,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        // Show live elapsed time when running
                                        if (tracker.state is TrackerState.Running) {
                                            val elapsedMs = currentTimeMs - tracker.state.since.toEpochMilli()
                                            Text(
                                                text = formatDuration(elapsedMs.milliseconds),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                }

                                // Stat line: surface a single tasteful summary so the screen has data.
                                if (tracker.totalRecords > 0) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    val statText = buildString {
                                        if (tracker.lastDelta != null) {
                                            append("Last ")
                                            append(formatDuration(tracker.lastDelta))
                                        }
                                        if (tracker.averageDelta != null) {
                                            if (isNotEmpty()) append("  ·  ")
                                            append("Avg ")
                                            append(formatDuration(tracker.averageDelta))
                                        }
                                        if (tracker.todayRecords > 0) {
                                            if (isNotEmpty()) append("  ·  ")
                                            append("Today ")
                                            append(tracker.todayRecords)
                                        }
                                    }
                                    if (statText.isNotEmpty()) {
                                        Text(
                                            text = statText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Discoverability hint — appears only in Idle/Completed states
                                // so the running view stays clean.
                                if (tracker.state !is TrackerState.Running) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val hintText = if (trackers.size > 1) {
                                        "Tap to start  ·  Swipe ← → for next"
                                    } else {
                                        "Tap to start  ·  Long-press to add tracker"
                                    }
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                            .copy(alpha = 0.7f)
                                    )
                                }
                            }

                            // Chevron indicator at bottom center
                            IconButton(
                                onClick = { showHistory = !showHistory },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = if (trackers.size > 1) 56.dp else 16.dp)
                            ) {
                                Icon(
                                    imageVector = if (showHistory)
                                        Icons.Rounded.KeyboardArrowDown
                                    else
                                        Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = if (showHistory) "Hide details" else "Show details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }

                            // Slide-up history card
                            AnimatedVisibility(
                                visible = showHistory,
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = spring(dampingRatio = 0.7f)
                                ),
                                exit = slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = spring(dampingRatio = 0.7f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        start = 24.dp,
                                        end = 24.dp,
                                        bottom = if (trackers.size > 1) 56.dp else 16.dp
                                    )
                            ) {
                                Card(
                                    onClick = { showHistory = false },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Recent",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        if (tracker.lastDelta != null) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Last",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = formatDuration(tracker.lastDelta),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }

                                        if (tracker.averageDelta != null) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Average",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = formatDuration(tracker.averageDelta),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }

                                        if (tracker.totalRecords > 0) {
                                            Text(
                                                text = "${tracker.todayRecords} today, ${tracker.totalRecords} total",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Tracker name pill + page dots row.
                    if (trackers.size > 1) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp)
                        ) {
                            // "{position} of {total} · {name}" pill so the user knows
                            // which tracker is in focus when several exist.
                            val current = trackers.getOrNull(pagerState.currentPage)
                            if (current != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "${pagerState.currentPage + 1} of ${trackers.size}  ·  ${current.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(trackers.size) { index ->
                                    val isSelected = pagerState.currentPage == index
                                    // Bump contrast: selected uses primary at 1.6x size,
                                    // unselected uses surfaceVariant — the pre-fix
                                    // onSurface.copy(alpha = 0.3f) was near-invisible
                                    // in light mode.
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 12.dp else 8.dp)
                                            .background(
                                                color = if (isSelected)
                                                    MaterialTheme.colorScheme.primary
                                                else
                                                    MaterialTheme.colorScheme.outline,
                                                shape = MaterialTheme.shapes.small
                                            )
                                    )
                                }
                            }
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
    }
}
