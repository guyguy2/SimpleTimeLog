package com.happypuppy.simpletimelog.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.MotionTokens
import com.happypuppy.simpletimelog.ui.shared.darkModeCardBorder
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.formatSpanRange
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import java.time.LocalDate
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
    isHighlighted: Boolean = false,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    extraCustomActions: List<CustomAccessibilityAction> = emptyList(),
    today: LocalDate = LocalDate.now(),
    onAssignQuickLog: (() -> Unit)? = null,
    showReorderButtons: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
) {
    val reducedMotion = LocalReducedMotion.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    val targetElevation = if (tracker.state is TrackerState.Running) 6.dp else 1.dp
    val elevation by animateDpAsState(
        targetValue = targetElevation,
        animationSpec = MotionTokens.gentleSpring(),
        label = "card_elevation",
    )
    val effectiveElevation = if (reducedMotion) targetElevation else elevation
    val longClickLabel = stringResource(R.string.card_long_click_label)
    val clickLabel = when {
        selectionMode && isSelected -> stringResource(R.string.card_deselect_label, tracker.name)
        selectionMode -> stringResource(R.string.card_select_label, tracker.name)
        tracker.mode == TrackerMode.INSTANT -> stringResource(R.string.cd_stamp_tracker, tracker.name)
        tracker.state is TrackerState.Running -> stringResource(R.string.cd_stop_tracker, tracker.name)
        else -> stringResource(R.string.cd_start_tracker, tracker.name)
    }

    // One-shot soft highlight when a Quick Log is created or assigned/moved onto this card.
    val highlightProgress = remember(tracker.id) { Animatable(0f) }
    LaunchedEffect(isHighlighted, reducedMotion) {
        if (isHighlighted && !reducedMotion) {
            highlightProgress.snapTo(1f)
            highlightProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = MotionTokens.ARRIVAL_HIGHLIGHT_MS),
            )
        } else {
            highlightProgress.snapTo(0f)
        }
    }

    val baseContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val highlightContainer = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    // One-shot ring burst trigger on completion or instant stamp (never on initial composition).
    val completionMarker = tracker.lastEndTimestamp ?: tracker.lastTimestamp
    var lastObservedCompletion by remember(tracker.id) { mutableStateOf(completionMarker) }
    var burstEpoch by remember(tracker.id) { mutableIntStateOf(0) }
    LaunchedEffect(completionMarker) {
        if (completionMarker != null && completionMarker != lastObservedCompletion) {
            burstEpoch++
        }
        lastObservedCompletion = completionMarker
    }

    val footerSummaryCd = stringResource(
        R.string.card_footer_summary_cd,
        tracker.totalRecords,
        tracker.todayRecords,
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = darkModeCardBorder(),
        color = baseContainer,
        tonalElevation = effectiveElevation,
        shadowElevation = effectiveElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val p = highlightProgress.value
                    if (p > 0f) {
                        drawRect(highlightContainer.copy(alpha = highlightContainer.alpha * p))
                    }
                }
                .semantics {
                    if (selectionMode) selected = isSelected
                    if (extraCustomActions.isNotEmpty()) customActions = extraCustomActions
                }
                .combinedClickable(
                    onClick = onClick,
                    onClickLabel = clickLabel,
                    onLongClick = onLongClick,
                    onLongClickLabel = longClickLabel,
                )
                .padding(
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
                    if (selectionMode) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(end = AppSpacing.sm)
                                .size(22.dp),
                        )
                    }
                    if (tracker.emoji != null) {
                        Text(
                            text = tracker.emoji,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .padding(end = AppSpacing.md)
                                .clearAndSetSemantics {},
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tracker.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!isLargeFont) {
                            Spacer(modifier = Modifier.height(2.dp))
                            StateIndicatorBadge(
                                state = tracker.state,
                                mode = tracker.mode,
                                use24Hour = use24Hour,
                            )
                        }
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
                            contentDescription = stringResource(R.string.cd_tracker_options, tracker.name),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    ToggleActionButton(
                        state = tracker.state,
                        mode = tracker.mode,
                        burstEpoch = burstEpoch,
                        onClick = onClick,
                    )
                }
            }

            if (isLargeFont) {
                Spacer(modifier = Modifier.height(AppSpacing.xs))
                StateIndicatorBadge(
                    state = tracker.state,
                    mode = tracker.mode,
                    use24Hour = use24Hour,
                )
            }

            if (tracker.lastDelta != null) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))

                val deltaSnapshot = remember(
                    tracker.lastDelta,
                    tracker.lastTimestamp,
                    tracker.lastEndTimestamp,
                    use24Hour,
                    today,
                ) {
                    DeltaDisplaySnapshot(
                        deltaText = formatDuration(tracker.lastDelta),
                        rangeText = if (tracker.lastTimestamp != null && tracker.lastEndTimestamp != null) {
                            formatSpanRange(
                                start = tracker.lastTimestamp,
                                end = tracker.lastEndTimestamp,
                                use24Hour = use24Hour,
                                today = today,
                            )
                        } else {
                            null
                        },
                        key = tracker.lastEndTimestamp?.toEpochMilli() ?: tracker.lastDelta.inWholeMilliseconds,
                    )
                }

                AnimatedContent(
                    targetState = deltaSnapshot,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (slideInVertically(MotionTokens.gentleSpring()) { it / 3 } + fadeIn())
                                .togetherWith(fadeOut(tween(120)))
                                .using(SizeTransform(clip = false))
                        }
                    },
                    contentKey = { it.key },
                    label = "hero_delta_reveal",
                ) { snapshot ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = snapshot.deltaText,
                            style = MaterialTheme.typography.headlineSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (snapshot.rangeText != null) {
                            Text(
                                text = snapshot.rangeText,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {
                                    contentDescription = footerSummaryCd
                                },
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
                                        contentDescription = stringResource(R.string.cd_move_up, tracker.name),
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
                                        contentDescription = stringResource(R.string.cd_move_down, tracker.name),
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

private data class DeltaDisplaySnapshot(
    val deltaText: String,
    val rangeText: String?,
    val key: Long,
)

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
            is TrackerState.Running -> {
                val formatted = remember(target.since, use24Hour) {
                    formatStartTime(target.since, use24Hour = use24Hour)
                }
                stringResource(R.string.state_running_since, formatted)
            }
            is TrackerState.Completed -> stringResource(R.string.state_completed)
            is TrackerState.Stamped -> {
                val formatted = remember(target.at, use24Hour) {
                    formatStartTime(target.at, use24Hour = use24Hour)
                }
                stringResource(R.string.state_stamped_at, formatted)
            }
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
    burstEpoch: Int,
    onClick: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val isRunning = state is TrackerState.Running
    val isInstant = mode == TrackerMode.INSTANT
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.92f else 1f,
        animationSpec = MotionTokens.snappySpring(),
        label = "toggle_press_scale",
    )

    val targetContainerColor = when {
        isRunning -> MaterialTheme.colorScheme.errorContainer
        isInstant -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val targetContentColor = when {
        isRunning -> MaterialTheme.colorScheme.onErrorContainer
        isInstant -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val animatedContainerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = MotionTokens.gentleSpring(),
        label = "toggle_container_color",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = MotionTokens.gentleSpring(),
        label = "toggle_content_color",
    )

    val burstProgress = remember { Animatable(1f) }
    LaunchedEffect(burstEpoch, reducedMotion) {
        if (burstEpoch > 0 && !reducedMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = MotionTokens.RING_BURST_MS),
            )
        } else {
            burstProgress.snapTo(1f)
        }
    }

    val burstColor = if (isInstant) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    val iconKey = when {
        isInstant -> 0
        isRunning -> 1
        else -> 2
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(start = AppSpacing.xs)
            .clearAndSetSemantics {},
    ) {
        if (!reducedMotion && burstEpoch > 0) {
            Canvas(modifier = Modifier.size(AppSpacing.minTouchTarget)) {
                val p = burstProgress.value
                if (p >= 1f) return@Canvas
                val radius = size.minDimension * (0.42f + 0.36f * p)
                drawCircle(
                    color = burstColor.copy(alpha = 0.38f * (1f - p)),
                    radius = radius,
                    style = Stroke(width = (3.dp * (1f - p * 0.5f)).toPx()),
                )
            }
        }

        FilledIconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (reducedMotion) targetContainerColor else animatedContainerColor,
                contentColor = if (reducedMotion) targetContentColor else animatedContentColor,
            ),
            modifier = Modifier
                .defaultMinSize(
                    minWidth = AppSpacing.minTouchTarget,
                    minHeight = AppSpacing.minTouchTarget,
                )
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
        ) {
            AnimatedContent(
                targetState = iconKey,
                transitionSpec = {
                    if (reducedMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (scaleIn(MotionTokens.snappySpring(), initialScale = 0.7f) + fadeIn(tween(120)))
                            .togetherWith(scaleOut(tween(90), targetScale = 0.7f) + fadeOut(tween(90)))
                    }
                },
                label = "toggle_icon_morph",
            ) { key ->
                val icon = when (key) {
                    0 -> Icons.Rounded.Bolt
                    1 -> Icons.Rounded.Stop
                    else -> Icons.Rounded.PlayArrow
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                )
            }
        }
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
