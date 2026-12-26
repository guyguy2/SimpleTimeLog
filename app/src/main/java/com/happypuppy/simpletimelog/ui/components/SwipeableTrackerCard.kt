package com.happypuppy.simpletimelog.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalHapticsEnabled
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.MotionTokens

/**
 * Wraps a tracker card with horizontal swipe shortcuts:
 * - Swipe Right (StartToEnd): open tracker record history (snaps back cleanly)
 * - Swipe Left (EndToStart): archive tracker (with Undo snackbar)
 *
 * Disabled during multi-select mode and mirrored via TalkBack custom accessibility actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTrackerCard(
    enabled: Boolean,
    onOpenHistory: () -> Unit,
    onArchive: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (customActions: List<CustomAccessibilityAction>) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    val currentOnOpenHistory by rememberUpdatedState(onOpenHistory)
    val currentOnArchive by rememberUpdatedState(onArchive)
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(enabled) {
        if (!enabled) {
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (currentEnabled) {
                    if (currentHapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    currentOnOpenHistory()
                }
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                if (currentEnabled) {
                    if (currentHapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    currentOnArchive()
                }
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    val historyLabel = stringResource(R.string.mgmt_view_history)
    val archiveLabel = stringResource(R.string.mgmt_archive_tracker)
    val a11yActions = remember(enabled, historyLabel, archiveLabel) {
        if (enabled) {
            listOf(
                CustomAccessibilityAction(historyLabel) {
                    currentOnOpenHistory()
                    true
                },
                CustomAccessibilityAction(archiveLabel) {
                    currentOnArchive()
                    true
                },
            )
        } else {
            emptyList()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = enabled,
        enableDismissFromEndToStart = enabled,
        gesturesEnabled = enabled,
        backgroundContent = {
            SwipeActionBackground(
                dismissDirection = dismissState.dismissDirection,
                targetValue = dismissState.targetValue,
            )
        },
        modifier = modifier,
        content = { content(a11yActions) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeActionBackground(
    dismissDirection: SwipeToDismissBoxValue,
    targetValue: SwipeToDismissBoxValue,
) {
    val reducedMotion = LocalReducedMotion.current
    val isTriggered = targetValue != SwipeToDismissBoxValue.Settled

    val targetBg = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondaryContainer
        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.tertiaryContainer
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }
    val iconTint = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.onSecondaryContainer
        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onTertiaryContainer
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }
    val backgroundColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = MotionTokens.gentleSpring(),
        label = "swipe_bg_color",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isTriggered && !reducedMotion) 1.15f else 0.92f,
        animationSpec = MotionTokens.snappySpring(),
        label = "swipe_icon_scale",
    )

    val alignment = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> Alignment.Center
    }
    val icon = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Icons.Rounded.History
        SwipeToDismissBoxValue.EndToStart -> Icons.Rounded.Archive
        SwipeToDismissBoxValue.Settled -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.large)
            .drawBehind {
                drawRect(if (reducedMotion) targetBg else backgroundColor)
            }
            .padding(horizontal = AppSpacing.xl),
        contentAlignment = alignment,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.graphicsLayer {
                    scaleX = if (reducedMotion) 1f else iconScale
                    scaleY = if (reducedMotion) 1f else iconScale
                },
            )
        }
    }
}
