package com.happypuppy.simpletimelog.ui.screens.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.TimestampRecord
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.cachedFormatter
import com.happypuppy.simpletimelog.ui.util.formatStartTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private fun formatDateLabel(date: LocalDate): String =
    date.format(cachedFormatter("MMM d, yyyy"))

internal fun buildEditedInstant(
    epochDay: Long,
    hour: Int,
    minute: Int,
    second: Int,
    nano: Int,
    zone: ZoneId,
): Instant = LocalDate.ofEpochDay(epochDay)
    .atTime(LocalTime.of(hour, minute, second, nano))
    .atZone(zone)
    .toInstant()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditorDialog(
    title: String,
    initialRecord: TimestampRecord?,
    defaultMode: TrackerMode,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (startMs: Long, endMs: Long?, note: String?) -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val initialStart = remember(initialRecord) {
        (initialRecord?.startTimestamp ?: Instant.now().minusSeconds(1800)).atZone(zone)
    }
    val initialEnd = remember(initialRecord) {
        (initialRecord?.endTimestamp ?: Instant.now()).atZone(zone)
    }

    var startEpochDay by rememberSaveable { mutableLongStateOf(initialStart.toLocalDate().toEpochDay()) }
    var startHour by rememberSaveable { mutableIntStateOf(initialStart.hour) }
    var startMinute by rememberSaveable { mutableIntStateOf(initialStart.minute) }
    var startSecond by rememberSaveable { mutableIntStateOf(if (initialRecord != null) initialStart.second else 0) }
    var startNano by rememberSaveable { mutableIntStateOf(if (initialRecord != null) initialStart.nano else 0) }

    var includeEndTime by rememberSaveable {
        mutableStateOf(
            when {
                initialRecord != null -> !initialRecord.isInstant && !initialRecord.isRunning
                else -> defaultMode == TrackerMode.SPAN
            },
        )
    }
    var endEpochDay by rememberSaveable { mutableLongStateOf(initialEnd.toLocalDate().toEpochDay()) }
    var endHour by rememberSaveable { mutableIntStateOf(initialEnd.hour) }
    var endMinute by rememberSaveable { mutableIntStateOf(initialEnd.minute) }
    var endSecond by rememberSaveable { mutableIntStateOf(if (initialRecord?.endTimestamp != null) initialEnd.second else 0) }
    var endNano by rememberSaveable { mutableIntStateOf(if (initialRecord?.endTimestamp != null) initialEnd.nano else 0) }
    var note by rememberSaveable { mutableStateOf(initialRecord?.note.orEmpty()) }

    var activePicker by rememberSaveable { mutableStateOf<String?>(null) }

    val startInstant = buildEditedInstant(startEpochDay, startHour, startMinute, startSecond, startNano, zone)
    val endInstant = buildEditedInstant(endEpochDay, endHour, endMinute, endSecond, endNano, zone)

    val isInvalidRange = includeEndTime && endInstant.isBefore(startInstant)
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    val startDateText = remember(startEpochDay) { formatDateLabel(LocalDate.ofEpochDay(startEpochDay)) }
    val startTimeText = remember(startInstant, zone, use24Hour) { formatStartTime(startInstant, zone, use24Hour) }
    val endDateText = remember(endEpochDay) { formatDateLabel(LocalDate.ofEpochDay(endEpochDay)) }
    val endTimeText = remember(endInstant, zone, use24Hour) { formatStartTime(endInstant, zone, use24Hour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                Text(
                    text = stringResource(R.string.field_start_time),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (isLargeFont) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    ) {
                        OutlinedButton(
                            onClick = { activePicker = PICKER_START_DATE },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSpacing.minTouchTarget),
                        ) {
                            Text(
                                text = startDateText,
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                            )
                        }
                        OutlinedButton(
                            onClick = { activePicker = PICKER_START_TIME },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSpacing.minTouchTarget),
                        ) {
                            Text(
                                text = startTimeText,
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                        OutlinedButton(
                            onClick = { activePicker = PICKER_START_DATE },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = AppSpacing.minTouchTarget),
                        ) {
                            Text(
                                text = startDateText,
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                            )
                        }
                        OutlinedButton(
                            onClick = { activePicker = PICKER_START_TIME },
                            modifier = Modifier
                                .weight(0.8f)
                                .heightIn(min = AppSpacing.minTouchTarget),
                        ) {
                            Text(
                                text = startTimeText,
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                            )
                        }
                    }
                }

                if (initialRecord == null || !initialRecord.isRunning) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .toggleable(
                                value = includeEndTime,
                                role = Role.Switch,
                                onValueChange = { includeEndTime = it },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.field_include_end_time),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = includeEndTime,
                            onCheckedChange = null,
                            thumbContent = if (includeEndTime) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }

                if (includeEndTime) {
                    Text(
                        text = stringResource(R.string.field_end_time),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (isLargeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        ) {
                            OutlinedButton(
                                onClick = { activePicker = PICKER_END_DATE },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = AppSpacing.minTouchTarget),
                            ) {
                                Text(
                                    text = endDateText,
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                            OutlinedButton(
                                onClick = { activePicker = PICKER_END_TIME },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = AppSpacing.minTouchTarget),
                            ) {
                                Text(
                                    text = endTimeText,
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        ) {
                            OutlinedButton(
                                onClick = { activePicker = PICKER_END_DATE },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget),
                            ) {
                                Text(
                                    text = endDateText,
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                            OutlinedButton(
                                onClick = { activePicker = PICKER_END_TIME },
                                modifier = Modifier
                                    .weight(0.8f)
                                    .heightIn(min = AppSpacing.minTouchTarget),
                            ) {
                                Text(
                                    text = endTimeText,
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                )
                            }
                        }
                    }
                }

                if (isInvalidRange) {
                    Text(
                        text = stringResource(R.string.error_end_before_start),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.field_note_optional)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isInvalidRange,
                onClick = {
                    val startMs = startInstant.toEpochMilli()
                    val endMs = when {
                        initialRecord?.isRunning == true -> null
                        includeEndTime -> endInstant.toEpochMilli()
                        else -> startMs
                    }
                    onConfirm(startMs, endMs, note.ifBlank { null })
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    )

    when (activePicker) {
        PICKER_START_DATE, PICKER_END_DATE -> {
            val isStart = activePicker == PICKER_START_DATE
            val currentDay = if (isStart) startEpochDay else endEpochDay
            val initialUtcMillis = LocalDate.ofEpochDay(currentDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

            DatePickerDialog(
                onDismissRequest = { activePicker = null },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val picked = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                                    .toEpochDay()
                                if (isStart) startEpochDay = picked else endEpochDay = picked
                            }
                            activePicker = null
                        },
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activePicker = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            ) {
                DatePicker(state = datePickerState)
            }
        }

        PICKER_START_TIME, PICKER_END_TIME -> {
            val isStart = activePicker == PICKER_START_TIME
            val timePickerState = rememberTimePickerState(
                initialHour = if (isStart) startHour else endHour,
                initialMinute = if (isStart) startMinute else endMinute,
                is24Hour = use24Hour,
            )

            AlertDialog(
                onDismissRequest = { activePicker = null },
                title = {
                    Text(
                        stringResource(
                            if (isStart) R.string.field_start_time else R.string.field_end_time,
                        ),
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        Spacer(modifier = Modifier.height(AppSpacing.xs))
                        TimePicker(state = timePickerState)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activePicker = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (isStart) {
                                startHour = timePickerState.hour
                                startMinute = timePickerState.minute
                                startSecond = 0
                                startNano = 0
                            } else {
                                endHour = timePickerState.hour
                                endMinute = timePickerState.minute
                                endSecond = 0
                                endNano = 0
                            }
                            activePicker = null
                        },
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
            )
        }
    }
}

private const val PICKER_START_DATE = "start_date"
private const val PICKER_START_TIME = "start_time"
private const val PICKER_END_DATE = "end_date"
private const val PICKER_END_TIME = "end_time"
