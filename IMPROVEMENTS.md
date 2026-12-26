> **Historical Archive (Pre-Rebrand):** This report documents the pre-rebrand `DeltaTime` codebase prior to the `Simple Time Log` 1.0+ release and is kept for historical reference only. Current architecture, standards, and release status live in `AGENTS.md` and `README.md`.

# DeltaTime - Codebase Improvement Report

## 0. Status (last updated 2026-09-12, after Wave 1)

This section tracks which items in this report have been resolved. The body of the report below is preserved verbatim for reference; resolved items are also marked inline with `[DONE]`.

**§16 added 2026-04-29** — merged in the earlier UX recommendations doc (originally `UX_IMPROVEMENTS.md`, audit 2025-11-27). That file has been removed; its contents now live in §16 below.

**`plan.md` removed 2026-04-29** — described an aspirational Navigation3 + Material 3 Expressive architecture that was never adopted (actual app uses Navigation Compose + standard Material 3). §2 line 204 of this report still references it as historical prose; treat as a frozen reference. (CLAUDE.md's earlier reference was stripped in step 22.)

### Final state — every flagged item resolved

Every bullet from the original re-audit shipped. Per-item commit refs live in the execution log below (steps 15–23). Quick map:

- **C-10** Material You dynamic palette → step 18 (`93db507`).
- **CD-6** Cards top dead space → step 22 (`a24529f`).
- **CD-8** multi-select batch archive/delete → step 23 (`1594e41`).
- **MN-5** Minimal vertical balance → step 22 (`a24529f`).
- **GS-5** instrumented swipe test + **F3 leftovers** (`HiltTestRunner`) → step 19 (`7555bd6`).
- **§16 UX#13** empty-state illustrations → step 21 (`2399479`).
- **§16 UX#14** NavigationRail / WindowSizeClass → step 20 (`3ccc337`).
- **§16 UX#20** animated number counters → step 17 (`d290cd6`).

### Resolved

**§15.6 P0 UX/UI batch** — all 13 items shipped in commit `4652cb8` (see table below).

**§15 P1/P2 batch** — shipped in current branch:

| Ref | Title | Notes |
|-----|-------|-------|
| C-5 | Nested bottom sheets stack | `TrackerManagementSheet` now hides itself via `sheetState.hide()` before opening `RecordHistorySheet`; history dismiss propagates `onDismiss` to clear management selection too |
| C-6 | Bottom nav selected pill barely distinguishable | `NavigationBarItemDefaults.colors` now uses `secondaryContainer` indicator + `primary` selected icon |
| C-7 | Minimal tab icon reads as "no selection" | Swapped `RadioButtonUnchecked` → `Icons.Rounded.Adjust` |
| C-11 | Snackbar host has no FAB anchor | `SnackbarHost` wrapped in a bottom-anchored `Box` with `bottom = 88.dp` so it sits above the FAB |
| CD-3 | FAB preset menu hierarchy | Added a 4dp gap (animated) between Custom… and the preset rows in `FabMenu` |
| CD-4 | Status pill contrast | Verified — `TrackerCard.StateIndicatorBadge` already uses `primaryContainer/onPrimaryContainer` (and tertiary for Completed); no hardcoded blue/pink remains |
| CD-5 | Card has six packed text fields | Dropped "Last"/"Average" labels; new `StatChip` renders `History` and `TrendingFlat` glyphs with the value inline. Footer compressed to `N total · M today` |
| TL-3 | `19:20 - 19:20` redundant | Range collapses when start and end fall in the same wall-clock minute |
| TL-5 | Timeline rows are dead ends | Tap on a row now opens `TrackerManagementSheet` for the tracker; the prior silent `toggleTracker` was destructive from a chronological view |
| TL-6 | Vertical rail too thin | `SPINE_WIDTH` 2→3dp, circle node 12→14dp, square node 10→12dp |
| TL-8 | Timeline title section absent | Header item renders `Timeline · N records` caption above the day groups |
| MN-3 | Page indicator dots low contrast | Unselected dot now uses `outline` (was `onSurface @ 0.3f`); selected scales 1.5× and uses `primary` |
| MN-7 | No tracker pill above dots | `{position} of {total} · {name}` surface pill renders above the dots row when >1 tracker |
| DB-2 | "Dashboard" H1 duplicates the tab label | H1 dropped; reclaims ~150dp at the top of the screen |
| DB-3 | Stat-card grid irregular | Replaced `FlowRow` + fixed `width = 160.dp` with a 3-up `Row` of `Modifier.weight(1f)` cards. `value` text is now `titleLarge` with `maxLines = 1` ellipsis |
| DB-5 | Activity bars ignore tracker color | Verified — already passes `tracker.color ?: primary` (`DashboardScreen.kt:250`) |
| DB-7 | Trackers section repeats Cards info | Each row now shows a color dot, a state badge (Idle/Running/Completed) and `Last:` delta in addition to total/Avg |
| GS-4 | Hint text low contrast in light mode | Dropped the `alpha = 0.6f` on `onSurfaceVariant` for the swipe hints |
| GS-7 | Layout shifts when last running tracker stops | Section headers use stable `key`s and `animateItem()` so Running header collapses smoothly into Ready |
| C-12 | Theme dialog redundant Close button | Dropped `confirmButton`; selection already auto-dismisses, tap-outside / back still dismiss |
| C-13 | Theme dialog dual semantic targets | `Column` wrapped in `selectableGroup()`; each row uses `Modifier.selectable(role = Role.RadioButton)`; `RadioButton(onClick = null)` so TalkBack announces a single target |
| CD-7 | FAB BackHandler dismisses preset menu | Verified — already wired via `BackHandler(enabled = fabExpanded)` in `CardsScreen.kt` |
| TL-4 | Day-of-week in timeline headers | Verified — `recentDateFormatter = "EEE, MMM d"` already in place (`TimelineScreen.kt`) |
| MN-4 | Up-chevron has accessibility label | Verified — `contentDescription = "Show details" / "Hide details"` already on `IconButton` (`MinimalScreen.kt:262`) |
| MN-6 | Minimal screen renders tracker emoji | Verified — `Text(tracker.emoji ?: "⏱", ...)` already at `MinimalScreen.kt:161`, falls back to stopwatch glyph when null |
| DB-4 | FAB occludes second Trackers card | Verified — covered by C-4's 96dp `bottom` content padding on Dashboard `LazyColumn` |

§15.6 reference table (already shipped, kept for context):

| Ref | Title | Notes |
|-----|-------|-------|
| C-1 | Status bar icons unreadable in light theme | `MainActivity.kt` `WindowCompat.getInsetsController(...).isAppearanceLightStatusBars = !darkTheme` inside `SideEffect` |
| C-2 / GS-2 | Duration overflow for long sessions | `formatDuration()` in `TrackerCard.kt` now emits `Nd Hh` for ≥24h and unit-suffixed forms below |
| C-3 / QW11 | ColorChip a11y | `ColorChip` now takes a `colorName` and exposes it via `Modifier.semantics { contentDescription = ... }` |
| C-4 | FAB occludes last list item | Cards / Dashboard / Gestural `LazyColumn`s use `bottom = 96.dp` content padding (Timeline already had 88dp) |
| CD-1 / GS-3 | Card has no visible play/stop affordance | `TrackerCard` renders a `FilledIconButton` (Play/Stop) beside the state badge |
| CD-2 | `0:01` ambiguous units | Same `formatDuration` rewrite — sub-hour values render as `Ns` / `M:SSm` |
| TL-1 / TL-4 | Timeline date headers absolute only | `formatDayHeader` adds `Today` / `Yesterday` / `N days ago` / weekday |
| TL-2 | Timeline running events hide elapsed time | New `LaunchedEffect` ticker on running rows, shows live `formatDuration` |
| MN-1 | Minimal: no discoverable interaction | Hint line under status pill: `Tap to start · Swipe ← → for next` |
| MN-2 | Minimal: no statistics surfaced | `Last … · Avg … · Today N` line under the pill |
| DB-1 | ActivityBarChart hides count for largest tracker | Count rendered inside the bar with luminance-aware contrast color when outside placement doesn't fit |
| GS-1 | Stop FAB ambiguous | `contentDescription = "Stop all running trackers (N)"`; FAB already swaps to "Add tracker" when nothing is running |

Quick-Wins also resolved as a side effect:
- **QW10** (`onLongClickLabel`) — added on `TrackerCard.combinedClickable`.
- **QW11** (`ColorChip.contentDescription`) — covered by C-3.

### Tracked items (bucket-grouped, audit 2026-04-29)

Each numbered item in §1-14 was re-audited against current code. Items classified as observation-only or speculative are **not listed here** (pruned: single-module note, `gradle.properties` parallel/caching, per-screen `@OptIn` style, retracted `dynamicColor` claim, `TrackerEntity.createdAt` "safe in practice" note, DataStore concurrency note, `viewModelScope` main-dispatcher note, per-tracker timer overhead, `material-icons-extended` 12 MB size, no-network/no-secrets, no convention plugins, `formatDuration` printf style). The §1-14 prose body below is preserved verbatim for reference; treat this section as the canonical truth.

All P0/P1 buckets (A. correctness, B. build hygiene, C. a11y, D. perf, E. architecture except E3/E4/E7, F. testing infra, G. release, P. live-tickers, H. §15 design calls) are **DONE**. Only E3 / E4 / E7 (architecture / use-case rewrites) remain, all explicitly deferred — no user-visible value, app stable.

#### A. P0 correctness bugs

| Id | Title | Status |
|----|-------|--------|
| A1 | Average capped at 10 records (M5 / L1) | DONE — investigation revealed the cap only ever fired in `Repository.getTrackerById`, which had no callers (dead code). Deleted that method; removed `limit = 10` default from `TimestampRecordDao.getCompletedRecords` (sole remaining caller `updateLastRecordNote` already passes `limit = 1`). Hardened average computation against all-null `deltaDurationMs`. |
| A2 | ViewModel zero error handling (M4) | DONE — introduced `safeLaunch(errorMessage, block)` helper that catches non-Cancellation exceptions, logs via `android.util.Log`, and emits the contextual error to `_userMessage`. All 13 launch sites refactored. `CancellationException` is rethrown so structured concurrency stays intact. |
| A3 | Domain imports Compose `Color` (M1) | DONE — `Tracker.color: Color?` → `Tracker.colorHex: String?`; `TimelineEvent.trackerColor: Color?` → `TimelineEvent.trackerColorHex: String?`. `androidx.compose.ui.graphics.Color` import removed from both domain models (and the repo). UI callsites in CardsScreen / DashboardScreen / TimelineScreen now resolve hex via shared util (see E11). |

#### B. Build hygiene quick wins — **all done** (commit pending)

| Id | Title | Status |
|----|-------|--------|
| B1 | Test packages still `com.happypuppy.span` (QW1) | DONE — moved to `com.deltatime`; instrumented assertion now expects `com.deltatime` |
| B2 | `parseColor` catches base `Exception` (QW3) | DONE — narrowed to `IllegalArgumentException` (`TrackerRepository.kt:244`) |
| B3 | `lifecycle-runtime-ktx` duplicate (QW5) | DONE — dropped lib, alias, version entry from `libs.versions.toml` and `app/build.gradle.kts` |
| B4 | DAO providers missing `@Singleton` (QW6) | DONE — `@Singleton` added to `provideTrackerDao` / `provideTimestampRecordDao` |
| B5 | `material-icons-extended` pinned outside BOM (QW7) | DONE — `version.ref` removed; BOM now manages |
| B6 | KSP `2.3.3` vs Kotlin `2.3.20` (QW8) | VERIFIED — clean `assembleDebug` + `test` against current pair; no warning, no failure. Audit advice was stale. No action. |
| B7 | `exportSchema = false` (QW9) | DONE — `exportSchema = true`; `ksp.arg("room.schemaLocation", "$projectDir/schemas")`; `app/schemas/.../1.json` committed |
| B8 | `Screen.kt` dead code (QW12 / M10) | DONE — file deleted; `kotlinx-serialization` plugin + dep also dropped (only consumer was Screen.kt) |

#### C. A11y gaps

| Id | Title | Status |
|----|-------|--------|
| C1 | `TimelineEventRow` `.clickable` without `Role.Button` | DONE — added `Modifier.clickable(role = Role.Button, …)` on the timeline row |

#### D. Perf / scale

| Id | Title | Status |
|----|-------|--------|
| D1 | `getAllTrackers()` loads all records into memory (L1, overlaps A1) | DONE — `TrackerRepository.getAllTrackers()` no longer combines `getAllRecords()`. New `TimestampRecordDao.observeRecordCount(): Flow<Int>` is the change-trigger; on each emission the repo computes today bounds (`todayBoundsMs`) and calls a new suspend `getTrackerStatsSnapshot(todayStart, todayEnd)` query that aggregates per-tracker `totalRecords` / `averageDeltaMs` (SQL `AVG`) / `lastDeltaMs` (correlated subquery) / `todayRecords` / `runningSince` in one `LEFT JOIN trackers ON timestamp_records GROUP BY t.id`. `mapTrackers` now takes `List<TrackerStatsRow>` instead of every record. Memory cost per emission dropped from O(records) to O(trackers). Smoke-tested on emulator (Pixel_8_API_34, launch 673 ms, Cards renders 4 trackers correctly with `Commute · 3 total · 2 today`). |
| D2 | `rememberInfiniteTransition` inside `LazyColumn` items | DONE — single shared transition hoisted above the `LazyColumn` in `CardsScreen` (pulse alpha), `TimelineScreen` (running-badge alpha now passed through `RunningBadge(alpha)`), and `GesturalScreen` (border fraction passed through `SwipeableTrackerRow`/`TrackerRowContent`). Items consume the shared driver instead of creating a per-item transition that restarted on scroll. |
| D3 | `ActivityBarChart` `forEach` no `key` | DONE — wrapped each iteration in `key(tracker.id) { … }` so Compose can match nodes across recompositions (`DashboardScreen.kt`) |

#### E. Architecture / refactor (minimal-scope chunk: only A3 + E11 + E14)

| Id | Title | Evidence | In minimal scope? |
|----|-------|----------|-------------------|
| E1 | `ThemeMode` in data layer (M2) | DONE — moved to `domain/model/ThemeMode.kt`; `ThemePreferencesRepository`, `TrackerViewModel`, `MainActivity` now import from `com.deltatime.domain.model.ThemeMode` | — |
| E2 | Add/Edit dialog duplicated (M3 + QW4) | DONE — extracted `TrackerFormDialog(title, confirmLabel, initialName, initialEmoji, initialColorHex, onDismiss, onConfirm)` and a `ColorChipGrid` helper in `CardsScreen.kt`. `AddTrackerDialog` and `EditTrackerDialog` are now thin wrappers (preserves all 5 callsites without changes). Color palette lifted to a top-level `TRACKER_COLOR_OPTIONS` constant. | — |
| E3 | ViewModel as composable param (M7) | many screens | No |
| E4 | No `ITrackerRepository` interface (M8) | `data/repository/TrackerRepository.kt` | No |
| E5 | Snackbar `LaunchedEffect(Unit)` key (M9) | DONE — switched to `LaunchedEffect(viewModel)` so the collector survives recompositions triggered by theme changes (`MainActivity.kt`) | — |
| E7 | No use-case layer (L2) | `domain/` only models | No |
| E8 | No mutex on start/stop tracker race (L5) | DONE — `TrackerRepository` now holds a class-level `Mutex` (`toggleMutex`); `startTracker`, `stopTracker`, `toggleTracker`, and the new `stopAllRunning` all execute under `withLock`. Rapid taps serialize correctly. | — |
| E9 | `stopAll()` issues N sequential writes | DONE — added `TimestampRecordDao.stopAllRunning(endTime: Long): Int` (single SQL `UPDATE … WHERE endTimestamp IS NULL` setting `endTimestamp` and `deltaDurationMs = endTime - startTimestamp` atomically). Repository wraps in mutex; ViewModel `stopAll()` reports the affected-row count. | — |
| E10 | `ThemePreferencesRepository` takes raw `Context` | DONE — Hilt module now provides `DataStore<Preferences>` via a top-level `Context.settingsDataStore` extension; repository constructor takes `DataStore<Preferences>` instead of `Context`. The redundant `provideThemePreferencesRepository` provider was deleted (Hilt resolves via `@Inject` constructor). | — |
| E11 | Color parsing duplicated repo vs `ColorChip` | DONE — extracted `parseColorHex(hex: String?): Color?` to `ui/util/ColorUtils.kt`. Repo no longer parses (passes hex through). `ColorChip` and all UI callsites use the util. | — |
| E12 | Unused `getAllRunningRecords()` DAO query | DONE — deleted from `TimestampRecordDao`; no callers remained | — |
| E13 | `getRecordsForTracker` recreates Flow per call | DONE — `TrackerViewModel.getRecordsForTracker` now memoises a `shareIn(viewModelScope, WhileSubscribed(5_000), replay = 1)` Flow per `trackerId` in a synchronised `recordsCache` map. RecordHistorySheet receives the same Flow instance across recompositions, so the underlying Room subscription is reused. | — |
| E14 | State derivation duplicated in repo | DONE — eliminated by deleting dead `Repository.getTrackerById` (see A1) | — |

#### F. Testing infra (M)

| Id | Title | Status |
|----|-------|--------|
| F1 | Missing test deps | DONE — added `kotlinx-coroutines-test 1.10.2`, `turbine 1.2.1`, `mockk 1.13.16` to both `testImplementation` and (where applicable) `androidTestImplementation`. Versions catalogued in `libs.versions.toml`. |
| F2 | Missing Hilt test support | DONE — `hilt-android-testing` (reuses existing `hilt = "2.59.2"`) added as `androidTestImplementation`; `kspAndroidTest(libs.hilt.compiler)` wired. Custom `HiltTestRunner` shipped in step 19 (`com.deltatime.HiltTestRunner` extends `AndroidJUnitRunner`, swaps the app to `HiltTestApplication`); `testInstrumentationRunner = "com.deltatime.HiltTestRunner"`. |
| F3 | Zero meaningful coverage | DONE — pure mappers `mapTrackers` and `groupTimelineEvents` extracted into `data/repository/TrackerMappers.kt` (clock + zone passed in as parameters, no `LocalDate.now()` / `ZoneId.systemDefault()` inside the pure fn). Mapper unit tests + `TrackerViewModelTest` (mockk + Turbine + `kotlinx-coroutines-test`) + Robolectric-backed `ParseColorHexTest` (caught a real `StringIndexOutOfBoundsException` in the blank-string path) bring the JVM suite to **60 unit tests total** via `:app:testDebugUnitTest`. Custom `HiltTestRunner` (step 19) plus `SwipeableTrackerRowTest` (4 cases) cover the instrumented side. Step 13's D1 rewrite added **54 → 60** tests as the SQL stats snapshot replaced the legacy combine-everything path. |

#### G. Release readiness

| Id | Title | Status |
|----|-------|--------|
| G1 | R8 disabled (L4) | DONE — `release { isMinifyEnabled = true; isShrinkResources = true }`. Hilt's consumer ProGuard rules and Room's auto-keep cover the generated DAOs / `_HiltModules` / activity injectors with no extra rules in `proguard-rules.pro`. `<activity tools:ignore="Instantiatable">` was added to suppress a known false-positive `lintVitalRelease` check that fires when Hilt rewrites `MainActivity`'s superclass to a KSP-generated `Hilt_MainActivity`. Smoke-verified by signing the release APK with the debug keystore (`apksigner`), installing on the connected emulator, and confirming `MainActivity` displays in 349 ms with the Cards tab fully populated and no logcat errors. APK size 20.8 MB → 1.77 MB. |
| G2 | `allowBackup="true"` with empty rules | DONE — `backup_rules.xml` and `data_extraction_rules.xml` now have explicit `<include>` entries for the actual on-disk filenames (Room db `deltatime_database` + `-shm` / `-wal` siblings, DataStore file `datastore/settings.preferences_pb`). `<cloud-backup>` and `<device-transfer>` both populated. `allowBackup` left `true` (data is non-sensitive timing). `assembleDebug` BUILD SUCCESSFUL. |

#### P. Product direction — kill live-ticking running displays (added 2026-04-29) — **all done**

User-stated intent: this app's purpose is **start timestamp + end timestamp + delta**. It is not a stopwatch and should not display a second-by-second elapsed counter while a tracker is running. The per-tracker `LaunchedEffect { while (true) { delay(1.seconds); currentTime = ... } }` loops were CPU/battery waste for the actual product.

Shared `formatStartTime(Instant)` util added at `ui/util/TimeFormat.kt` (uses `HH:mm` wall-clock).

| Id | Title | Status |
|----|-------|--------|
| P1 | Drop live ticker in `TrackerCard` running pill | DONE — `StateIndicatorBadge` now renders `"Running since HH:mm"` static text. Removed `currentTime` state, `LaunchedEffect(state)` ticker, and `kotlinx.coroutines.delay` / `kotlin.time` imports. |
| P2 | Drop live ticker on `TimelineScreen` running events | DONE — running rows show only `startTime` + `RunningBadge`. The redundant live-elapsed `Text` and its ticker `LaunchedEffect` are gone. |
| P3 | Drop live ticker in `MinimalScreen` running state | DONE — `stateText` for Running becomes `"Running since HH:mm"`. Dropped the live-elapsed sibling `Text` and the `currentTimeMs` ticker; pill collapses from `Column` back to a single `Text`. |
| P4 | Drop live ticker in `GesturalScreen` running cards | DONE — running tracker row shows `"Running since HH:mm"` (bodyMedium). Removed `currentTime` ticker, `formatDuration` import, and `kotlin.time` / `delay` imports. |
| P5 | Audit remaining 1s tickers | DONE — `rg "delay\(1\.seconds\)\|while \(true\)" app/src/main/java/com/deltatime` returns no matches; remaining `System.currentTimeMillis()` callsites are timestamp writes in `TrackerEntity` / `TrackerRepository.startRecord` / `stopRecord`, not display-side recomputation. |

**Inverts these previously-shipped §15 items** — call out in the change PR so the regression isn't surprising:
- **TL-2** ("Timeline running event hides live elapsed time") — was fixed by adding the very ticker P2 now removes.
- **C-2 / GS-2** (duration overflow `3657:13:36`) — the formatting fix (`Nd Hh`) still applies to last-delta and average display, but no longer needs to handle a live-ticking value because the running display becomes static.
- **MN-2** ("No tracker statistics surfaced" in Minimal) — the "live elapsed when running" portion of that fix goes away; the static `Last … · Avg … · Today N` line stays.

#### H. §15 deferred (feature add or design call)

| Id | Title | Status |
|----|-------|--------|
| C-8 | Top app bar subtitle ("N running · M today") | DONE — `MainActivity` derives `runningCount` and `todayCount` from `viewModel.trackers` and renders the subtitle in a 2-line `Column` inside `TopAppBar` title (labelMedium / onSurfaceVariant). |
| C-9 | Emoji picker chip strip in Add/Edit dialog | DONE — new `EmojiChipStrip` (horizontally scrollable `Row` of 12 `FilterChip` glyphs) above the existing TextField (relabelled "Custom emoji"). Tapping a chip sets/clears `emoji`; the TextField remains for custom input. |
| C-10 | Material You dynamic palette (also subsumes §11 hardcoded hex) | DONE — `TRACKER_COLOR_OPTIONS` now leads with a `null to "Default"` sentinel chip that renders `MaterialTheme.colorScheme.primary` at draw time (light/dark + Material You dynamic scheme on Android 12+). 10 named hues preserved. Grid relays as 6+5. `selectedColorIndex` defaults to 0 (Default) instead of -1, and unselect is removed since Default already represents "no custom pick". `ColorChip.colorHex` is now nullable to accept the sentinel. |
| CD-6 | ~250dp empty space above first Cards card (design call) | DONE — added `CardsHeader(trackerCount, runningCount)` `item` above the `items(trackers)` block in `CardsScreen.LazyColumn`, rendering `N tracker(s) · M running` as a `labelLarge` / `onSurfaceVariant` caption. Pluralizes "tracker"/"trackers". Smoke-tested on Pixel_8_API_34: emulator showed `1 tracker · 1 running` at 1 tracker, then `2 trackers · 2 running` after a second create. |
| CD-8 | Multi-select for batch archive/delete | DONE — long-press a `TrackerCard` to enter selection mode; in selection mode plain tap toggles selection (instead of toggling the tracker). Selected rows render a 2 dp `primary`-color `Modifier.border` (an opaque-fill `background` would be hidden by `ElevatedCard`'s container color). `MainActivity` swaps the `TopAppBar` for a contextual variant when `selectedIds.isNotEmpty()`: title `"{N} selected"`, navigationIcon `Close` clears selection, actions `Archive` (calls `archiveSelected()`) and `Delete` (opens an `AlertDialog` confirmation, then `deleteSelected()`). Hardware/gesture back also clears selection via `BackHandler(enabled = selectionMode)`. Bulk DAO queries `archiveTrackers(ids: List<Long>): Int` (`UPDATE … SET isArchived=1 WHERE id IN (:ids)`) and `deleteTrackers(ids: List<Long>): Int` (`DELETE … WHERE id IN (:ids)`); repository wrappers short-circuit empty lists. ViewModel exposes `selectedIds: StateFlow<Set<Long>>`, `toggleSelection(id)`, `clearSelection()`, `archiveSelected()`, `deleteSelected()`; success snackbars `"Archived N tracker(s)"` / `"Deleted N tracker(s)"`; selection auto-clears after either op. Smoke-tested on Pixel_8_API_34: long-press a card → top app bar swaps to "1 selected" with archive/delete icons + close button; tap a second card → "2 selected" + visible primary border on both rows; tap delete → confirmation reads "Delete 2 tracker(s)?" → confirm → `Deleted 2 tracker(s)` snackbar fires, list returns to the empty state, top app bar reverts to default `DeltaTime / 0 running · 0 today`. |
| TL-7 | Tracker filter chip row above timeline | DONE — `LazyRow` of `FilterChip`s above the timeline content (`TimelineScreen.kt`); state lifted into `TimelineScreen` as a `Set<Long>`. "All" chip clears the selection. Filtering happens client-side over the existing `timelineEvents` snapshot — no DAO change. Caption updates to `Timeline · N of M filtered` when a filter is active. Stale ids prune themselves via `LaunchedEffect` keyed on the active tracker set. Smoke-tested on emulator: 4 trackers → tap "Commute" → 6 records → 3 events filtered. |
| MN-5 | Minimal vertical balance (design call) | DONE — option (b): folded the `{position} of {total} · {name}` pill + dot indicators into the per-page centered `Column` (after the hint text), so they flow with the rest of the stack as one balanced block. Removed the outer `Box.align(BottomCenter)` block that previously pinned them to the bottom edge. Chevron + history slide-up lose their conditional 56 dp bottom padding (now uniform 16 dp). Each page now reads its own `page` index for the pill/dot state, so swiping between pages keeps both copies coherent during the transition. Smoke-tested on emulator with 2 trackers: `Running since HH:mm` pill, `1 of 2 · Commute` pill, then dot row, all centered together. |
| DB-6 | Time-range selector (7D / 30D / All) on Dashboard | DONE — `SingleChoiceSegmentedButtonRow` rendered between the summary cards and the Activity bar chart. New private enum `DashboardRange` (Week=7D / Month=30D / All) carries the cutoff in millis. The chart's per-tracker counts come from a `Map<Long, Int>` computed client-side from the `timelineEvents` snapshot; All-time falls back to `Tracker.totalRecords`. Empty-range state: the chart is replaced with a "No activity in this range" Card. Only the Activity chart is filtered — Today / All-Time / Average summary cards stay literal to avoid surprise. Smoke-tested on emulator: tap 7D selects with check, bars unchanged for fresh data. |
| GS-5 | Instrumented swipe-gesture test (depends on F1/F2) | DONE — `app/src/androidTest/java/com/deltatime/SwipeableTrackerRowTest.kt` (4 cases) covers idle swipeRight→onStart, idle swipeLeft→onArchive, running swipeLeft→onStop, running swipeRight→no-op. Uses `createComposeRule()` + `performTouchInput { swipeRight()/swipeLeft() }`. Pulled in custom `HiltTestRunner` (F2 leftover) so `@HiltAndroidTest` is now usable. 5 instrumented tests green on Pixel_8_API_34. |
| GS-6 | Swipe-to-archive / swipe-to-note in Gestural | DONE (archive only) — repurposed `SwipeToDismissBox` so idle rows accept both directions: right = start (existing), left = archive (new). Running rows still left = stop. `enableDismissFromEndToStart` always true; the LaunchedEffect routes `EndToStart` to `onArchive` when the row is idle and `onStop` when running. `SwipeBackground` paints orange + `Icons.Rounded.Archive` for the archive case (vs. red + Stop). Hint text on idle rows: `"Swipe right to start · left to archive"`. Snackbar undo deferred — relies on existing `archiveTracker` snackbar (`Archived "Wait"`); restoring from archive needs a `restoreTracker` repo method that doesn't exist yet. Smoke-tested on emulator: swipe-left on a Wait row → row disappears, snackbar `Archived "Wait"` fires. |

### Decided plan (2026-04-29)

User picked: **B first** (build hygiene), **minimal architecture refactor** (only A3 + E11 + E14), **prune irrelevant items** (done above). Execution order:

1. **B1–B8** — DONE in commit `1a0e8e7`.
2. **A1 + E14** — DONE in commit `3db8d41`.
3. **A2** — DONE in commit `11f790b`.
4. **A3 + E11** — DONE in commit `8d6d0cc`.
5. **P1–P5** — DONE in commit `7208c69`. Inverts TL-2 / part of MN-2; flagged in commit body.
6. **C1 + D2 + D3 + E5 + E12** — DONE in commit `8861baa`. A11y role on timeline rows, scroll-stable shared infinite transitions, ActivityBarChart `key()`, snackbar `LaunchedEffect` keyed on `viewModel`, dead DAO query removed.
7. **F1 + F2 + F3 (pure-fn) + G2** — DONE in commit `758b68e`. Test deps wired (`coroutines-test` / `turbine` / `mockk` / `hilt-android-testing` + `kspAndroidTest`); 16 JVM unit tests for `formatDuration` + `formatStartTime`; explicit Auto Backup / D2D include rules for the Room db (`deltatime_database`) and DataStore file (`datastore/settings.preferences_pb`).
8. **E1 + E8 + E9 + E10 + E13** — DONE in commit `8ab75a1`. `ThemeMode` moved to `domain/model`; per-tracker race serialised behind `TrackerRepository.toggleMutex`; new `TimestampRecordDao.stopAllRunning` SQL update lets `stopAll()` issue a single transactional write; `ThemePreferencesRepository` now receives an injected `DataStore<Preferences>` instead of a raw `Context`; `getRecordsForTracker` is cached per-id via `shareIn`. Build + 16 unit tests pass.
9. **E2** — DONE in commit `8be9476`. Extracted `TrackerFormDialog` from the duplicate Add/Edit dialogs; lifted the color palette to a top-level `TRACKER_COLOR_OPTIONS` constant; `ColorChipGrid` helper renders the 5×2 chip grid once. `AddTrackerDialog` / `EditTrackerDialog` survive as thin wrappers so the 5 callsites are unchanged. Build + 16 unit tests pass.
10. **G1** — DONE in commit `f98f704`. R8 minification + resource shrinking enabled for release builds. Smoke-tested by signing with debug keystore and installing on the emulator: launch in 349 ms, Cards tab renders fully, no logcat errors. APK 20.8 MB → 1.77 MB. Manifest gets `tools:ignore="Instantiatable"` on the `<activity>` to suppress a `lintVitalRelease` false positive caused by Hilt's KSP-generated superclass.
11. **F3 (mapper coverage)** — DONE in commit `4e702c5`. `TrackerRepository.getAllTrackers` and `getTimelineEvents` were thinned by extracting their inner mapping into pure top-level fns `mapTrackers` and `groupTimelineEvents` in `data/repository/TrackerMappers.kt`; clock + zone are now parameters so the fns are JVM-testable without Robolectric. 17 new tests added (10 + 7) including an A1 regression that proves the average is computed over all 11+ records (older record with delta 12 000 ms forces avg 2 000 ms, vs 1 000 ms if the legacy 10-cap re-emerged). 34 unit tests total green. Smoke-tested debug APK on emulator — Cards tab still renders correctly.
12. **F3 (TrackerViewModel coverage)** — DONE in commit `5e65e47`. New `TrackerViewModelTest` (17 cases) drives the ViewModel against mockk-faked `TrackerRepository` + `ThemePreferencesRepository` over a `StandardTestDispatcher` Main, with Turbine on `trackers` / `timelineEvents` / `themeMode` StateFlows and the `userMessage` channel. Covers snackbar emissions for every public mutation, the `safeLaunch` exception → snackbar path (with `mockkStatic(Log::class)` to neutralise the JNI `Log.e`), `startMostRecent` no-op + happy path, and `getRecordsForTracker` cache identity. **51 unit tests total** green via `:app:testDebugUnitTest`.
13. **D1** — DONE in commit `34d5f42`. Stats moved into SQL: new `TrackerStatsRow` projection, `TimestampRecordDao.getTrackerStatsSnapshot(todayStart, todayEnd)` (`LEFT JOIN trackers ON timestamp_records GROUP BY t.id` with COUNT/AVG/correlated-subquery/SUM-CASE), and `observeRecordCount()` change-trigger Flow. `TrackerRepository.getAllTrackers()` no longer materialises every record on each emission. `mapTrackers` rewritten against `TrackerStatsRow`; old record-based mapper tests replaced with 13 new mapper tests + 2 `todayBoundsMs` tests (UTC + NY DST). **54 unit tests total** green. Smoke-tested debug APK on emulator — Cards renders 4 trackers with correct totals/today counts.
14. **C-8 + C-9** — DONE in commit `b2df5bf`. C-8: `MainActivity` derives `runningCount` (count of `TrackerState.Running`) and `todayCount` (sum of `tracker.todayRecords`) from the existing `viewModel.trackers` StateFlow and renders them as a labelMedium subtitle in the `TopAppBar` title `Column`. C-9: extracted a horizontally-scrollable `EmojiChipStrip` of 12 `FilterChip` glyphs (🏃/🚶/🚗/☕/💧/🍽/💊/📚/💼/🛏/🚿/🧘) above the existing emoji TextField (relabelled "Custom emoji"); chip tap toggles `emoji`, custom input still possible for power users. Smoke-tested on emulator — both surfaces render correctly. 54 unit tests still green.
15. **TL-7 + DB-6 + GS-6** — DONE in commit `1320fdd`. TL-7: `LazyRow` of `FilterChip`s above the timeline, multi-select state lifted into `TimelineScreen`, client-side filter over `timelineEvents`, caption updates to `Timeline · N of M filtered`. DB-6: `SingleChoiceSegmentedButtonRow` with `7D/30D/All` between the summary cards and the Activity chart, per-tracker counts re-derived from `timelineEvents` for the selected window, "No activity in this range" empty state. GS-6: idle rows now route `EndToStart` swipe to `archiveTracker` (orange background + `Icons.Rounded.Archive`); running rows still go `Stop`. Hint text updated to `Swipe right to start · left to archive`. Smoke-tested all three on Pixel_8_API_34 emulator.
16. **F3 (parseColorHex coverage)** — DONE in commit `55a6683`. Robolectric 4.16 added as `testImplementation` (`libs.versions.toml`); `testOptions { unitTests.isIncludeAndroidResources = true }` enabled in `app/build.gradle.kts`. New `ParseColorHexTest` (6 cases) drives the util via `@RunWith(RobolectricTestRunner::class) @Config(sdk = [34])`: null, blank, malformed (`#ZZZZZZ`, `not a color`, 3-digit `#FFF`), valid 6-digit, valid 8-digit (alpha preserved), and lowercase hex. The blank-string case caught a real bug — `Color.parseColor("")` throws `StringIndexOutOfBoundsException`, which the existing `catch (IllegalArgumentException)` missed. Hardened `parseColorHex` to short-circuit on `isNullOrBlank()` and to also catch `IndexOutOfBoundsException` so all callers get a clean `null` fallback. **60 unit tests total** green.
17. **§16 UX#20 animated counters** — DONE in commit `d290cd6`. New `ui/components/AnimatedCounter.kt` wraps an `Animatable<Float>` driven by `LaunchedEffect(value) { animateTo(tween(450)) }`; renders the rounded int as `Text` with caller-provided style/color/maxLines/overflow. Applied at three surfaces: (a) `DashboardScreen.SummaryCard` rewritten to take a `value: @Composable () -> Unit` slot instead of `value: String` so Today and All-Time pass `AnimatedCounter`, while Average keeps a plain `Text(formatDuration(...))`; (b) `TrackerCard` footer "N total · M today" row swapped from a single `Text` to a `Row` of `AnimatedCounter` + label fragments; (c) `ExpandableTrackerRow` collapsed-row "X total" and expanded "Today N records" rows likewise switch to inline `AnimatedCounter`. Smoke-tested on Pixel_8_API_34: starting and stopping the Wait tracker bumps Cards subtitle "0 running · 2 today" → "0 running · 3 today" and the Wait card footer "1 total · 0 today" → "2 total · 1 today" with the digits tweening rather than hard-cutting. Build + 60 unit tests still green.
18. **C-10 dynamic tracker palette** — DONE in commit `93db507`. `TRACKER_COLOR_OPTIONS` (`CardsScreen.kt`) now leads with a `null to "Default"` sentinel pair; `ColorChip.colorHex` parameter switched to nullable so the chip can render `MaterialTheme.colorScheme.primary` at draw time when no hex is set, picking up the active theme — light/dark and Material You dynamic scheme on Android 12+. Existing 10 named hues preserved unchanged so existing trackers keep their colors. Grid relays as 6+5. `selectedColorIndex` defaults to 0 (Default) instead of -1, and the "tap selected to deselect" behavior is dropped since Default already represents "no custom pick". `submitIfValid()` uses `TRACKER_COLOR_OPTIONS[selectedColorIndex].first` directly — when index 0 is selected, that's `null`, so the DB row stores `colorHex = null` and downstream `parseColorHex` already falls back to `MaterialTheme.colorScheme.primary`. Smoke-tested on emulator: Add dialog renders 11 chips with Default first; selecting Default + creating a tracker stores null colorHex.
19. **GS-5 + F2 (HiltTestRunner)** — DONE in commit `7555bd6`. Custom `HiltTestRunner` (`androidTest/.../HiltTestRunner.kt`) extends `AndroidJUnitRunner` and overrides `newApplication` to `HiltTestApplication`; `testInstrumentationRunner` switched to `com.deltatime.HiltTestRunner` in `app/build.gradle.kts`. New `SwipeableTrackerRowTest` (4 cases) uses `createComposeRule()` + `performTouchInput { swipeRight()/swipeLeft() }` to drive the gestural row directly: idle swipeRight → `onStart`, idle swipeLeft → `onArchive`, running swipeLeft → `onStop`, running swipeRight → no-op. 5 instrumented tests total green on Pixel_8_API_34.
20. **§16 UX#14 NavigationRail** — DONE in commit `3ccc337`. `MainActivity.DeltaTimeApp` now reads `currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)` (600 dp). When true the bottom `NavigationBar` slot is suppressed and a side `NavigationRail` renders next to the NavHost in a Row. The rail's 5 items are wrapped in a `Column(verticalScroll(rememberScrollState()))` so all tabs stay reachable on a landscape phone where rail height (~411 dp) is shy of total item height (~400 dp + padding). Tab list extracted to top-level `NAV_TABS` constant; navigation logic factored into shared `navigateTab(navController, route)` helper so the NavigationBar / NavigationRail branches don't duplicate the popUpTo/launchSingleTop/restoreState block. Smoke-tested on Pixel_8_API_34: portrait shows bottom NavigationBar with all 5 tabs; forcing landscape via `settings put system user_rotation 1` swaps to a NavigationRail on the start edge (Cards/Timeline/Minimal/Dashboard visible, Gestural reachable via scroll). 60 unit tests still green.

21. **§16 UX#13 empty-state illustrations** — DONE in commit `2399479`. Shared `EmptyState(icon, title, actionLabel?, onAction?)` composable lives at `ui/components/EmptyState.kt`: renders a 96 dp `surfaceVariant`-tinted icon, an `onSurfaceVariant` `titleMedium` title, and an optional `FilledTonalButton` CTA, all centered on a `fillMaxSize()` `Column`. Wired into all 6 empty paths — `CardsScreen` / `MinimalScreen` / `GesturalScreen` (HourglassEmpty + "Create your first tracker"), `TimelineScreen` (Timeline + "Create your first tracker"), `DashboardScreen` (HourglassEmpty + "Create your first tracker", with vertical padding so the LazyColumn doesn't collapse it), `RecordHistorySheet` (History, no CTA — sheet is contextual). The previous five stub `Column` blocks all collapse into single `EmptyState(...)` calls. Smoke-tested on emulator (`pm clear` first to force the empty path): Cards renders a large hourglass + "No trackers yet" + "Create your first tracker" pill. Build + 60 unit tests still green.

22. **CD-6 + MN-5 + stale-doc sweep** — DONE in commit `a24529f`. CD-6: `CardsScreen.LazyColumn` gains an `item(key = "__cards_header__")` rendering `CardsHeader(trackerCount, runningCount)` — a `labelLarge` / `onSurfaceVariant` caption `N tracker(s) · M running` that fills the prior ~250 dp dead band above the first card. Pluralizes correctly. Verified on emulator at 1 and 2 trackers (`1 tracker · 1 running` → `2 trackers · 2 running`). MN-5: option (b) — pill `{page+1} of {trackers.size} · {name}` + dot row moved out of the bottom-pinned outer `Box.align(BottomCenter)` block and into the per-page centered `Column` after the hint text, so the whole composition (emoji / name / status pill / stats / hint / pager pill / dots) reads as one balanced centered block. Each page reads its own `page` parameter (instead of `pagerState.currentPage`) so both copies stay coherent during a swipe. Chevron + history slide-up lose their conditional `if (trackers.size > 1) 56.dp else 16.dp` bottom padding (now uniform `16.dp` since no bottom-pinned dots compete). Stale-doc sweep: stripped the four stale lines from `CLAUDE.md` (`navigation/Screen.kt` typed routes [deleted in B8], Kotlin Serialization 1.10.0 plumbing line [also B8], `plan.md` reference [file removed], "test directories still use `com.happypuppy.span`" [moved in B1]). Also fixed §16 inline status: items 13 and 14 were tagged `[NOT DONE]` but actually shipped in commits `2399479` and `3ccc337` — flipped to `[DONE]` with commit refs and Status Summary block updated to `Done (20)`. Build green; 60 unit tests still pass via `:app:testDebugUnitTest`. Smoke-tested debug APK on Pixel_8_API_34.

23. **CD-8 multi-select batch archive/delete** — DONE in commit `1594e41`. New bulk DAO queries on `TrackerDao`: `archiveTrackers(ids: List<Long>): Int` and `deleteTrackers(ids: List<Long>): Int`, both `WHERE id IN (:ids)`. Repository wrappers short-circuit on empty lists. `TrackerViewModel` gains `selectedIds: StateFlow<Set<Long>>` + `toggleSelection(id)` / `clearSelection()` / `archiveSelected()` / `deleteSelected()`; the bulk methods emit `"Archived N tracker(s)"` / `"Deleted N tracker(s)"` snackbars and auto-clear the set. `MainActivity` swaps the `TopAppBar` to a contextual variant when `selectedIds.isNotEmpty()`: title `"{N} selected"`, navigationIcon `Close` clears selection, actions `Archive` + `Delete` (delete opens a confirmation `AlertDialog` reading `"Delete N tracker(s)?"`). Container/title colors switch to `secondaryContainer` / `onSecondaryContainer` to make selection mode visually distinct. Hardware/gesture back clears selection via `BackHandler(enabled = selectionMode)`. `CardsScreen` long-press now calls `viewModel.toggleSelection` (replaces the prior `selectedTrackerId` open-management-sheet path); plain tap toggles selection while in selection mode (instead of toggling the tracker). Selected rows render a 2 dp `primary`-color `Modifier.border` (an opaque-fill `background` is hidden by `ElevatedCard`'s container color, so border is the only reliable highlight). Smoke-tested end-to-end on Pixel_8_API_34: long-press first card → top app bar swaps to "1 selected" with archive (download-arrow), delete (red trash), and close (X) icons; tap second card → "2 selected" + visible primary border on both rows; tap delete → confirmation `"Delete 2 tracker(s)?"` → confirm → `Deleted 2 tracker(s)` snackbar fires, list returns to empty state, top app bar reverts to default `DeltaTime / 0 running · 0 today`. Build green; 60 unit tests still pass via `:app:testDebugUnitTest`.

E3 / E4 / E7 (architecture / use-case rewrites) are the only outstanding items from the original audit, all explicitly deferred.

### Wave 1 (2026-09-12) - self-audit after the backlog was cleared

Baseline at session start: `assembleDebug testDebugUnitTest` green with 60 JVM tests; `lintDebug` FAILED on one error (`UnusedContentLambdaTargetStateParameter`, `TrackerCard.kt`). Environment note: `app/build.gradle.kts` sets `jvmToolchain(21)`, so the wrapper must run under a JDK 21 (`JAVA_HOME=/Users/guy/.gradle/jdks/eclipse_adoptium-21-aarch64-os_x.2/jdk-21.0.7+6/Contents/Home`); JDK 17 fails `hiltJavaCompileDebug` with `invalid source release: 21`. Not a repo change.

| Id | Title | Status |
|----|-------|--------|
| W1-1 | `StateIndicatorBadge` `AnimatedContent` ignored its target parameter: both the outgoing and incoming badge rendered the new state mid-transition, and lint flagged it as an error | DONE - `ca8b30f`. `targetState = state`, `contentKey` on the Idle/Running/Completed class so only real state changes animate, all visuals derived from the lambda's own target. `lintDebug` passes (0 errors). |
| W1-2 | 11 Kotlin deprecation warnings: `hiltViewModel()` moved to `androidx.hilt.lifecycle.viewmodel.compose`; `TrendingFlat` / `TrendingUp` / `NoteAdd` / `DirectionsRun` are directional and should be `Icons.AutoMirrored.*` | DONE - `08b760b`. Dependency swapped `hilt-navigation-compose` -> `hilt-lifecycle-viewmodel-compose` (same 1.3.0, same `hiltNavigationCompose` version ref). Re-add the navigation artifact only if a screen ever needs `hiltViewModel(backStackEntry)`. App sources compile warning-free. |
| W1-3 | Screen-level UI state in plain `remember {}` was lost on every rotation (the Activity has no `configChanges`, and the 600dp NavigationRail swap recreates it): open Add/Edit dialog plus typed name/emoji/color, Add Note text, theme picker, multi-select delete confirmation, Stop-all confirmation, management sheet and its sub-dialogs, Timeline tracker filter, Dashboard 7D/30D/All range and expanded row | DONE - `c686bf1`. Switched to `rememberSaveable` (all Bundle-saveable: Boolean, String, Int, Long?, enum, Set<Long>). Intentionally left transient: `TrackerManagementSheet.requestHistory` (one-shot trigger), `ActivityBarChart.animationTriggered` (animation only), `RecordHistorySheet.recordToDelete` (see W1-O3). No automated test: would need Compose `StateRestorationTester` under Robolectric, which the JVM suite is not wired for. |
| W1-4 | CD-8 selection API (`toggleSelection` / `clearSelection` / `archiveSelected` / `deleteSelected`) had no tests | DONE - `96ee6a4`. 7 new `TrackerViewModelTest` cases (mockk + Turbine, existing style). JVM suite 60 -> 67, all green. |

Open items found in Wave 1 (not fixed):

| Id | Title | Notes |
|----|-------|-------|
| W1-O1 | `todayRecords` goes stale across midnight | `TrackerRepository.getAllTrackers()` recomputes `todayBoundsMs(LocalDate.now())` only when `observeRecordCount()` emits. An app left open past midnight, or resumed the next day before any write, keeps yesterday's today-counts (Cards footer, app-bar subtitle, Dashboard Today card) until the next insert/update. Fix idea: `combine` with a midnight ticker flow, or re-trigger on lifecycle `ON_RESUME`. Testable through the existing pure `todayBoundsMs` / `mapTrackers` seams plus a fake DAO. |
| W1-O2 | `TimelineScreen` writes state during composition | `selectedTrackerId = null` in the `else` branch of `selectedTrackerId?.let { ... }` runs inside composition. Move into a `LaunchedEffect(trackers, selectedTrackerId)`. |
| W1-O3 | `RecordHistorySheet.recordToDelete` is not saveable | It holds a `TimestampRecord` (not Parcelable), so the record delete confirmation still drops on rotation. Store the record id (`Long?`) in `rememberSaveable` and look the record up from the collected list. |
| W1-O4 | Lint warnings (non-blocking, 33 total) | `DefaultLocale` on `String.format` in `formatDuration` (`TrackerCard.kt`); `UseKtx` `String.toColorInt()` in `ColorUtils.kt`; `RedundantLabel` on `<activity>` in the manifest; 7 unused template colors in `res/values/colors.xml` (`purple_200/500/700`, `teal_200/700`, `black`, `white`) - pre-existing dead resources, left in place per policy. Remaining warnings are newer-version notices for AGP / Gradle / libraries. |
| W1-O5 | AGP 9 migration flags in `gradle.properties` | `android.newDsl=false`, `android.builtInKotlin=false`, `android.defaults.buildfeatures.resvalues=true`, `android.r8.optimizedResourceShrinking=false` etc. all warn "will be removed in AGP 10"; the `org.jetbrains.kotlin.android` plugin is deprecated in favour of AGP built-in Kotlin. Build-config decision for the user; not touched. |
| W1-O6 | Template test boilerplate | `ExampleUnitTest` and `ExampleInstrumentedTest` are still the project-template stubs. Harmless; delete if desired. |

### Next session - pick up here

1. Baseline (JDK 21 required): `JAVA_HOME=/Users/guy/.gradle/jdks/eclipse_adoptium-21-aarch64-os_x.2/jdk-21.0.7+6/Contents/Home ./gradlew assembleDebug testDebugUnitTest lintDebug`. Expected: BUILD SUCCESSFUL, 67 JVM tests, lint 0 errors.
2. Next wave is **Wave 2**. Suggested order: W1-O1 (midnight staleness - the only real data bug found; write the repository test first), then W1-O2 and W1-O3 (small Compose correctness fixes), then the W1-O4 lint sweep.
3. Still deferred: E3 / E4 / E7 (architecture / use-case rewrites). W1-O5 needs a user decision before anyone touches `gradle.properties`.

---

## 1. Project Overview

DeltaTime is a single-module Android app that measures elapsed time between discrete tap events, letting users track recurring activities (runs, commutes, waits). The tech stack is Kotlin 2.3.20, Jetpack Compose (BOM 2026.03.01), Material 3, Room 2.8.4, Hilt 2.59.2, DataStore 1.2.1, Navigation Compose 2.9.7 (string-based routes), and Kotlin Serialization 1.10.0. The project is a single `:app` module containing data, domain, and UI packages co-located in the same Gradle module, with no KMP targets. It is an early-stage, single-developer project that has a solid foundation but needs several correctness, completeness, and maintainability improvements before it is production-ready.

---

## 2. Architecture and Module Structure

### Issues

**No use-case layer despite the plan calling for one.** `plan.md` describes `RecordTimestampUseCase`, `GetTrackerStatsUseCase`, and `GetAllTrackersUseCase`, but the domain layer contains only models. Business logic (state derivation, average calculation, today-count computation) lives directly in `TrackerRepository`. When the ViewModel needs a new derived value it either re-derives it inline or reaches into the repository, which over time will accumulate complexity there.

Recommendation: Extract at minimum a `GetAllTrackersWithStatsUseCase` that owns the `combine()` + mapping logic currently at `TrackerRepository.kt:28-79`, leaving the repository focused on storage operations.

**The domain model imports a Compose type.** `domain/model/Tracker.kt:4` imports `androidx.compose.ui.graphics.Color`. Domain models must not depend on UI frameworks. This prevents the domain from being tested on the JVM without Compose, and would block any future KMP target.

```kotlin
// Before (domain/model/Tracker.kt)
import androidx.compose.ui.graphics.Color
data class Tracker(
    ...
    val color: Color?,
    ...
)

// After
data class Tracker(
    ...
    val colorHex: String?,   // keep raw string; resolve to Color in the UI layer
    ...
)
```

The same applies to `domain/model/TimelineEvent.kt:4` which also imports `androidx.compose.ui.graphics.Color`.

**`ThemeMode` enum lives in the data layer.** `data/repository/ThemePreferencesRepository.kt:14` declares `enum class ThemeMode { SYSTEM, LIGHT, DARK }`. This is a domain/UI concept. It should be in `domain/model/` or `ui/theme/` so the data layer does not leak presentation concerns.

**Single-module layout is fine at this scale** but there are no convention plugins or buildSrc/included-build helpers. Not a problem now, but worth noting if the project grows.

---

## 3. Dependency Injection

### Issues

**`TrackerRepository` is `@Singleton` but is not bound to an interface.** `data/repository/TrackerRepository.kt:23`. There is no `ITrackerRepository` abstraction. All callers (`TrackerViewModel`) depend on the concrete class. This makes it impossible to swap in a fake or in-memory implementation in tests without a full Hilt test component.

```kotlin
// Introduce an interface
interface TrackerRepository {
    fun getAllTrackers(): Flow<List<Tracker>>
    suspend fun createTracker(...): Long
    // ...
}

// Rename current class
class TrackerRepositoryImpl @Inject constructor(...) : TrackerRepository
```

**`ThemePreferencesRepository` is constructed with a raw `Context`.** `di/DatabaseModule.kt:42-46`. This works, but passing `Context` directly and then using it to access DataStore via the property delegate (`Context.dataStore`) means the repository owns the DataStore lifecycle and cannot be easily tested without an Android context. Prefer injecting a `DataStore<Preferences>` directly so the module owns the DataStore construction and the repository is context-free.

**DAO providers in `DatabaseModule` are missing `@Singleton`.** `di/DatabaseModule.kt:31` and `di/DatabaseModule.kt:37`. `provideTrackerDao` and `provideTimestampRecordDao` have no scope annotation, which means Hilt will create new DAO instances per injection point. Room DAOs are lightweight and thread-safe, so this is not a correctness bug, but applying `@Singleton` is consistent and avoids confusion.

---

## 4. Presentation Layer (Compose + ViewModels)

### Issues

**ViewModel is passed as a parameter directly into composables.** Throughout the codebase, composable functions accept `TrackerViewModel` as a parameter (e.g., `CardsScreen.kt:56`, `RecordHistorySheet.kt:28`, `TrackerManagementSheet.kt:434`). The idiomatic pattern is to pass only the state and callbacks (lambdas) that each composable needs. Passing the ViewModel ties the composable to a specific ViewModel type and prevents preview/testing without a real ViewModel instance.

```kotlin
// Before (CardsScreen.kt:56)
@Composable
fun CardsScreen(viewModel: TrackerViewModel = hiltViewModel(), ...)

// After
@Composable
fun CardsScreen(
    trackers: List<Tracker>,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    // ...
)
// Hoisted at nav entry point only
```

**`RecordHistorySheet` calls `viewModel.getRecordsForTracker()` inside the composable body.** `RecordHistorySheet.kt:31`. Calling a method that returns a new `Flow` on every recomposition and immediately collecting it is fragile. If recomposition races with collection the flow subscription can be recreated unnecessarily. This should be a `StateFlow` exposed from the ViewModel, or the sheet should receive records as a parameter.

**`stopAll()` in the ViewModel iterates `trackers.value` and issues N sequential `stopTracker` calls.** `TrackerViewModel.kt:143-150`. Each call is a separate coroutine launch with a database write. If N is large, this creates N coroutines. A single repository method `stopAllRunningTrackers()` would be cleaner and allows the database transaction to be atomic.

**Snackbar message collection uses `LaunchedEffect(Unit)` which restarts on configuration change.** `MainActivity.kt:66-74`. `LaunchedEffect(Unit)` is re-entered each time `DeltaTimeApp` is recomposed from scratch (e.g., theme change triggers full recomposition). The `Channel`-based approach is correct for one-shot events, but consider using `LaunchedEffect(viewModel)` as the key, which is stable across recompositions.

**`NavigationBarItem` passes `null` for `contentDescription`.** `MainActivity.kt:118`. Bottom nav icons have no content description, making them inaccessible to TalkBack users (see also Section 12).

**No MVI or clear unidirectional data flow.** The ViewModel exposes `StateFlow` for data and a `Channel` for events, which is a reasonable MVVM pattern. However, UI state for dialogs (`showAddDialog`, `selectedTrackerId`, `fabExpanded`, etc.) is scattered across individual composables using `remember`. If any of these need to survive process death or be reflected in deep links, they cannot. Moving persistent dialog state into the ViewModel and out of local `remember` would be a meaningful improvement for the Cards and Gestural screens.

---

## 5. Data Layer

### Issues

**`getAllTrackers()` loads all records into memory on every emission.** `TrackerRepository.kt:29-30`. `timestampRecordDao.getAllRecords()` returns a `Flow<List<TimestampRecordEntity>>` that emits the entire `timestamp_records` table. For a user with many records across many trackers, this `combine()` will re-process every record every time any record changes. A Room `@Query` joining the two tables, or per-tracker summary queries (count, average, last record), would scale much better.

```sql
-- Example: get last completed record per tracker in one query
SELECT t.*, r.deltaDurationMs as lastDelta, r.startTimestamp as lastStart
FROM trackers t
LEFT JOIN (
    SELECT trackerId, deltaDurationMs, startTimestamp,
           ROW_NUMBER() OVER (PARTITION BY trackerId ORDER BY startTimestamp DESC) as rn
    FROM timestamp_records WHERE endTimestamp IS NOT NULL
) r ON r.trackerId = t.id AND r.rn = 1
WHERE t.isArchived = 0
```

**Tracker state derivation is duplicated.** `TrackerRepository.kt:38-49` and `TrackerRepository.kt:87-96` contain near-identical logic for deriving `TrackerState` from records. `getTrackerById` is a separate code path that duplicates the mapping from `getAllTrackers`. Extract a private `fun buildTrackerState(runningRecord, completedRecords)` function.

**`averageDelta` silently truncates double to Long.** `TrackerRepository.kt:52-54`:

```kotlin
val avgMs = completedRecords.mapNotNull { it.deltaDurationMs }.average()
avgMs.toLong().milliseconds  // loses sub-millisecond precision; also NaN if list is empty after filter
```

`average()` returns `Double.NaN` if the list is empty (which cannot happen here because of the outer `if`, but the pattern is fragile). Prefer explicit safe computation.

**`getCompletedRecords` has a default `limit = 10` baked into the DAO.** `TimestampRecordDao.kt:33`. `getAllTrackers()` in the repository uses this for average calculation, but when fewer than 10 records exist the limit is fine; when more exist, the average is only over the last 10. The CLAUDE.md says `completedRecords` is used for average - but the DAO silently caps at 10. This will produce incorrect averages once a tracker has more than 10 records.

- For `updateLastRecordNote` (which only needs 1), pass `limit = 1`.
- For `getTrackerById` average computation, remove the limit or use a dedicated aggregate query.

**`TrackerRepository.parseColor` catches the base `Exception` type.** `TrackerRepository.kt:241-246`. Catching `Exception` instead of `IllegalArgumentException` hides unexpected failures. Use the specific exception type.

**No database migration strategy.** `DeltaTimeDatabase.kt:16` has `exportSchema = false`. This prevents migration testing. Set `exportSchema = true`, commit the schema JSON to source control, and write a migration when schema changes occur.

**`TrackerEntity.createdAt` defaults to `System.currentTimeMillis()` at construction time.** This is fine, but the default is evaluated when the object is created, not when it is written to the database, which can be surprising if instances are created before insertion. The current code does not cache entities before insertion, so it is safe in practice.

---

## 6. Concurrency and Coroutines

### Issues

**`stopAll()` issues N database writes sequentially in a loop.** `TrackerViewModel.kt:144-149`. Each `repository.stopTracker(tracker.id)` call is a `suspend fun` inside a single `viewModelScope.launch`. They run sequentially (one after another). For a user with many running trackers this will block the coroutine for the sum of all write latencies. A single repository method wrapping all stops in one transaction would be correct.

**`startTracker` and `stopTracker` have no mutual exclusion.** `TrackerRepository.kt:157-180`. Both functions read the current running record and then write, with no transaction wrapping the check-then-act. On a fast device this is unlikely to cause issues, but two rapid taps can race. Wrap each in a `@Transaction`-annotated suspend function or use a per-tracker `Mutex`.

**`ThemePreferencesRepository` is called correctly.** DataStore operations are wrapped in `viewModelScope.launch` in the ViewModel and the repository uses `edit` correctly. No issues here.

**All coroutines use `viewModelScope` with its default dispatcher (Main).** Repository calls are `suspend` and Room and DataStore use their own dispatchers internally. However, `System.currentTimeMillis()` is called inside `stopTracker` on whatever dispatcher invokes it - this is fine but worth noting if the function is ever called off the main thread.

**Live timers use `while(true) { delay(1.seconds) }` inside `LaunchedEffect`.** `TrackerCard.kt:137-142`, `GesturalScreen.kt:287-293`, `MinimalScreen.kt:124-130`. This is the correct Compose pattern for polling and cancels automatically when the effect leaves composition. No issues, but note that multiple running trackers will each have their own 1-second ticker. A shared `ticker` flow at the ViewModel level (e.g., `tickerFlow = flow { while(true) { emit(Unit); delay(1.seconds) } }`) would reduce timer overhead for many concurrent running trackers.

---

## 7. Error Handling

### Issues

**No `Result` wrapper or typed errors anywhere.** Repository `suspend` functions throw exceptions on failure (Room will throw on constraint violation, DataStore will throw on IO error). The ViewModel wraps calls in `viewModelScope.launch` with no `try/catch`, so any database exception will crash the app silently (the coroutine is cancelled but no user-visible error is shown). At minimum, critical writes should be wrapped:

```kotlin
// ViewModel
fun createTracker(name: String, ...) {
    viewModelScope.launch {
        try {
            repository.createTracker(name, ...)
            _userMessage.send("Created \"$name\"")
        } catch (e: Exception) {
            _userMessage.send("Failed to create tracker")
        }
    }
}
```

**`parseColor` in the repository swallows all exceptions.** `TrackerRepository.kt:241-246`. It returns `null` on failure, which the UI silently ignores (fallback to `MaterialTheme.colorScheme.primary`). This is acceptable for color parsing, but the broad `catch (e: Exception)` should be narrowed to `IllegalArgumentException`.

**`ThemeMode.valueOf` is wrapped in a try/catch.** `ThemePreferencesRepository.kt:26-29`. This is good defensive coding. No issue.

**User messages are positive-only strings.** The `_userMessage` channel is used exclusively for success confirmations ("Created", "Deleted", "Archived"). There is no error path that surfaces a failure message to the user.

---

## 8. Testing

### Issues

**Test directories use the old scaffold package `com.happypuppy.span`.** `app/src/test/java/com/happypuppy/span/ExampleUnitTest.kt:1` and `app/src/androidTest/java/com/happypuppy/span/ExampleInstrumentedTest.kt:1`. The instrumented test asserts `packageName == "com.happypuppy.span"` which will fail on the current `com.deltatime` build. These are placeholder scaffold tests that have never been updated.

**Zero meaningful test coverage.** There are no tests for:
- `TrackerRepository` (the most complex class in the codebase, with duplicated logic and subtle bugs like the 10-record average cap)
- `TrackerViewModel` (state flow emissions, `stopAll` behavior)
- `formatDuration` utility
- Timeline grouping logic in `getTimelineEvents()`

Recommended test additions in priority order:
1. Unit test `formatDuration` in `TrackerCard.kt:213` - pure function, trivial to test
2. Unit test `TrackerRepository` using an in-memory Room database with `allowMainThreadQueries()`
3. Unit test `TrackerViewModel` using `Turbine` for Flow assertions and a fake repository
4. Instrumented test for basic tab navigation

**No test dependencies for ViewModel testing.** `app/build.gradle.kts:80-88` has only `junit` and Espresso. `kotlinx-coroutines-test`, `turbine`, and `mockk` (or `kotlin-test-mock`) are absent.

**No Hilt test support dependencies.** `hilt-android-testing` and the Hilt test runner are absent from the build file, making it impossible to write Hilt-integrated tests without adding them.

---

## 9. Build and Gradle

### Issues

**`isMinifyEnabled = false` in release builds.** `app/build.gradle.kts:27`. Release APKs ship unminified and unobfuscated. For a production app, R8 should be enabled. The default Proguard file is already referenced (line 28-30), so enabling requires only `isMinifyEnabled = true` and `isShrinkResources = true`.

**`exportSchema = false` on the Room database.** `DeltaTimeDatabase.kt:17`. This disables schema export and migration file generation. If the schema ever changes without a migration, the database will crash on existing installs. Recommended: `exportSchema = true` and add the schema export directory to build config.

**No `@Suppress("UnstableApiUsage")` or explicit opt-in for `ExperimentalMaterial3Api` at the module level.** Multiple screens use `@OptIn(ExperimentalMaterial3Api::class)` individually (e.g., `CardsScreen.kt:54`, `GesturalScreen.kt:40`). This is fine but inconsistent - some composables are missing the annotation. Consider adding `freeCompilerArgs += ["-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"]` to the compile options if the project intends to use experimental APIs broadly.

**KSP version `2.3.3` does not match Kotlin `2.3.20`.** `libs.versions.toml:15` (`ksp = "2.3.3"`) vs. `libs.versions.toml:2` (`kotlin = "2.3.20"`). The KSP version prefix must match the Kotlin version exactly (`2.3.20-x.x.x`). This may cause a build warning or failure. The correct entry would be something like `ksp = "2.3.20-1.0.31"` depending on the available KSP release for that Kotlin version.

**`material-icons-extended` is pinned to `1.7.8` outside the BOM.** `libs.versions.toml:6`. The Compose BOM manages `material-icons-extended` versions. Using a hardcoded version may cause mismatches. Remove the explicit `version.ref` and let the BOM manage it:

```toml
# Before
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended", version.ref = "materialIconsExtended" }

# After
androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }
```

**`androidx-lifecycle-runtime-ktx` is declared redundantly.** `app/build.gradle.kts:77` adds `lifecycle-runtime-ktx` explicitly in addition to `lifecycle-runtime-compose` (line 76), which already pulls in lifecycle runtime. The duplicate adds no functionality.

**No convention plugins or buildSrc.** Not a problem for a single-module project, but the project would benefit from extracting compile SDK, Java toolchain, and compose settings into a shared convention if modules are added later.

**`gradle.properties` was not reviewed** - ensure `org.gradle.parallel=true` and `org.gradle.caching=true` are set for faster local builds.

---

## 10. Performance

### Issues

**`rememberInfiniteTransition` created inside `LazyColumn items`.** `CardsScreen.kt:106-118`. An `InfiniteTransition` is created for every running tracker on every recomposition. Because it is inside a `LazyColumn` item with `key = { it.id }`, it will be re-created when items are scrolled off and back on screen, causing a visual restart of the pulse animation. Hoist the transition above the items block or move it inside `TrackerCard`.

**`ActivityBarChart` calls `forEach` inside a `@Composable` function without `key`.** `DashboardScreen.kt:238`. The `trackers.forEach` loop inside the `Canvas` parent creates composable nodes without stable keys, preventing Compose from identifying which items changed across recompositions. Use `LazyColumn` with `items(..., key = { it.id })` or at least a `key(tracker.id)` block.

**`DeltaTimeTheme` always passes `dynamicColor = true` by default, but is called from `MainActivity` without that parameter.** `Theme.kt:36-57`. Dynamic color requires `Build.VERSION.SDK_INT >= S` check at runtime, which is already present. Performance is fine, but note that the dark/light override from `ThemeMode` cannot override dynamic color on Android 12+ because of the precedence order: dynamic color wins over `DarkColorScheme`/`LightColorScheme`. Users who select "Dark" on Android 12+ will still see dynamic color. This is a logic bug, not just a performance issue (see Section 11 in context of Section 4).

Actually, reviewing the theme code more carefully: `MainActivity.kt:58-62` passes `darkTheme` to `DeltaTimeTheme`, and `Theme.kt:41-49` checks `dynamicColor` first. When dynamic color is enabled and the SDK is >= S, the `darkTheme` parameter is still respected (it selects between `dynamicDarkColorScheme` and `dynamicLightColorScheme`). So the behavior is correct - dynamic color adapts to dark mode. No bug here; disregard.

**`Tracker` domain model carries `averageDelta` and `todayRecords` as pre-computed fields.** This means they are re-computed in the `combine()` lambda on every database emission, even when unrelated records change. For a tracker with 10,000 records, the average recalculation on every timestamp insert would be O(N). Move aggregate queries to SQL (`AVG()`, `COUNT()` with date filter) to shift computation to the database engine.

**`material-icons-extended` is a large dependency (~12 MB).** `app/build.gradle.kts:49`. This is acceptable for development but adds significantly to APK size. If a subset of icons is sufficient, consider copying the needed SVG paths as custom `ImageVector` definitions.

---

## 11. Security

### Issues

**No network access.** The app does not request `INTERNET` permission and has no Ktor/Retrofit dependencies. No network security concerns apply.

**`android:allowBackup="true"` in the manifest with empty backup rules.** `AndroidManifest.xml:8` and `res/xml/backup_rules.xml`. Auto-backup is enabled but no include/exclude rules are specified, so the Room database and DataStore preferences will be backed up to Google Drive by default. The tracker data is non-sensitive (local timing data), so this is probably fine, but the `data_extraction_rules.xml` and `backup_rules.xml` files contain only commented-out placeholder text. If user data should not be cloud-backed (e.g., for privacy), set `android:allowBackup="false"` or add explicit exclusion rules.

**No secrets in the codebase.** No API keys, tokens, or credentials were found. Clean.

**Hardcoded color hex strings in UI code.** `CardsScreen.kt:305-314`, `GesturalScreen.kt:221-222`. Raw hex strings like `"#F44336"` and `Color(0xFF4CAF50)` are scattered through UI files. This is not a security issue but a maintainability one - if Material You dynamic color is ever fully adopted, these would be orphaned.

---

## 12. Accessibility and UX

### Issues

**Navigation bar icons have no `contentDescription`.** `MainActivity.kt:118` passes `null` for every `NavigationBarItem` icon. Screen reader users cannot identify which tab they are on. Add descriptions: `contentDescription = "$label tab"`.

**Interactive elements in `TimelineEventRow` use only `.clickable` without a semantic role.** `TimelineScreen.kt:226`. Adding `Modifier.semantics { role = Role.Button }` (or using `Surface(onClick = ...)` instead of `Box + clickable`) would give accessibility services the correct hint.

**`TrackerCard` uses `combinedClickable` without `onLongClickLabel`.** `TrackerCard.kt:47-50`. TalkBack announces "long press" without context. Adding `onLongClickLabel = "Open options"` helps users understand the gesture.

**`ColorChip` has no content description.** `CardsScreen.kt:406-428`. Color selection chips are `Surface(onClick = ...)` with no text or `contentDescription`. Screen reader users cannot identify or select colors.

**The `MinimalScreen` full-screen tap target is a 2000dp ripple with `bounded = false`.** `MinimalScreen.kt:142`. This is intentional for the zen/minimal UX, but the long-press action (`showAddDialog = true`) has no hint label, making it undiscoverable for accessibility users.

**No large-screen or foldable support.** The five tabs are all single-pane vertical lists. On tablets or foldables, a two-pane layout (list + detail) using `material3.adaptive` (already a dependency at `app/build.gradle.kts:48`) would significantly improve the UX. `Screen.kt:13` already defines `TrackerDetail(trackerId)` as a route stub but it is never navigated to.

**`DashboardScreen.SummaryCard` has a fixed `width = 160.dp`.** `DashboardScreen.kt:183`. On small screens (360dp wide) with three cards and `horizontalArrangement = Arrangement.spacedBy(12.dp)`, the third card may be clipped. Use `weight(1f)` or `fillMaxWidth()` inside the `FlowRow` instead.

---

## 13. Code Quality

### Issues

**`Screen.kt` is dead code.** `ui/navigation/Screen.kt` defines a sealed class with `@Serializable` annotations, but the actual `NavHost` in `MainActivity.kt:122-147` uses plain string literals (`"cards"`, `"timeline"`, etc.). The `Screen` class is never referenced. This is explicitly documented in `CLAUDE.md` ("A typed Screen sealed class exists... but is not wired into the actual NavHost"). It should either be wired in (the right fix) or deleted.

**Color parsing duplicated between `TrackerRepository` and `CardsScreen`.** `TrackerRepository.kt:241-246` contains `parseColor()`. `CardsScreen.kt:412-416` (inside `ColorChip`) contains an identical inline try/catch to parse a hex color. Extract this to a shared `parseColorHex(hex: String): Color?` top-level function in a `ui/utils/` or `common/` file.

**`AddTrackerDialog` and `EditTrackerDialog` are nearly identical.** `CardsScreen.kt:290-404` and `CardsScreen.kt:611-728`. Both contain the same `colorOptions` list, the same `Row` of `ColorChip` elements split 5/5, and the same field layout. The only differences are the title ("Create" vs "Edit") and the initial values. Extract a shared `TrackerFormDialog` composable with a `title: String` and `initialValues: TrackerFormState` parameter.

**`colorOptions` list is defined three times.** `CardsScreen.kt:305-316` (in `AddTrackerDialog`), `CardsScreen.kt:619-630` (in `EditTrackerDialog`). Extract to a top-level `val` or companion object constant.

**`formatDuration` uses `String.format` with Java printf format strings.** `TrackerCard.kt:213-222`. This is fine functionally but could use Kotlin string templates with padding for clarity. Minor style issue.

**`hiltViewModel()` default parameter on non-entry-point composables.** Several composables like `TrackerManagementSheet.kt:435` and screen composables declare `viewModel: TrackerViewModel = hiltViewModel()` as a default. This creates an implicit dependency on Hilt at the composable call site, making the composable harder to preview and test. Only the top-level entry composable (e.g., `CardsScreen` when registered in the `NavHost`) should call `hiltViewModel()`; children should receive the ViewModel or its extracted state/callbacks as parameters.

**Unused `getAllRunningRecords()` in `TimestampRecordDao`.** `TimestampRecordDao.kt:15-17`. This query is never called from any repository method. Either use it (e.g., to drive a global "running" indicator in the top bar) or delete it.

**`getRecordsForTracker` is defined on both the DAO and the ViewModel.** `TrackerViewModel.kt:91-93` exposes `getRecordsForTracker(trackerId)` which directly delegates to the repository. Callers (`RecordHistorySheet`) then collect it inline. This is a flow that starts on every call and does not benefit from `stateIn`, meaning the underlying Room query is recreated on each call. Consider caching this as a `StateFlow` per selected tracker or restructuring `RecordHistorySheet` to receive records as a parameter.

---

## 14. Quick Wins vs. Larger Refactors

### Quick Wins (S - hours)

| # | Item | Priority | Effort |
|---|------|----------|--------|
| QW1 | Fix test package names (`com.happypuppy.span` -> `com.deltatime`) and fix the instrumented test assertion | P0 | S |
| QW2 | Add `contentDescription` to all `NavigationBarItem` icons in `MainActivity.kt:118` | P0 | S |
| QW3 | Narrow `catch (e: Exception)` to `catch (e: IllegalArgumentException)` in `TrackerRepository.parseColor` | P1 | S |
| QW4 | Extract `colorOptions` list to a top-level constant and remove the two duplicate definitions in `CardsScreen.kt` | P2 | S |
| QW5 | Remove `androidx-lifecycle-runtime-ktx` duplicate from `app/build.gradle.kts:77` | P2 | S |
| QW6 | Set `@Singleton` on `provideTrackerDao` and `provideTimestampRecordDao` in `DatabaseModule.kt` | P2 | S |
| QW7 | Fix `material-icons-extended` to use BOM-managed version (remove `version.ref`) | P2 | S |
| QW8 | Fix KSP version in `libs.versions.toml` to match Kotlin version (`2.3.20-x.x.x`) | P0 | S |
| QW9 | Set `exportSchema = true` on `DeltaTimeDatabase` and configure schema export directory in build file | P1 | S |
| QW10 | Add `onLongClickLabel` to `TrackerCard.combinedClickable` | P2 | S | [DONE] `4652cb8` |
| QW11 | Add `contentDescription` to `ColorChip` surfaces in `CardsScreen.kt` | P2 | S | [DONE] `4652cb8` |
| QW12 | Delete or wire in `ui/navigation/Screen.kt` (currently dead code) | P1 | S |

### Medium Refactors (M - half to one day)

| # | Item | Priority | Effort |
|---|------|----------|--------|
| M1 | Remove `androidx.compose.ui.graphics.Color` from domain models (`Tracker.kt`, `TimelineEvent.kt`); store `colorHex: String?` in domain and resolve to `Color` in the repository mapping or UI layer | P0 | M |
| M2 | Move `ThemeMode` enum out of the data layer into domain or UI | P1 | M |
| M3 | Extract `TrackerFormDialog` from the duplicate `AddTrackerDialog` / `EditTrackerDialog` composables | P1 | M |
| M4 | Add `try/catch` (or a `Result` wrapper) around all ViewModel `launch` blocks that call the repository, and surface errors via `_userMessage` | P0 | M |
| M5 | Replace the 10-record-limit average bug: remove the `limit = 10` default in `getCompletedRecords` and use a dedicated aggregate `@Query` for averages | P0 | M |
| M6 | Add `testImplementation` dependencies: `kotlinx-coroutines-test`, `turbine`, and at minimum write tests for `formatDuration`, `TrackerRepository` (in-memory Room), and `TrackerViewModel` | P1 | M |
| M7 | Refactor composable signatures to accept state + lambdas instead of `TrackerViewModel` (start with `RecordHistorySheet` and `TrackerManagementSheet`) | P1 | M |
| M8 | Introduce `ITrackerRepository` interface and update Hilt binding; create a `FakeTrackerRepository` for tests | P1 | M |
| M9 | Replace `LaunchedEffect(Unit)` snackbar collector in `MainActivity` with `LaunchedEffect(viewModel)` | P2 | M |
| M10 | Wire `Screen` typed routes into `NavHost` using Navigation Compose's `@Serializable` typed routes (Nav Compose 2.8+ supports this natively) | P1 | M |

### Larger Refactors (L - multiple days)

| # | Item | Priority | Effort |
|---|------|----------|--------|
| L1 | Replace `getAllTrackers()` repository implementation: use SQL aggregate queries instead of loading all records into memory and computing averages in Kotlin. This is needed for correctness (current average is capped at 10) and performance at scale. | P0 | L |
| L2 | Extract use-case classes (`GetAllTrackersUseCase`, `ToggleTrackerUseCase`, `StopAllTrackersUseCase`) from repository business logic; the repository should only do storage operations | P1 | L |
| L3 | Add two-pane adaptive layout for large screens using the already-imported `material3.adaptive` library, navigating to `Screen.TrackerDetail` as the detail pane | P2 | L |
| L4 | Enable R8 minification for release builds and add the required Hilt and Room Proguard rules | P1 | L |
| L5 | Add per-tracker `Mutex` or `@Transaction` to prevent `startTracker`/`stopTracker` races under rapid taps | P2 | L |

---

### Summary of P0 Issues

1. **Domain models import Compose types** (`Tracker.kt:4`, `TimelineEvent.kt:4`) - blocks testability and future platform portability. Fix: store `colorHex: String?` in domain, resolve to `Color` at the UI boundary.

2. **Average calculation is silently capped at 10 records** due to `getCompletedRecords(trackerId, limit = 10)` being used in `getTrackerById` - this produces incorrect statistics once any tracker exceeds 10 completed records. Fix: use a SQL `AVG()` aggregate query.

3. **No error handling in ViewModel `launch` blocks** - any Room or DataStore exception silently crashes the coroutine with no user feedback and no logging. Fix: wrap all repository calls in `try/catch` and emit error messages via `_userMessage`.

---

## 15. UX/UI Scan (Live Audit)

Live audit performed on Pixel 8 API 34 emulator (1080x2400, 420dpi, Android 14), `app-debug.apk` from current branch, on 2026-04-28. Both light and dark themes captured. Three trackers with 36 total records, one of which has been "Running" for ~152 days (`3657:13:36`) — useful for surfacing duration overflow.

Each bottom-nav tab is treated as its own iteration of the app, since the project description in `CLAUDE.md` ("five-tab structure is for A/B testing different UX approaches with shared business logic") makes them parallel product variants. Findings are grouped per tab. Shared chrome (top bar, bottom nav, dialogs, sheets, theme switcher, status bar, FAB framing) is collected in §15.0.

Screenshots are stored at `/tmp/deltatime-uxui-scan/light/` (filenames preserved verbatim below) and layout JSON dumps at `/tmp/deltatime-uxui-scan/layouts/`. Severity uses the same P0/P1/P2 scale as §1-14.

This section *complements* §4 (presentation), §10 (perf), §11 (security/theme), §12 (a11y); it does not re-litigate. Where overlap exists, a back-reference is given.

---

### 15.0 Shared chrome (across all tabs)

**C-1 [P0] [DONE] Status bar icons unreadable in light theme.** `MainActivity.kt:38` calls `enableEdgeToEdge()` but no `SystemBarStyle` is configured for the light scheme, so the system status bar keeps light-on-light icons (clock, wifi, battery near-invisible against the pinkish-purple tonal background). Visible top of every light screenshot, e.g. `04-cards-light.png`, `04-dashboard-light.png`. Fix: pass `SystemBarStyle.auto(...)` to `enableEdgeToEdge` and read `darkTheme` to choose foregrounds — or use `WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme` after the theme resolves.

**C-2 [P0] [DONE] Duration formatting overflows silently for long sessions.** Running pill on Cards reads `Running 3657:13:36` (152 days, 9 hours); Gestural shows the same number even more prominently as the focal element of the running card. `formatDuration()` in `TrackerCard.kt:213-222` returns `H:MM:SS` with no day unit and no width clamp. The colon-separated hours can grow to 5+ digits and crowd surrounding labels. See `02-cards-populated-dark.png`, `02-gestural-populated-dark.png`. Fix: when total ≥ 24h, format as `Nd Hh` (e.g. `152d 9h`); otherwise keep `H:MM:SS`. Apply consistently to `GesturalScreen.kt`, `MinimalScreen.kt`, `TimelineScreen.kt`, and the running pill in `TrackerCard.kt`.

**C-3 [P0] [DONE] Color chips in Add Tracker dialog have no `contentDescription`.** Layout dump of `06-add-dialog.json` shows ten clickable `Surface` nodes with no `text` and no `content-desc`. TalkBack users cannot identify or pick a color. See `06-add-dialog-custom.png`, where the chips render as nameless squares. File: `CardsScreen.kt:406-428`. Confirms §12 finding code-side; this entry is the live evidence. Fix: `Modifier.semantics { contentDescription = colorName }` plus a visible color-name tooltip on long-press.

**C-4 [P0] [DONE] FAB occludes the last item of every list-based tab.** The shared FAB sits at ≈(964, 1948) on the 1080x2400 viewport — directly over content rows. Visible in `02-dashboard-populated-dark.png` (clips the second tracker card under "Trackers"), `02-timeline-populated-dark.png` (clips the right column of the bottom-most timeline rows), and `04-cards-light.png` (acceptable here only because list is short). Fix: add `contentPadding = PaddingValues(bottom = 88.dp)` to every `LazyColumn` rendering tracker/event content. `Scaffold` only inserts top/bottom-bar insets; FAB padding must be added explicitly.

**C-5 [P1] [DONE] Nested bottom sheets stack visually instead of replacing.** Long-press on a tracker card opens `TrackerManagementSheet`. Tapping "View history" inside that sheet opens `RecordHistorySheet` *on top of* the management sheet — `08-record-history-sheet.png` shows both visible at once with the management sheet dimmed but still occupying the upper half of the screen. Result is dual-sheet confusion. Fix: dismiss `TrackerManagementSheet` *before* opening `RecordHistorySheet`. Files: `CardsScreen.kt:432+` for the sheet host, `TrackerManagementSheet.kt` for the "View history" action.

**C-6 [P1] [DONE] Bottom nav selected-pill barely distinguishable in dark mode.** `02-cards-populated-dark.png` — selected "Cards" tab has only a faint surfaceVariant pill behind the icon. Without the label being bold, sighted users in dark mode have to look twice. Fix: increase `indicatorColor` opacity, or set `selectedIconColor` to primary instead of onSurface.

**C-7 [P1] [DONE] Minimal tab icon (`RadioButtonUnchecked`) reads as "no selection".** `MainActivity.kt:101`. The same empty circle is universally used for "unchecked option" in lists. Choose a more distinctive glyph (e.g. `Icons.Rounded.CenterFocusStrong`, `Icons.Rounded.Adjust`, or `Icons.Rounded.Brightness1`).

**C-8 [P1] Top app bar wastes ≈270dp horizontal between title and theme button.** `MainActivity.kt:80-95`. Acceptable, but a subtitle showing "N running · M today" (or a small total-time chip) would put that real estate to work without disturbing the 5-tab navigation pattern.

**C-9 [P1] Add Tracker dialog: emoji is a free-text field with no picker.** `06-add-dialog-custom.png` shows "Emoji (optional)" as a plain `TextField`. Users must know how to invoke the system emoji keyboard or paste from elsewhere. File: `CardsScreen.kt:290-404`. Fix: bundle a chip strip of common activity emojis (🏃 🚇 ☕ 💼 🍽 🛌 etc.), or open the system emoji picker via `EmojiPickerView` (androidx.emoji2).

**C-10 [P1] Hardcoded color palette ignores Material You.** The same 10 Material 500 hex values are used regardless of system wallpaper. On the light scheme captured here (pink-tinted dynamic surface), the `#F44336` red and `#E91E63` pink swatches sit in the same hue family as the surface and visually flatten. Files: `CardsScreen.kt:305-314` and `GesturalScreen.kt:221-222` (already noted code-side in §11). Fix: derive palette from `MaterialTheme.colorScheme` tonal spots (primary/secondary/tertiary at tones 30/50/70/90), or expose a "default" tile that re-uses primary.

**C-11 [P1] [DONE] Snackbar host has no FAB anchor.** `MainActivity.kt:79`: `SnackbarHost` is a peer of the FAB inside `Scaffold` content but has no `Modifier.padding(bottom = fabHeight + 16.dp)`. When a snackbar appears (e.g. after "Created Wait"), it is overlapped by the FAB. Fix: anchor via `Scaffold(snackbarHost = { ... })` plus explicit bottom padding, or use `Snackbar` inside a `BottomAppBar.floatingActionButton` slot.

**C-12 [P2] Theme dialog has redundant "Close" button.** `MainActivity.kt:200-204`. Material 3 immediate-apply selection dialogs typically dismiss on tap-to-select. The current dialog applies the theme on tap and *also* requires a Close tap. Removing `confirmButton` removes a tap; selection auto-dismisses by setting `showThemeDialog = false` already (`MainActivity.kt:154-157` does this). The extra "Close" exists only for the case where the user opens and decides not to change.

**C-13 [P2] Theme dialog list rows have duplicate semantic targets.** Layout dump `03-theme-dialog.json` shows each `ListItem` row is `clickable` AND contains a separately `clickable` `RadioButton`. Screen reader will announce both. Fix: set `selectableGroup()` on the parent `Column` and `selectable(...)` on each row, with `RadioButton(onClick = null)` so the radio is presentational.

---

### 15.1 Cards tab — "card list with stats"

The flagship variant. Each tracker is a Material card showing name, status pill, last delta, average, and record counts. A FAB expands into preset shortcuts (Custom, Wait, Run, Commute) plus an `X` close button.

**CD-1 [P0] [DONE] Tap on a card silently starts/stops the tracker — no visible affordance.** Verified by tapping the "Wait" card: status flipped from `Completed` to `Running 0:02` with no preview, no confirmation, no play/stop icon hint (`09-card-tap-action.png`). Compare with the Gestural tab, which makes this explicit ("Swipe right to start"). Cards tab gives no clue that the whole card is a tap target. New users will discover this by accident or not at all. File: `TrackerCard.kt:47-50` (`combinedClickable`). Fix: render an explicit play/stop `IconButton` at the right edge of the card (replacing the static status pill on hover/state), OR add a small "Tap to start" caption when state is Idle/Completed.

**CD-2 [P0] [DONE] "Last 0:01" / "Average 0:01" units ambiguous.** `02-cards-populated-dark.png` shows two trackers both displaying `0:01` and `0:01` — one means 1 second, one means 1 minute, indistinguishable. `formatDuration` in `TrackerCard.kt:213-222` outputs `M:SS` or `H:MM:SS` depending on magnitude with no unit suffix. Fix: append explicit suffix (`0:01s`, `0:01m`, `0:01h`) or use `Duration.toComponents` with words for sub-minute (`< 1 min` / `42s`).

**CD-3 [P1] [DONE] FAB-expanded preset menu has no visual hierarchy between "Custom..." and presets.** `05-fab-expanded.json` confirms four equal-weight items (Custom..., Wait, Run, Commute) plus a close icon. Custom is a different action class (opens a dialog) than the presets (one-tap-and-start). Fix: separate Custom with a divider or move it to the very bottom; or replace with two distinct FABs (small-FAB for Custom, large-FAB for presets).

**CD-4 [P1] Status pill text contrast in light mode.** `04-cards-light.png` — "Running 0:02" pill is mid-blue text on pale-blue container. The `Completed` pink-on-pink also passes contrast but is borderline. Verify via Material 3 `containerColor` vs `onContainerColor` from theme. Fix: explicitly use `MaterialTheme.colorScheme.primaryContainer` / `onPrimaryContainer` rather than custom blue/pink.

**CD-5 [P1] [DONE] Card has six text fields packed in 3 rows — visual noise.** Name + status + last-label + last-value + avg-label + avg-value + records-caption. The `Last` and `Average` row labels are redundant when units are obvious. Fix: drop the label words; render `0:01s` and `↗ 0:01s` (with an "average" arrow icon) inline.

**CD-6 [P2] ≈250dp vertical empty space between top app bar and first card.** `02-cards-populated-dark.png` shows the first card's top edge at ~y=500 of 2400. That gap is the unused area where a `Today summary` strip or running-tracker chip would belong. File: `CardsScreen.kt` top-level Column padding.

**CD-7 [P2] FAB-expanded "X" close icon overlaps content.** Closing the FAB requires tapping the small `X` icon at the original FAB position. Acceptable, but `BackHandler` should also dismiss. Verify and add if missing.

**CD-8 [P2] No multi-select for batch operations.** Long-press opens the per-tracker management sheet; no way to bulk-archive/delete. Out of scope for v1 but worth noting.

---

### 15.2 Timeline tab — "chronological event log"

Vertical rail, day-grouped, one row per record with `start - end` and delta.

**TL-1 [P0] [DONE] Date headers absolute only — no relative dates.** `02-timeline-populated-dark.png` shows `Mar 28, 2026` and `Nov 27, 2025` as raw dates. Today is 2026-04-28 (per session context); "Mar 28, 2026" is *one month ago* but the heading gives no clue. For a recency-focused timing app this kills scan-ability. Fix: prepend `Today` / `Yesterday` / `N days ago` / `Last week` for the most recent ~30 days; show ISO date for older.

**TL-2 [P0] [DONE] Running event shows no live elapsed time.** The "Test" running record displays only `13:16` start time and a `Running` pill. Cards tab live-ticks the running tracker; Timeline does not. Inconsistent and silently hides the most actionable number. File: timeline event row composable in `TimelineScreen.kt`. Fix: collect the same `tickerFlow` used in `TrackerCard.kt:137-142` and append `· 1h 23m elapsed`.

**TL-3 [P1] [DONE] `19:20 - 19:20` redundant when same minute.** `02-timeline-populated-dark.png` shows `19:20  -  19:20  0:01` — the dash and end time add zero info; a 1-second event between identical minute starts/ends. Render as `19:20  ·  0:01s`. When `endTimestamp` is in a different minute or hour, show the range; otherwise collapse.

**TL-4 [P1] No day-of-week in headers.** "Mar 28, 2026" reads slower than "Sat, Mar 28". Fix: format with `EEE, MMM d` or `EEEE` for last week.

**TL-5 [P1] [DONE] Timeline rows are dead ends — no tap actions.** Cannot view detail, add note, or jump to source tracker. Confirmed via layout `02-timeline.json`: rows have only `clickable` set on the row but no observed effect. Fix: row tap → open `TrackerManagementSheet` for that tracker scoped to that record, or open a small bottom sheet with edit/delete.

**TL-6 [P2] [DONE] Vertical rail too thin (~2dp), squares ~12dp.** Hard to perceive on smaller screens, especially in light mode where the rail is near-invisible. Bump to 3-4dp + add subtle drop shadow.

**TL-7 [P2] No tracker filter / chip row.** With many records all trackers interleave. Add a horizontally-scrollable `FilterChip` row above the timeline.

**TL-8 [P2] [DONE] Timeline title section absent.** Unlike Cards (no title) and Dashboard (`Dashboard` H1), Timeline has no header. Add a subtle "Timeline" title or "All events · 36 records" caption.

---

### 15.3 Minimal tab — "zen single-tracker view"

Centered stopwatch icon, tracker name, status pill, page indicator dots, up-chevron at bottom.

**MN-1 [P0] [DONE] No discoverable interaction surface.** `02-minimal-populated-dark.png` and `04-minimal-light.png` both show the same composition with no visible CTA. The intended interactions appear to be: swipe horizontally to switch tracker, swipe up (chevron) for something, long-press anywhere to open Add — but none are labeled. From `MinimalScreen.kt:142` the long-press triggers the add dialog with `bounded = false` ripple. Result: a first-time user sees a static decorative screen with no way to act. Fix: a tiny single line under the status pill: "Tap to start · Swipe → for next" (or a hint that auto-fades after first use).

**MN-2 [P0] [DONE] Tracker statistics absent — the "minimal" framing dropped the most important number.** No last delta, no average, no record count, no today count. The user opens Minimal expecting to see "the one number" cleanly; instead they see nothing. Fix: add a single tasteful stat below the status pill — e.g. `Last: 1s` or `Today: 4 · Avg: 1s`. Stay minimal but informative.

**MN-3 [P1] [DONE] Page indicator dots low contrast.** Three small dots (~8dp each) at bottom — selected dot blue, unselected near-invisible (especially in light mode, `04-minimal-light.png`). Fix: bump unselected dot to `surfaceVariant` and selected to `primary` with 1.6× scale.

**MN-4 [P1] Up-chevron has no label.** Visible above the page-dots in both screenshots. Swipe up → records? Add tracker? Both? Add a one-word label ("Records ↑") or remove if undocumented.

**MN-5 [P1] Massive vertical empty space — top half + bottom half.** The icon-name-pill cluster sits at the vertical center but takes only ~30% of viewport height. Either expand the focal element (e.g. a ringed timer gauge that fills 60% of the screen) or pull bottom controls (page dots + chevron) higher to balance.

**MN-6 [P2] Stopwatch icon ignores tracker emoji.** A user who set emoji `🏃` for a "Running" tracker still sees a generic stopwatch. File: minimal screen icon composable. Fix: render `Text(emoji, fontSize = 96.sp)` instead, fall back to stopwatch only when emoji is null.

**MN-7 [P2] [DONE] No way to see *which* tracker out of many is the "first" one shown.** The page dots show position but no list affordance. Consider tracker-name pill row above dots, or breadcrumb "1 of 3 · Wait".

---

### 15.4 Dashboard tab — "stats overview"

Big "Dashboard" H1, three stat cards (Today / All Time / Average), an "Activity" bar chart per tracker, a "Trackers" list.

**DB-1 [P0] [DONE] ActivityBarChart hides the count for the longest-running tracker.** `02-dashboard-populated-dark.png` shows `Wait: 2`, `test 2: 8`, but the `Test` bar (26 records, ~71% of total) reaches the right edge with no number visible — the count is rendered to the right of the bar and clipped when the bar fills the row. The most important data point is invisible. File: `DashboardScreen.kt:238`. Fix: render the count inside the bar (right-aligned, on top of the bar fill) when the bar is wide enough; otherwise outside.

**DB-2 [P1] [DONE] "Dashboard" H1 duplicates the bottom-nav label.** Big bold "Dashboard" title takes ~150dp at the top of `02-dashboard-populated-dark.png` — repeating context the user already has from the active tab. Either drop it, fold it into the top app bar (`TopAppBar(title = { Text("Dashboard") })` swapping based on current route), or replace with a contextual subtitle like "Last 7 days".

**DB-3 [P1] [DONE] Stat-card grid has irregular layout.** Top row: two cards (`Today`, `All Time`) side by side, each ~half-width. Second row: one `Average` card occupying half-width, with an empty second slot. File: `DashboardScreen.kt:183` (already flagged in §12 for its `width = 160.dp` fixed sizing). At 1080×420dpi the third card sits awkwardly orphaned. Fix: either 3-column row of equal cards (`Modifier.weight(1f)` in a `Row`) or 2x2 grid with a fourth metric (longest streak, today's running total).

**DB-4 [P1] FAB occludes second `Trackers` card.** `02-dashboard-populated-dark.png` shows the second tracker card in the "Trackers" section partially clipped at the bottom of the visible area, with the FAB on top. Confirms C-4. File: `DashboardScreen.kt`.

**DB-5 [P1] Activity chart bars ignore tracker color.** All bars render in a single hardcoded blue tone. Each tracker has a `colorHex` (visible in Cards). Use it. Fix: pass `tracker.colorHex` into the bar fill; fall back to primary when null.

**DB-6 [P2] No time-range selector.** "All Time" only. For a user with weeks of data, a `7D / 30D / All` segmented control above the Activity chart would surface trends. Out of scope for v1, worth noting.

**DB-7 [P2] [DONE] "Trackers" section repeats Cards-tab list with less info.** Each row shows `Name`, `N total`, `Avg: 0:01`, but no last delta, no status, no color dot. Either remove the section (Cards tab already has it) or add value: longest delta, day-over-day change, etc.

---

### 15.5 Gestural tab — "swipe-driven control"

Two grouped sections (`Running`, `Ready`). Each card shows name + record count + swipe hint. FAB shows a stop icon.

**GS-1 [P0] [DONE] FAB icon (stop square) action ambiguous.** `02-gestural-populated-dark.png` shows a circular FAB with a filled stop square. Without a label, the user doesn't know if it stops the running tracker, all running trackers, or does something else. Layout dump shows no `content-desc` on the FAB. File: `GesturalScreen.kt`. Fix: set `contentDescription = "Stop all trackers"` (matching the `stopAll()` ViewModel method, `TrackerViewModel.kt:143-150`), and hide the FAB when no tracker is running.

**GS-2 [P0] [DONE] Running card timer overflows.** `02-gestural-populated-dark.png` and `04-gestural-light.png` both show `3657:10:36` as the FOCAL element of the running card. The number occupies the right half of the card and grows toward the row edge. Critical here because Gestural makes the live timer the hero. Confirms C-2. Fix as in C-2.

**GS-3 [P1] "Swipe left to stop" / "Swipe right to start" hints — keep and propagate.** This is the strongest a11y/discoverability pattern in the entire app. Cards tab should adopt the same explicit-affordance approach (see CD-1).

**GS-4 [P1] [DONE] Hint text low contrast in light mode.** `04-gestural-light.png` — "Swipe right to start" reads as pale gray on near-white. Bump to `onSurfaceVariant`.

**GS-5 [P1] No verification of swipe gesture in instrumented test.** Swipe is the primary interaction; if a regression breaks it the rest of the variant collapses. Out-of-scope for §15 but a reminder for §8 (testing).

**GS-6 [P2] Gestural vocabulary is start/stop only.** No swipe-to-archive, swipe-to-delete, swipe-to-add-note. Fixed-direction gestures in a "gestural" UI feel underused. Add long-swipe-left → archive with snackbar undo.

**GS-7 [P2] [DONE] Layout shifts when last running tracker stops.** When all trackers stop, the "Running" section heading + empty list disappears and `Ready` jumps up. Use `AnimatedVisibility` with a stable placeholder.

---

### 15.6 Cross-tab P0 summary

Ranked top issues across the audit. Items already covered code-side in §1-14 are referenced inline; this is the runtime-evidence list.

| # | Tab | Severity | Title | Status |
|---|------|----------|-------|--------|
| 1 | Cards | P0 | CD-1 Tap on card silently starts/stops with no visible affordance | [DONE] `4652cb8` |
| 2 | Cards | P0 | CD-2 `0:01` ambiguous — no unit suffix on Last/Average | [DONE] `4652cb8` |
| 3 | Shared | P0 | C-1 Status bar icons unreadable in light theme | [DONE] `4652cb8` |
| 4 | Shared | P0 | C-2 Duration overflows (`3657:13:36`) for long sessions | [DONE] `4652cb8` |
| 5 | Shared | P0 | C-3 Color chips have no `contentDescription` (a11y) | [DONE] `4652cb8` |
| 6 | Shared | P0 | C-4 FAB occludes last item of every list-based tab | [DONE] `4652cb8` |
| 7 | Timeline | P0 | TL-1 Date headers absolute only, no relative ("Today") | [DONE] `4652cb8` |
| 8 | Timeline | P0 | TL-2 Running event hides live elapsed time | [DONE] `4652cb8` |
| 9 | Minimal | P0 | MN-1 No discoverable interaction surface | [DONE] `4652cb8` |
| 10 | Minimal | P0 | MN-2 No tracker statistics shown — minimal too minimal | [DONE] `4652cb8` |
| 11 | Dashboard | P0 | DB-1 ActivityBarChart hides the count for the largest tracker | [DONE] `4652cb8` |
| 12 | Gestural | P0 | GS-1 Stop FAB action ambiguous, no `contentDescription` | [DONE] `4652cb8` |
| 13 | Gestural | P0 | GS-2 Running card timer overflows in focal position | [DONE] `4652cb8` |

### 15.7 Positives worth preserving

- Gestural tab's explicit "Swipe right to start" / "Swipe left to stop" hints — the strongest discoverability pattern in the app. Adopt elsewhere.
- TrackerManagementSheet (long-press card) action list is well-organized: Edit / View history / Add note / Archive / Delete (red). Clear hierarchy. `07-tracker-mgmt-sheet.png`.
- FAB-expanded preset menu (Custom / Wait / Run / Commute) is a fast on-ramp for repeat users — once discoverability per CD-3 is fixed.
- Pulse-blink on the running pill (Cards) and live-ticker keep the feedback loop tight.
- Dark-mode color theming is on the whole pleasant; light-mode dynamic-color tonal background is a nice surprise. The status-bar-icon bug (C-1) is the only material light-mode regression.

---

## 16. Earlier UX Improvement Recommendations (merged from UX_IMPROVEMENTS.md, original audit 2025-11-27)

This section preserves the earlier UX recommendations document. All 20 items are now DONE (see §0 Resolved table and the per-item status below). **Note:** Item 3 (Live Timer Updates) was inverted by §P1-P5 (2026-04-29) — the per-tracker 1s tickers it added were removed because the product is delta-based, not stopwatch-based.

### Critical Issues (Breaking User Flows)

#### 1. ~~Inconsistent Tracker Creation Access~~ [DONE]
- **Current State**: ~~Only Cards screen has FAB for creating trackers~~
- All 5 screens now have FABs/creation mechanisms using shared AddTrackerDialog
- **Affected Files**:
  - `TimelineScreen.kt:18`
  - `DashboardScreen.kt:19`
  - `MinimalScreen.kt:23`
  - `GesturalScreen.kt:20`

#### 2. ~~No Tracker Management~~ [DONE]
- Delete via TrackerManagementSheet (long-press bottom sheet) with confirmation dialog - DONE
- Edit tracker via EditTrackerDialog (name, emoji, color) launched from management sheet - DONE
- Archive tracker via management sheet, wired to existing archiveTracker DAO method - DONE
- **Affected Files**: `CardsScreen.kt`, `TrackerRepository.kt`, `TrackerViewModel.kt`

#### 3. ~~Missing Live Timer Updates~~ [DONE — LATER INVERTED by §P1-P5]
- LaunchedEffect with 1s delay in TrackerCard, MinimalScreen, GesturalScreen
- Showed live elapsed time in HH:MM:SS format via formatDuration()
- **§P1-P5 (2026-04-29) removed these tickers** — product intent is start/end/delta, not stopwatch. Running displays now render `"Running since HH:mm"` static text.
- **Affected Files**: `TrackerCard.kt`, `MinimalScreen.kt`, `GesturalScreen.kt`

### High Priority (Usability)

#### 4. ~~No Confirmation for Destructive Actions~~ [DONE]
- AlertDialog for StopAll with running tracker count
- Delete confirmation with data loss warning in TrackerManagementSheet
- Swipe gestures snap back safely with haptic feedback
- **Affected Files**: `GesturalScreen.kt:84`, `CardsScreen.kt`

#### 5. ~~Empty States Lack Actionability~~ [DONE]
- All screens have "Create your first tracker" FilledTonalButton in empty states
- CardsScreen shows "No trackers yet. Tap + to create one!" with FAB menu

#### 6. ~~No Swipe Gestures~~ [DONE]
- SwipeToDismissBox in GesturalScreen with directional start/stop
- Animated background with play/stop icons and haptic feedback
- Hint text: "Swipe left to stop" / "Swipe right to start"

#### 7. ~~Hidden Features~~ [DONE]
- Color picker with 10 color options exposed in AddTrackerDialog - DONE
- Notes input exposed via "Add note to last record" in TrackerManagementSheet - DONE
- **Affected Files**: `CardsScreen.kt`, `TrackerRepository.kt`, `TrackerViewModel.kt`

### Medium Priority (Polish)

#### 8. ~~Navigation State Management~~ [DONE]
- All tabs use consistent popUpTo/launchSingleTop/saveState/restoreState pattern
- Refactored to data-driven tab list to eliminate duplication
- **Affected Files**: `MainActivity.kt`

#### 9. ~~Missing Accessibility Features~~ [DONE]
- Haptic feedback in MinimalScreen, CardsScreen, GesturalScreen - DONE
- Pager dots in MinimalScreen - DONE
- State badge icons with Play/Pause/Check icons + colored text in TrackerCard - DONE
- **Affected Files**: `MinimalScreen.kt`, `TrackerCard.kt`

#### 10. ~~No Visual Feedback for Actions~~ [DONE]
- SnackbarHost added to main app Scaffold with shared ViewModel event channel
- Snackbar feedback for: create, delete, update, archive, stop all
- All screens share single ViewModel instance for consistent event delivery
- **Affected Files**: `MainActivity.kt`, `TrackerViewModel.kt`

#### 11. ~~Limited Record Management~~ [DONE]
- RecordHistorySheet accessible from TrackerManagementSheet "View history" option
- Shows all records with timestamps, durations, notes, and running state
- Delete individual records with confirmation dialog
- **Affected Files**: `RecordHistorySheet.kt`, `CardsScreen.kt`, `TrackerViewModel.kt`, `TrackerRepository.kt`, `TimestampRecordDao.kt`

#### 12. ~~Dashboard Horizontal Scroll~~ [DONE]
- Replaced horizontalScroll Row with FlowRow so summary cards wrap on smaller screens
- **Affected Files**: `DashboardScreen.kt`

### Low Priority (Enhancement)

#### 13. ~~Better Empty State Illustrations~~ [DONE]
- Shared `EmptyState(icon, title, actionLabel?, onAction?)` at `ui/components/EmptyState.kt` (96 dp `surfaceVariant`-tinted icon over title + optional CTA)
- Wired into all 6 empty paths: Cards / Timeline / Minimal / Dashboard / Gestural / RecordHistorySheet
- Commit `2399479`

#### 14. ~~Adaptive Layout~~ [DONE]
- `MainActivity.DeltaTimeApp` reads `currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)` (600 dp); ≥600 dp swaps bottom `NavigationBar` for side `NavigationRail` next to NavHost
- Tab list extracted to `NAV_TABS`; `navigateTab(navController, route)` shared helper
- Two-pane layouts for tablets/foldables not pursued
- Commit `3ccc337`

#### 15. ~~Theme and Personalization~~ [DONE]
- Theme toggle (Light/Dark/System) via TopAppBar settings icon with radio dialog
- DataStore-backed persistence via ThemePreferencesRepository
- Dynamic theme icon changes based on current mode
- **Affected Files**: `MainActivity.kt`, `ThemePreferencesRepository.kt`, `DatabaseModule.kt`, `TrackerViewModel.kt`

#### 16. ~~Gesture Enhancements for Minimal Screen~~ [DONE]
- Emoji scale pulse animation on state change in MinimalScreen
- Swipe-to-dismiss with haptics in GesturalScreen
- Pulse alpha animation for running trackers in CardsScreen

#### 17. ~~Data Visualization~~ [DONE]
- ActivityBarChart with animated bar widths in DashboardScreen
- **Affected Files**: `DashboardScreen.kt`

### Quick Wins

#### 18. ~~Keyboard Handling~~ [DONE]
- FocusRequester on name field with LaunchedEffect auto-focus
- Keyboard navigation with KeyboardOptions and KeyboardActions
- **Affected Files**: `CardsScreen.kt:89`

#### 19. ~~Button Consistency~~ [DONE]
- Empty-state CTAs standardized on FilledTonalButton across screens
- Destructive dialog confirm buttons consistently use error color (Delete, Stop All)
- **Affected Files**: `GesturalScreen.kt`

#### 20. Animation Opportunities [DONE]
- AnimatedContent for state badge transitions in TrackerCard - DONE
- FAB rotation, pulse alpha, scrim fade in CardsScreen - DONE
- Color animations, emoji pulse in MinimalScreen - DONE
- Bar chart animations, animateContentSize in DashboardScreen - DONE
- Border color lerp, infinite transition in GesturalScreen - DONE
- Running badge pulse in TimelineScreen - DONE
- Animated number counters - DONE (`ui/components/AnimatedCounter.kt`; applied at `DashboardScreen.SummaryCard` Today/All-Time slots, `TrackerCard` footer totals row, `ExpandableTrackerRow` "X total" + Today rows)
- **Affected Files**: `TrackerCard.kt:25`, all screens

### Implementation Priority

1. **Phase 1** (Critical): Issues 1-3 - DONE (item 3 later inverted by §P1-P5)
2. **Phase 2** (High): Issues 4-7 - DONE
3. **Phase 3** (Polish): Issues 8-12 - DONE
4. **Phase 4** (Enhancement): Issues 13-17 - DONE
5. **Ongoing** (Quick Wins): Issues 18-20 - DONE

### Status Summary (assessed 2026-04-29)

- **Done (20):** 1-20
- **Not done (0):** —

### Notes

- All screens share the same `TrackerViewModel` instance passed from DeltaTimeApp, ensuring cross-screen consistency
- The five-tab structure is for A/B testing different UX approaches
- Material 3 components are available but not fully utilized (adaptive components, expressive features)
- DataStore preferences now available for future settings expansion

