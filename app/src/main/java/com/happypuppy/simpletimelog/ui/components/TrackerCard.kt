package com.happypuppy.simpletimelog.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.darkModeCardBorder
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.formatSpanRange
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import java.util.Locale
import kotlin.time.Duration

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackerCard(
    tracker: Tracker,
    use24Hour: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
    onAssignQuickLog: (() -> Unit)? = null,
    showReorderButtons: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
) {
    val reducedMotion = LocalReducedMotion.current
    val targetElevation = if (tracker.state is TrackerState.Running) 6.dp else 1.dp
    val elevation by animateDpAsState(
        targetValue = targetElevation,
        label = "card_elevation",
    )
    val effectiveElevation = if (reducedMotion) targetElevation else elevation
    val longClickLabel = stringResource(R.string.card_long_click_label)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = darkModeCardBorder(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = effectiveElevation,
    ) {
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onLongClickLabel = longClickLabel,
                ),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = effectiveElevation),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = AppSpacing.lg,
                    top = AppSpacing.md,
                    end = AppSpacing.sm,
                    bottom = AppSpacing.md,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (tracker.emoji != null) {
                            Text(
                                text = tracker.emoji,
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.padding(end = AppSpacing.md),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tracker.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            StateIndicatorBadge(
                                state = tracker.state,
                                mode = tracker.mode,
                                use24Hour = use24Hour,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenOptions,
                            modifier = Modifier.defaultMinSize(
                                minWidth = AppSpacing.minTouchTarget,
                                minHeight = AppSpacing.minTouchTarget,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.cd_tracker_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        ToggleActionButton(
                            state = tracker.state,
                            mode = tracker.mode,
                            onClick = onClick,
                        )
                    }
                }

                if (tracker.lastDelta != null) {
                    Spacer(modifier = Modifier.height(AppSpacing.sm))

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatDuration(tracker.lastDelta),
                            style = MaterialTheme.typography.headlineSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (tracker.lastTimestamp != null && tracker.lastEndTimestamp != null) {
                            Text(
                                text = formatSpanRange(
                                    start = tracker.lastTimestamp,
                                    end = tracker.lastEndTimestamp,
                                    use24Hour = use24Hour,
                                ),
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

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

                val hasFooter = tracker.totalRecords > 0 || (showReorderButtons && (canMoveUp || canMoveDown))
                if (hasFooter) {
                    Spacer(modifier = Modifier.height(AppSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (tracker.totalRecords > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                AnimatedCounter(
                                    value = tracker.totalRecords,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.card_footer_total_separator),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AnimatedCounter(
                                    value = tracker.todayRecords,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.card_footer_today_suffix),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        if (showReorderButtons && (canMoveUp || canMoveDown)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (canMoveUp) {
                                    IconButton(
                                        onClick = onMoveUp,
                                        modifier = Modifier.defaultMinSize(
                                            minWidth = AppSpacing.minTouchTarget,
                                            minHeight = AppSpacing.minTouchTarget,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = stringResource(R.string.cd_move_up),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (canMoveDown) {
                                    IconButton(
                                        onClick = onMoveDown,
                                        modifier = Modifier.defaultMinSize(
                                            minWidth = AppSpacing.minTouchTarget,
                                            minHeight = AppSpacing.minTouchTarget,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = stringResource(R.string.cd_move_down),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StateIndicatorBadge(
    state: TrackerState,
    mode: TrackerMode = TrackerMode.SPAN,
    use24Hour: Boolean = true,
) {
    fun keyOf(s: TrackerState): String = when (s) {
        is TrackerState.Idle -> "idle"
        is TrackerState.Running -> "running"
        is TrackerState.Completed -> "completed"
        is TrackerState.Stamped -> "stamped"
    }

    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (slideInVertically { it } + fadeIn())
                    .togetherWith(slideOutVertically { -it } + fadeOut())
                    .using(SizeTransform(clip = false))
            }
        },
        contentKey = { keyOf(it) },
        label = "state_badge",
    ) { target ->
        val color = when (target) {
            is TrackerState.Idle -> MaterialTheme.colorScheme.surfaceVariant
            is TrackerState.Running -> MaterialTheme.colorScheme.primaryContainer
            is TrackerState.Completed -> MaterialTheme.colorScheme.tertiaryContainer
            is TrackerState.Stamped -> MaterialTheme.colorScheme.secondaryContainer
        }

        val text = when (target) {
            is TrackerState.Idle -> if (mode == TrackerMode.INSTANT) {
                stringResource(R.string.state_instant_ready)
            } else {
                stringResource(R.string.state_idle)
            }
            is TrackerState.Running -> stringResource(
                R.string.state_running_since,
                formatStartTime(target.since, use24Hour = use24Hour),
            )
            is TrackerState.Completed -> stringResource(R.string.state_completed)
            is TrackerState.Stamped -> stringResource(
                R.string.state_stamped_at,
                formatStartTime(target.at, use24Hour = use24Hour),
            )
        }

        val icon = when (target) {
            is TrackerState.Idle -> if (mode == TrackerMode.INSTANT) Icons.Rounded.Bolt else Icons.Rounded.Pause
            is TrackerState.Running -> Icons.Rounded.PlayArrow
            is TrackerState.Completed -> Icons.Rounded.CheckCircle
            is TrackerState.Stamped -> Icons.Rounded.Bolt
        }

        val contentColor = when (target) {
            is TrackerState.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
            is TrackerState.Running -> MaterialTheme.colorScheme.onPrimaryContainer
            is TrackerState.Completed -> MaterialTheme.colorScheme.onTertiaryContainer
            is TrackerState.Stamped -> MaterialTheme.colorScheme.onSecondaryContainer
        }

        Surface(
            color = color,
            shape = MaterialTheme.shapes.small,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun ToggleActionButton(
    state: TrackerState,
    mode: TrackerMode,
    onClick: () -> Unit,
) {
    val isRunning = state is TrackerState.Running
    val isInstant = mode == TrackerMode.INSTANT
    val icon = when {
        isInstant -> Icons.Rounded.Bolt
        isRunning -> Icons.Rounded.Stop
        else -> Icons.Rounded.PlayArrow
    }
    val description = when {
        isInstant -> stringResource(R.string.cd_stamp_tracker)
        isRunning -> stringResource(R.string.cd_stop_tracker)
        else -> stringResource(R.string.cd_start_tracker)
    }

    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = when {
                isRunning -> MaterialTheme.colorScheme.errorContainer
                isInstant -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
            },
            contentColor = when {
                isRunning -> MaterialTheme.colorScheme.onErrorContainer
                isInstant -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onPrimaryContainer
            },
        ),
        modifier = Modifier
            .padding(start = AppSpacing.xs)
            .defaultMinSize(
                minWidth = AppSpacing.minTouchTarget,
                minHeight = AppSpacing.minTouchTarget,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
        )
    }
}

fun formatDuration(duration: Duration): String {
    val days = duration.inWholeDays
    val totalHours = duration.inWholeHours
    val totalMinutes = duration.inWholeMinutes
    val totalSeconds = duration.inWholeSeconds
    val hoursOfDay = totalHours % 24
    val minutesOfHour = totalMinutes % 60
    val secondsOfMinute = totalSeconds % 60

    return when {
        days > 0 -> "${days}d ${hoursOfDay}h"
        totalHours > 0 -> String.format(Locale.US, "%d:%02d:%02dh", totalHours, minutesOfHour, secondsOfMinute)
        totalMinutes > 0 -> String.format(Locale.US, "%d:%02dm", totalMinutes, secondsOfMinute)
        else -> "${secondsOfMinute}s"
    }
}
