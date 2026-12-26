package com.happypuppy.simpletimelog.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TimeFormatPreference
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.AppVersionInfo
import com.happypuppy.simpletimelog.ui.shared.ExternalLinkLauncher
import com.happypuppy.simpletimelog.ui.shared.SettingsActionRow
import com.happypuppy.simpletimelog.ui.shared.SettingsChoiceOption
import com.happypuppy.simpletimelog.ui.shared.SettingsChoiceRow
import com.happypuppy.simpletimelog.ui.shared.SettingsDivider
import com.happypuppy.simpletimelog.ui.shared.SettingsScaffold
import com.happypuppy.simpletimelog.ui.shared.SettingsSection
import com.happypuppy.simpletimelog.ui.shared.SettingsSwitchRow
import com.happypuppy.simpletimelog.ui.shared.ThemePickerSection
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: TrackerViewModel,
    onPreviewSound: () -> Unit = {},
    onNavigateBack: () -> Unit,
    onNavigateToArchived: () -> Unit,
    onNavigateToAbout: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val archivedTrackers by viewModel.archivedTrackers.collectAsStateWithLifecycle()
    val appVersion = remember(context) { AppVersionInfo.getFullVersionInfo(context) }

    val linkErrorMsg = stringResource(R.string.about_link_open_error)

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportJsonToUri(uri)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(uri)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonFromUri(uri)
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        onNavigateBack = onNavigateBack,
        backContentDescription = stringResource(R.string.nav_back),
        snackbarHostState = snackbarHostState,
    ) {
        // 1. Appearance
        ThemePickerSection(
            sectionTitle = stringResource(R.string.settings_section_appearance),
            themeTitle = stringResource(R.string.settings_theme_title),
            selectedTheme = prefs.themeMode,
            themeOptions = listOf(
                SettingsChoiceOption(ThemeMode.SYSTEM, stringResource(R.string.settings_theme_system)),
                SettingsChoiceOption(ThemeMode.LIGHT, stringResource(R.string.settings_theme_light)),
                SettingsChoiceOption(ThemeMode.DARK, stringResource(R.string.settings_theme_dark)),
            ),
            onThemeSelected = viewModel::setThemeMode,
            showDynamicColor = true,
            dynamicColorTitle = stringResource(R.string.settings_dynamic_color_title),
            dynamicColorSubtitle = stringResource(R.string.settings_dynamic_color_subtitle),
            dynamicColorEnabled = prefs.dynamicColor,
            onDynamicColorChange = viewModel::setDynamicColor,
        )

        // 2. Preferences
        SettingsSection(title = stringResource(R.string.settings_section_preferences)) {
            SettingsChoiceRow(
                title = stringResource(R.string.settings_time_format_title),
                options = listOf(
                    SettingsChoiceOption(TimeFormatPreference.SYSTEM, stringResource(R.string.settings_time_format_system)),
                    SettingsChoiceOption(TimeFormatPreference.H12, stringResource(R.string.settings_time_format_12h)),
                    SettingsChoiceOption(TimeFormatPreference.H24, stringResource(R.string.settings_time_format_24h)),
                ),
                selected = prefs.timeFormat,
                onSelect = viewModel::setTimeFormat,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                icon = Icons.Outlined.Vibration,
                checked = prefs.hapticsEnabled,
                onCheckedChange = viewModel::setHapticsEnabled,
            )
            SettingsDivider()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_sound_title),
                subtitle = stringResource(R.string.settings_sound_subtitle),
                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                checked = prefs.soundEffectsEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setSoundEffectsEnabled(enabled)
                    if (enabled) {
                        onPreviewSound()
                    }
                },
            )
        }

        // 3. Data & Backup
        SettingsSection(title = stringResource(R.string.settings_section_data)) {
            SettingsActionRow(
                title = stringResource(R.string.settings_archived_title),
                subtitle = if (archivedTrackers.isEmpty()) {
                    stringResource(R.string.settings_archived_empty_subtitle)
                } else {
                    pluralStringResource(
                        R.plurals.settings_archived_subtitle,
                        archivedTrackers.size,
                        archivedTrackers.size,
                    )
                },
                icon = Icons.Outlined.Archive,
                onClick = onNavigateToArchived,
            )
            SettingsDivider()
            SettingsActionRow(
                title = stringResource(R.string.settings_export_json_title),
                subtitle = stringResource(R.string.settings_export_json_subtitle),
                icon = Icons.Outlined.Code,
                onClick = { exportJsonLauncher.launch("simple_time_log_backup.json") },
            )
            SettingsDivider()
            SettingsActionRow(
                title = stringResource(R.string.settings_import_json_title),
                subtitle = stringResource(R.string.settings_import_json_subtitle),
                icon = Icons.Outlined.FileOpen,
                onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
            )
            SettingsDivider()
            SettingsActionRow(
                title = stringResource(R.string.settings_export_csv_title),
                subtitle = stringResource(R.string.settings_export_csv_subtitle),
                icon = Icons.Outlined.TableChart,
                onClick = { exportCsvLauncher.launch("simple_time_log.csv") },
            )
        }

        // 4. Support & About
        SettingsSection(title = stringResource(R.string.settings_section_support)) {
            SettingsActionRow(
                title = stringResource(R.string.settings_rate_app_title),
                subtitle = stringResource(R.string.settings_rate_app_subtitle),
                icon = Icons.Outlined.StarOutline,
                onClick = {
                    ExternalLinkLauncher.openPlayStore(context) {
                        scope.launch { snackbarHostState.showSnackbar(linkErrorMsg) }
                    }
                },
            )
            SettingsDivider()
            SettingsActionRow(
                title = stringResource(R.string.settings_about_title, stringResource(R.string.app_name)),
                subtitle = stringResource(R.string.settings_version_summary, appVersion),
                icon = Icons.Outlined.Info,
                onClick = onNavigateToAbout,
            )
        }

        // Happy Puppy Apps colophon footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            Image(
                painter = painterResource(R.drawable.happy_puppy_logo_badge),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(68.dp),
            )
            Text(
                text = stringResource(R.string.about_publisher_name),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
