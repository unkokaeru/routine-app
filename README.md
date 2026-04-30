# Routine

A native Android app for tracking and reminding you of your daily routine, built with Kotlin, Jetpack Compose, and Material 3.

[![CI](https://github.com/unkokaeru/routine-app/actions/workflows/ci.yml/badge.svg)](https://github.com/unkokaeru/routine-app/actions/workflows/ci.yml)

## Features

- **Today view** — scrollable checklist auto-focused on the current pending item, with check / skip / undo actions and live progress.
- **Persistent ongoing notification** — always-on foreground notification showing the current task, progress bar, and Done / Skip action buttons. Refreshes itself as time advances and as the data changes.
- **Generalised tag and condition system** — any item can be conditionally shown or hidden based on tag values:
  - **Manual** tags — toggled by the user each day (e.g. *My Cooking Day*)
  - **Alternate** tags — auto-flip every day (e.g. *Shampoo Day*)
  - **Scheduled** tags — active on specific days of the week
  - Items reference tags via boolean expressions: `shampoo_day`, `!cooking_day`, `tag1 & tag2`, `(a | b) & !c`
- **Full CRUD editor** — add, edit, reorder, and delete routines, items (with arbitrary nesting), and tags.
- **Stats** — current streak, best streak, 30-day completion heatmap, daily breakdown.
- **Import / export** — JSON-based; the app ships empty, import a routine file to get started, share your config via Android's standard share sheet.
- **Theming** — system / light / dark, with Material You dynamic colours on Android 12+.
- **Persisted preferences** — theme and notification settings survive restarts via DataStore.
- **Backups** — Auto Backup rules include the routine database and your settings.

## Tech stack

- **Kotlin 2.0** + **Jetpack Compose** with Material 3
- **Room** — local persistence
- **Hilt** — dependency injection
- **DataStore** — user preferences
- **WorkManager** — daily reset scheduling
- **Foreground Service** — persistent ongoing notification
- **Kotlinx Serialization** — JSON import / export
- **JUnit 4 + Coroutines Test** — unit tests for domain logic

## Project layout

```
app/src/main/java/com/routine/daily/
├── data/
│   ├── db/           Room database, DAOs, entities
│   ├── model/        Domain models, condition evaluator, import/export schema
│   └── repository/   Data access layer (routines, tags, completions, settings, import/export)
├── di/               Hilt modules
├── service/          Foreground notification service
├── receiver/         Boot receiver, notification action receiver
├── worker/           WorkManager daily reset worker
├── util/             Time/date flows
└── ui/
    ├── theme/        Material 3 theme + ThemeMode
    ├── components/   Shared composables
    ├── today/        Today screen + ViewModel
    ├── editor/       Editor screen + dialogs + ViewModel
    ├── stats/        Stats screen + ViewModel
    ├── settings/     Settings screen + ViewModel
    └── navigation/   Bottom nav + NavHost
```

## Tag / condition system

| Behaviour   | Description                              | Example                |
|-------------|------------------------------------------|------------------------|
| `MANUAL`    | User toggles on / off each day           | *My Cooking Day*       |
| `ALTERNATE` | Automatically flips true / false daily   | *Shampoo Day*          |
| `SCHEDULED` | Active on a specific set of weekdays     | *Mon / Tue (Omoikane)* |

**Condition syntax:**

- `tag_id` — show when tag is true
- `!tag_id` — show when tag is false
- `a & b` — AND (binds tighter than OR)
- `a | b` — OR
- `( ... )` — explicit grouping

Unknown identifiers evaluate to `false`. Malformed conditions fail open (the item is shown), so a typo never silently hides something.

## Getting started

1. **Open in Android Studio** (Hedgehog or newer).
2. Let Gradle sync — Android Studio will download the wrapper and all dependencies.
3. Build and run on an emulator or device (API 26+).

### First launch

The app starts empty. To load a routine:

1. Copy a JSON file (see `routine_data.json` for the format) to your phone.
2. Open the app → **Settings** → **Import Routine**.
3. Pick the file. Your full routine, tags, and conditions will be loaded.

### Import file format

```json
{
  "version": 1,
  "tags": [
    { "id": "shampoo_day", "name": "Shampoo Day", "behavior": "ALTERNATE", "defaultValue": true }
  ],
  "routines": [
    {
      "id": "weekday",
      "name": "Mon–Fri",
      "applicableDays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
      "items": [
        {
          "id": "wake",
          "title": "Wake up",
          "startTime": "06:30",
          "endTime": "07:00",
          "condition": "shampoo_day & !cooking_day",
          "children": [
            { "id": "wake-water", "title": "Drink water" }
          ]
        }
      ]
    }
  ]
}
```

## Development

```bash
# Run the unit tests on host JVM
./gradlew testDebugUnitTest

# Run lint
./gradlew lintDebug

# Build a debug APK
./gradlew assembleDebug

# Build a signed release (requires KEYSTORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD env vars
# and a `app/release.keystore` file; falls back to the debug keystore otherwise)
./gradlew assembleRelease
```

CI runs unit tests, lint, and an APK build on every push and pull request.

## Releases

Pushing a tag matching `v*` triggers the release workflow, which builds a signed release APK (or debug-signed if no keystore secrets are configured) and attaches it to a GitHub Release.

See [`CHANGELOG.md`](CHANGELOG.md) for the version history.

## License

[MIT](LICENSE) © unkokaeru
