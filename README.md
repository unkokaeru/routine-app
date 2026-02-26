# Routine App

A native Android app for tracking and reminding you of your daily routine, built with Kotlin, Jetpack Compose, and Material 3.

## Features

- **Today view** — scrollable checklist auto-focused on the current time block, with check/skip/undo actions
- **Persistent notification** — always-on foreground notification showing current task, progress bar, and Done/Skip action buttons
- **Generalised tag & condition system** — any routine item can be conditionally shown/hidden based on tags:
  - **Manual** tags (e.g., "My Cooking Day") — toggled by the user each day
  - **Alternating** tags (e.g., "Shampoo Day") — auto-flip every day
  - **Scheduled** tags (e.g., "Mon/Tue") — active on specific days of the week
  - Items reference tags via condition expressions like `shampoo_day`, `!cooking_day`, `tag1 & tag2`
- **Full CRUD editor** — add, edit, reorder, and delete routines, items (with nesting), and tags
- **Stats** — streak tracking, 30-day completion heatmap, daily breakdown
- **Import/Export** — JSON-based; app ships empty, import your routine file to get started
- **Dark mode** — system, light, or dark theme with Material You dynamic colours

## Setup

1. **Open in Android Studio** (Hedgehog or newer recommended)
2. Let Gradle sync — Android Studio will download the wrapper and all dependencies
3. Build and run on an emulator or device (API 26+)

## First Launch

The app starts empty. To load your routine:

1. Copy `routine_data.json` to your phone (or use a file manager / cloud drive)
2. Open the app → Settings → **Import Routine**
3. Select the JSON file
4. Your full routine with all tags and conditions will be loaded

## Project Structure

```
app/src/main/java/com/routine/daily/
├── data/
│   ├── db/           Room database, entities, DAOs
│   ├── model/        Domain models, condition evaluator, import/export format
│   └── repository/   Data access layer
├── di/               Hilt dependency injection modules
├── service/          Foreground notification service
├── receiver/         Broadcast receivers (notification actions, boot)
├── worker/           WorkManager daily reset worker
└── ui/
    ├── theme/        Material 3 theming
    ├── components/   Shared composables
    ├── today/        Today screen + ViewModel
    ├── editor/       Editor screen + ViewModel + dialogs
    ├── stats/        Stats screen + ViewModel
    ├── settings/     Settings screen + ViewModel
    └── navigation/   Bottom nav + NavHost
```

## Tag / Condition System

The condition system is fully generalised. Any tag can be created with one of three behaviours, and any routine item can reference tags in its `condition` field:

| Behaviour   | Description                                | Example                     |
|-------------|--------------------------------------------|-----------------------------|
| `MANUAL`    | User toggles on/off each day               | "My Cooking Day"            |
| `ALTERNATE` | Automatically flips true/false each day    | "Shampoo Day"               |
| `SCHEDULED` | Active on specific days of the week        | "Mon/Tue (Omoikane)"        |

**Condition syntax:**
- `tag_id` — show when tag is true
- `!tag_id` — show when tag is false
- `tag1 & tag2` — show when both are true (AND)
- `tag1 | tag2` — show when either is true (OR)
- AND binds tighter than OR

## Import File Format

See `routine_data.json` for the full format. Key structure:

```json
{
  "version": 1,
  "tags": [
    { "id": "...", "name": "...", "behavior": "MANUAL|ALTERNATE|SCHEDULED", ... }
  ],
  "routines": [
    {
      "id": "...", "name": "...", "applicableDays": ["MONDAY", ...],
      "items": [
        { "id": "...", "title": "...", "condition": "tag_id", "children": [...] }
      ]
    }
  ]
}
```

## Tech Stack

- **Kotlin 2.0** + **Jetpack Compose** with Material 3
- **Room** for local persistence
- **Hilt** for dependency injection
- **WorkManager** for daily reset scheduling
- **Foreground Service** for persistent notification
- **Kotlinx Serialization** for JSON import/export
