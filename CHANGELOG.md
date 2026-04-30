# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.1] - 2026-04-30

A comprehensive polish pass on top of the initial 1.0.0 scaffold.

### Fixed
- `getFullCompletionDates` SQL query: the outer `date` column was shadowed by
  the subquery, so the query returned all dates with any `COMPLETED` row
  instead of dates where every row was `COMPLETED`. Replaced with a
  single-pass `SUM(CASE WHEN status = 'COMPLETED' …) = COUNT(*)`.
- Best-streak calculation now includes the ongoing run.
- `BroadcastReceiver` subclasses no longer call `super.onReceive` on the
  Java-abstract method — Hilt injection happens automatically via
  `@AndroidEntryPoint`.
- Removed the unused `SCHEDULE_EXACT_ALARM` permission.

### Changed
- `ConditionEvaluator` rewritten as a recursive-descent parser with full
  parentheses support, AND-binds-tighter-than-OR precedence, fail-open on
  malformed input, and a `referencedTags` helper.
- `TodayViewModel` and `EditorViewModel` rebuilt on `combine` + `flatMapLatest`
  — removed the manual `refreshTrigger` workaround. Today now reacts to a
  `currentDateFlow` so midnight rollover updates the UI without a relaunch.
- `RoutineNotificationService` rebuilt around a tick-flow + observed Room and
  tag flows, replacing the prior cancel-and-restart-the-flow-every-minute
  pattern.
- `DailyResetWorker` no longer attempts to start the foreground service from
  background (Android 12+ would have rejected this); the service refreshes
  itself.
- Editor: any item is selectable as a parent (full nesting), with depth shown
  in the parent dropdown. Item / tag / routine deletion gated behind
  confirmations. HH:mm time fields show an error state when invalid.
- Today: distinct empty states for "no data" vs "no routine for today".
- Settings: refactored into reusable `SettingsCard` sections; version is read
  from `BuildConfig`.
- Foreground icon: the redundant background fill is dropped so the system mask
  shapes work as intended.

### Added
- `SettingsRepository` backed by DataStore — theme + notification toggle
  persist across process restarts (the existing DataStore dependency was
  previously unused).
- `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE">` on
  the foreground service (required on Android 14+).
- Day / night `themes.xml` + `colors.xml` with a transparent splash window.
- Auto Backup (`backup_rules.xml`) and Android-12+ data-extraction rules
  covering the Room database and the DataStore preferences file.
- Monochrome launcher drawable so themed icons render correctly on Android 13+.
- Full string localisation in `strings.xml` (including notification copy).
- Content descriptions on every `IconButton`.
- Host-JVM unit tests for `ConditionEvaluator`, `Tag.resolveValueForDate`,
  longest-run streak calculation, and JSON import/export round-trip.
- `CHANGELOG.md` and `LICENSE` (MIT).

### CI
- Workflow now runs `testDebugUnitTest`, `lintDebug`, and `assembleDebug`, and
  uploads test + lint reports as artifacts.
- Lint is non-fatal; reports are uploaded for review.

## [1.0.0] - 2026-02-26

Initial scaffold.
