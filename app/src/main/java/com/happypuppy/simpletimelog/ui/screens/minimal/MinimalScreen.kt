package com.happypuppy.simpletimelog.ui.screens.minimal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.components.formatDuration
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalHapticsEnabled
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.darkModeCardBorder
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.formatSpanRange
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusTrackersContent(
    trackers: List<Tracker>,
    use24Hour: Boolean,
    onToggle: (Long) -> Unit,
    onOpenOptions: (Long) -> Unit,
    onRequestAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onAssignQuickLog: (Long) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val reducedMotion = LocalReducedMotion.current
    val pagerState = rememberPagerState(pageCount = { trackers.size })

    HorizontalPager(
        state = pagerState,
        key = { page -> trackers[page].id },
        modifier = modifier.fillMaxSize(),
    ) { page ->
        val tracker = trackers[page]
        val isRunning = tracker.state is TrackerState.Running

        val targetColor = when (tracker.state) {
            is TrackerState.Running -> MaterialTheme.colorScheme.primaryContainer
            is TrackerState.Completed -> MaterialTheme.colorScheme.tertiaryContainer
            is TrackerState.Stamped -> MaterialTheme.colorScheme.secondaryContainer
            TrackerState.Idle -> MaterialTheme.colorScheme.surfaceVariant
        }
        val stateContentColor = when (tracker.state) {
            is TrackerState.Running -> MaterialTheme.colorScheme.onPrimaryContainer
            is TrackerState.Completed -> MaterialTheme.colorScheme.onTertiaryContainer
            is TrackerState.Stamped -> MaterialTheme.colorScheme.onSecondaryContainer
            TrackerState.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        val animatedColor by animateColorAsState(
            targetValue = targetColor,
            animationSpec = spring(dampingRatio = 0.7f),
            label = "bg_color",
        )
        val effectiveColor = if (reducedMotion) targetColor else animatedColor

        val stateKey = when (val s = tracker.state) {
            is TrackerState.Idle -> "idle"
            is TrackerState.Running -> "running_${s.since.toEpochMilli()}"
            is TrackerState.Completed -> "completed_${s.lastDelta.inWholeMilliseconds}"
            is TrackerState.Stamped -> "stamped_${s.at.toEpochMilli()}"
        }
        var emojiScaleTarget by remember { mutableFloatStateOf(1f) }
        LaunchedEffect(stateKey, reducedMotion) {
            if (!reducedMotion) {
                emojiScaleTarget = 1.18f
                delay(140)
                emojiScaleTarget = 1f
            }
        }
        val emojiScale by animateFloatAsState(
            targetValue = emojiScaleTarget,
            animationSpec = spring(dampingRatio = 0.45f),
            label = "emoji_scale",
        )

        var showHistory by rememberSaveable(tracker.id) { mutableStateOf(false) }

        val stateText = when (val s = tracker.state) {
            is TrackerState.Running -> stringResource(
                R.string.state_running_since,
                formatStartTime(s.since, use24Hour = use24Hour),
            )
            is TrackerState.Stamped -> stringResource(
                R.string.state_stamped_at,
                formatStartTime(s.at, use24Hour = use24Hour),
            )
            is TrackerState.Completed -> stringResource(R.string.state_completed)
            TrackerState.Idle -> if (tracker.mode == TrackerMode.INSTANT) {
                stringResource(R.string.state_instant_ready)
            } else {
                stringResource(R.string.state_tap_to_start)
            }
        }
        val toggleActionLabel = stringResource(
            when {
                tracker.mode == TrackerMode.INSTANT -> R.string.cd_stamp_tracker
                isRunning -> R.string.cd_stop_tracker
                else -> R.string.cd_start_tracker
            },
        )
        val addTrackerLabel = stringResource(R.string.cd_add_tracker)
        val pageSummary = "${tracker.name}, $stateText"

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(effectiveColor.copy(alpha = 0.1f))
                .semantics { contentDescription = pageSummary }
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 2000.dp),
                    onClickLabel = toggleActionLabel,
                    onLongClickLabel = addTrackerLabel,
                    onClick = {
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(
                                if (isRunning) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress,
                            )
                        }
                        onToggle(tracker.id)
                    },
                    onLongClick = {
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onRequestAdd()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = { onOpenOptions(tracker.id) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AppSpacing.md)
                    .defaultMinSize(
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

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = AppSpacing.xl,
                        end = AppSpacing.xl,
                        top = 64.dp,
                        bottom = 72.dp,
                    ),
            ) {
                Text(
                    text = tracker.emoji ?: "\u23F1",
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.graphicsLayer {
                        scaleX = if (reducedMotion) 1f else emojiScale
                        scaleY = if (reducedMotion) 1f else emojiScale
                    },
                )
                Spacer(modifier = Modifier.height(AppSpacing.lg))
                Text(
                    text = tracker.name,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(AppSpacing.xl))

                Surface(
                    color = effectiveColor,
                    contentColor = stateContentColor,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = stateText,
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = stateContentColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = AppSpacing.xl, vertical = AppSpacing.md),
                    )
                }

                if (tracker.isQuickLog) {
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    FilledTonalButton(
                        onClick = { onAssignQuickLog(tracker.id) },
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

                if (tracker.totalRecords > 0) {
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    if (tracker.lastDelta != null) {
                        Text(
                            text = formatDuration(tracker.lastDelta),
                            style = MaterialTheme.typography.headlineMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (tracker.lastTimestamp != null && tracker.lastEndTimestamp != null) {
                            Spacer(modifier = Modifier.height(2.dp))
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
                    } else {
                        Text(
                            text = stringResource(
                                R.string.focus_today_total,
                                tracker.todayRecords,
                                tracker.totalRecords,
                            ),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!isRunning) {
                    Spacer(modifier = Modifier.height(AppSpacing.sm))
                    Text(
                        text = stringResource(
                            if (trackers.size > 1) R.string.focus_hint_multi else R.string.focus_hint_single,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (trackers.size > 1) {
                    Spacer(modifier = Modifier.height(AppSpacing.lg))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.focus_page_pill,
                                page + 1,
                                trackers.size,
                                tracker.name,
                            ),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(AppSpacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        repeat(trackers.size) { index ->
                            val isSelected = page == index
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 12.dp else 8.dp)
                                    .background(
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = MaterialTheme.shapes.small,
                                    ),
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { showHistory = !showHistory },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AppSpacing.lg)
                    .defaultMinSize(
                        minWidth = AppSpacing.minTouchTarget,
                        minHeight = AppSpacing.minTouchTarget,
                    ),
            ) {
                Icon(
                    imageVector = if (showHistory) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(
                        if (showHistory) R.string.cd_hide_details else R.string.cd_show_details,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = showHistory,
                enter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = 0.7f),
                    )
                },
                exit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(dampingRatio = 0.7f),
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = AppSpacing.xl, end = AppSpacing.xl, bottom = AppSpacing.lg),
            ) {
                Card(
                    onClick = { showHistory = false },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    border = darkModeCardBorder(),
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.focus_recent_heading),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (tracker.lastDelta != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.focus_last_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDuration(tracker.lastDelta),
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                        }
                        if (tracker.averageDelta != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.focus_average_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDuration(tracker.averageDelta),
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                        }
                        if (tracker.totalRecords > 0) {
                            Text(
                                text = stringResource(
                                    R.string.focus_today_total,
                                    tracker.todayRecords,
                                    tracker.totalRecords,
                                ),
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
