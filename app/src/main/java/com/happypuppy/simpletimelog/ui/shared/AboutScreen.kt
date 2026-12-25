package com.happypuppy.simpletimelog.ui.shared

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import kotlinx.coroutines.launch

object AppVersionInfo {
    fun getFullVersionInfo(context: Context): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val versionName = packageInfo.versionName ?: "1.0.0"
            val versionCode = packageInfo.longVersionCode
            "$versionName ($versionCode)"
        } catch (_: Exception) {
            "1.0.0 (1)"
        }
    }
}

object ExternalLinkLauncher {
    fun openUrl(
        context: Context,
        url: String,
        onError: () -> Unit,
    ) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            onError()
        }
    }

    fun openPlayStore(
        context: Context,
        packageName: String = context.packageName,
        onError: () -> Unit,
    ) {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            "market://details?id=$packageName".toUri(),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            openUrl(
                context = context,
                url = "https://play.google.com/store/apps/details?id=$packageName",
                onError = onError,
            )
        }
    }
}

@Immutable
data class AboutScreenStrings(
    val topBarTitle: String,
    val backContentDescription: String,
    val appName: String,
    val versionBadgeText: String,
    val tagline: String,
    val trustBadgeText: String,
    val privacyPolicyTitle: String,
    val rateAppTitle: String,
    val licensesTitle: String,
    val publisherName: String,
    val copyrightText: String,
    val linkErrorMessage: String,
)

@Composable
fun AboutScreen(
    strings: AboutScreenStrings,
    privacyPolicyUrl: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    appIcon: @Composable () -> Unit,
    studioLogo: (@Composable () -> Unit)? = null,
    showRateApp: Boolean = true,
    onLicensesClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun showLinkError() {
        scope.launch {
            snackbarHostState.showSnackbar(strings.linkErrorMessage)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = strings.topBarTitle,
                onNavigateBack = onNavigateBack,
                backContentDescription = strings.backContentDescription,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))

                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    appIcon()
                }

                Spacer(modifier = Modifier.height(AppSpacing.lg))

                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(AppSpacing.sm))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = strings.versionBadgeText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.md))

                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = AppSpacing.lg),
                )

                Spacer(modifier = Modifier.height(AppSpacing.md))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.trustBadgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AppSpacing.xl))

                SettingsSection {
                    SettingsActionRow(
                        title = strings.privacyPolicyTitle,
                        icon = Icons.Outlined.Policy,
                        isExternalLink = true,
                        onClick = {
                            ExternalLinkLauncher.openUrl(context, privacyPolicyUrl, ::showLinkError)
                        },
                    )
                    if (showRateApp) {
                        SettingsDivider()
                        SettingsActionRow(
                            title = strings.rateAppTitle,
                            icon = Icons.Outlined.StarOutline,
                            onClick = {
                                ExternalLinkLauncher.openPlayStore(context, onError = ::showLinkError)
                            },
                        )
                    }
                    if (onLicensesClick != null) {
                        SettingsDivider()
                        SettingsActionRow(
                            title = strings.licensesTitle,
                            icon = Icons.Outlined.Code,
                            onClick = onLicensesClick,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AppSpacing.xl))

                if (studioLogo != null) {
                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        studioLogo()
                    }
                    Spacer(modifier = Modifier.height(AppSpacing.sm))
                }

                Text(
                    text = strings.publisherName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(AppSpacing.xs))
                Text(
                    text = strings.copyrightText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(AppSpacing.xxl))
            }
        }
    }
}
