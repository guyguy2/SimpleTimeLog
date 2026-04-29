package com.deltatime.ui.screens.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deltatime.domain.model.TimestampRecord
import com.deltatime.domain.model.Tracker
import com.deltatime.ui.components.formatDuration
import com.deltatime.ui.viewmodel.TrackerViewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordHistorySheet(
    tracker: Tracker,
    viewModel: TrackerViewModel,
    onDismiss: () -> Unit
) {
    val records by viewModel.getRecordsForTracker(tracker.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var recordToDelete by remember { mutableStateOf<TimestampRecord?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tracker.emoji != null) {
                    Text(
                        text = tracker.emoji,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Column {
                    Text(
                        text = "${tracker.name} - History",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${records.size} records",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No records yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(records, key = { it.id }) { record ->
                        RecordRow(
                            record = record,
                            onDelete = { recordToDelete = record }
                        )
                    }
                }
            }
        }
    }

    recordToDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Delete record?") },
            text = {
                val startFormatted = record.startTimestamp
                    .atZone(ZoneId.systemDefault())
                    .format(dateTimeFormatter)
                Text("Delete the record from $startFormatted? This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRecord(record.id)
                        recordToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RecordRow(
    record: TimestampRecord,
    onDelete: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val startFormatted = remember(record.startTimestamp) {
        record.startTimestamp.atZone(zone).format(dateTimeFormatter)
    }
    val endFormatted = remember(record.endTimestamp) {
        record.endTimestamp?.atZone(zone)?.format(dateTimeFormatter)
    }
    val isRunning = record.endTimestamp == null

    ListItem(
        headlineContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(startFormatted)
                if (endFormatted != null) {
                    Text(
                        text = "-",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(endFormatted)
                }
            }
        },
        supportingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.deltaDuration != null) {
                    Text(
                        text = formatDuration(record.deltaDuration),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isRunning) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Running",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (!record.note.isNullOrBlank()) {
                    Text(
                        text = record.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        },
        trailingContent = {
            if (!isRunning) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete record",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    )
}
