package com.happypuppy.simpletimelog.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.happypuppy.simpletimelog.R
import com.happypuppy.simpletimelog.ui.shared.AboutScreen
import com.happypuppy.simpletimelog.ui.shared.AboutScreenStrings
import com.happypuppy.simpletimelog.ui.shared.AppVersionInfo

@Composable
fun AppAboutScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val versionInfo = remember(context) { AppVersionInfo.getFullVersionInfo(context) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

    val strings = AboutScreenStrings(
        topBarTitle = stringResource(R.string.about_title),
        backContentDescription = stringResource(R.string.nav_back),
        appName = stringResource(R.string.app_name),
        versionBadgeText = stringResource(R.string.about_version_badge, versionInfo),
        tagline = stringResource(R.string.about_tagline),
        trustBadgeText = stringResource(R.string.about_trust_badge),
        privacyPolicyTitle = stringResource(R.string.about_privacy_policy_title),
        rateAppTitle = stringResource(R.string.settings_rate_app_title),
        licensesTitle = stringResource(R.string.about_licenses_title),
        publisherName = stringResource(R.string.about_publisher_name),
        copyrightText = stringResource(R.string.about_copyright),
        linkErrorMessage = stringResource(R.string.about_link_open_error),
    )

    AboutScreen(
        strings = strings,
        privacyPolicyUrl = stringResource(R.string.about_privacy_policy_url),
        onNavigateBack = onNavigateBack,
        appIcon = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Image(
                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.45f
                            scaleY = 1.45f
                        },
                )
            }
        },
        studioLogo = {
            Image(
                painter = painterResource(R.drawable.happy_puppy_logo_badge),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        },
        showRateApp = true,
        onLicensesClick = { showLicensesDialog = true },
    )

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.about_licenses_title)) },
            text = {
                Text(
                    text = stringResource(R.string.about_licenses_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
}
