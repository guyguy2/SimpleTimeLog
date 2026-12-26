package com.happypuppy.simpletimelog.ui.screens.gestural

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalHapticsEnabled
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.darkModeCardBorder
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.formatStartTime

@Composable
fun SwipeTrackersContent(
    trackers: List<Tracker>,
    use24Hour: Boolean,
    onStartOrStamp: (Long) -> Unit,
    onStop: (Long) -> Unit,
    onArchive: (Long) -> Unit,
    onOpenOptions: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onAssignQuickLog: (Long) -> Unit = {},
) {
    val reducedMotion = LocalReducedMotion.current
    val running = trackers.filter { it.state is TrackerState.Running }
    val idle = trackers.filter { it.state !is TrackerState.Running }

    val runningFraction = if (reducedMotion) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "running_border")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "running_border_fraction",
        ).value
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = AppSpacing.lg,
            top = AppSpacing.xs,
            end = AppSpacing.lg,
            bottom = 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        modifier = modifier.fillMaxSize(),
    ) {
        if (running.isNotEmpty()) {
            item(key = "header_running") {
                Text(
                    text = stringResource(R.string.swipe_section_running),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .animateItem()
                        .padding(vertical = AppSpacing.xs),
                )
            }
            items(running, key = { "running_${it.id}" }) { tracker ->
                SwipeableTrackerRow(
                    tracker = tracker,
                    runningFraction = runningFraction,
                    use24Hour = use24Hour,
                    onStart = { onStartOrStamp(tracker.id) },
                    onStop = { onStop(tracker.id) },
                    onArchive = { onArchive(tracker.id) },
                    onTap = { onOpenOptions(tracker.id) },
                    onAssignQuickLog = if (tracker.isQuickLog) {
                        { onAssignQuickLog(tracker.id) }
                    } else {
                        null
                    },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        if (idle.isNotEmpty()) {
            item(key = "header_ready") {
                Text(
                    text = stringResource(R.string.swipe_section_ready),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .animateItem()
                        .padding(vertical = AppSpacing.xs),
                )
            }
            items(idle, key = { "idle_${it.id}" }) { tracker ->
                SwipeableTrackerRow(
                    tracker = tracker,
                    runningFraction = runningFraction,
                    use24Hour = use24Hour,
                    onStart = { onStartOrStamp(tracker.id) },
                    onStop = { onStop(tracker.id) },
                    onArchive = { onArchive(tracker.id) },
                    onTap = { onOpenOptions(tracker.id) },
                    onAssignQuickLog = if (tracker.isQuickLog) {
                        { onAssignQuickLog(tracker.id) }
                    } else {
                        null
                    },
                    modifier = Modifier.animateItem(),
                )
            }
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
    modifier: Modifier = Modifier,
    use24Hour: Boolean = true,
    onTap: (() -> Unit)? = null,
    onAssignQuickLog: (() -> Unit)? = null,
) {
    val isRunning = tracker.state is TrackerState.Running
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (!isRunning) {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onStart()
                }
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                if (isRunning) onStop() else onArchive()
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    val startActionLabel = stringResource(
        if (tracker.mode == TrackerMode.INSTANT) R.string.cd_stamp_tracker else R.string.cd_start_tracker,
    )
    val stopActionLabel = stringResource(R.string.cd_stop_tracker)
    val archiveActionLabel = stringResource(R.string.cd_swipe_archive_tracker)
    val accessibilityActions = if (isRunning) {
        listOf(
            CustomAccessibilityAction(stopActionLabel) {
                onStop()
                true
            },
        )
    } else {
        listOf(
            CustomAccessibilityAction(startActionLabel) {
                onStart()
                true
            },
            CustomAccessibilityAction(archiveActionLabel) {
                onArchive()
                true
            },
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !isRunning,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            SwipeBackground(
                dismissDirection = dismissState.dismissDirection,
                isRunning = isRunning,
                isInstant = tracker.mode == TrackerMode.INSTANT,
            )
        },
        modifier = modifier.semantics {
            customActions = accessibilityActions
        },
    ) {
        TrackerRowContent(
            tracker = tracker,
            runningFraction = runningFraction,
            use24Hour = use24Hour,
            onTap = onTap,
            onAssignQuickLog = onAssignQuickLog,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeBackground(
    dismissDirection: SwipeToDismissBoxValue,
    isRunning: Boolean,
    isInstant: Boolean,
) {
    val (backgroundColor, iconTint) = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        SwipeToDismissBoxValue.EndToStart ->
            if (isRunning) {
                MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
            }
        SwipeToDismissBoxValue.Settled -> Color.Transparent to Color.Transparent
    }

    val alignment = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> Alignment.Center
    }

    val icon = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> if (isInstant) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow
        SwipeToDismissBoxValue.EndToStart -> if (isRunning) Icons.Rounded.Stop else Icons.Rounded.Archive
        SwipeToDismissBoxValue.Settled -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor, MaterialTheme.shapes.large)
            .padding(horizontal = AppSpacing.xl),
        contentAlignment = alignment,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
            )
        }
    }
}

@Composable
fun TrackerRowContent(
    tracker: Tracker,
    runningFraction: Float,
    use24Hour: Boolean = true,
    onTap: (() -> Unit)? = null,
    onAssignQuickLog: (() -> Unit)? = null,
) {
    val isRunning = tracker.state is TrackerState.Running

    val borderColor = if (isRunning) {
        lerp(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            runningFraction,
        )
    } else {
        Color.Transparent
    }

    val drawBorderModifier = if (isRunning) {
        Modifier.drawBehind {
            drawRect(
                color = borderColor,
                topLeft = Offset.Zero,
                size = Size(4.dp.toPx(), size.height),
            )
        }
    } else {
        Modifier
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(drawBorderModifier)
            .then(
                if (onTap != null) Modifier.clickable(role = Role.Button, onClick = onTap)
                else Modifier,
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = darkModeCardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(end = AppSpacing.md),
                    )
                }

                Text(
                    text = tracker.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )

                when (val state = tracker.state) {
                    is TrackerState.Running -> {
                        Text(
                            text = stringResource(
                                R.string.state_running_since,
                                formatStartTime(state.since, use24Hour = use24Hour),
                            ),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    is TrackerState.Stamped -> {
                        Text(
                            text = stringResource(
                                R.string.state_stamped_at,
                                formatStartTime(state.at, use24Hour = use24Hour),
                            ),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    is TrackerState.Idle, is TrackerState.Completed -> {
                        if (tracker.totalRecords > 0) {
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
                }
            }

            Text(
                text = when {
                    isRunning -> stringResource(R.string.swipe_hint_running)
                    tracker.mode == TrackerMode.INSTANT -> stringResource(R.string.swipe_hint_instant_idle)
                    else -> stringResource(R.string.swipe_hint_span_idle)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AppSpacing.xs),
            )

            if (tracker.isQuickLog && onAssignQuickLog != null) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                FilledTonalButton(
                    onClick = onAssignQuickLog,
                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Label,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(text = stringResource(R.string.action_name_or_assign))
                }
            }
        }
    }
}
