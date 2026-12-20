# Android application module

This folder contains Vigil's Android application module.

## Architecture map

| Source | Responsibility |
|---|---|
| `app/src/main/java/com/devyash/studyapp/AtelierUi.kt` | Native Compose shell, navigation, screen UI, dialogs, task editor, calendar, Today and browser entry |
| `MainActivity.kt` | App lifecycle, navigation, permission/settings intents and UI refresh |
| `PlannerStore.kt` | Planner task CRUD, validation and task JSON v1 import/export |
| `StudyPlanningPlus.kt` | Syllabus chapters/topics, component progress, study setup, day boundary and rollover |
| `StudyBacklogStore.kt` | Six-category backlog and topic-part backlog support |
| `FocusTimerStore.kt` | Timer modes, session persistence, recorded session details and phase records |
| `UsageTracker.kt` | SQLite app/site session tracking and aggregation |
| `StudyEventLedger.kt` | Local event audit |
| `SiteGuardService.kt` | Accessibility observation, gate enforcement, reminder checks and YouTube text policy integration |
| `SitePolicy.kt` | Built-in/custom browser domain policy |
| `BrowserActivity.kt` | Restricted study-browser WebView and page filtering |
| `AppIconCache.kt` | Installed-app icon disk and memory cache |
| `AiSuite.kt`, `AiRequestExecutor.kt`, `AiIntegrationShell.kt` | AI context, validation, workload routing and provider execution |
| `StudyIntelligenceEngine.kt`, `StudyIntelligenceScreen.kt` | Local reports, chapter analytics, adaptive drafts and full backup/restore |
| `StudyScheduleSettings.kt` | Sleep, rest, coaching and protected-time settings |
| `VigilSettingsStore.kt` | Profile, theme, app tiers, gate defaults, provider metadata and encrypted credentials |

## Assets

- `jee-syllabus.md`: compact chapter/topic catalogue bundled with the app and included in AI context.
- `AI_BACKLOG_SCHEMA.md`: planner task JSON v1 contract.
- `AI_SUITE_CONTRACT.md`: AI modes, approval gates and data boundaries.
- `AI_SYLLABUS_PROGRESS_SCHEMA.md`: local AI Coach syllabus update contract.
- `VIGIL_SETTINGS_SCHEMA.md`: settings JSON v1.
- `gate_layers.json`: gate-layer configuration.
- `tiers/`: tier defaults.

## Build

The repository Actions workflow builds the debug APK. A successful build confirms compilation and packaging; device testing is still required for Accessibility, browser filtering, timers, notifications and vendor-specific Android behaviour.

See the [root README](../README.md) for the user guide and [app.readme](../app.readme) for the detailed implementation, interaction, permission and storage inventory.
