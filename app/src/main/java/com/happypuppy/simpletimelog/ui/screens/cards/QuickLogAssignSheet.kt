package com.happypuppy.simpletimelog.ui.screens.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.formatStartTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogAssignSheet(
    tracker: Tracker,
    existingTargets: List<Tracker>,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSaveAsNew: (name: String, emoji: String?, colorHex: String?) -> Unit,
    onMoveToExisting: (targetTrackerId: Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable(tracker.id) { mutableStateOf("") }
    var emoji by rememberSaveable(tracker.id) { mutableStateOf("") }

    val sourceIsRunning = tracker.state is TrackerState.Running
    val subtitle = when (val state = tracker.state) {
        is TrackerState.Running -> stringResource(
            R.string.quick_log_sheet_subtitle_running,
            tracker.name,
            formatStartTime(state.since, use24Hour = use24Hour),
        )
        else -> stringResource(
            R.string.quick_log_sheet_subtitle_records,
            tracker.name,
            pluralStringResource(
                R.plurals.record_count_label,
                tracker.totalRecords,
                tracker.totalRecords,
            ),
        )
    }

    fun submitNewTracker() {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        onSaveAsNew(trimmed, emoji.ifBlank { null }, null)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = AppSpacing.xxl),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.quick_log_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(AppSpacing.xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = AppSpacing.sm))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                Text(
                    text = stringResource(R.string.quick_log_new_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() },
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_name)) },
                    placeholder = { Text(stringResource(R.string.quick_log_name_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitNewTracker() }),
                    modifier = Modifier.fillMaxWidth(),
                )

                EmojiChipStrip(
                    selected = emoji.takeIf { it.isNotBlank() },
                    onSelect = { picked ->
                        emoji = if (emoji == picked) "" else (picked ?: "")
                    },
                )

                Button(
                    onClick = { submitNewTracker() },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppSpacing.minTouchTarget),
                ) {
                    Text(stringResource(R.string.action_save_as_new_tracker))
                }
            }

            if (existingTargets.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = AppSpacing.lg))

                Text(
                    text = stringResource(R.string.quick_log_existing_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(
                            start = AppSpacing.xl,
                            end = AppSpacing.xl,
                            bottom = AppSpacing.xs,
                        )
                        .semantics { heading() },
                )

                existingTargets.forEach { target ->
                    val targetIsRunning = target.state is TrackerState.Running
                    val targetIsInstant = target.mode == TrackerMode.INSTANT
                    val blockedReason = when {
                        sourceIsRunning && targetIsRunning ->
                            stringResource(R.string.quick_log_target_running)
                        sourceIsRunning && targetIsInstant ->
                            stringResource(R.string.quick_log_target_instant_running)
                        else -> null
                    }
                    val enabled = blockedReason == null

                    ListItem(
                        headlineContent = { Text(target.name) },
                        supportingContent = {
                            Text(
                                text = blockedReason ?: pluralStringResource(
                                    R.plurals.record_count_label,
                                    target.totalRecords,
                                    target.totalRecords,
                                ),
                            )
                        },
                        leadingContent = {
                            if (target.emoji != null) {
                                Text(
                                    text = target.emoji,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.clearAndSetSemantics {},
                                )
                            } else {
                                Icon(
                                    imageVector = if (targetIsInstant) {
                                        Icons.Rounded.Bolt
                                    } else {
                                        Icons.Rounded.HourglassEmpty
                                    },
                                    contentDescription = null,
                                )
                            }
                        },
                        trailingContent = if (enabled) {
                            {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineColor = if (enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .then(
                                if (enabled) {
                                    Modifier.clickable(role = Role.Button) {
                                        onMoveToExisting(target.id)
                                    }
                                } else {
                                    Modifier
                                        .alpha(0.6f)
                                        .semantics { disabled() }
                                },
                            ),
                    )
                }
            }
        }
    }
}
