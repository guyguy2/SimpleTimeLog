package com.deltatime

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.window.core.layout.WindowSizeClass
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.deltatime.domain.model.ThemeMode
import com.deltatime.ui.screens.cards.CardsScreen
import com.deltatime.ui.screens.dashboard.DashboardScreen
import com.deltatime.ui.screens.gestural.GesturalScreen
import com.deltatime.ui.screens.minimal.MinimalScreen
import com.deltatime.ui.screens.timeline.TimelineScreen
import com.deltatime.ui.theme.DeltaTimeTheme
import com.deltatime.ui.viewmodel.TrackerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeltaTimeApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeltaTimeApp() {
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = currentBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val viewModel: TrackerViewModel = hiltViewModel()

    // Adaptive layout: bottom NavigationBar on phones, side NavigationRail on
    // wider canvases (foldables unfolded, tablets, large displays). The 600dp
    // breakpoint is the WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.
    val useRail = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    // Theme preference
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }

    // App-bar subtitle: "N running · M today" derived from the shared trackers StateFlow.
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val runningCount = trackers.count { it.state is com.deltatime.domain.model.TrackerState.Running }
    val todayCount = trackers.sumOf { it.todayRecords }
    val appBarSubtitle = "$runningCount running · $todayCount today"

    // CD-8: contextual TopAppBar swap when multi-select is active on Cards.
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val selectionMode = selectedIds.isNotEmpty()

    // Hardware/gesture back exits selection mode before popping nav.
    BackHandler(enabled = selectionMode) {
        viewModel.clearSelection()
    }

    // Sync system bar icon foregrounds with the resolved theme.
    // enableEdgeToEdge() in onCreate() picks defaults that don't react to in-app theme changes.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    // Keyed on viewModel so the collector survives recompositions triggered by
    // theme changes; LaunchedEffect(Unit) restarts every full recomposition.
    LaunchedEffect(viewModel) {
        viewModel.userMessage.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    DeltaTimeTheme(darkTheme = darkTheme) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = {
            // Lift snackbar above the FAB so it doesn't overlap the tap target.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 88.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                SnackbarHost(snackbarHostState)
            }
        },
        topBar = {
            if (selectionMode) {
                // Contextual app bar — close clears selection, archive/delete
                // operate on the selected set, then auto-clear.
                TopAppBar(
                    title = {
                        Text("${selectedIds.size} selected")
                    },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Exit selection"
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.archiveSelected() }) {
                            Icon(
                                imageVector = Icons.Rounded.Archive,
                                contentDescription = "Archive selected"
                            )
                        }
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete selected",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text("DeltaTime")
                            Text(
                                text = appBarSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showThemeDialog = true }) {
                            Icon(
                                imageVector = when (themeMode) {
                                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                                    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                },
                                contentDescription = "Theme"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!useRail) {
                NavigationBar {
                    NAV_TABS.forEach { (route, icon, label) ->
                        NavigationBarItem(
                            selected = currentDestination == route,
                            onClick = { navigateTab(navController, route) },
                            icon = { Icon(icon, contentDescription = "$label tab") },
                            label = { Text(label) },
                            // Stronger selected state — default surfaceVariant pill is hard
                            // to perceive in dark mode. Use secondaryContainer for the pill
                            // and primary for the icon so the active tab is unmistakable.
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (useRail) {
                NavigationRail {
                    // Five rail items overflow ~411 dp landscape height on a
                    // phone. Wrap in a vertical scroll so Gestural stays
                    // reachable; on tablets/foldables the scroll is a no-op.
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        NAV_TABS.forEach { (route, icon, label) ->
                            NavigationRailItem(
                                selected = currentDestination == route,
                                onClick = { navigateTab(navController, route) },
                                icon = { Icon(icon, contentDescription = "$label tab") },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = "cards",
                modifier = Modifier.fillMaxSize()
            ) {
                composable("cards") {
                    CardsScreen(
                        viewModel = viewModel,
                        onNavigateToDetail = { trackerId ->
                            // Future: navigate to detail screen
                        }
                    )
                }
                composable("timeline") {
                    TimelineScreen(viewModel = viewModel)
                }
                composable("minimal") {
                    MinimalScreen(viewModel = viewModel)
                }
                composable("dashboard") {
                    DashboardScreen(viewModel = viewModel)
                }
                composable("gestural") {
                    GesturalScreen(viewModel = viewModel)
                }
            }
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = themeMode,
            onSelect = { mode ->
                viewModel.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete ${selectedIds.size} tracker(s)?") },
            text = {
                Text("This will permanently delete the selected tracker(s) and all their records. This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSelected()
                        showDeleteConfirmation = false
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    } // DeltaTimeTheme
}

private val NAV_TABS = listOf(
    Triple("cards", Icons.Rounded.ViewAgenda, "Cards"),
    Triple("timeline", Icons.Rounded.Timeline, "Timeline"),
    Triple("minimal", Icons.Rounded.Adjust, "Minimal"),
    Triple("dashboard", Icons.Rounded.BarChart, "Dashboard"),
    Triple("gestural", Icons.Rounded.TouchApp, "Gestural"),
)

private fun navigateTab(
    navController: androidx.navigation.NavHostController,
    route: String,
) {
    navController.navigate(route) {
        popUpTo("cards") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Theme") },
        text = {
            // selectableGroup + selectable(role = RadioButton) avoids the dual
            // semantic target (row click + radio click) TalkBack would announce.
            Column(modifier = Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    val label = when (mode) {
                        ThemeMode.SYSTEM -> "System default"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    }
                    val icon = when (mode) {
                        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                    }
                    ListItem(
                        headlineContent = { Text(label) },
                        leadingContent = { Icon(icon, null) },
                        trailingContent = {
                            RadioButton(
                                selected = mode == currentMode,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = mode == currentMode,
                            role = Role.RadioButton,
                            onClick = { onSelect(mode) }
                        )
                    )
                }
            }
        },
        // Selection auto-dismisses via onSelect; tap-outside / back also dismiss.
        // Dedicated Close button was redundant.
        confirmButton = {}
    )
}
