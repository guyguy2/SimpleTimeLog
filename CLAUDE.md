# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

DeltaTime is an Android app that measures time between events through simple tap interactions. It captures discrete timestamps and calculates deltas (elapsed time) between them, perfect for tracking recurring activities.

Package name: `com.deltatime`
Min SDK: 26 (Android 8.0)
Target/Compile SDK: 36

## Build Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run unit tests
./gradlew test

# Run instrumented tests
./gradlew connectedAndroidTest

# Run specific test class
./gradlew test --tests "com.deltatime.YourTestClass"

# Clean build
./gradlew clean

# Install debug build to connected device
./gradlew installDebug
```

## Architecture

The app follows clean architecture with three distinct layers:

### Data Layer (`data/`)
- **Entities**: Room database tables (`TrackerEntity`, `TimestampRecordEntity`)
- **DAOs**: Database access objects with Flow-based queries
- **Database**: Room database with version 1 schema
- **Repository**: `TrackerRepository` - single source of truth, combines DAO data and transforms entities to domain models
- **ThemePreferencesRepository**: DataStore-backed preferences for theme mode (SYSTEM/LIGHT/DARK)

Key patterns:
- Repository uses `combine()` to merge tracker entities with their records
- All database operations return Flow for reactive updates
- Foreign key cascade deletes from TrackerEntity to TimestampRecordEntity

### Domain Layer (`domain/`)
- **Models**: Pure Kotlin domain models (`Tracker`, `TimestampRecord`, `TrackerState`, `TimelineEvent`, `TimelineDayGroup`)
- **TrackerState**: Sealed interface with three states: `Idle`, `Running(since: Instant)`, `Completed(lastDelta: Duration)`
- **Tracker**: Includes derived fields - `currentStartTime`, `lastDelta`, `averageDelta`, `totalRecords`, `todayRecords`
- **TimelineEvent/TimelineDayGroup**: Groups records by date for the Timeline tab

### UI Layer (`ui/`)
- **ViewModel**: Single shared `TrackerViewModel` used across all tabs
- **Screens**: Five tab variations (Cards, Timeline, Minimal, Dashboard, Gestural) plus `RecordHistorySheet` (bottom sheet for viewing/deleting records)
- **Components**: Reusable composables like `TrackerCard`, `formatDuration()`
- **Navigation**: String-based routes with Navigation Compose; routes are plain strings in `MainActivity`

### Dependency Injection (`di/`)
- Uses Hilt for DI
- `DatabaseModule` provides Room database, DAOs, and `ThemePreferencesRepository`
- `@HiltAndroidApp` on `DeltaTimeApplication`
- `@AndroidEntryPoint` on `MainActivity`
- `@HiltViewModel` on `TrackerViewModel`

## Tech Stack

- Kotlin 2.3.20
- Jetpack Compose (BOM 2026.03.01)
- Material 3 with Adaptive components
- Navigation Compose 2.9.7 (string-based routes)
- Room 2.8.4 with KSP
- Hilt 2.59.2
- Coroutines + Flow for async/reactive programming
- DataStore 1.2.1 for preferences

## Key Implementation Details

### State Management
- ViewModel exposes three StateFlows:
  - `trackers: StateFlow<List<Tracker>>` - all trackers with derived state
  - `timelineEvents: StateFlow<List<TimelineDayGroup>>` - records grouped by day
  - `themeMode: StateFlow<ThemeMode>` - current theme preference
- All use `stateIn()` with `WhileSubscribed(5000)`
- `userMessage: Flow<String>` - Channel-based flow for snackbar feedback
- UI collects with `collectAsStateWithLifecycle()`
- Repository calculates derived state (running status, averages, today count) on the fly

### ViewModel API
Key methods: `createTracker()`, `createAndStart()`, `toggleTracker()`, `startTracker()`, `stopTracker()`, `deleteTracker()`, `updateTracker()`, `archiveTracker()`, `deleteRecord()`, `addNoteToLastRecord()`, `startMostRecent()`, `stopAll()`, `getRecordsForTracker()`, `setThemeMode()`

### Tracker State Logic
The repository determines tracker state by:
1. Check for running record (endTimestamp == null)
2. If running, state is `Running(since)`
3. If not running but has completed records, state is `Completed(lastDelta)`
4. Otherwise state is `Idle`

### Navigation Structure
Bottom navigation bar with 5 tabs:
- Cards: Traditional card-based list view
- Timeline: Chronological event timeline
- Minimal: Zen/focused single-tracker view
- Dashboard: Analytics and statistics
- Gestural: Swipe-based interactions

All tabs share the same `TrackerViewModel` instance via `hiltViewModel()`.

## Database Schema

### TrackerEntity
- `id: Long` (PK, auto-generated)
- `name: String`
- `emoji: String?`
- `colorHex: String?` (parsed to Compose Color in repository)
- `createdAt: Long` (epoch millis)
- `isArchived: Boolean`

### TimestampRecordEntity
- `id: Long` (PK, auto-generated)
- `trackerId: Long` (FK to TrackerEntity with CASCADE delete)
- `startTimestamp: Long` (epoch millis)
- `endTimestamp: Long?` (null = currently running)
- `deltaDurationMs: Long?` (computed when stopped)
- `note: String?`

## Common Patterns

### Creating a new tracker and starting it immediately
```kotlin
viewModel.createAndStart("Tracker Name", emoji = "⏱", colorHex = "#FF5722")
```

### Toggling tracker state (start if idle, stop if running)
```kotlin
viewModel.toggleTracker(trackerId)
```

### Collecting tracker list in composables
```kotlin
val trackers by viewModel.trackers.collectAsStateWithLifecycle()
```

## Important Notes

- Room uses KSP (not KAPT) for code generation.
- All timestamps use epoch milliseconds internally, converted to `Instant` in domain layer.
- Color parsing from hex strings is defensive (returns null on parse failure).
- The five-tab structure is for A/B testing different UX approaches with shared business logic.
- Never downgrade versions of libs in gradle files

## Agent Execution

- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
