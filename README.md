# Vigil

Vigil is a local-first Android study workspace: a focus timer, app/site guard, planner, syllabus tracker, reports dashboard and optional AI study coach. The app UI is native Kotlin + Jetpack Compose (the HTML prototype ZIP is a behaviour/design reference, not a WebView screen).

## Navigation at a glance

| Destination | What it does |
|---|---|
| **Home / Today** | Daily study summary, timer, task queue and recorded sessions |
| **Planner** | Today’s Plan, Chapters & Topics, Backlog & Syllabus |
| **Focus** | Timer, coaching schedule, browser and app-tier/accessibility shortcuts |
| **Reports** | Study, plan, syllabus, backlog, usage, session and event analytics |
| **AI Studio / AI Coach** | User-triggered AI tools, reviewable proposals, chat and reports |
| **Settings / Controls** | Profile, lock, day boundary, theme, providers, tiers, gates and backup |
| **Study Browser** | Restricted YouTube-focused browser with approved-domain controls |

The hamburger drawer provides the additional workspaces and controls. Some actions open Android Settings because Android owns those permissions.

## Home / Today

- Daily metrics include study time from recorded timer sessions, efficiency and focus score. App-open time is not counted as confirmed learning.
- The timer supports **Pomodoro**, **Deep**, **One Go** and **Break Cap** modes. Mode-specific settings are local. Tap the idle clock to start; active timer controls provide pause/resume, finish/record/discard and supported break/overtime flows.
- Timer sessions can be bound to a planner task or left unbound. Unbound recorded sessions are named `Recorded session N dd-MM-yyyy`; saved session details can be edited.
- The Today queue shows individual planner task cards with task actions and syllabus links. Recorded sessions are listed separately and can be edited.
- Extended Shield is an optional stricter focus state. Its information control explains the effect; the Accessibility service must be enabled for app/site enforcement.

## Planner

### Today’s Plan
- **＋ Create a task** opens the task editor.
- Tasks support title, subject, chapter, topic, category/type, date, start time, planned duration, priority, status and notes.
- Subject/chapter/topic can be selected from the local syllabus or set to **General / no syllabus**.
- **Edit** changes a task; **Delete** removes it; **Record test result** stores marks and optional correct/incorrect/skipped counts and test duration.
- **Import JSON** validates a version-1 planner task file (1–500 tasks).
- **Copy / export** opens a choice: copy JSON to clipboard or export/share a JSON file.
- The task horizon filters Today, Past and Future. Past tasks are read-only; task creation and date selection are restricted to today and future dates.
- At the configured day-conclude boundary, unfinished tasks are copied to the next logical day as new pending tasks. The original task is retained. The boundary determines the logical date; if set from midnight to before 06:00, that early-morning time belongs to the previous logical day.

### Chapters & Topics
- The bundled JEE catalogue contains 67 chapters and 247 topics across Physics, Chemistry and Mathematics. General/custom subject, chapter and topic records are editable by the user.
- Filter by subject/class and search the chapter library. Only one chapter expands at a time; its topic list is shown inline.
- Add/edit chapter and topic records, set chapter status, create a task from a chapter/topic, or delete user records.
- Each topic has separate Lecture, Notes, Practice, Chapter Test, Revision and Mastery progress. Each component can be Not started, Done or Backlog; overall topic completion is separate.
- Changing a task's chapter/topic updates the syllabus association; stale links are cleared when the association is removed.
- **AI progress JSON** accepts the local `vigil.syllabus-progress.v1` schema. It validates and previews proposed chapter/topic changes before the user applies them. No endpoint or background sync exists.

### Backlog & Syllabus
- Six manual backlog lanes: Deferred Tasks, Lectures / Theory, Notes & Revision, DPPs / Modules / PYQs, Test Analysis & Doubts, and Chapter Debt.
- Add, complete/reopen and delete backlog items. Topic-component backlogs from the Chapter Library are also surfaced.
- AI may propose backlog/syllabus changes, but local validation and user approval are required.

### Calendar and protected time
- The themed calendar has a visible `‹ Month Year ▾ ›` header, month navigation and a date grid. Task dates cannot be set in the past.
- Planner protected time includes daily sleep and up to 12 non-overlapping rest slots.
- Focus coaching days/hours are configurable. **Coaching → Plan** controls whether coaching is inserted as fixed blocks in eligible adaptive drafts; sleep/rest remain protected.
- **Day Conclude** defines the logical day boundary and rollover time.

## Focus, app tiers and browser

- Focus exposes the timer, coaching schedule, **Open study browser**, **Manage installed app tiers** and **Accessibility settings**.
- Installed apps can be assigned to Free/Tier 1/Tier 2/Tier 3. YouTube remains Tier 3 as a fallback. Uninstalled apps are not shown in the installed-app manager. App icons are cached locally.
- The friction gate uses configurable layers and pause duration before access is granted.
- Site policy includes built-in study domains and user-approved custom domains.
- The in-app Study Browser is intended for YouTube study videos, not as a replacement for Chrome. The URL field is controlled by the browser; site navigation is limited by policy. Direct video links are supported. Shorts and obvious non-educational content are filtered on a best-effort basis.
- YouTube's home/feed surfaces are not guaranteed to be fully educational. Accessibility text and page structure vary; filtering is heuristic and may miss or hide videos. It is not a network-level filter.
- Browser usage reporting counts browser app time once; recognized domains are nested beneath it as a non-additive breakdown.

## Reports

Reports provide a set of overview and detail sections, including:
- Study distribution by subject and 7-day plan execution.
- AI multi-score, recent reports and coaching history.
- Test score and subject/chapter breakdown.
- Scheduled and due tests.
- Weak/strong chapters and topics, Class 11–12 mastery and mastery by subject.
- Six-category backlog breakdown and plan execution/manual moves.
- App and website usage.
- Session/phase ledger and local event audit.

Metrics depend on records entered by the user. App usage does not prove study or understanding.

## AI Studio and AI Coach

AI Studio exposes six modes:
1. AI Study Planner
2. AI Performance Analyst
3. Smart Focus Notifications
4. AI Study Assistant
5. AI Test Analyst
6. AI Weekly Coach

AI Coach adds a conversational workspace, active task queue, approval queue, coach tools, recent reports, revision priorities, follow-up practice and structured syllabus progress proposals.

- Before a provider-backed request, Vigil shows the exact prompt/context. **Send reviewed prompt** sends it; **Cancel** sends nothing.
- AI task proposals are locally validated and placed in an approval queue. **Approve & import** / **Approve & add** applies them; **Discard** rejects them.
- Copy actions copy the corresponding prompt, brief or result. AI cannot silently mark work complete or change settings.
- Context can include planner tasks, test marks, protected time, syllabus/topic progress, exams, availability, rollover history and (for Performance Analyst / Weekly Coach) qualifying aggregated usage.
- Missing information is treated as unknown. Usage is not evidence of learning.

## Settings, providers and data

Settings/Controls include profile name, focus lock date, friction-gate defaults, daily time windows, day-conclude time, notifications, AI providers, theme and backup/restore. Provider tiers are **High** and **Low**, with up to 10 provider accounts per tier. API keys are encrypted using Android Keystore and excluded from exports. Quota/rate-limit fallback stays within the selected tier.

Local records include planner/task JSON, study setup and syllabus records, timer/session data, SQLite app/site usage, event history, settings, provider metadata and encrypted keys. AI requests are user-triggered; no automatic background AI request is intended.

### Backup formats
- Planner task interchange: version 1 JSON, described in [AI_BACKLOG_SCHEMA.md](app1/app/src/main/assets/AI_BACKLOG_SCHEMA.md).
- Full study backup: version 2, includes planner and Study Setup collections, protected time and coaching settings; API keys are excluded.
- Settings export: version 1, described in [VIGIL_SETTINGS_SCHEMA.md](app1/app/src/main/assets/VIGIL_SETTINGS_SCHEMA.md).
- Syllabus progress proposal: `vigil.syllabus-progress.v1`, described in [AI_SYLLABUS_PROGRESS_SCHEMA.md](app1/app/src/main/assets/AI_SYLLABUS_PROGRESS_SCHEMA.md).

## Permissions and limitations

Vigil's app/site enforcement depends on Android Accessibility being explicitly enabled. Notification reminders need notification permission and periodic service checks; exact delivery is not guaranteed. Package visibility, browser domain detection, YouTube content filtering, PiP/split-screen behaviour and service uptime vary by Android version and manufacturer. Review Android permission prompts before enabling them.

Google Gemini/AI Studio credentials must not be configured as a workaround for age or audience restrictions. Use mock/offline mode or a provider whose terms explicitly permit the app and its intended audience. Never commit API keys.

## Build

- Package: `com.devyash.studyapp`
- Minimum SDK: 26; target SDK: 35
- Kotlin / Java target: 17
- APK workflow: [build-apk.yml](.github/workflows/build-apk.yml)
- Current development PR: [PR #9](https://github.com/devyash-cb/studyapp/pull/9)

A successful Actions run confirms compilation and APK packaging, not physical-device correctness. Accessibility, YouTube filtering, reminders, timers and manufacturer-specific behaviour still require device testing.
