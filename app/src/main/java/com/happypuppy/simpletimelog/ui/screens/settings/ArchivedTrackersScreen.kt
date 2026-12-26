package com.happypuppy.simpletimelog.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.ui.shared.AppConfirmationDialog
import com.happypuppy.simpletimelog.ui.shared.AppEmptyState
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.AppTopBar
import com.happypuppy.simpletimelog.ui.shared.darkModeCardBorder
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel

@Composable
fun ArchivedTrackersScreen(
    viewModel: TrackerViewModel,
    onNavigateBack: () -> Unit,
) {
    val archived by viewModel.archivedTrackers.collectAsStateWithLifecycle()
    var deleteTrackerId by rememberSaveable { mutableStateOf<Long?>(null) }
    val trackerToDelete = archived.find { it.id == deleteTrackerId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.archived_title),
                onNavigateBack = onNavigateBack,
                backContentDescription = stringResource(R.string.nav_back),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (archived.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    AppEmptyState(
                        icon = Icons.Rounded.Archive,
                        title = stringResource(R.string.archived_empty_title),
                        subtitle = stringResource(R.string.archived_empty_subtitle),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = AppSpacing.maxContentWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                ) {
                    items(archived, key = { it.id }) { tracker ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            border = darkModeCardBorder(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            ) {
                                if (tracker.emoji != null) {
                                    Text(
                                        text = tracker.emoji,
                                        style = MaterialTheme.typography.headlineSmall,
                                        modifier = Modifier.clearAndSetSemantics {},
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tracker.name,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.record_count_label,
                                            tracker.totalRecords,
                                            tracker.totalRecords,
                                        ),
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.restoreTracker(tracker.id) },
                                    modifier = Modifier.defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Unarchive,
                                        contentDescription = stringResource(R.string.cd_restore_tracker, tracker.name),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { deleteTrackerId = tracker.id },
                                    modifier = Modifier.defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_tracker, tracker.name),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (trackerToDelete != null) {
        AppConfirmationDialog(
            title = stringResource(R.string.dialog_delete_tracker_title),
            message = stringResource(
                R.string.dialog_delete_tracker_message,
                trackerToDelete.name,
                trackerToDelete.totalRecords,
            ),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                viewModel.deleteTracker(trackerToDelete.id)
                deleteTrackerId = null
            },
            onDismiss = { deleteTrackerId = null },
        )
    }
}
