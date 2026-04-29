# DeltaTime - Timestamp Delta Tracker App

## 📱 App Concept

**DeltaTime** is an Android app that measures time between events through simple tap interactions. Unlike a stopwatch that runs continuously, DeltaTime captures discrete timestamps and calculates the delta (elapsed time) between them. Perfect for tracking how long activities take - runs, commutes, waiting in line, cooking steps, or any recurring event where you want to understand time patterns.

**Core Interaction**: Tap once → record start timestamp. Tap again → record end timestamp and calculate delta. View history and averages.

---

## 🎯 Design Philosophy

### Primary UX Goals

1. **Zero-friction capture** - Recording a timestamp should require exactly one tap
2. **Glanceable state** - Instantly see if an event is "running" or "idle"
3. **Progressive disclosure** - Simple by default, detailed when needed
4. **Delightful feedback** - Use Material 3 Expressive animations and haptics
5. **Trust through transparency** - Show exact timestamps, not just deltas

### Anti-patterns to Avoid

- No complex setup before tracking
- No mandatory categorization upfront
- No distracting running counters (this isn't a stopwatch)
- No required permissions or account creation

---

## 🏗 Technical Architecture

### Tech Stack (Latest as of November 2025)

```
- Kotlin 2.1.x with Coroutines/Flow
- Jetpack Compose BOM 2024.12.x (or latest stable)
- Navigation3 1.0.0 (stable - released Nov 2025)
- Material 3 Expressive components
- Room 2.7.x for persistence
- Hilt for dependency injection
- DataStore for preferences
- Kotlin Serialization for NavKeys
```

### Project Structure

```
com.deltatime/
├── data/
│   ├── entity/
│   │   ├── TrackerEntity.kt          # Event tracker definition
│   │   └── TimestampRecordEntity.kt  # Individual timestamp records
│   ├── dao/
│   │   ├── TrackerDao.kt
│   │   └── TimestampRecordDao.kt
│   ├── database/
│   │   └── DeltaTimeDatabase.kt
│   └── repository/
│       └── TrackerRepository.kt
├── di/
│   ├── DatabaseModule.kt
│   └── RepositoryModule.kt
├── domain/
│   ├── model/
│   │   ├── Tracker.kt                # Domain model for a tracker
│   │   ├── TimestampRecord.kt        # Domain model for records
│   │   └── TrackerState.kt           # Idle, Running, HasHistory
│   └── usecase/
│       ├── RecordTimestampUseCase.kt
│       ├── GetTrackerStatsUseCase.kt
│       └── GetAllTrackersUseCase.kt
├── ui/
│   ├── theme/
│   │   ├── Theme.kt                  # Material 3 Expressive theme
│   │   ├── Color.kt
│   │   ├── Type.kt                   # Expressive typography
│   │   └── Shape.kt                  # M3E shape system
│   ├── navigation/
│   │   ├── NavKeys.kt                # Serializable navigation keys
│   │   ├── AppNavigation.kt          # Nav3 setup with bottom bar
│   │   └── BottomNavDestinations.kt  # Tab definitions
│   ├── components/
│   │   ├── TrackerCard.kt            # Reusable tracker display
│   │   ├── DeltaDisplay.kt           # Time delta visualization
│   │   ├── ExpressiveFAB.kt          # M3E FAB Menu wrapper
│   │   ├── LoadingIndicator.kt       # M3E loading shapes
│   │   └── StatsChart.kt             # Average/trend visualization
│   ├── screens/
│   │   ├── cards/                    # Tab 1: Cards View
│   │   ├── timeline/                 # Tab 2: Timeline View
│   │   ├── minimal/                  # Tab 3: Minimal/Zen View
│   │   ├── dashboard/                # Tab 4: Dashboard View
│   │   └── gestural/                 # Tab 5: Gestural View
│   └── viewmodel/
│       └── TrackerViewModel.kt       # Shared ViewModel for all tabs
└── MainActivity.kt
```

---

## 🗃 Data Model

### Room Entities

```kotlin
@Entity(tableName = "trackers")
data class TrackerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val emoji: String? = null,        // Optional visual identifier
    val colorHex: String? = null,     // Custom accent color
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

@Entity(
    tableName = "timestamp_records",
    foreignKeys = [
        ForeignKey(
            entity = TrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackerId")]
)
data class TimestampRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val trackerId: Long,
    val startTimestamp: Long,
    val endTimestamp: Long? = null,   // null = currently running
    val deltaDurationMs: Long? = null, // Computed on completion
    val note: String? = null           // Optional annotation
)
```

### Domain Models

```kotlin
data class Tracker(
    val id: Long,
    val name: String,
    val emoji: String?,
    val color: Color?,
    val state: TrackerState,
    val currentStartTime: Instant?,   // If running
    val lastDelta: Duration?,
    val averageDelta: Duration?,
    val totalRecords: Int,
    val todayRecords: Int
)

sealed interface TrackerState {
    data object Idle : TrackerState
    data class Running(val since: Instant) : TrackerState
    data class Completed(val lastDelta: Duration) : TrackerState
}
```

---

## 🧭 Navigation3 Setup

### NavKeys (Serializable)

```kotlin
@Serializable
sealed class Screen : NavKey {
    @Serializable data object CardsTab : Screen()
    @Serializable data object TimelineTab : Screen()
    @Serializable data object MinimalTab : Screen()
    @Serializable data object DashboardTab : Screen()
    @Serializable data object GesturalTab : Screen()

    @Serializable data class TrackerDetail(val trackerId: Long) : Screen()
    @Serializable data class CreateTracker(val suggestedName: String? = null) : Screen()
}
```

### Scaffold with Bottom Navigation Bar

```kotlin
@Composable
fun DeltaTimeApp() {
    val backStack = rememberNavBackStack<Screen>(Screen.CardsTab)

    Scaffold(
        bottomBar = {
            NavigationBar {
                // 5 tabs for A/B testing different UX approaches
                NavigationBarItem(
                    selected = backStack.lastOrNull() is Screen.CardsTab,
                    onClick = { backStack.clear(); backStack.add(Screen.CardsTab) },
                    icon = { Icon(Icons.Rounded.ViewAgenda, null) },
                    label = { Text("Cards") }
                )
                // ... repeat for other 4 tabs
            }
        }
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { count -> repeat(count) { backStack.removeLastOrNull() } },
            modifier = Modifier.padding(padding),
            entryProvider = entryProvider {
                entry<Screen.CardsTab> { CardsScreen(viewModel, onNavigate = { backStack.add(it) }) }
                entry<Screen.TimelineTab> { TimelineScreen(viewModel, onNavigate = { backStack.add(it) }) }
                entry<Screen.MinimalTab> { MinimalScreen(viewModel) }
                entry<Screen.DashboardTab> { DashboardScreen(viewModel) }
                entry<Screen.GesturalTab> { GesturalScreen(viewModel) }
                entry<Screen.TrackerDetail> { key -> TrackerDetailScreen(key.trackerId) }
                entry<Screen.CreateTracker> { key -> CreateTrackerScreen(key.suggestedName) }
            },
            entryDecorators = listOf(
                rememberSavedStateNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            )
        )
    }
}
```

---

## 🎨 Five UX Variations (A/B Testing Tabs)

### Tab 1: Cards View (Classic) 📇

**Philosophy**: Familiar, scannable, information-rich

**Layout**:

- Vertical LazyColumn of MaterialCardDefaults.elevatedCard
- Each card shows: emoji + name, current state badge, last delta, quick stats
- Tap card = toggle start/stop
- Long-press = open detail/edit
- M3E FAB Menu at bottom for "Add Tracker" with quick-add presets

**Visual Elements**:

- Card elevation changes based on state (higher when running)
- Subtle pulse animation on running cards
- State indicator: colored pill (gray=idle, green=running, blue=completed)
- Progress toward average shown as thin bar

**M3E Components**:

- `ElevatedCard` with expressive shape morphing
- `FloatingActionButtonMenu` for adding trackers
- `LoadingIndicator` shapes during data load
- Container transforms for card expansion

```kotlin
@Composable
fun CardsScreen(viewModel: TrackerViewModel, onNavigate: (Screen) -> Unit) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn {
            items(trackers, key = { it.id }) { tracker ->
                TrackerCard(
                    tracker = tracker,
                    onClick = { viewModel.toggleTracker(tracker.id) },
                    onLongClick = { onNavigate(Screen.TrackerDetail(tracker.id)) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        // M3E FAB Menu
        AddTrackerFabMenu(
            onQuickAdd = { name -> viewModel.createAndStart(name) },
            onCustom = { onNavigate(Screen.CreateTracker()) },
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}
```

---

### Tab 2: Timeline View (Vertical History) 📊

**Philosophy**: Chronological context, visual pattern recognition

**Layout**:

- Vertical timeline with today/yesterday/date headers
- Each event shows as a node on the timeline
- Connects start→end visually with a line segment
- Currently running events pulse at the top
- Color-coded by tracker

**Visual Elements**:

- Timeline spine on the left (2dp line)
- Circular nodes for start events, square for end events
- Duration shown inline between start/end
- Floating "NOW" indicator with breathing animation
- Grouped by day with sticky headers

**M3E Components**:

- Morphing shapes for timeline nodes
- Spring animations when new events appear
- Expressive typography for duration callouts

```kotlin
@Composable
fun TimelineScreen(viewModel: TrackerViewModel, onNavigate: (Screen) -> Unit) {
    val events by viewModel.timelineEvents.collectAsStateWithLifecycle()

    LazyColumn {
        events.forEach { dayGroup ->
            stickyHeader {
                DateHeader(dayGroup.date)
            }
            items(dayGroup.events) { event ->
                TimelineEventRow(
                    event = event,
                    onTap = { viewModel.toggleTracker(event.trackerId) }
                )
            }
        }
    }

    // FAB to quick-start most recent tracker
    FloatingActionButton(
        onClick = { viewModel.startMostRecent() }
    ) {
        Icon(Icons.Rounded.PlayArrow, "Start last tracker")
    }
}
```

---

### Tab 3: Minimal/Zen View 🧘

**Philosophy**: Maximum focus, zero distraction, one-thumb operation

**Layout**:

- Full-screen tap target per tracker (swipe horizontally to switch)
- Giant central display: current tracker name + state
- Tap anywhere = toggle
- Swipe up = see last 3 deltas
- No visible UI chrome until needed

**Visual Elements**:

- Background color reflects state (subtle tint)
- Massive typography for tracker name
- Delicate haptic feedback on every tap
- State change uses M3E spring animations
- Pager dots at bottom for multi-tracker navigation

**M3E Components**:

- `HorizontalPager` for tracker switching
- Full-screen touch ripple with expressive shape
- `LoadingIndicator` as minimal state feedback

```kotlin
@Composable
fun MinimalScreen(viewModel: TrackerViewModel) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState { trackers.size }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { page ->
        val tracker = trackers[page]

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tracker.stateColor.copy(alpha = 0.1f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = rememberRipple(bounded = false, radius = 2000.dp)
                ) {
                    viewModel.toggleTracker(tracker.id)
                    // Trigger haptic
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = tracker.emoji ?: "⏱",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 80.sp)
                )
                Text(
                    text = tracker.name,
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(Modifier.height(24.dp))
                StateIndicator(state = tracker.state)
            }
        }
    }

    // Pager indicator at bottom
    PagerIndicator(
        pagerState = pagerState,
        modifier = Modifier.align(Alignment.BottomCenter)
    )
}
```

---

### Tab 4: Dashboard/Analytics View 📈

**Philosophy**: Data-driven insights, patterns over time

**Layout**:

- Top section: summary cards (total today, best streak, etc.)
- Middle: interactive chart showing averages over time
- Bottom: list of trackers sorted by frequency
- Each tracker expandable to show trend line

**Visual Elements**:

- Bar chart for weekly comparison
- Line graph for moving average
- Heatmap calendar for frequency
- Color-coded performance (faster than average = green)

**M3E Components**:

- `ButtonGroup` for time range selection (Day/Week/Month)
- `SegmentedButton` for metric toggles
- Expressive container animations for expanding cards

```kotlin
@Composable
fun DashboardScreen(viewModel: TrackerViewModel) {
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()

    LazyColumn {
        // Summary row with M3E button groups
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                SummaryCard("Today", stats.todayCount, stats.todayDelta)
                SummaryCard("This Week", stats.weekCount, stats.weekAverage)
                SummaryCard("All Time", stats.totalCount, stats.allTimeAverage)
            }
        }

        // Time range selector using M3E ButtonGroup
        item {
            ButtonGroup(
                selected = stats.selectedRange,
                onSelect = { viewModel.setTimeRange(it) },
                options = listOf("Day", "Week", "Month", "Year")
            )
        }

        // Chart
        item {
            AverageTrendChart(
                data = stats.chartData,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }

        // Tracker list with inline sparklines
        items(stats.trackerStats) { trackerStat ->
            TrackerStatRow(
                stat = trackerStat,
                onClick = { viewModel.toggleTracker(trackerStat.id) }
            )
        }
    }
}
```

---

### Tab 5: Gestural/Quick Actions View 👆

**Philosophy**: Speed over precision, power-user focused

**Layout**:

- List of trackers as large horizontal swipe targets
- Swipe right = start
- Swipe left = stop (if running)
- Tap = view detail
- Running trackers stick to top with visual distinction

**Visual Elements**:

- Swipe reveals colored action indicator
- Bounce-back animation on partial swipe
- Running items have animated left border
- Satisfying haptic on action completion

**M3E Components**:

- `SwipeToDismiss` with custom action reveal
- Spring physics for gesture response
- `HorizontalFloatingToolbar` for batch actions

```kotlin
@Composable
fun GesturalScreen(viewModel: TrackerViewModel) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val running = trackers.filter { it.state is TrackerState.Running }
    val idle = trackers.filter { it.state !is TrackerState.Running }

    LazyColumn {
        if (running.isNotEmpty()) {
            item { SectionHeader("Running") }
            items(running, key = { it.id }) { tracker ->
                SwipeableTrackerRow(
                    tracker = tracker,
                    onSwipeLeft = { viewModel.stopTracker(tracker.id) },
                    onTap = { /* show detail */ }
                )
            }
        }

        item { SectionHeader("Ready") }
        items(idle, key = { it.id }) { tracker ->
            SwipeableTrackerRow(
                tracker = tracker,
                onSwipeRight = { viewModel.startTracker(tracker.id) },
                onTap = { /* show detail */ }
            )
        }
    }

    // M3E Floating Toolbar for batch operations
    HorizontalFloatingToolbar(
        modifier = Modifier.align(Alignment.BottomCenter)
    ) {
        IconButton(onClick = { viewModel.stopAll() }) {
            Icon(Icons.Rounded.StopCircle, "Stop all")
        }
        IconButton(onClick = { viewModel.exportData() }) {
            Icon(Icons.Rounded.FileDownload, "Export")
        }
    }
}
```

---

## 🎭 Material 3 Expressive Implementation

### Theme Setup

```kotlin
@Composable
fun DeltaTimeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }

    // M3 Expressive uses emphasized typography
    val typography = Typography(
        displayLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 57.sp,
            lineHeight = 64.sp,
        ),
        // ... configure all type scales with expressive weights
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = Shapes(
            // M3E uses more rounded, expressive shapes
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(32.dp)
        ),
        content = content
    )
}
```

### M3E Loading Indicator

```kotlin
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeltaLoadingIndicator(modifier: Modifier = Modifier) {
    LoadingIndicator(
        modifier = modifier.size(48.dp),
        // M3E loading uses morphing shapes
    )
}
```

### M3E FAB Menu for Adding Trackers

```kotlin
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddTrackerFabMenu(
    onQuickAdd: (String) -> Unit,
    onCustom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(expanded) { expanded = false }

    FloatingActionButtonMenu(
        modifier = modifier.padding(16.dp),
        expanded = expanded,
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = { expanded = it },
                containerSize = ToggleFloatingActionButtonDefaults.containerSizeLarge()
            ) {
                val rotation by animateFloatAsState(if (expanded) 45f else 0f)
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Add tracker",
                    modifier = Modifier.rotate(rotation)
                )
            }
        }
    ) {
        // Quick-add presets
        FloatingActionButtonMenuItem(
            onClick = { onQuickAdd("Commute"); expanded = false },
            icon = { Icon(Icons.Rounded.DirectionsCar, null) },
            text = { Text("Commute") }
        )
        FloatingActionButtonMenuItem(
            onClick = { onQuickAdd("Run"); expanded = false },
            icon = { Icon(Icons.Rounded.DirectionsRun, null) },
            text = { Text("Run") }
        )
        FloatingActionButtonMenuItem(
            onClick = { onQuickAdd("Wait"); expanded = false },
            icon = { Icon(Icons.Rounded.HourglassEmpty, null) },
            text = { Text("Wait") }
        )
        FloatingActionButtonMenuItem(
            onClick = { onCustom(); expanded = false },
            icon = { Icon(Icons.Rounded.Edit, null) },
            text = { Text("Custom...") }
        )
    }
}
```

---

## 📦 Dependencies (build.gradle.kts)

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.deltatime"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.deltatime"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    // Compose BOM
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.adaptive)

    // Navigation 3
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    implementation(libs.lifecycle.viewmodel.navigation3)

    // Kotlin Serialization (for Nav3 keys)
    implementation(libs.kotlinx.serialization.json)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // DataStore
    implementation(libs.datastore.preferences)

    // Lifecycle
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Debugging
    debugImplementation(libs.compose.ui.tooling)
}
```

### Version Catalog (libs.versions.toml)

```toml
[versions]
kotlin = "2.1.0"
compose-bom = "2024.12.01"
navigation3 = "1.0.0"
room = "2.7.0"
hilt = "2.51.1"
lifecycle = "2.8.7"
ksp = "2.1.0-1.0.29"

[libraries]
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "compose-bom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
compose-material3-adaptive = { group = "androidx.compose.material3.adaptive", name = "adaptive" }

navigation3-runtime = { group = "androidx.navigation3", name = "navigation3-runtime", version.ref = "navigation3" }
navigation3-ui = { group = "androidx.navigation3", name = "navigation3-ui", version.ref = "navigation3" }
lifecycle-viewmodel-navigation3 = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-navigation3", version = "1.0.0" }

kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version = "1.7.3" }

room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }

hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version = "1.2.0" }

datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version = "1.1.1" }

lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }

[plugins]
android-application = { id = "com.android.application", version = "8.7.3" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

---

## 🔧 Implementation Order

### Phase 1: Foundation (Day 1-2)

1. Create new Android project with latest AGP
2. Configure Gradle with all dependencies
3. Set up Hilt application class and modules
4. Create Room database with entities and DAOs
5. Implement basic repository pattern

### Phase 2: Core Domain (Day 2-3)

6. Define domain models and use cases
7. Create shared TrackerViewModel with StateFlow
8. Implement core actions: create, start, stop, delete tracker
9. Add delta calculation logic
10. Implement average computation

### Phase 3: Navigation Shell (Day 3)

11. Set up Navigation3 with NavKeys
12. Create Scaffold with 5-tab bottom nav
13. Add placeholder screens for each tab
14. Implement navigation between tabs and detail screens

### Phase 4: UX Variations (Day 4-6)

15. Implement Tab 1: Cards View with FAB Menu
16. Implement Tab 2: Timeline View
17. Implement Tab 3: Minimal/Zen View
18. Implement Tab 4: Dashboard View
19. Implement Tab 5: Gestural View

### Phase 5: Polish (Day 7)

20. Add Material 3 Expressive theme
21. Implement M3E components (FAB Menu, Loading Indicator, etc.)
22. Add spring animations and haptic feedback
23. Test on multiple device sizes
24. Add edge cases and error handling

---

## 📐 Design Specifications

### Color Semantics

- **Idle/Ready**: `surfaceVariant` or neutral gray
- **Running**: `primaryContainer` with subtle pulse
- **Completed**: `tertiaryContainer` briefly, then fade to idle
- **Faster than average**: `tertiary` (success feel)
- **Slower than average**: `error` container (subtle)

### Typography Usage

- **Tracker name**: `titleLarge` in cards, `displayMedium` in minimal view
- **Delta duration**: `headlineMedium` with tabular figures
- **Timestamps**: `labelMedium` with reduced emphasis
- **Stats/averages**: `bodyLarge`

### Touch Targets

- Minimum 48dp for all interactive elements
- Cards: full card is tappable
- Minimal view: entire screen is tap target
- Timeline: 64dp height minimum per event row

### Animation Specifications

- **State change**: 300ms spring animation with 0.7 damping
- **Card elevation on running**: animate from 1dp to 6dp
- **FAB menu expand**: 250ms with overshoot
- **Haptic on tap**: `HapticFeedbackType.LongPress` for start, `Confirm` for stop

---

## 🧪 Testing Strategy

### Unit Tests

- ViewModel action tests
- Delta calculation accuracy
- Average computation
- Repository mock tests

### UI Tests

- Each tab renders without crash
- Tap toggles tracker state
- Navigation between tabs works
- FAB menu expands and actions fire

### Manual A/B Evaluation Criteria

For each UX variant, evaluate:

1. Time to complete first timestamp recording
2. Error rate (unintended taps)
3. Discoverability of features
4. User preference (ask testers)
5. Retention metrics (if released)

---

## 🚀 Quick Start for LLM Implementation

When implementing this app, follow these steps:

1. **Start with the data layer** - Entities, DAOs, Database, Repository
2. **Build domain models** - Map entities to domain, add business logic
3. **Create ViewModel** - Single source of truth for all tabs
4. **Set up Navigation3** - Scaffold + bottom bar + NavDisplay
5. **Implement one tab at a time** - Start with Cards (most traditional)
6. **Add M3E components progressively** - FAB Menu, then animations
7. **Polish** - Haptics, edge cases, theme refinement

### Key Code Patterns

**Use Flow.collectAsStateWithLifecycle() everywhere:**

```kotlin
val trackers by viewModel.trackers.collectAsStateWithLifecycle()
```

**Prefer rememberSaveable for UI state:**

```kotlin
var expanded by rememberSaveable { mutableStateOf(false) }
```

**Use Hilt's hiltViewModel():**

```kotlin
@Composable
fun CardsScreen(
    viewModel: TrackerViewModel = hiltViewModel()
)
```

**Handle back gestures for modals:**

```kotlin
BackHandler(expanded) { expanded = false }
```

---

## 📝 Notes for Implementation

1. **Navigation3 is stable** as of November 2025 - use version 1.0.0
2. **Material 3 Expressive components** require `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`
3. Room now uses **KSP** instead of KAPT - configure accordingly
4. Use **Kotlin Serialization** for NavKeys, not Parcelize
5. The **LoadingIndicator** is new in M3E - morphing shape sequence
6. **FAB Menu** replaces old speed-dial patterns
7. **HorizontalFloatingToolbar** is great for bottom contextual actions
8. Consider adding **DataStore** for user preferences (default tab, theme)
9. Test on both **light and dark themes** with dynamic color

---

_This plan provides a complete roadmap for building DeltaTime with modern Android best practices. The five tab variations allow A/B testing of different UX approaches while sharing a common data layer and business logic._
