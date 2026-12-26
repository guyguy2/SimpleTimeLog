# Simple Time Log

Log start-to-end durations and quick one-tap timestamps for recurring activities without a ticking stopwatch. Built for Android with Jetpack Compose, Material 3, Room, DataStore, and Jetpack Glance.

*Status: Production `1.0.0` submitted to Google Play (2026-12-26); local `1.1.0` work in progress.*

## Features

- **Start / Stop Spans & Quick Stamps:** Track recurring durations (commutes, runs, waits) or log one-tap timestamps (water, meds, check-ins) with zero live-ticking stopwatch distraction.
- **One-Tap Quick Start & Assign Later:** Start measuring a span immediately with a single tap and name it or merge it into an existing tracker later.
- **Clear Delta + Timestamp Cards:** View the latest measured duration prominently with its start-to-end timestamp range underneath, manual reordering, and multi-select batch actions.
- **Chronological Timeline & Full Record Editing:** Filter by tracker, date range, or search notes; edit start/end timestamps and notes on any record, or add past entries manually.
- **Insights:** Daily/all-time totals, average/min/median/max durations, active streaks, and an activity bar chart with 7D, 30D, All, and Custom date ranges.
- **Optional Tactile Chimes & Haptics:** Opt-in offline sound effects (respecting Silent/Vibrate mode) paired with haptic feedback and reduced-motion-safe animations.
- **Archive & Undo:** Archive trackers with instant snackbar undo and restore them anytime from Settings.
- **Offline Data Portability:** Export and import full lossless JSON backups or export spreadsheet-ready CSV files via Android Storage Access Framework.
- **Home-Screen Widget:** Start, stop, or stamp your top trackers directly from a Material You Jetpack Glance widget.

## Privacy

100% offline, ad-free, and zero data collection. Simple Time Log declares no `INTERNET` permission; all data stays on your device unless you choose to export a backup.

## Requirements

- Android 12+ (`minSdk 31`, `targetSdk 36`)
- JDK 21 for local Gradle builds

## Tech Stack

- Kotlin + Jetpack Compose + Material 3 Adaptive (bundled offline Inter Variable font)
- Room (v3 with schema export and verified migrations) + Hilt DI + DataStore Preferences
- Jetpack Glance AppWidget + AndroidX Core SplashScreen

## Building & Testing

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew assembleRelease
```

For instrumented tests, target a `Pixel_10` emulator explicitly (`adb -s emulator-5572 ...`) rather than running bare `connectedAndroidTest`.

## License

[MIT](LICENSE)
