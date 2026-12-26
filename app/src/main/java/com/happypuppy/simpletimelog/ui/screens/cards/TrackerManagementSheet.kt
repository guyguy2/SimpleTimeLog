package com.happypuppy.simpletimelog.ui.screens.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.Tracker
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.ui.screens.records.RecordEditorDialog
import com.happypuppy.simpletimelog.ui.screens.records.RecordHistorySheet
import com.happypuppy.simpletimelog.ui.shared.AppConfirmationDialog
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerManagementSheet(
    tracker: Tracker,
    viewModel: TrackerViewModel = hiltViewModel(),
    use24Hour: Boolean = true,
    onDismiss: () -> Unit,
    onAssignQuickLog: (() -> Unit)? = null,
    onEdit: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
    onAddNote: (note: String) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var showManualRecordDialog by rememberSaveable { mutableStateOf(false) }
    var requestHistory by remember { mutableStateOf(false) }
    var showRecordHistory by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    LaunchedEffect(requestHistory) {
        if (requestHistory) {
            sheetState.hide()
            showRecordHistory = true
            requestHistory = false
        }
    }

    if (!showRecordHistory) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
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
                            text = tracker.name,
                            style = MaterialTheme.typography.titleLarge,
                        )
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

                HorizontalDivider()

                if (tracker.isQuickLog && onAssignQuickLog != null) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.mgmt_name_or_assign)) },
                        leadingContent = {
                            Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null)
                        },
                        modifier = Modifier.clickable(role = Role.Button) { onAssignQuickLog() },
                    )
                }

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_edit_tracker)) },
                    leadingContent = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { showEditDialog = true },
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_log_manual)) },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.EventNote, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { showManualRecordDialog = true },
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_view_history)) },
                    supportingContent = {
                        Text(
                            pluralStringResource(
                                R.plurals.record_count_label,
                                tracker.totalRecords,
                                tracker.totalRecords,
                            ),
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { requestHistory = true },
                )

                if (tracker.totalRecords > 0) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.mgmt_add_note)) },
                        leadingContent = {
                            Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null)
                        },
                        modifier = Modifier.clickable(role = Role.Button) { showNoteDialog = true },
                    )
                }

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_archive_tracker)) },
                    leadingContent = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                    modifier = Modifier.clickable(role = Role.Button) { onArchive() },
                )

                ListItem(
                    headlineContent = { Text(stringResource(R.string.mgmt_delete_tracker)) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        headlineColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier.clickable(role = Role.Button) {
                        showDeleteConfirmation = true
                    },
                )
            }
        }
    }

    if (showRecordHistory) {
        RecordHistorySheet(
            tracker = tracker,
            viewModel = viewModel,
            use24Hour = use24Hour,
            onDismiss = {
                showRecordHistory = false
                onDismiss()
            },
        )
    }

    if (showManualRecordDialog) {
        RecordEditorDialog(
            title = stringResource(R.string.dialog_manual_record_title),
            initialRecord = null,
            defaultMode = tracker.mode,
            use24Hour = use24Hour,
            onDismiss = { showManualRecordDialog = false },
            onConfirm = { startMs, endMs, note ->
                viewModel.addManualRecord(tracker.id, startMs, endMs, note)
                showManualRecordDialog = false
                onDismiss()
            },
        )
    }

    if (showNoteDialog) {
        AddNoteDialog(
            onDismiss = { showNoteDialog = false },
            onConfirm = { note ->
                onAddNote(note)
                showNoteDialog = false
            },
        )
    }

    if (showEditDialog) {
        EditTrackerDialog(
            initialName = tracker.name,
            initialEmoji = tracker.emoji,
            initialColorHex = tracker.colorHex,
            initialMode = tracker.mode,
            onDismiss = { showEditDialog = false },
            onConfirm = { name, emoji, colorHex, mode ->
                onEdit(name, emoji, colorHex, mode)
                showEditDialog = false
            },
        )
    }

    if (showDeleteConfirmation) {
        AppConfirmationDialog(
            title = stringResource(R.string.dialog_delete_tracker_title),
            message = stringResource(
                R.string.dialog_delete_tracker_message,
                tracker.name,
                tracker.totalRecords,
            ),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                onDelete()
                showDeleteConfirmation = false
            },
            onDismiss = { showDeleteConfirmation = false },
        )
    }
}

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var note by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.dialog_add_note_title)) },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.field_note)) },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val trimmed = note.trim()
                        if (trimmed.isNotEmpty()) onConfirm(trimmed)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(note.trim()) },
                enabled = note.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    )
}
