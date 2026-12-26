# AGENTS.md - Simple Time Log

## Project

**Simple Time Log** (`:app`, package `com.happypuppy.simpletimelog`) is an offline-first, ad-free Android utility app for logging discrete start/end timestamps, elapsed durations (spans), and single-tap instant timestamps for recurring activities without a live-ticking stopwatch.

- **Stack:** Kotlin 2.4.21, AGP 9.5.3 (built-in Kotlin), Jetpack Compose + Material 3 Adaptive, `core-splashscreen`, Navigation Compose, Room (v3, exported schemas `1.json`, `2.json`, and `3.json`), Hilt DI (not Koin), DataStore Preferences, Jetpack Glance home-screen widget, offline `SoundPool` chimes.
- **SDKs:** `minSdk 31`, `compileSdk 37.1`, `targetSdk 36` (enforced by Variant API release gate), JVM toolchain 21.
- **Privacy:** 100% offline, zero `INTERNET` permission, zero ads, zero telemetry.
- **Source root:** `app/src/main/java/com/happypuppy/simpletimelog`

## Commands

Run Gradle under JDK 21 (`JAVA_HOME=/Users/guy/.gradle/jdks/eclipse_adoptium-21-aarch64-os_x.2/jdk-21.0.7+6/Contents/Home`):

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug                            # local CI gate
./gradlew testDebugUnitTest                                                    # JVM unit & UX guard tests
./gradlew assembleRelease                                                      # R8-minified APK
./gradlew lintRelease bundleRelease -PversionCode=N -PversionName=X.Y.Z        # release AAB
```

- **Emulator tests (`app/src/androidTest`):** Target `Pixel_10` only using explicit `-s emulator-5572` (never bare `./gradlew connectedAndroidTest` or bare `adb`, never install on a physical phone, always start parallel `Pixel_10` instances with `-read-only`).

## Architecture & Invariants

- **Data (`data/`):**
  - Room v3 (`SimpleTimeLogDatabase`, `MIGRATION_1_2`, `MIGRATION_2_3`, `JournalMode.TRUNCATE`, exported schemas under `app/schemas/`).
  - `TrackerEntity` (`SPAN` vs `INSTANT` mode, `sortOrder`, `isArchived`, `isQuickLog`) and `TimestampRecordEntity` (cascade delete).
  - `TrackerRepository`: SQL-aggregated stats (`getTrackerStatsSnapshot`), mutex-serialized start/stop/toggle/stamp/delete/update/assign, Quick Start + transactional reassignment, midnight day-boundary flow + `refreshDayBoundary()` (`ON_RESUME`) so `todayRecords` and Timeline grouping never go stale across midnight or timezone changes, full manual entry & record edit, archive/restore, sort reorder, and offline JSON backup/restore + CSV export via `BackupManager`.
  - `ThemePreferencesRepository`: DataStore-backed preferences (`themeMode`, `dynamicColor`, `hapticsEnabled`, `soundEffectsEnabled`, `sortOrder`, `timeFormat`).
- **UI (`ui/`):**
  - 3 top-level tabs (`Trackers` Cards view with Quick Start & inline Assign, `Timeline`, `Insights`) with adaptive `NavigationBar` / `NavigationRail` at `>= 600.dp`, top-bar Search, and Option A `SettingsScreen` -> `ArchivedTrackersScreen` and dedicated `AppAboutScreen` (with `AppVersionInfo`, `Rate on Google Play`, `Privacy Policy`, `Open-source licenses`, and Happy Puppy Apps branding).
  - Bundled offline `Inter Variable` font across all 15 M3 typography slots + `tabular()` numerals, `LocalIsDarkTheme` / `LocalReducedMotion` / `LocalHapticsEnabled`, `MotionTokens`, `darkModeCardBorder()`, icons-over-text with localized `contentDescription` and `>= 48.dp` touch targets.
- **Audio (`audio/`):**
  - Lazy offline `SoundEffectsPlayer` (`SoundPool`, `USAGE_ASSISTANCE_SONIFICATION`, 5 bundled WAV chimes in `res/raw/`, opt-in `false` by default in Settings, respects Android Silent/Vibrate mode).
- **Widget (`widget/`):**
  - Jetpack Glance `TimeLogWidget` + `TimeLogWidgetReceiver` + `ToggleTrackerWidgetAction` bridged via Hilt `@EntryPoint` (`WidgetEntryPoint`) and refreshed via `GlanceWidgetUpdater`.
- **Testing:** JVM tests cover mappers, repository (including midnight boundary, quick-start/assign, and mutex/archive guards), ViewModel, stats calculator, sound-effects gating, offline JSON backup & CSV formula-safe export, `ThemeContrastTest` (WCAG AA), `StringsGuardTest`, and `TypographyGuardTest`. Instrumented tests cover Room v1->v3 `MigrationTest`, `SwipeableTrackerCardTest`, and Compose ATF `ScreenAccessibilityTest`.

## Release & Emulator Pointer

- **Package:** `com.happypuppy.simpletimelog` | **Canonical `Pixel_10` port:** `emulator-5572`
- **Workspace rules & live Play status:** `/Users/guy/dev/android/AGENTS.md`, `/Users/guy/dev/android/cicd/AGENTS.md`, and `/Users/guy/dev/android/cicd/app-state.md`

## Agent Execution

- Follow `/Users/guy/dev/android/AGENTS.md` (Sections 3-5) and `android-orchestration` for autonomous orchestration, model floors, one-at-a-time prompting, and icons-over-text UI controls.
