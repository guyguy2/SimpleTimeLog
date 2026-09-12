package com.deltatime.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import com.deltatime.ui.util.formatStartTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackerCard(
    tracker: Tracker,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elevation by animateDpAsState(
        targetValue = if (tracker.state is TrackerState.Running) 6.dp else 1.dp,
        label = "card_elevation"
    )

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = "Open tracker options"
            ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = elevation)
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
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
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StateIndicatorBadge(state = tracker.state)
                ToggleActionButton(state = tracker.state, onClick = onClick)
            }

            // Inline stat row: drop the verbose "Last"/"Average" labels — the icons
            // do the work. Avg uses TrendingFlat since the delta isn't trending.
            if (tracker.lastDelta != null || tracker.averageDelta != null) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tracker.lastDelta != null) {
                        StatChip(
                            icon = Icons.Rounded.History,
                            value = formatDuration(tracker.lastDelta)
                        )
                    }
                    if (tracker.averageDelta != null) {
                        StatChip(
                            icon = Icons.AutoMirrored.Rounded.TrendingFlat,
                            value = formatDuration(tracker.averageDelta)
                        )
                    }
                }
            }

            if (tracker.totalRecords > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedCounter(
                        value = tracker.totalRecords,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = " total · ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnimatedCounter(
                        value = tracker.todayRecords,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = " today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String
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
            text = value,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
fun StateIndicatorBadge(state: TrackerState) {
    // Idle/Running/Completed transitions animate; a Running badge whose `since`
    // changes (or Completed whose lastDelta changes) just updates in place.
    fun keyOf(s: TrackerState): String = when (s) {
        is TrackerState.Idle -> "idle"
        is TrackerState.Running -> "running"
        is TrackerState.Completed -> "completed"
    }

    AnimatedContent(
        targetState = state,
        transitionSpec = {
            (slideInVertically { it } + fadeIn())
                .togetherWith(slideOutVertically { -it } + fadeOut())
                .using(SizeTransform(clip = false))
        },
        contentKey = { keyOf(it) },
        label = "state_badge"
    ) { target ->
        // Everything below is derived from the lambda's own target so the
        // outgoing badge keeps its old text/colors while it slides away.
        val color = when (target) {
            is TrackerState.Idle -> MaterialTheme.colorScheme.surfaceVariant
            is TrackerState.Running -> MaterialTheme.colorScheme.primaryContainer
            is TrackerState.Completed -> MaterialTheme.colorScheme.tertiaryContainer
        }

        val text = when (target) {
            is TrackerState.Idle -> "Idle"
            is TrackerState.Running -> "Running since ${formatStartTime(target.since)}"
            is TrackerState.Completed -> "Completed"
        }

        val icon = when (target) {
            is TrackerState.Idle -> Icons.Rounded.Pause
            is TrackerState.Running -> Icons.Rounded.PlayArrow
            is TrackerState.Completed -> Icons.Rounded.CheckCircle
        }

        val contentColor = when (target) {
            is TrackerState.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
            is TrackerState.Running -> MaterialTheme.colorScheme.onPrimaryContainer
            is TrackerState.Completed -> MaterialTheme.colorScheme.onTertiaryContainer
        }

        Surface(
            color = color,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.padding(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun ToggleActionButton(
    state: TrackerState,
    onClick: () -> Unit
) {
    val isRunning = state is TrackerState.Running
    val icon = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow
    val description = if (isRunning) "Stop tracker" else "Start tracker"
    val tint =
        if (isRunning) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.primary

    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isRunning) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            contentColor = tint
        ),
        modifier = Modifier.padding(start = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description
        )
    }
}

fun formatDuration(duration: kotlin.time.Duration): String {
    val days = duration.inWholeDays
    val totalHours = duration.inWholeHours
    val totalMinutes = duration.inWholeMinutes
    val totalSeconds = duration.inWholeSeconds
    val hoursOfDay = totalHours % 24
    val minutesOfHour = totalMinutes % 60
    val secondsOfMinute = totalSeconds % 60

    return when {
        days > 0 -> "${days}d ${hoursOfDay}h"
        totalHours > 0 -> String.format("%d:%02d:%02dh", totalHours, minutesOfHour, secondsOfMinute)
        totalMinutes > 0 -> String.format("%d:%02dm", totalMinutes, secondsOfMinute)
        else -> "${secondsOfMinute}s"
    }
}
