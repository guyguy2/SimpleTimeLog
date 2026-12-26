package com.happypuppy.simpletimelog.ui.screens.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.TrackerMode
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.util.contrastTintFor
import com.happypuppy.simpletimelog.ui.util.parseColorHex

internal val TRACKER_COLOR_OPTIONS: List<Pair<String?, Int>> = listOf(
    null to R.string.color_default,
    "#F44336" to R.string.color_red,
    "#E91E63" to R.string.color_pink,
    "#9C27B0" to R.string.color_purple,
    "#3F51B5" to R.string.color_indigo,
    "#2196F3" to R.string.color_blue,
    "#00BCD4" to R.string.color_cyan,
    "#009688" to R.string.color_teal,
    "#4CAF50" to R.string.color_green,
    "#FF9800" to R.string.color_orange,
    "#FF5722" to R.string.color_deep_orange,
)

private val EMOJI_OPTIONS: List<String> = listOf(
    "\uD83C\uDFC3", "\uD83D\uDEB6", "\uD83D\uDE97", "\u2615",
    "\uD83D\uDCA7", "\uD83C\uDF7D", "\uD83D\uDC8A", "\uD83D\uDCDA",
    "\uD83D\uDCBC", "\uD83D\uDECF", "\uD83D\uDEBF", "\uD83E\uDDD8",
)

@Composable
fun AddTrackerDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
) {
    TrackerFormDialog(
        title = stringResource(R.string.dialog_create_tracker_title),
        confirmLabel = stringResource(R.string.action_create),
        initialName = "",
        initialEmoji = null,
        initialColorHex = null,
        initialMode = TrackerMode.SPAN,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
fun EditTrackerDialog(
    initialName: String,
    initialEmoji: String?,
    initialColorHex: String?,
    initialMode: TrackerMode,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
) {
    TrackerFormDialog(
        title = stringResource(R.string.dialog_edit_tracker_title),
        confirmLabel = stringResource(R.string.action_save),
        initialName = initialName,
        initialEmoji = initialEmoji,
        initialColorHex = initialColorHex,
        initialMode = initialMode,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
private fun TrackerFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialEmoji: String?,
    initialColorHex: String?,
    initialMode: TrackerMode,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String?, colorHex: String?, mode: TrackerMode) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var emoji by rememberSaveable { mutableStateOf(initialEmoji ?: "") }
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var selectedColorIndex by rememberSaveable {
        mutableIntStateOf(
            initialColorHex?.let { hex ->
                TRACKER_COLOR_OPTIONS.indexOfFirst { (chipHex, _) ->
                    chipHex != null && chipHex.equals(hex, ignoreCase = true)
                }.takeIf { it >= 0 } ?: 0
            } ?: 0,
        )
    }
    val nameFocusRequester = remember { FocusRequester() }
    val emojiFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    fun submitIfValid() {
        if (name.isBlank()) return
        val colorHex = TRACKER_COLOR_OPTIONS.getOrNull(selectedColorIndex)?.first
        onConfirm(name.trim(), emoji.ifBlank { null }, colorHex, mode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { emojiFocusRequester.requestFocus() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester),
                )

                Text(
                    text = stringResource(R.string.field_mode_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(modifier = Modifier.selectableGroup()) {
                    val modeItems = listOf(
                        Triple(
                            TrackerMode.SPAN,
                            stringResource(R.string.mode_span_label),
                            stringResource(R.string.mode_span_subtitle),
                        ),
                        Triple(
                            TrackerMode.INSTANT,
                            stringResource(R.string.mode_instant_label),
                            stringResource(R.string.mode_instant_subtitle),
                        ),
                    )
                    modeItems.forEach { (itemMode, label, subtitle) ->
                        val isSelected = mode == itemMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSpacing.minTouchTarget)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { mode = itemMode },
                                )
                                .padding(vertical = AppSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.field_emoji_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EmojiChipStrip(
                    selected = emoji.takeIf { it.isNotBlank() },
                    onSelect = { picked ->
                        emoji = if (emoji == picked) "" else (picked ?: "")
                    },
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text(stringResource(R.string.field_custom_emoji)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitIfValid() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(emojiFocusRequester),
                )

                Text(
                    text = stringResource(R.string.field_color_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ColorChipGrid(
                    selectedIndex = selectedColorIndex,
                    onSelect = { index -> selectedColorIndex = index },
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
                onClick = { submitIfValid() },
                enabled = name.isNotBlank(),
            ) {
                Text(confirmLabel)
            }
        },
    )
}

@Composable
internal fun EmojiChipStrip(
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        EMOJI_OPTIONS.forEach { glyph ->
            val isSelected = selected == glyph
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) null else glyph) },
                label = { Text(glyph, style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}

@Composable
private fun ColorChipGrid(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        listOf(0 to 4, 4 to 8, 8 to 11).forEach { (start, end) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                for (index in start until end) {
                    val (hex, labelRes) = TRACKER_COLOR_OPTIONS[index]
                    ColorChip(
                        colorHex = hex,
                        colorName = stringResource(labelRes),
                        isSelected = selectedIndex == index,
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
    }
}

internal fun colorChipCheckTint(swatchColor: Color): Color = contrastTintFor(swatchColor)

@Composable
fun ColorChip(
    colorHex: String?,
    colorName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val isDefault = colorHex == null
    val color = parseColorHex(colorHex) ?: MaterialTheme.colorScheme.primary
    val checkTint = if (isDefault) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        colorChipCheckTint(color)
    }
    val description = if (isSelected) {
        stringResource(R.string.cd_color_selected, colorName)
    } else {
        colorName
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = color,
        border = if (isSelected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
        modifier = Modifier
            .size(AppSpacing.minTouchTarget)
            .clip(MaterialTheme.shapes.small)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
