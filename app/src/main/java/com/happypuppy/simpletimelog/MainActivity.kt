package com.happypuppy.simpletimelog

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import com.happypuppy.simpletimelog.audio.SoundEffectsPlayer
import com.happypuppy.simpletimelog.audio.SoundPlayer
import com.happypuppy.simpletimelog.domain.model.ThemeMode
import com.happypuppy.simpletimelog.domain.model.TrackerState
import com.happypuppy.simpletimelog.ui.screens.cards.QuickLogAssignSheet
import com.happypuppy.simpletimelog.ui.screens.cards.TrackersScreen
import com.happypuppy.simpletimelog.ui.screens.dashboard.InsightsScreen
import com.happypuppy.simpletimelog.ui.screens.settings.AppAboutScreen
import com.happypuppy.simpletimelog.ui.screens.settings.ArchivedTrackersScreen
import com.happypuppy.simpletimelog.ui.screens.settings.SettingsScreen
import com.happypuppy.simpletimelog.ui.screens.timeline.TimelineScreen
import com.happypuppy.simpletimelog.ui.shared.AppConfirmationDialog
import com.happypuppy.simpletimelog.ui.shared.AppSpacing
import com.happypuppy.simpletimelog.ui.shared.LocalReducedMotion
import com.happypuppy.simpletimelog.ui.shared.MotionTokens
import com.happypuppy.simpletimelog.ui.theme.SimpleTimeLogTheme
import com.happypuppy.simpletimelog.ui.theme.tabular
import com.happypuppy.simpletimelog.ui.util.resolveUse24Hour
import com.happypuppy.simpletimelog.ui.viewmodel.TrackerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var soundEffectsPlayer: SoundEffectsPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SimpleTimeLogApp(soundPlayer = soundEffectsPlayer)
        }
    }
}

private const val ROUTE_TRACKERS = "trackers"
private const val ROUTE_TIMELINE = "timeline"
private const val ROUTE_INSIGHTS = "insights"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ARCHIVED = "archived"
private const val ROUTE_ABOUT = "about"

private data class NavTabSpec(
    val route: String,
    val icon: ImageVector,
    val labelRes: Int,
)

private val NAV_TABS = listOf(
    NavTabSpec(ROUTE_TRACKERS, Icons.Rounded.ViewAgenda, R.string.nav_tab_trackers),
    NavTabSpec(ROUTE_TIMELINE, Icons.Rounded.Timeline, R.string.nav_tab_timeline),
    NavTabSpec(ROUTE_INSIGHTS, Icons.Rounded.BarChart, R.string.nav_tab_insights),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleTimeLogApp(
    soundPlayer: SoundPlayer? = null,
) {
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = currentBackStackEntry?.destination?.route
    val isTopLevelTab = currentDestination == null || NAV_TABS.any { it.route == currentDestination }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: TrackerViewModel = hiltViewModel()
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val hasLoadedTrackers by viewModel.hasLoadedTrackers.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val assigningQuickLogTrackerId by viewModel.assigningQuickLogTrackerId.collectAsStateWithLifecycle()
    val selectionMode = selectedIds.isNotEmpty() && currentDestination == ROUTE_TRACKERS

    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }

    val useRail = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    val darkTheme = when (prefs.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val resources = LocalResources.current
    var systemIs24Hour by remember(context) { mutableStateOf(DateFormat.is24HourFormat(context)) }
    val use24Hour = remember(prefs.timeFormat, systemIs24Hour) {
        resolveUse24Hour(prefs.timeFormat, systemIs24Hour)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemIs24Hour = DateFormat.is24HourFormat(context)
                viewModel.refreshDayBoundary()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(currentDestination) {
        if (currentDestination != ROUTE_TRACKERS && currentDestination != ROUTE_TIMELINE) {
            searchVisible = false
        }
        if (currentDestination != ROUTE_TRACKERS && selectedIds.isNotEmpty()) {
            viewModel.clearSelection()
        }
    }

    BackHandler(enabled = selectionMode) {
        viewModel.clearSelection()
    }

    DisposableEffect(context, darkTheme) {
        val activity = context as? ComponentActivity
        if (activity != null) {
            val statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
            val navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
            activity.enableEdgeToEdge(
                statusBarStyle = statusBarStyle,
                navigationBarStyle = navigationBarStyle,
            )
        }
        onDispose {}
    }

    val currentSoundEnabled by rememberUpdatedState(prefs.soundEffectsEnabled)
    LaunchedEffect(viewModel, soundPlayer) {
        if (soundPlayer != null) {
            viewModel.soundCues.collect { cue ->
                soundPlayer.play(cue, currentSoundEnabled)
            }
        }
    }

    LaunchedEffect(currentDestination) {
        val current = snackbarHostState.currentSnackbarData
        if (current != null && current.visuals.actionLabel == null) {
            current.dismiss()
        }
    }

    LaunchedEffect(viewModel, resources) {
        viewModel.snackbarFeedback.collectLatest { feedback ->
            val actionLabel = feedback.resolvedActionLabel?.asString(resources)
            val onAction = feedback.resolvedOnAction
            val result = snackbarHostState.showSnackbar(
                message = feedback.message.asString(resources),
                actionLabel = actionLabel,
                duration = if (onAction != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    LaunchedEffect(hasLoadedTrackers, trackers, assigningQuickLogTrackerId) {
        if (hasLoadedTrackers && assigningQuickLogTrackerId != null &&
            trackers.none { it.id == assigningQuickLogTrackerId }
        ) {
            viewModel.dismissQuickLogAssign()
        }
    }

    LaunchedEffect(selectedIds) {
        if (selectedIds.isEmpty() && showDeleteConfirmation) {
            showDeleteConfirmation = false
        }
    }

    val runningCount = remember(trackers) { trackers.count { it.state is TrackerState.Running } }
    val todayCount = remember(trackers) { trackers.sumOf { it.todayRecords } }
    val supportsSearch = currentDestination == ROUTE_TRACKERS || currentDestination == ROUTE_TIMELINE

    SimpleTimeLogTheme(
        darkTheme = darkTheme,
        dynamicColor = prefs.dynamicColor,
        hapticsEnabled = prefs.hapticsEnabled,
    ) {
        val reducedMotion = LocalReducedMotion.current
        val tabEnter = if (reducedMotion) EnterTransition.None else fadeIn(tween(MotionTokens.TAB_FADE_MS))
        val tabExit = if (reducedMotion) ExitTransition.None else fadeOut(tween(MotionTokens.TAB_FADE_MS))
        val subScreenEnter = if (reducedMotion) {
            EnterTransition.None
        } else {
            slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(180))
        }
        val subScreenExit = if (reducedMotion) {
            ExitTransition.None
        } else {
            slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(160))
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = {
                val snackbarBottomPadding = when {
                    currentDestination == ROUTE_TRACKERS -> 140.dp
                    isTopLevelTab -> 88.dp
                    else -> 16.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = snackbarBottomPadding),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    SnackbarHost(snackbarHostState)
                }
            },
            topBar = {
                if (isTopLevelTab) {
                    if (selectionMode) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.selection_count, selectedIds.size),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { viewModel.clearSelection() },
                                    modifier = Modifier.defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_exit_selection),
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.archiveSelected() },
                                    modifier = Modifier.defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = stringResource(R.string.cd_archive_selected),
                                    )
                                }
                                IconButton(
                                    onClick = { showDeleteConfirmation = true },
                                    modifier = Modifier.defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_selected),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    } else {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (trackers.isNotEmpty()) {
                                        Text(
                                            text = stringResource(R.string.app_bar_subtitle, runningCount, todayCount),
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            },
                            actions = {
                                if (supportsSearch) {
                                    IconButton(
                                        onClick = { searchVisible = !searchVisible },
                                        modifier = Modifier.defaultMinSize(
                                            minWidth = AppSpacing.minTouchTarget,
                                            minHeight = AppSpacing.minTouchTarget,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = stringResource(
                                                if (searchVisible) R.string.cd_close_search else R.string.cd_search,
                                            ),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { navController.navigate(ROUTE_SETTINGS) },
                                    modifier = Modifier.defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.cd_open_settings),
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                }
            },
            bottomBar = {
                if (isTopLevelTab && !useRail) {
                    NavigationBar {
                        NAV_TABS.forEach { tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = currentDestination == tab.route,
                                onClick = { navigateTab(navController, tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                if (isTopLevelTab && useRail) {
                    NavigationRail {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            NAV_TABS.forEach { tab ->
                                val label = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = currentDestination == tab.route,
                                    onClick = { navigateTab(navController, tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_TRACKERS,
                    enterTransition = { tabEnter },
                    exitTransition = { tabExit },
                    popEnterTransition = { tabEnter },
                    popExitTransition = { tabExit },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(ROUTE_TRACKERS) {
                        TrackersScreen(
                            use24Hour = use24Hour,
                            searchVisible = searchVisible,
                            onDismissSearch = { searchVisible = false },
                            viewModel = viewModel,
                        )
                    }
                    composable(ROUTE_TIMELINE) {
                        TimelineScreen(
                            use24Hour = use24Hour,
                            searchVisible = searchVisible,
                            onDismissSearch = { searchVisible = false },
                            viewModel = viewModel,
                        )
                    }
                    composable(ROUTE_INSIGHTS) {
                        InsightsScreen(viewModel = viewModel)
                    }
                    composable(
                        route = ROUTE_SETTINGS,
                        enterTransition = { subScreenEnter },
                        exitTransition = { tabExit },
                        popEnterTransition = { tabEnter },
                        popExitTransition = { subScreenExit },
                    ) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onPreviewSound = { soundPlayer?.playPreview() },
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToArchived = { navController.navigate(ROUTE_ARCHIVED) },
                            onNavigateToAbout = { navController.navigate(ROUTE_ABOUT) },
                        )
                    }
                    composable(
                        route = ROUTE_ARCHIVED,
                        enterTransition = { subScreenEnter },
                        exitTransition = { tabExit },
                        popEnterTransition = { tabEnter },
                        popExitTransition = { subScreenExit },
                    ) {
                        ArchivedTrackersScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = ROUTE_ABOUT,
                        enterTransition = { subScreenEnter },
                        exitTransition = { tabExit },
                        popEnterTransition = { tabEnter },
                        popExitTransition = { subScreenExit },
                    ) {
                        AppAboutScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }

        if (showDeleteConfirmation && selectedIds.isNotEmpty()) {
            AppConfirmationDialog(
                title = pluralStringResource(
                    R.plurals.dialog_delete_selected_title,
                    selectedIds.size,
                    selectedIds.size,
                ),
                message = pluralStringResource(
                    R.plurals.dialog_delete_selected_message,
                    selectedIds.size,
                ),
                confirmLabel = stringResource(R.string.action_delete),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    viewModel.deleteSelected()
                    showDeleteConfirmation = false
                },
                onDismiss = { showDeleteConfirmation = false },
            )
        }

        assigningQuickLogTrackerId?.let { trackerId ->
            val quickLog = trackers.find { it.id == trackerId }
            if (quickLog != null) {
                val existingTargets = remember(trackers, trackerId) {
                    trackers.filter { it.id != trackerId && !it.isQuickLog }
                }
                QuickLogAssignSheet(
                    tracker = quickLog,
                    existingTargets = existingTargets,
                    use24Hour = use24Hour,
                    onDismiss = { viewModel.dismissQuickLogAssign() },
                    onSaveAsNew = { name, emoji, colorHex ->
                        viewModel.promoteQuickLog(trackerId, name, emoji, colorHex)
                    },
                    onMoveToExisting = { targetId ->
                        viewModel.assignQuickLogToTracker(trackerId, targetId)
                    },
                )
            }
        }
    }
}

private fun navigateTab(
    navController: NavHostController,
    route: String,
) {
    navController.navigate(route) {
        popUpTo(ROUTE_TRACKERS) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
