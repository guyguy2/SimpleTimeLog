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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deltatime.domain.model.Tracker
import com.deltatime.domain.model.TrackerState
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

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
                onLongClick = onLongClick
            ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = elevation)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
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
            }

            if (tracker.lastDelta != null || tracker.averageDelta != null) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (tracker.lastDelta != null) {
                        Column {
                            Text(
                                text = "Last",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDuration(tracker.lastDelta),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    if (tracker.averageDelta != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Average",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDuration(tracker.averageDelta),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            if (tracker.totalRecords > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${tracker.totalRecords} records, ${tracker.todayRecords} today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StateIndicatorBadge(state: TrackerState) {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state) {
        if (state is TrackerState.Running) {
            while (true) {
                delay(1.seconds)
                currentTime = System.currentTimeMillis()
            }
        }
    }

    val stateKey = when (state) {
        is TrackerState.Idle -> "idle"
        is TrackerState.Running -> "running"
        is TrackerState.Completed -> "completed"
    }

    val color = when (state) {
        is TrackerState.Idle -> MaterialTheme.colorScheme.surfaceVariant
        is TrackerState.Running -> MaterialTheme.colorScheme.primaryContainer
        is TrackerState.Completed -> MaterialTheme.colorScheme.tertiaryContainer
    }

    val text = when (state) {
        is TrackerState.Idle -> "Idle"
        is TrackerState.Running -> {
            val elapsedMs = currentTime - state.since.toEpochMilli()
            "Running ${formatDuration(elapsedMs.milliseconds)}"
        }
        is TrackerState.Completed -> "Completed"
    }

    val icon = when (state) {
        is TrackerState.Idle -> Icons.Rounded.Pause
        is TrackerState.Running -> Icons.Rounded.PlayArrow
        is TrackerState.Completed -> Icons.Rounded.CheckCircle
    }

    val contentColor = when (state) {
        is TrackerState.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
        is TrackerState.Running -> MaterialTheme.colorScheme.onPrimaryContainer
        is TrackerState.Completed -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    AnimatedContent(
        targetState = stateKey,
        transitionSpec = {
            (slideInVertically { it } + fadeIn())
                .togetherWith(slideOutVertically { -it } + fadeOut())
                .using(SizeTransform(clip = false))
        },
        label = "state_badge"
    ) { _ ->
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

fun formatDuration(duration: kotlin.time.Duration): String {
    val hours = duration.inWholeHours
    val minutes = duration.inWholeMinutes % 60
    val seconds = duration.inWholeSeconds % 60

    return when {
        hours > 0 -> String.format("%d:%02d:%02d", hours, minutes, seconds)
        minutes > 0 -> String.format("%d:%02d", minutes, seconds)
        else -> String.format("0:%02d", seconds)
    }
}
