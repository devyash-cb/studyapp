# Vigil — Complete App, Permissions, Tracking and AI Reference

> **Document status:** Source-code audit of the `feature/stage-2` branch in PR #6, at the audited head commit. This document describes what is present in that source snapshot. It distinguishes active code from unused classes, planned integrations and platform-dependent behaviour. Re-audit this file whenever the manifest, services, storage, UI or network behaviour changes.

## 1. Product identity and purpose

- **App name:** Vigil
- **Android application ID / package:** `com.devyash.studyapp`
- **Purpose:** Native Android focus, app-accountability, website-restriction and study-planning app.
- **Repository:** `devyash-cb/studyapp`
- **PR audited:** #6, `feature/stage-2` → `main`
- **Audited source commit:** `c40230be7041962442f53cfd1064eee6c8df46f5`
- **Root build trigger version:** `track.json` currently contains version `4`.
- **Android SDK:** minSdk 26, compileSdk 35, targetSdk 35.
- **App version:** versionCode 1, versionName 1.0.
- **Language/build:** Kotlin, Gradle Kotlin DSL, Java/Kotlin target 17.
- **UI:** Native Android Views and widgets; it is not a WebView-based app shell.

Vigil is intended to help a user make app access deliberate, restrict selected distracting apps/sites, record local activity, organise study tasks and prepare context that the user may choose to share with an external AI assistant.

## 2. Runtime shell and navigation

### Global shell

The main screen is built by `MainActivity`. It uses a dark interface with:
- A top header containing a hamburger button, Vigil icon/wordmark, current page title and a “LOCAL TRACKING” label.
- A scrollable page body.
- A bottom navigation bar.
- A popup navigation drawer.

The current palette is approximately:
- Background: `#080C14`
- Main surface: `#101726`
- Secondary surface: `#151E31`
- Main text: near-white
- Muted text: slate grey
- Accent: teal `#5EEAD4`
- Secondary accent: purple `#A78BFA`

### Bottom navigation

1. **Home** (internally named Dashboard)
2. **Planner**
3. **Focus**
4. **Reports**

### Hamburger drawer

The drawer provides:
- Home
- Study planner
- Focus sessions
- Usage reports
- AI workspace (AI Studio)
- App tiers & controls (Settings)
- Approved study sites (opens the separate study-browser activity)

### Home / Dashboard

Displays:
- Configured JEE preparation lock date.
- Focus-system and Accessibility-tracking status indicators.
- Today's tracked app time, app launches, website sessions and number of distinct tracked apps.
- Top apps today.
- Shortcuts to the built-in study browser and installed-app tier manager.
- Recent app and website activity.

The tracking indicator checks whether `SiteGuardService` appears in Android's enabled Accessibility services setting. It does not independently prove that every browser exposes enough information for accurate domain tracking.

### Planner

The planner provides:
- A local task backlog.
- Categories: lecture, notes, question practice, short notes, revision, test, analysis, assignment and other.
- Task title, subject, chapter, planned date, planned minutes, priority, notes and status.
- User-controlled pending / in-progress / completed status.
- Manually entered test score and maximum marks for test tasks.
- JSON import and JSON export.

The planner is stored locally. The UI states that tasks remain on the device until the user chooses to export them.

### Focus

The page contains:
- A focus-session section.
- A timer display and “Start focus timer” action.
- A Pomodoro card.
- Links to the study browser, installed-app tier management and Accessibility settings.

**Important:** the focus timer and Pomodoro configuration are placeholders in this source version. Their actions display “not available yet” messages. Do not describe them as functioning timers or automatic Pomodoro scheduling.

### Reports

The current Reports page shows:
- Today's total app usage.
- Today's app-session count.
- Today's website-session count.
- Number of distinct apps used.
- App usage totals (up to 20 apps).
- Recent app and website sessions (up to 20).
- A local AI-summary preview.

This source version presents a today-focused report; it does not implement a full weekly/monthly analytics dashboard or automatic report delivery.

### AI Studio

AI Studio is a manual preparation/copy workspace, not a connected chatbot. It provides:
- A planner-context prompt that can be copied.
- A usage-summary prompt that can be copied.
- A reference to the planner JSON schema.
- A visible “NOT CONNECTED” provider state.

The app writes the selected text to Android's clipboard after the user taps a copy action. It displays a toast saying that nothing was uploaded. The user must separately paste/share that text with an AI service. Clipboard synchronisation or clipboard access by other apps is controlled by Android, the keyboard and device settings, not by Vigil.

### Settings

Settings provides:
- JEE lock-date setting and extension.
- A link to Android Accessibility settings.
- Free, Tier 1, Tier 2 and Tier 3 app lists.
- Installed-app tier assignment.
- Custom distracting website addition/removal and optional display names.
- Emergency monitoring recovery control.

The lock date can be set or extended; the code prevents moving an existing date earlier.

## 3. Android manifest permissions and capabilities

The following are declared in `app1/app/src/main/AndroidManifest.xml`. A manifest declaration is not always the same as a runtime prompt or an enabled capability.

| Manifest declaration | Why it exists / actual use | User action and caveats |
|---|---|---|
| `android.permission.QUERY_ALL_PACKAGES` | Allows broad package visibility for listing installed launchable apps, resolving their labels/icons and assigning tiers. | Sensitive under Google Play policy. The UI filters to apps with launcher activities; it does not mean every installed package is shown as a tracked foreground app. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Lets `BootReceiver` receive the boot-completed broadcast, close any stale active usage sessions and evaluate the emergency-pause restart condition. | Runs after device boot; it does not itself grant continuous foreground monitoring. |
| `android.permission.RECORD_AUDIO` | Used by the Tier 2 “Read aloud” action through Android `SpeechRecognizer`. | Runtime permission is requested only when the user taps Read aloud and permission is not already granted. Typing the displayed text is an alternative. No continuous microphone recording is implemented. |
| `android.permission.INTERNET` | Needed by the built-in WebView study browser to load approved HTTPS study websites. Android's configured speech-recognition service may also use its own network path. | The source contains no Vigil analytics endpoint, AI API client, tracking upload or cloud-sync implementation. Loading websites and speech recognition can still involve network traffic outside a Vigil-owned backend. |
| `android.permission.POST_NOTIFICATIONS` | Declared for Android notification delivery; `BootReceiver` posts an emergency-pause notification. | No runtime request for this permission was found in the audited app source. On Android versions requiring runtime notification permission, delivery may be unavailable until permission is granted through an appropriate flow or system settings. |

### Package visibility queries

The manifest also declares package visibility queries for:
- Activities with `MAIN` + `LAUNCHER` intent filters.
- Activities handling HTTPS `VIEW` + `BROWSABLE` intents.
- The YouTube package `com.google.android.youtube`.

These are package-visibility query declarations, not additional runtime permissions.

### Accessibility service — important special access

The manifest declares `SiteGuardService` as an Android Accessibility service, protected by `android.permission.BIND_ACCESSIBILITY_SERVICE`. This is a service-binding protection, not a normal `<uses-permission>` request.

The service configuration requests:
- `typeWindowStateChanged`
- `typeWindowContentChanged`
- Generic accessibility feedback
- `canRetrieveWindowContent=true`
- `flagReportViewIds`
- `flagRetrieveInteractiveWindows`
- 100 ms notification timeout

The user must enable the service through Android Accessibility settings. When enabled, Android grants it access to accessibility event information and accessible window content. This is a powerful capability and must be explained clearly in any store listing, consent screen and privacy policy.

### Declared Android components

- `MainActivity`: exported launcher activity.
- `SiteGuardService`: exported Accessibility service protected by the system's `BIND_ACCESSIBILITY_SERVICE` permission.
- `BrowserActivity`: internal, not exported.
- `BlockedSiteActivity`: internal, not exported.
- `GateActivity`: internal, not exported.
- `BootReceiver`: not exported; listens for `BOOT_COMPLETED`.

### Capabilities not declared in the audited manifest

No manifest declaration was found for location, contacts, camera, SMS, call logs, phone-state/call-log access, photos/media, Bluetooth, calendar, body sensors, exact alarms or advertising ID. There is no billing permission or advertising SDK dependency in the audited Gradle dependency list.

The app also does not declare `PACKAGE_USAGE_STATS`. See the inactive `FocusMonitorService` note below.

## 4. Exactly what Vigil tracks and reads

### A. Foreground app sessions

When the Accessibility service receives a foreground window-state event, it identifies the package name and passes it to `UsageTracker`.

The app-session record contains:
- Package name / package ID.
- User-visible application label.
- Session start timestamp (milliseconds).
- Session end timestamp (milliseconds).
- Calculated duration (milliseconds).

Only sessions of at least one second are inserted into SQLite.

The tracker filters to packages with a launch intent. It excludes Vigil itself, packages without a launchable activity, keyboard/input-method packages and launcher packages. Android System UI / Recents causes the previous app session to be closed so Recents time is not deliberately added to the last app. The implementation follows the focused foreground window; it is not a reliable measurement of two simultaneously visible split-screen apps.

### B. Website sessions

The website-session record contains:
- Extracted website domain/host.
- Browser package name.
- Session start timestamp.
- Session end timestamp.
- Duration.

For supported external browsers, `SiteGuardService` identifies known or discoverable browser packages and reads accessible text from the browser's active window. It examines node text, content descriptions, event text and event content descriptions, then extracts a domain using a hostname pattern.

The accessibility traversal is limited to depth 12 and approximately 12,000 characters. Browser accessibility behaviour varies, so domain detection is best-effort and may miss or misidentify a site.

For Vigil's built-in browser, `BrowserActivity` records the host from WebView page navigation. It stores the host/domain rather than a full URL path or query string.

Custom website labels are display metadata. In recent activity and summaries, a site can be shown as `domain (display name)`.

### C. Browser page text — what happens to it

For supported external browsers, the service temporarily reads accessible browser-window text in memory to:
- Find a visible domain.
- Compare visible text against built-in and user-added blocked domains.

The audited implementation does **not** insert the collected raw page text, full page contents, screenshots, typed text, URL paths or URL query strings into the usage database. The stored website-session row contains the extracted domain, browser package and timing fields.

Because Accessibility can expose visible browser text, this remains sensitive processing even when raw text is not persisted. The user should be told that the service reads accessible browser content for site detection and blocking.

### D. Data not collected by the audited tracking implementation

No implementation was found for:
- Screenshots or screen recordings.
- Keystroke logging or typed-message capture.
- Saving browser page contents or search queries.
- Saving full URL paths or query parameters in website-session rows.
- Contact lists, call logs, SMS or location history.
- Continuous microphone recording.
- Saving audio recordings or speech transcripts to persistent storage.
- Uploading usage records to a Vigil server.
- Automatic AI requests or cloud synchronisation.

Tier 2 speech recognition does receive audio while the user explicitly invokes Read aloud. Android's configured recognition service may process that audio under its own privacy and network behaviour. Vigil compares the returned recognition text in memory against the displayed prompt; the audited code does not persist the audio or transcript.

## 5. Local storage architecture

Vigil uses app-private storage through SQLite and SharedPreferences. The audited source sets `android:allowBackup=false`.

### SQLite database

**Database:** `vigil_usage.db`  
**SQLiteOpenHelper version:** 1

Table `app_sessions`:
- `id`: auto-increment primary key
- `package_name`: tracked app package ID
- `app_label`: visible app label
- `started_ms`: start timestamp
- `ended_ms`: end timestamp
- `duration_ms`: session duration

Table `site_sessions`:
- `id`: auto-increment primary key
- `domain`: extracted host/domain
- `browser_package`: browser package ID
- `started_ms`: start timestamp
- `ended_ms`: end timestamp
- `duration_ms`: session duration

Both tables have indexes on `started_ms`. The audited database has no retention/purge policy or user-facing clear-history control. Its `onUpgrade` implementation is currently empty, so future schema changes need explicit migrations.

### SharedPreferences stores

| Preferences file | Data stored |
|---|---|
| `usage_active` | Current app package/label/start and current site domain/browser/start while sessions are active. |
| `vigil_planner` | Planner task JSON, including IDs, title, subject, chapter, category, date, planned minutes, priority, status, notes, test marks and creation time. |
| `policy` | App package IDs, labels, tier assignments, lock end timestamp and daily default-sync date. |
| `site_policy` | User-added blocked domains and their optional display-name labels. |
| `sessions` | Per-package access-grant expiry timestamps, plus the general grant key where applicable. |
| `boot` | Recent boot timestamp/count and emergency-pause flag. |

Active session state is held in SharedPreferences until the session closes and is written to SQLite. Session closure is attempted on relevant app/window transitions, screen-off, service destruction and device boot.

### Data retention and deletion

No automatic history-retention period, scheduled purge, export/delete-history control or database cleanup mechanism was found in the audited source. Usage rows can therefore accumulate until app data is cleared or an explicit deletion feature is implemented. Planner JSON has an export function; usage-history export is not implemented as a general file export.

## 6. App tiers and focus gates

The app stores app tier assignments by package ID. The four bundled JSON files are under `app1/app/src/main/assets/tiers/`.

### Bundled default groups

- **Free:** common dialer, contacts and messaging apps, Gmail, WhatsApp and WhatsApp Business package IDs.
- **Tier 1:** Telegram, Instagram, Facebook, Messenger, X/Twitter, Reddit, Snapchat, Pinterest, Twitch, TikTok, Netflix, Prime Video and Hotstar package IDs.
- **Tier 2:** Clash of Clans, Free Fire, PUBG Mobile, Call of Duty, Roblox and Discord package IDs.
- **Tier 3:** YouTube package ID.

These are defaults, not an immutable list. Users can add/move installed launchable apps, except YouTube is kept in Tier 3 by the current picker logic. Existing saved assignments are preserved when missing bundled defaults are synchronised. Missing defaults remain stored and are checked again daily when Vigil is used; only installed launcher-visible apps are displayed.

### Free tier

No gate is applied by the tier-gating logic.

### Tier 1 — quick accountability

- Presents a short purpose-selection gate.
- The available choices ask whether the user has a specific task, needs a necessary check, or is bored/avoiding work.
- Each choice currently grants up to 10 minutes for that app.
- The grant expiry is stored in `sessions` preferences under a package-specific key.

### Tier 2 — 30-layer focus check

- Loads editable layer content from `assets/gate_layers.json`.
- Contains 30 statements/questions in the current asset.
- Read aloud is optional; a typed-text fallback is available.
- Speech/text matching requires at least 70% of prompt words to match.
- A reflection pause starts at 10 seconds.
- Answer options can add pause time; the pause is capped at 60 seconds.
- Completing all layers grants 10 minutes of access.
- The app requests microphone permission only when Read aloud is tapped and permission is not already granted.

### Tier 3 — lock-date restriction

- While the configured lock date is active, a Tier 3 app is blocked by the gate.
- The user can set or extend the date from Vigil settings.
- The current code prevents shortening an already configured lock date.

### Emergency pause

On boot, `BootReceiver` closes stale active sessions and counts boots within a 30-minute window. At three or more boots in that window, it sets `emergency_pause=true` and posts a notification with ID 73 on the Emergency pause channel. The Settings screen provides a manual Resume monitoring action that clears the emergency-pause flag and counter.

## 7. Website restriction and study browser

### Built-in blocked domains

The current built-in block list includes:
- YouTube and youtu.be
- Instagram
- TikTok
- Facebook
- X and Twitter
- Reddit
- Snapchat
- Twitch
- Pinterest
- Netflix
- Prime Video
- Hotstar

User-added domains are stored locally in `site_policy`. Optional display names are stored separately from the domain set.

### Built-in approved study domains

The built-in study allowlist includes:
- mathongo.com
- quizrr.in
- quizrr.com
- pw.live
- physicswallah.live
- pwskills.com
- allen.in
- allen.ac.in
- unacademy.com
- ncert.nic.in
- nta.ac.in
- jeemain.nta.nic.in
- byjus.com

### Built-in browser behaviour

`BrowserActivity` is an in-app WebView browser with quick links to MathonGo, Quizrr, Physics Wallah, Allen and Unacademy. JavaScript and DOM storage are enabled for site compatibility.

Navigation is restricted to approved study domains. The current YouTube rule allows a watch URL only when navigation originates from a study domain; Shorts, feeds, search, channel browsing and the YouTube home page are blocked. Other blocked domains and non-allowlisted sites are rejected with a message.

### External browser behaviour

The Accessibility service has a known browser-package list and also discovers candidate HTTPS handlers whose package/label resembles a browser. Detection depends on each browser exposing useful accessible window text. It is not a VPN, DNS filter or network-level firewall; it cannot guarantee blocking in every browser or every app.

## 8. AI integration shell — current implementation

### What exists now

- `VigilAiProvider` interface with a display name and a `generate(prompt)` contract.
- `AiIntegrationShell.plannerPrompt(...)` local prompt builder.
- `AiIntegrationShell.localUsagePrompt(...)` local prompt builder.
- AI Studio UI with explicit copy actions.
- A documented planner JSON schema at `app1/app/src/main/assets/AI_BACKLOG_SCHEMA.md`.

### What does not exist now

- No connected AI provider implementation.
- No API key or AI credentials.
- No AI model selection.
- No AI chat request.
- No automatic background AI call.
- No automatic upload of planner or usage data.
- No cloud account, remote database or AI history sync.
- No automatic AI-generated notifications or plans.

### Planner prompt content

The current prompt builder includes each task's:
- Title
- Subject
- Category
- Planned date
- Planned minutes
- Status

It does not currently include task chapter, notes, priority, test marks or usage history. It asks an assistant to suggest a realistic plan and return version 1 planner JSON.

### Usage prompt content

The usage prompt wraps the locally generated daily summary. The summary includes completed app/site sessions of at least three minutes, with start time, app label or domain and duration. It is a user-triggered copy action. The prompt asks for constructive summaries based only on visible patterns and not to infer personal traits or invent activity.

### Planner JSON contract

Root object:
- `version`: integer, currently 1.
- `tasks`: array containing 1–500 tasks for import.

Task fields:
- `title`: required, 1–120 characters.
- `subject`: optional, up to 60 characters.
- `chapter`: optional, up to 100 characters.
- `category`: required enum: lecture, notes, question_practice, short_notes, revision, test, analysis, assignment, other.
- `plannedDate`: optional ISO date `YYYY-MM-DD`.
- `plannedMinutes`: optional integer 1–1440.
- `priority`: optional integer 1–3; 3 is highest.
- `status`: optional enum: pending, in_progress, completed.
- `notes`: optional, up to 1,000 characters.

The app validates imported JSON locally, generates its own task ID and creation timestamp, and rejects invalid tasks. AI-generated tasks are suggestions; the user must review/import them. The app must never claim a task is complete unless the user marks it complete.

### Clipboard privacy boundary

Tapping a copy button places the selected prompt on the Android clipboard. Vigil does not itself upload it. Once copied, the user may paste it into any external AI service; that service then receives whatever the user chooses to submit. Android/keyboard clipboard history or sync behaviour is outside Vigil's control.

## 9. Notifications, background work and service status

### Active background mechanism

The active tracking mechanism is the user-enabled Accessibility service, `SiteGuardService`. It reacts to window-state and window-content events and performs a foreground audit every 60 seconds while connected.

The service registers for screen-off and closes active app/site sessions when the screen turns off.

### Boot receiver

`BootReceiver` receives device boot completion, closes stale session records and evaluates the emergency-pause condition described above.

### Notification behaviour

The active notification code found in the audited source is the emergency-pause notification posted by `BootReceiver`. A notification channel is created for it on Android 8.0+.

The manifest declares `POST_NOTIFICATIONS`, but a runtime permission request flow was not found. Test notification behaviour on Android 13+ and add an explicit, contextual permission flow if notifications are a supported product feature.

### Inactive / unregistered service class

`FocusMonitorService.kt` exists in the source tree. It contains a one-second `UsageStatsManager` polling loop and foreground-notification code, but it is **not declared as a service in the audited manifest**. The manifest also does not declare `PACKAGE_USAGE_STATS`, and no usage-access settings flow was found. It must therefore not be represented as an active, functioning tracking service in this build. If it is ever activated, its permissions, disclosure, battery impact and Play policy implications need a separate review.

### No scheduled AI/report jobs

No WorkManager job, alarm-based study reminder, scheduled AI report, automatic idle alert or periodic cloud upload was found in this source snapshot.

## 10. Source-code map

| File | Responsibility |
|---|---|
| `MainActivity.kt` | Main shell, navigation, Dashboard, Planner, Focus, Reports, AI Studio and Settings UI. |
| `SiteGuardService.kt` | Accessibility events, foreground app observation, browser text inspection, domain detection, gate launching and periodic audit. |
| `UsageTracker.kt` | SQLite schema, app/site session lifecycle, local aggregates, recent activity and AI-ready summary. |
| `AppPolicy.kt` | App-tier defaults, installed launcher-app list, saved tier assignments and lock-date state. |
| `SitePolicy.kt` | Built-in blocked/study domain lists and local custom-domain management. |
| `BrowserActivity.kt` | Built-in WebView study browser and navigation restrictions. |
| `BlockedSiteActivity.kt` | Blocked-site notice and return-to-study-browser action. |
| `GateActivity.kt` | Tier 1, Tier 2 and Tier 3 gates; speech/text verification and temporary access grant. |
| `PlannerStore.kt` | Planner task model, local persistence, JSON import/export and validation. |
| `AiIntegrationShell.kt` | Provider interface and local prompt builders only. |
| `BootReceiver.kt` | Boot-time session closure and emergency-pause restart detection. |
| `assets/gate_layers.json` | Editable 30-layer gate content and pause configuration. |
| `assets/tiers/*.json` | Package-ID-only default app tier lists. |
| `assets/AI_BACKLOG_SCHEMA.md` | Planner JSON schema and AI-generation contract. |
| `res/xml/site_guard_config.xml` | Accessibility event/content configuration. |
| `res/values/strings.xml` | App label and Accessibility-service description. |
| `res/xml`, `res/drawable`, `res/mipmap` | App icon and resource definitions. |
| `vigil-ui.html` | Root-level UI/prototype HTML file; it is not loaded by the native Android application in the audited source. |

## 11. Build and GitHub Actions

### Android build configuration

- Android Gradle Plugin/Kotlin plugins are declared in the project Gradle files.
- App dependencies: AndroidX Core KTX 1.15.0, AppCompat 1.7.0 and Material 1.12.0.
- Compile SDK 35, min SDK 26, target SDK 35.
- Java and Kotlin target 17.
- Minification is disabled for release in the current build configuration.

### APK workflow

`.github/workflows/build-apk.yml`:
- Runs on pushes to `main` that change `track.json`.
- Also supports manual `workflow_dispatch`.
- Uses Ubuntu, Temurin Java 17 and Gradle 8.9.
- Restores the persistent PKCS#12 keystore from GitHub secret `VIGIL_KEYSTORE_BASE64`.
- Reads `VIGIL_KEYSTORE_PASSWORD` and `VIGIL_KEY_ALIAS`.
- Builds `assembleDebug`.
- Uploads `vigil-debug-apk` as an Actions artifact for 14 days.
- If signing secrets are absent, the build falls back to the default debug signing key, which is not guaranteed to remain stable between runners.

### Cleanup-and-build workflow

`.github/workflows/cleanup-and-build.yml` is manual-only. It:
- Deletes previous Actions artifacts.
- Cancels queued/in-progress previous workflow runs.
- Waits for prior runs to stop.
- Deletes previous workflow-run records.
- Starts the APK workflow against `main`.

This workflow is destructive to prior Actions history/artifacts; run it only when that cleanup is intended.

### Signing

The PKCS#12 keystore and passwords must not be committed to the repository. Keep a secure offline backup. Losing the original signing key can prevent future APKs from updating installations signed with it.

## 12. Known limitations and audit items

1. **Accessibility accuracy:** Browser text exposure varies by browser/version. Website detection is best-effort, not guaranteed.
2. **Sensitive Accessibility access:** The service can read accessible window content. Consent and store-policy disclosures must be clear and accurate.
3. **Broad package visibility:** `QUERY_ALL_PACKAGES` needs a valid core-use justification and policy review before Play distribution.
4. **Microphone disclosure:** Explain that audio is sent to Android's configured speech-recognition service when Read aloud is invoked; do not imply that Vigil stores recordings.
5. **Notification permission:** Add/test a runtime permission flow if emergency notifications are required on Android 13+.
6. **Unused FocusMonitorService:** Do not count its one-second polling as active functionality until it is correctly integrated and separately permissioned.
7. **Focus/Pomodoro placeholders:** Timer and Pomodoro actions are not implemented yet.
8. **No AI provider:** AI Studio only prepares/copies text. It is not an in-app AI assistant in this build.
9. **No automatic alerts:** No idle/waste-time notification engine or scheduled reports are implemented.
10. **No retention controls:** Usage history has no automatic expiry or clear-history UI.
11. **Split-screen/PiP:** The focused-window model cannot reliably apportion simultaneous app time; picture-in-picture may be attributed to the underlying focused app.
12. **Database migrations:** SQLite `onUpgrade` is empty and needs migration logic before changing schema.
13. **Clipboard boundary:** Copied prompts leave Vigil's control and may be accessible to system/keyboard clipboard features or external apps.
14. **Build verification:** A workflow configuration or successful source commit is not proof of a successful APK build. Verify the Actions run for the current PR head before claiming the APK is build-verified.

## 13. AI product roadmap — proposed, not implemented

The following is a product recommendation, not a description of current functionality.

### Recommended AI architecture

Use an explicit, opt-in pipeline:

1. **Local collection:** Vigil records only the locally disclosed app/site session data and planner data.
2. **Local aggregation:** Convert raw sessions into compact daily/weekly summaries on-device.
3. **User review:** Show a preview of exactly which fields will be shared.
4. **User approval:** Require an explicit action before sending a selected context to an AI provider.
5. **AI response validation:** Treat generated plans and reports as suggestions. Validate planner JSON locally and never let an AI response directly alter gate settings or mark tasks complete.
6. **User confirmation:** Let the user accept selected tasks/changes into the local planner.
7. **Local history:** Store AI outputs locally only if the user chooses to save them, with a delete control.

Keep the AI provider behind `VigilAiProvider`. Add provider implementations separately so the app can support a hosted API or an on-device model without mixing provider code into tracking and UI logic. Never put a long-lived secret API key in a public APK; a mobile app cannot safely hide a bundled provider key.

### Useful AI features to build, in priority order

**1. Daily study planner**
- Input: today's available study windows, selected syllabus/tasks, planned minutes, priority and user-entered constraints.
- Output: realistic time blocks, task order, buffer time and a short fallback plan.
- User action: preview, edit and import tasks.
- Never infer that the user has completed work just because time was recorded in an app.

**2. Daily and weekly reports**
- Input: selected app/site session aggregates, completed planner tasks and optional manually entered test marks.
- Output: study-time distribution, app-switching patterns, planned-vs-completed tasks, consistency trends and a few concrete next actions.
- Keep facts and interpretations separate. Include data coverage and tracking limitations.
- Avoid labelling a person as lazy, addicted or undisciplined.

**3. Contextual focus notifications**
- First build a deterministic local rules engine; AI is not needed for every alert.
- Examples: a user-configured limit is reached, an unplanned session exceeds a threshold, or a planned study block is overdue.
- Use quiet hours, snooze, daily caps and per-app exclusions.
- Notify about observable behaviour, not inferred intent. Let the user dismiss or disable each alert.
- AI may help phrase a weekly coaching summary, but should not continuously monitor or message the user.

**4. Planner adjustment**
- Compare planned tasks with user-confirmed completion and available time.
- Suggest rescheduling unfinished tasks without silently moving deadlines.
- Ask before replacing the existing plan.

**5. Test analysis**
- Input: manually entered marks, subject/chapter, test date and optional user-supplied error categories.
- Output: topic-wise strengths/gaps, revision priorities and a follow-up practice plan.
- Do not fabricate marks or infer mastery from app usage.

**6. Natural-language planner editing**
- Example requests: “Move my revision task to tomorrow” or “Add 30 minutes of Chemical Bonding practice.”
- Convert the request into a proposed change, show a diff and require confirmation before saving.

### Recommended data-sharing policy

Default to sending the smallest useful aggregate:
- Daily totals by app category or selected app.
- Domain-level study/distraction totals only when the user opts in.
- Session counts and durations, not raw accessibility events.
- Planner task titles/subjects only when selected.
- Test marks only when selected.

Do not send by default:
- Raw browser accessibility text.
- Full URLs, search terms or page contents.
- Audio, speech transcripts or keystrokes.
- Full installed-app inventory.
- Unrelated personal data.

Provide separate controls for planner sharing and usage sharing. A user may want AI planning without sharing device activity, or reports without sharing planner notes. Make both choices independent.

### Suggested notification policy

- Local rules first; AI-generated messages are optional.
- User-configurable thresholds and app/category exclusions.
- Quiet hours and a daily notification cap.
- No notification for a single short app switch.
- No shame-based or coercive wording.
- A notification should explain the observable trigger and provide a direct, user-controlled action.
- Include a pause/disable switch and a clear explanation of what data is used.

## 14. Accuracy rule for future changes

This document is a source snapshot, not a promise that every feature will remain unchanged. For every future PR:
- Recheck the manifest and all permission requests.
- Recheck every service, receiver, worker and scheduled job.
- Trace data from collection → memory → local storage → clipboard/network.
- Record every database table and preference store.
- Identify whether a feature is active, permission-gated, placeholder, unused or merely planned.
- Update this file in the same PR whenever actual behaviour changes.
