# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.0] - 2026-04-30

Initial release.

### Added
- Today screen with auto-scroll to the current pending item, check / skip / undo
  per item, live progress.
- Persistent ongoing notification driven by a tick-flow + Room observers, with
  Done / Skip action buttons, big-text style summary, and an *Open* shortcut.
- Generalised tag + condition system (`MANUAL`, `ALTERNATE`, `SCHEDULED`) with
  a recursive-descent parser supporting `&`, `|`, `!`, and parentheses.
- Editor screen with full CRUD over routines, items (with arbitrary nesting),
  and tags. Reordering, deletion confirmations, and HH:mm time-field validation.
- Stats screen — current streak, best streak (incl. ongoing run), 30-day
  completion heatmap, and a daily breakdown.
- JSON-based import / export. App ships empty; import a routine file via
  Settings → Import Routine to get started. Export pipes through Android's
  share sheet.
- Settings persisted via DataStore — theme (system / light / dark with Material
  You dynamic colours on Android 12+) and persistent-notification toggle survive
  process restarts.
- Auto Backup + cloud-backup / device-transfer rules covering the Room database
  and the DataStore preferences file.
- WorkManager daily-reset worker — advances `ALTERNATE` tags exactly once per
  calendar day, even if the app is never opened.
- Day / night themes with a transparent splash window.
- Full string localisation in `strings.xml`; content descriptions on every
  `IconButton` for accessibility.
- Host-JVM unit tests for `ConditionEvaluator`, `Tag.resolveValueForDate`,
  longest-run streak calculation, and JSON import/export round-trip.
- CI runs unit tests, lint, and a debug APK build on every push and pull
  request, uploading test + lint reports as artifacts.
- Release workflow — pushing a `v*` tag builds a signed (or debug-signed)
  release APK and attaches it to a GitHub Release with an auto-generated
  changelog.
