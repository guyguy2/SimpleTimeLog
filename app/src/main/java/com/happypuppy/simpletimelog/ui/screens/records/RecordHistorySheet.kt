package com.happypuppy.simpletimelog.ui.screens.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.ui.components.formatDuration
import com.happypuppy.simpletimelog.ui.shared.AppConfirmationDialog
import com.happypuppy.simpletimelog.ui.shared.AppEmptyState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.formatDateTime
import com.happypuppy.simpletimelog.ui.util.formatSpanRange
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordHistorySheet(
    tracker: Tracker,
    viewModel: TrackerViewModel,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
) {
    val records by viewModel.getRecordsForTracker(tracker.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val today by viewModel.currentDate.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // W1-O3: store record IDs in rememberSaveable so dialogs survive rotation cleanly.
    var recordIdToDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    var recordIdToEdit by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddManualDialog by rememberSaveable { mutableStateOf(false) }

    val recordToDelete = records.find { it.id == recordIdToDelete }
    val recordToEdit = records.find { it.id == recordIdToEdit }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AppSpacing.xxl),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.history_title_format, tracker.name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.record_count_label, records.size, records.size),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { showAddManualDialog = true },
                    modifier = Modifier.defaultMinSize(
                        minWidth = AppSpacing.minTouchTarget,
                        minHeight = AppSpacing.minTouchTarget,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_manual_record),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider()

            if (records.isEmpty()) {
                AppEmptyState(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.history_empty_title),
                    subtitle = stringResource(R.string.history_empty_subtitle),
                    primaryActionLabel = stringResource(R.string.mgmt_log_manual),
                    onPrimaryAction = { showAddManualDialog = true },
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = AppSpacing.lg),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    contentPadding = PaddingValues(vertical = AppSpacing.sm),
                ) {
                    items(records, key = { it.id }) { record ->
                        RecordRow(
                            record = record,
                            today = today,
                            use24Hour = use24Hour,
                            onEdit = { recordIdToEdit = record.id },
                            onDelete = { recordIdToDelete = record.id },
                        )
                    }
                }
            }
        }
    }

    if (recordToDelete != null) {
        val formattedStart = formatDateTime(recordToDelete.startTimestamp, use24Hour = use24Hour)
        AppConfirmationDialog(
            title = stringResource(R.string.dialog_delete_record_title),
            message = stringResource(R.string.dialog_delete_record_message, formattedStart),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                viewModel.deleteRecord(recordToDelete.id)
                recordIdToDelete = null
            },
            onDismiss = { recordIdToDelete = null },
        )
    }

    if (recordToEdit != null) {
        RecordEditorDialog(
            title = stringResource(R.string.dialog_edit_record_title),
            initialRecord = recordToEdit,
            defaultMode = tracker.mode,
            use24Hour = use24Hour,
            onDismiss = { recordIdToEdit = null },
            onConfirm = { startMs, endMs, note ->
                viewModel.updateRecord(recordToEdit.id, startMs, endMs, note)
                recordIdToEdit = null
            },
        )
    }

    if (showAddManualDialog) {
        RecordEditorDialog(
            title = stringResource(R.string.dialog_manual_record_title),
            initialRecord = null,
            defaultMode = tracker.mode,
            use24Hour = use24Hour,
            onDismiss = { showAddManualDialog = false },
            onConfirm = { startMs, endMs, note ->
                viewModel.addManualRecord(tracker.id, startMs, endMs, note)
                showAddManualDialog = false
            },
        )
    }
}

@Composable
private fun RecordRow(
    record: TimestampRecord,
    today: LocalDate,
    use24Hour: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val zone = remember(today) { ZoneId.systemDefault() }
    val startFormatted = remember(record.startTimestamp, zone, use24Hour) {
        formatDateTime(record.startTimestamp, zone, use24Hour)
    }
    val spanRangeText = remember(record.startTimestamp, record.endTimestamp, zone, use24Hour, today) {
        record.endTimestamp?.let { end ->
            formatSpanRange(
                start = record.startTimestamp,
                end = end,
                zone = zone,
                use24Hour = use24Hour,
                today = today,
            )
        }
    }

    ListItem(
        modifier = Modifier.clickable(role = Role.Button, onClick = onEdit),
        headlineContent = {
            when {
                record.isRunning -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(R.string.state_running),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                record.isInstant -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = stringResource(R.string.record_badge_stamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = startFormatted,
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                        )
                    }
                }
                record.deltaDuration != null -> {
                    Text(
                        text = formatDuration(record.deltaDuration),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                else -> {
                    Text(
                        text = startFormatted,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                    )
                }
            }
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!record.isInstant) {
                    val metaText = if (record.isRunning) {
                        startFormatted
                    } else {
                        spanRangeText ?: startFormatted
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!record.note.isNullOrBlank()) {
                    Text(
                        text = record.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.defaultMinSize(
                        minWidth = AppSpacing.minTouchTarget,
                        minHeight = AppSpacing.minTouchTarget,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit_record),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!record.isRunning) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.defaultMinSize(
                            minWidth = AppSpacing.minTouchTarget,
                            minHeight = AppSpacing.minTouchTarget,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.cd_delete_record),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}
