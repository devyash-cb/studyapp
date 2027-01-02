# VIGIL — Developer Guide

> **Source of truth:** updated after squash-merging PR #13 and inspecting the current `ai/updts` branch.
>
> **Repository:** devyash-cb/studyapp  
> **Merged PR:** [#13 — Rebuild AI Coach UI and separate automation memory](https://github.com/devyash-cb/studyapp/pull/13)  
> **Current working branch:** `ai/updts`  
> **Base:** `main`  
> **PR #13 squash merge commit:** `483c7119438c6e3547733ea2a650e4c940af2013`
>
> This guide describes the current working branch. Source code is authoritative. CI compilation, live provider/API behaviour and physical Android-device verification must be recorded separately.
>
> This is an implementation and maintenance guide, not a claim that every Android/device behaviour has been physically verified. Update this file whenever a feature, screen, callback, permission, storage key, schema, service or build workflow changes.

---

## 1. Product summary

Vigil is a local-first Android study workspace combining:

- Planner and daily task queue.
- Focus timer with several timing modes and recorded sessions.
- Syllabus chapter/topic library and component-level progress.
- Task-linked syllabus progress, with reversible completion effects.
- Backlog management and logical-day rollover.
- Study schedule, coaching, sleep and rest protection.
- App-tier access gates and a restricted study browser.
- App/site usage tracking and local analytics.
- Reports, test results and study intelligence.
- Optional, user-triggered AI Studio and AI Coach.
- Settings, local backup/restore and provider configuration.

The Android application is native Kotlin + Jetpack Compose. The HTML prototype/archive is a design and interaction reference; it is not the main application UI and is not loaded as the app's main screen.

### Platform configuration

| Setting | Current source value |
|---|---|
| Application ID / namespace | com.devyash.studyapp |
| Minimum SDK | 26 |
| Compile SDK | 35 |
| Target SDK | 35 |
| Java target | 17 |
| Kotlin JVM target | 17 |
| UI | Jetpack Compose |
| Main module | app1/app |
| Main activity | MainActivity |
| Theme | Vigil Atelier custom Compose theme |

The module uses Android Gradle Plugin, Kotlin Android and Kotlin Compose plugins. Dependencies currently include AndroidX Core KTX, Activity Compose, Compose BOM, UI, graphics, tooling preview, foundation, runtime and text. There is no separate networking/JSON library dependency: Android platform APIs and org.json are used in the implementation.

---

## 2. Repository layout

### Root

| Path | Responsibility |
|---|---|
| .github/workflows/build-apk.yml | Builds debug APK when track.json changes or manually dispatched. |
| .github/workflows/cleanup-and-build.yml | Manual cleanup of previous Actions runs/artifacts, then dispatches the build workflow on main. |
| .gitignore | Excludes local build and sensitive signing material. |
| README.md | User-facing feature guide and navigation overview. |
| app.readme | Earlier detailed implementation/feature/permissions/storage reference; check against this guide because some recent manual changes may not yet be described there. |
| devguide.md | This developer-facing source-of-truth guide. |
| YOUTUBE_CONTENT_FILTER.md | Policy intent and limitations for YouTube filtering. |
| track.json | Build-trigger version marker; currently 78. |
| vigil-ui.html | Standalone UI reference/prototype. |
| html page.zip | Supplied HTML page bundle/reference archive. |

### Android module and resources

| Path | Responsibility |
|---|---|
| app1/settings.gradle.kts | Gradle project/module inclusion. |
| app1/build.gradle.kts | Root Android build configuration. |
| app1/gradle.properties | Gradle properties. |
| app1/app/build.gradle.kts | Android app plugin, SDK levels, Compose, signing and dependencies. |
| app1/app/src/main/AndroidManifest.xml | Permissions, activities, accessibility service and boot receiver declarations. |
| app1/app/src/main/res/ | Launcher resources, strings, theme resources and accessibility-service XML. |
| app1/app/src/main/assets/ | AI contracts, syllabus seed data, tier defaults, gate configuration and logo. |

### Kotlin source inventory

All source files are under app1/app/src/main/java/com/devyash/studyapp/.

| File | Main responsibility |
|---|---|
| MainActivity.kt | Android entry point, activity lifecycle, navigation bridge, permissions, intents, task/store actions and UI refresh. |
| AtelierUi.kt | Main Compose UI: theme, shell, navigation, Today, Planner, Chapter Library, Focus, Reports, AI, Settings, browser, dialogs and task/session controls. |
| SingleWindowActivity.kt | Shared activity base that enforces the app's single-window/resizing policy. |
| PlannerStore.kt | Planner task model, local CRUD, test results, task JSON validation/import/export. |
| FocusTimerStore.kt | Timer state machine, modes, task binding, phase accounting, session persistence, session editing and task/session links. |
| StudyPlanningPlus.kt | Study setup, chapter catalogue persistence, exams, availability, logical date, rollover, reminders and StudyTopicStore. |
| StudyBacklogStore.kt | Six manual backlog lanes, rollover-derived backlog records and backlog import/export. |
| StudyScheduleSettings.kt | Sleep, coaching, rest slots and protected-time calculations. |
| StudyEventLedger.kt | SQLite event audit and local AI report history. |
| UsageTracker.kt | SQLite app/site session database, active-session tracking, totals and AI-ready aggregated usage summaries. |
| AppPolicy.kt | Installed-app visibility, tier defaults, user overrides and focus-lock date. |
| TierSessionManager.kt | Tier access allowance, gate-completion state, elapsed-time accounting and session closure. |
| SiteGuardService.kt | Accessibility observation, app/site gating, window-mode checks, domain extraction and reminder evaluation. |
| FocusMonitorService.kt | Foreground-app polling fallback/monitoring and gate launching. |
| GateActivity.kt | Multi-layer friction gate, option penalties, pause/listen/verification and temporary access grant. |
| BlockedSiteActivity.kt | Blocked-site activity host. |
| BrowserActivity.kt | Restricted WebView study browser, URL validation and navigation. |
| SitePolicy.kt | Built-in/custom site allowlist and blocked-domain decisions. |
| YouTubeContentPolicy.kt | Local visible-text/channel/Shorts filtering rules. |
| BootReceiver.kt | Boot-completed receiver and restoration/startup handling. |
| BlockedSiteActivity.kt | Dedicated blocked destination activity. |
| AppIconCache.kt | Installed application icon memory/disk caching. |
| AiIntegrationShell.kt | AI prompt templates, workload classification and provider fallback routing. |
| AiRequestExecutor.kt | HTTP provider request execution for supported OpenAI-compatible and Gemini-style endpoints. |
| AiSuite.kt | AI feature enum, context construction, prompt creation, output validation and explicit task-draft approval queue. |
| StudyIntelligenceEngine.kt | Local chapter/test metrics, weekly reports, adaptive schedule drafts and full study backup. |
| StudyIntelligenceScreen.kt | Study Intelligence screen UI. |

Note: AtelierUi.kt is intentionally large and contains most visible screens and composables. When changing a screen, trace its callbacks into MainActivity and the relevant store instead of putting persistence/business logic into a composable.

---

## 3. Application startup, navigation and event flow

### Startup

1. Android launches MainActivity.
2. MainActivity extends SingleWindowActivity.
3. Activity reads launch extras, including navigation requests and a pending test-marks task ID.
4. The activity initializes/restores local app state and renders VigilAtelierApp.
5. VigilAtelierApp applies VigilAtelierTheme and builds the common shell.
6. MainActivity exposes a narrow callback/API surface to Compose. UI callbacks call activity methods; activity methods call stores, launch Android Settings/intents, then refresh the UI.
7. The accessibility service is separately enabled by the user in Android Settings. Declaring it in the manifest does not mean it is enabled.

### Navigation destinations

Primary navigation contains Home/Today, Planner, Focus and Reports. The drawer/hub exposes additional destinations and tools:

- AI Studio
- AI Coach
- Controls / Settings
- Study Browser
- Backlog hub and related workspaces
- Study Intelligence / Study Setup where exposed by the current UI

Some screens are implemented as composable destinations in AtelierUi.kt; StudyIntelligenceScreen and StudyPlanningPlusScreen are separate composables.

### MainActivity public bridge

The inspected MainActivity exposes these methods for the UI and Android lifecycle:

- handleLaunchIntent(intent): handles initial and subsequent launch intents, including requested page and marks-task routing.
- consumePendingMarksTaskId(): clears the one-shot pending marks target after the UI consumes it.
- openMarksForTask(taskId): stores the target and routes to the marks editor.
- navigateTo(page): public navigation entry point.
- navigate(page): internal navigation state update.
- toggleTheme() and selectTheme(theme): change theme preference and refresh UI.
- applySystemBars(): updates status/navigation bar appearance for the current theme.
- requestNotificationPermission(): requests the Android 13+ notification permission when needed.
- refreshUi(): increments the activity revision observed by Compose.
- trackingEnabled(): reports the current tracking/enforcement state.
- addTask(task), updateTask(task), removeTask(id): task CRUD entry points. Update/removal must keep task progress snapshots and timer bindings consistent.
- importPlannerJson(), importSettingsJson(), importStudyBackup(): launch JSON import flows and validate/apply via the stores.
- openExternal(url), copyText(title,value): Android URL and clipboard actions.
- openBrowser(), openAccessibilitySettings(): open the browser or Android accessibility settings.
- showNotice(message): show a user-facing notice.
- setLockDate(value): update focus-lock date.
- installedApps(), visibleTierApps(), setAppTier(entry): installed-app and tier manager bridge.
- addBlockedSite(domain,displayName), removeBlockedSite(domain): custom site policy bridge.
- resumeMonitoring(): restart/resume monitoring where permitted.

### Pending test-result notification deep link

The latest inspected commit adds a launch-intent route:

1. A notification is created with open_page=Planner and open_marks_task_id=<task ID>.
2. MainActivity handles the intent and retains the pending task ID.
3. VigilAtelierApp observes pendingMarksTaskId and revision with LaunchedEffect.
4. The UI finds the task in PlannerStore, opens MarksDialog for that task and calls consumePendingMarksTaskId().
5. MarksDialog returns an updated StudyTask; activity.updateTask(updated) persists it.

This prevents the user from landing on Planner without the intended test task being selected.

---

## 4. UI shell and screen inventory

### Shared Atelier design system

AtelierUi.kt defines:

- AtelierPalette and VigilAtelierTheme(dark,content).
- Text, card, button, stamp/badge, section title, metric, field and dialog primitives.
- Shared page hero/header and bottom navigation.
- HubSheet and HubRow for destination navigation.
- Reusable task, metric, timeline, notice, quick-tile and empty-state components.
- Theme popover and custom dialogs.
- Local composition values for palette and revision propagation.

The UI is deliberately custom Compose rather than default platform dialog/card styling. Use the existing palette and components when adding controls. Do not introduce a second visual system or use a WebView to reproduce a native page.

### Home / Today

Primary elements:

- Daily study metrics: efficiency, total study time and focus score. Study duration is based on recorded timer sessions, not simply foreground app time.
- TodayTimerCard: timer mode and start/active timer controls.
- FocusTimerOverlayHost: expanded timer presentation and mini metrics.
- TodayQueueCard: today's planner tasks and their actions.
- RecordedSessionsCard: recorded free-focus and task-linked sessions.
- ExamLockCard: focus-lock state and date information.
- Extended Shield state/information where enabled.

Task status actions are explicit. Completion is not inferred from merely opening a task or running a timer.

### Planner

Planner screen is organised around:

1. Today's Plan.
2. Chapters & Topics.
3. Backlog & Syllabus.

Today's Plan:
- Create, edit and delete tasks.
- Change status among pending, in progress and completed.
- Record test results.
- Start focus for a task.
- Move eligible future tasks to Today.
- Filter Today, Past and Future horizons.
- View task-to-session bindings and edit task associations.
- Import planner JSON and copy/export planner JSON.
- Task categories are grouped in the list.

Task data includes title, subject, chapter, topic, category, task type, planned date, optional start minute, planned duration, priority, status, notes, logged time, completion timestamp and optional test result fields. IDs link task to chapter/topic and recorded sessions.

Past tasks are read-only. Future tasks cannot be started/completed directly; the user must move them to Today. Today is the editable execution horizon.

Chapter Library:
- Search by chapter/topic and filter by subject and class.
- Seeded catalogue is bundled locally; users can create custom subjects/chapters/topics.
- Compact numbered chapter rows show subject/class metadata, title, topic count, stage and expansion affordance.
- Only one chapter is expanded at a time.
- Expanded chapters show lettered topic rows, compact stage selectors and chapter-level stage controls.
- Chapter edit supports subject, class, chapter name, weightage and topic maintenance.
- Add topic, rename topic, remove topic, delete chapter and create a task from a chapter/topic.
- A TASK marker identifies topic records currently represented in task-completion snapshots.
- Loading indicator appears while seed/catalogue setup is prepared.

Topic components:
- Lecture
- Notes
- Practice
- Chapter Test
- Revision
- Mastery

Each component has not_started, done or backlog status. Topic-level overall status is separate. Display-stage choices include Not started, Lecture completed, Notes completed, Practice completed, Revision done and Backlog; Mastery completed is derived when all linked topics have mastery complete. Chapter stage is derived from the least-complete topic, except fully mastered chapters.

Backlog & Syllabus:
- Six manual lanes: deferred, lecture, notes, practice, test_doubts and chapter_debt.
- Topic component backlogs are also surfaced.
- Add/capture, mark done/reopen and delete.
- Rollover may add a record for unfinished copied tasks.

### Task ↔ timer ↔ syllabus integration (latest inspected implementation)

This integration is important; do not revert to the older one-way completion implementation.

- A task set to in_progress is bound to FocusTimerStore.
- Only one planner task may be in progress at a time.
- If another task is already active, the UI stores the requested task and shows a decision flow: finish the current task or stop it, then start the requested task.
- Starting a task binds the timer to its task ID.
- Finishing a task-linked timer updates task loggedMinutes and completion state, writes the recorded session and synchronizes syllabus progress.
- A task completed without an active bound timer still synchronizes syllabus progress through the task update path.
- Returning a task to pending removes its active timer binding when it matches.
- Completing a task clears matching backlog items.
- Deleting a completed task first reverts the syllabus progress credited by that task, then removes the task.
- Editing a completed task's chapter/topic/type/subject/chapter association reverts the previous task credit and applies the new task credit.
- Task/session linking is metadata; linking alone does not mark tasks complete.

### Focus

- Timer mode/configuration and active timer controls.
- Coaching schedule card.
- Coaching days and start/end times.
- Coaching → Plan toggle: controls whether coaching is treated as a fixed block in eligible adaptive plans.
- Sleep and rest windows remain protected.
- Shortcuts to Study Browser, installed app tiers and Accessibility Settings.
- Extended Shield state.

### Reports

Reports combine local records. Areas include:

- Study distribution by subject.
- Seven-day plan execution.
- Daily/weekly/monthly Performance history with previous-period navigation.
- Completed/pending task history and completion totals.
- Focus, planned break and unexpected-break totals.
- AI report history and coaching history.
- Test scores and subject/chapter performance.
- Scheduled/due tests and result-entry actions.
- Weak/strong chapters and topics.
- Syllabus mastery overall and by subject/class.
- Six-category backlog breakdown.
- Plan execution and manual task moves/rollovers.
- App/site usage summaries.
- Session and phase ledger.
- Local event audit.

Do not label app foreground time as learning time. It is an activity observation, not proof of study.

### Study Intelligence / Study Setup

StudyIntelligenceScreen(activity,externalRevision) is a separate screen. StudyIntelligenceEngine supplies:

- Subtopic records and status.
- Chapter metrics based on recorded tests/tasks.
- Weekly plan report.
- Adaptive timetable draft suggestions.
- Full study backup export/import.

StudyPlanningPlusScreen(activity,externalRevision) owns the Study Setup experience, including exams, availability, syllabus catalogue and protected-time-related setup where exposed.

### AI Studio and AI Coach

Six AI Studio features:

1. AI Study Planner.
2. AI Performance Analyst.
3. Smart Focus Notifications.
4. AI Study Assistant.
5. AI Test Analyst.
6. AI Weekly Coach.

AI Coach workspace includes conversation/request composition, active task context, approval queue, coach tools, revision priorities, follow-up practice, recent reports and syllabus progress proposal workflow.

All provider-backed requests are user initiated. The exact prompt/context is reviewed before send. Send reviewed prompt performs the request; Cancel sends nothing. Task proposals are schema-validated and held in a queue. Approve & import / Approve & add is required to modify planner tasks; Discard rejects them. Syllabus progress JSON is previewed and explicitly applied by the user. Copy actions only copy text.

### Controls / Settings

Current UI groups controls into five sections:

- General: profile, focus lock and friction gate.
- Schedule: sleep/rest windows, coaching schedule, coaching-plan inclusion and day boundary.
- Notifications: reminder configuration and notification-related actions.
- AI & Content: High/Low providers and YouTube channel rules.
- Backup: settings/planner JSON import/export and study backup/restore.

Theme selection and installed-app tier controls are also available from the relevant settings/controls surfaces.

### Calendar

VigilCalendarDialog is custom Compose, not Android's stock date picker. It has:
- Previous/next month controls.
- A combined Month Year header/selector.
- An eight-year selection grid.
- A twelve-month selection grid.
- Circular day cells.
- Min/max date constraints and disabled out-of-range dates.
- Cancel and selection actions.

Task creation passes today as the earliest allowed date. Different callers may pass their own bounds. Preserve those bounds when changing the calendar.

### Study Browser

- BrowserActivity hosts the WebView.
- Browser UI is a restricted study-video surface, primarily intended for YouTube study videos, not a general Chrome replacement.
- Built-in study domains and user-approved custom domains are controlled by SitePolicy.
- Direct YouTube watch links are supported.
- URL validation is checked before navigation.
- Shorts and obvious non-educational items are targeted using path/title/visible-text heuristics and page script.
- Browser can show a loading state while navigation is pending.
- Do not claim complete feed blocking, semantic classification or network-level filtering.

### Gate and blocked-site screens

- GateActivity hosts the friction gate.
- GateScreen renders the current gate layer and options.
- CooldownScreen handles temporary waiting/cooldown state.
- BlockedSiteActivity hosts BlockedSiteScreen.
- Gate layers are loaded from gate_layers.json.
- The gate flow is tied to TierSessionManager and the active target package/tier.

---

## 5. Timer and recorded-session internals

### Data models

FocusTimerStore defines:

- FocusTimerConfig: Pomodoro, deep-work, break-cap and related mode configuration.
- FocusPhaseLog: phase/event kind, label, duration seconds and event timestamp.
- FocusSessionRecord: saved session ID/date/end time/mode, task association, subject/chapter/topic, focus/break metrics, reason/score/efficiency, phase logs, apps used, display name/specification, many-to-many taskIds, rawBreakSeconds and rawUnexpectedSeconds.
- FocusTimerState: active/paused/fullscreen flags, mode, phase/index/elapsed/target, total study/break/planned-break/unexpected seconds, breaks used, notifications, tick timestamps, pausedAtWallMs, config, phase logs and apps used.

### Timer modes and transitions

The UI exposes Pomodoro, Deep, One Go and Break Cap. Configuration is persisted locally. FocusTimerStore owns the state machine; UI must call its methods rather than implementing a second timer.

Main methods and purpose:

- snapshot(context): read and advance the persisted timer state using the current wall clock.
- configure(context,mode,config): update mode/config.
- setExtendedShield(context,enabled): toggle strict shield state.
- bindTask(context,id): attach/detach active planner task ID.
- recordUsage(context,label): add observed app usage label to the active session.
- start(context,phase): initialise the timer, reset counters and append Started phase log.
- pause(context): freeze timer and persist pausedAtWallMs; record timer_paused event.
- resume(context): calculate actual paused wall-clock interval, append Paused phase log when applicable, restart ticking and record timer_resumed.
- takeBreak(context): transition from study to planned break where allowed.
- resumeStudy(context): transition from break to study.
- startUnexpected(context): begin unexpected break/interruption phase.
- endUnexpected(context,note): close unexpected phase and return to the appropriate state.
- finish(context,reason): persist a FocusSessionRecord, update linked task time/status where appropriate, synchronize syllabus progress for completed tasks, append event records and reset timer state.
- recentSessions(context,limit): load newest session records.
- updateSessionDetails(...): update display name/specification/subject/chapter/topic.
- updateSessionTaskBindings(context,id,taskIds): update the session's multi-task links.
- sessionsForTask(context,taskId): retrieve all sessions linked to a task.
- todaySessions(context): filter by logical date.
- mode(context), sessions(context), isRunning(context), isPaused(context): state/query helpers.
- remainingMs(context), displaySeconds(state), phaseLabel(state), durationMinutes(context,phase): timer display helpers.
- setDurations(context,focus,short,long): legacy/simple duration configuration.
- completePhase(context): route break completion to resumeStudy or study completion to takeBreak.
- minimize(context), expand(context): switch expanded/fullscreen timer presentation.
- stop(context): stop active state without treating it as a completed study record.

### Session record behaviour

- Sessions are retained locally; the store caps retained session history at 120 entries.
- Default unbound display name is Recorded session N dd-MM-yyyy.
- A session can have zero, one or many task IDs.
- A task can be linked to multiple sessions.
- Legacy records with a single taskId are read into taskIds for compatibility.
- Session/task links are editable metadata and do not change task completion state.
- Recorded Sessions are newest-first and provide View/Edit actions.
- View includes focus, break and unexpected-break totals, task details and timestamped phase/pause logs.
- Edit changes session details and task bindings.
- Unbound finished sessions prompt the user to open Recorded Sessions and add links.

### Pause accounting

The inspected implementation stores pausedAtWallMs. On resume it computes the wall-clock pause duration and appends a pause event to phase logs. Keep this separate from active study and break totals. Do not infer focus duration from wall-clock session length alone.

---

## 6. Planner, task model and test results

### PlannerStore

StudyTask is the core planner record. It includes:
- Stable task ID and title.
- Subject, chapter and optional chapterId.
- Optional topic and topicId.
- Category and taskType.
- Planned date, optional planned start minute and planned duration.
- Priority, status and notes.
- Logged minutes and created/completed timestamps.
- Test score, maximum marks, correct, incorrect, skipped and test duration/result timestamp fields.

SubjectTestResult stores subject-wise test breakdown where present.

PlannerStore functions:

- all(context): parse and return saved task list.
- save(context,tasks): replace persisted task collection.
- add(context,task): append task.
- update(context,task): replace matching task record.
- remove(context,id): remove matching task.
- newTask(...): construct task with generated ID/defaults.
- testResultSchemaDoc(): expose test-result JSON contract.
- exportTestResultJson(task): export test result for a task.
- previewTestResultJson(raw): parse/validate test result without applying it.
- applyTestResultJson(context,raw,fallbackTaskId): apply validated result rows.
- importJson(context,raw): validate/import planner v1 task JSON.
- exportJson(context): export planner tasks.
- Internal date parser and subject-result JSON converters are used by validation and serialization.

### Task status lifecycle

Typical lifecycle:

pending → in_progress → completed

A task can also return to pending or be moved into backlog-related workflows. Status changes are not all equivalent:
- Starting a task binds the timer.
- Completing a task synchronizes its syllabus progress.
- Reopening/uncompleting a completed task reverts its credited syllabus progress.
- Deleting a completed task reverts its credited syllabus progress before deletion.
- Editing a completed task's syllabus mapping/type reverts old credit and applies the updated mapping.
- Finishing a bound timer can complete the task and log focus minutes.
- Only one task can be in progress at a time.

### Marks dialog and notification route

MarksDialog edits score, maximum, correct, incorrect, skipped, duration and subject-level breakdown. The latest manual change routes test-result notifications to the exact task's marks editor instead of merely opening Planner.

---

## 7. Syllabus catalogue and reversible task-progress sync

### StudyPlanningStore

Persists study setup under SharedPreferences name vigil_study_planning_plus. It owns:
- SyllabusChapter records (ID, subject, chapter, status, optional weightage and classLevel).
- Exam records.
- Weekly availability blocks.
- Rollover history.
- Logical-day calculation and task rollover.
- Reminder opt-in state and reminder evaluation.

Important methods:
- today(context): calculate logical date using configured day-conclude minute.
- chapters(context): load/cache syllabus chapters.
- saveChapter(...), updateChapter(...), removeChapter(...): chapter CRUD.
- cycleChapter(...), setChapterStatus(...): chapter status changes.
- exams(...), addExam(...), saveExam(...), removeExam(...): exam CRUD.
- availability(...), addAvailability(...), removeAvailability(...), fitsAvailability(...): weekly availability.
- rollovers(...), rollover(...): rollover history and unfinished task copying.
- reminders(...), setReminders(...): reminder preference.

Chapter status values include Not started, Learning, Revision and Mastered. Weightage is optional and constrained to 0–100. Availability blocks are day/time intervals; overlaps are rejected.

### StudyTopicStore

Persists topic data under SharedPreferences name vigil_chapter_topics. It includes:
- Topic IDs and chapter IDs.
- Subject/chapter/title/note.
- Overall status and lectureDone compatibility field.
- lectureStatus, notesStatus, practiceStatus, chapterTestStatus, revisionStatus and masteryStatus.
- backlogParts.

Important methods:
- all(context), replaceAll(context,...): read/replace topic collection.
- rename(context,id,title): rename topic.
- setStage(context,id,stage): set a topic's display stage.
- setChapterStage(context,chapterId,stage): apply chapter-level stage to topics.
- stage(topic), stage(context,topic): derive display stage.
- chapterStage(items), chapterStage(context,chapterId): derive chapter stage.
- add(context,chapter,title,note): create topic.
- cycle(context,id), setStatus(context,id,status,lectureDone): update overall topic status.
- setProgress(context,id,part,status): update one progress component.
- previewCoachProgressJson(raw): validate and count proposed syllabus progress changes without writing.
- applyCoachProgressJson(context,raw): apply validated local syllabus progress proposal.
- syncedTopicIds(context): return topic IDs referenced by task-completion snapshots, used for TASK badges.
- applyTaskCompletion(context,task): snapshot previous topic/chapter state then apply task-type progress.
- revertTaskCompletion(context,task): restore snapshot and reapply other still-completed tasks overlapping those topics.
- syncTaskChange(context,previous,current): central transition handler for complete/reopen/remap; also clears matching backlog on completion.
- remove(context,id), removeChapter(context,id): topic deletion.
- exportJson(context), importJson(context,raw): topic backup interchange.

### Latest manual implementation: reversible progress snapshots

This is a critical change from the earlier simple one-way task completion logic.

When a task first completes:
1. resolveTaskTargets matches by chapterId where possible, then subject+chapter fallback;
2. determine target topics: chapter_mastery/test target all linked topics; topic-specific tasks target the selected topic; chapter-level tasks without a topic may target all linked topics;
3. save the pre-completion topic status/progress/backlogParts and previous chapter status in task_sync_snapshots, keyed by task ID;
4. apply task-type progress;
5. update chapter mastery status if all topics are mastered.

Task-type effects:
- lecture: lecture component done.
- notes / short_notes: lecture and notes done.
- practice / question_practice: lecture, notes and practice done.
- revision: lecture, notes, practice and revision done; topic moves to Revision unless already Mastered.
- chapter_mastery: all components/mastery done; topic Mastered.
- test: chapter_test done for target topics.
- general/unknown: no syllabus target update.

When completed task is reopened/deleted/remapped:
1. restore the original snapshot for that task;
2. remove that task's snapshot;
3. inspect other completed tasks that still target overlapping topics;
4. reapply those other task effects so restoring one task does not erase valid progress credited by another completed task;
5. save topics and recalculate chapter status.

The TASK badge is based on snapshot topic IDs, not merely on a topic having any progress. Keep task snapshot persistence and the badge calculation consistent.

Potential edge case for future testing: remove/edit/reopen tasks after several completed tasks target the same topic or chapter; ensure snapshots and overlapping task credit remain consistent.

---

## 8. Logical day, rollover and protected schedule

### Logical day

VigilSettingsStore.dayConcludeMinute defines the logical day boundary. StudyPlanningStore.today(context) applies this boundary:
- If the configured boundary is late evening, the logical date advances after that time.
- If the boundary is early morning (before 06:00), times before the boundary belong to the previous logical date.

Use StudyPlanningStore.today(context) for task/session date comparisons. Avoid mixing it with the plain calendar-date helper unless the feature explicitly needs calendar date rather than logical date.

### Rollover

StudyPlanningStore.rollover:
- Calculates target logical date.
- Finds unfinished tasks with a nonblank plannedDate earlier than target date.
- Excludes completed tasks and task IDs already processed.
- Creates copies with new IDs, target date, no planned start, pending status, cleared completion time, zero logged minutes and current creation timestamp.
- Retains originals for Past history.
- Adds rollover history.
- Calls StudyBacklogStore.addFromRollover for original/copy pair.
- Stores processed IDs and last target to prevent duplicate work.
- Records backlog_rollover in StudyEventLedger.

Do not change this to delete originals or mutate old task IDs; the historical task remains.

### StudyScheduleSettings

Preferences name: vigil_study_schedule.

Data:
- Sleep start/end minute; supports a sleep interval crossing midnight.
- Coaching days and start/end minutes.
- Coaching → Plan boolean.
- Up to 12 non-overlapping RestSlot records.

Methods:
- sleepStart/sleepEnd.
- coachingPlanEnabled, coachingStart, coachingEnd, coachingDays.
- setCoachingSchedule(context,days,start,end).
- hasCoachingSchedule.
- setSleep(context,start,end).
- setCoachingPlanEnabled.
- restSlots, addRestSlot, removeRestSlot.
- isProtectedMinute(context,minute,coachingOverride).
- isProtectedInterval(context,start,duration,coachingOverride).
- summary(context).
- Internal saveRest and time formatting helpers.

Sleep/rest are protected. Coaching is treated as a fixed block only when the applicable planning flow includes it; the UI toggle must remain available and must not be removed as a shortcut.

### SmartFocusNotifications

StudyPlanningPlus.kt also defines SmartFocusNotifications.evaluate(context,force):
- Checks notification permission on Android 13+.
- Throttles ordinary evaluation to approximately once per 55 seconds.
- Checks test tasks whose testResultAt has passed and whose score is not yet recorded.
- Sends a notification with an explicit MainActivity deep link to the relevant task's marks editor.
- Separately checks the opt-in study-block reminder preference and upcoming scheduled task window.
- Uses notification IDs/request codes derived from the task ID and records sent test notifications to avoid repeats.

Notifications are local. They are not provider-backed AI notifications.

---

## 9. Backlog

StudyBacklogStore persists manual backlog entries and supports six lanes:

| Stored type | User-facing meaning |
|---|---|
| deferred | Deferred tasks |
| lecture | Lectures / theory |
| notes | Notes and revision |
| practice | DPPs, modules and PYQs |
| test_doubts | Test analysis and doubts |
| chapter_debt | Chapter debt |

StudyBacklogItem includes title, type, subject, chapter, note, done state and creation time.

Functions:
- laneForTask(task): map task category/type to backlog lane.
- all(context): load records.
- add(...): create manual item.
- addFromRollover(context,original,copy): create rollover-related backlog entry.
- clearMatchingBacklogs(context,task): clear matching backlog items on task completion.
- reconcileWithCompletedTasks(context): reconcile stale items.
- setDone(context,id,done), remove(context,id).
- exportJson(context), importJson(context,raw).
- Internal normalisation, matching and save helpers.

Topic component backlogs live in StudyTopicStore and are surfaced with manual backlog items in the UI.

---

## 10. App tiers, friction gates and monitoring

### AppPolicy

AppPolicy.Entry has package name, label and tier. AppPolicy:
- reads persisted app-tier overrides;
- reads bundled default tier assets;
- gets installed packages using PackageManager;
- merges defaults and overrides;
- saves tier list;
- returns tier for a package;
- inserts/updates a package entry;
- stores and reads focus-lock end timestamp;
- reports whether lock is active;
- returns installed entries for the manager UI.

Only installed apps should appear in the installed-app manager. Default tier lists:
- Free: dialer/contacts, messaging, Gmail and WhatsApp variants.
- Tier 1: social/video/streaming apps such as Telegram, Instagram, Facebook, X/Twitter, Reddit, Snapchat, Pinterest, Twitch, TikTok, Netflix, Prime Video and Hotstar.
- Tier 2: selected games and Discord.
- Tier 3: YouTube fallback.

Actual package names are in app1/app/src/main/assets/tiers/*.json. These defaults are data, not a substitute for checking installed packages.

### TierSessionManager

Tracks:
- Tier duration minutes.
- Whether the gate has been completed for a package/tier.
- Allowed remaining duration.
- Foreground session start/end using elapsed realtime.
- Session close and package reset.

Main methods:
- durationMinutes(context,tier), setDurationMinutes.
- gateCompleted(context,package,tier), markGateCompleted.
- allowanceMs(context,package,tier), remainingMs(...).
- onForeground(...): begins/continues an allowed session.
- leaveForeground(...): closes active session.
- resetPackage(...): reset gate/allowance state.
- Internal close(...) accounts elapsed foreground duration.

### SiteGuardService

AccessibilityService declared in AndroidManifest.xml. Its responsibilities:
- Observe window/content events and foreground package.
- Periodically recheck foreground state.
- Close/open UsageTracker app sessions when foreground changes.
- Enforce app tier and temporary allowance through AppPolicy and TierSessionManager.
- Detect restricted window modes and launch a gate where applicable.
- Identify browser packages.
- Extract visible domain from accessible text.
- Pass browser/domain observations to UsageTracker.
- Apply SitePolicy to blocked domains.
- Integrate YouTubeContentPolicy for visible title/channel/Shorts filtering.
- Evaluate SmartFocusNotifications.
- Launch GateActivity or cooldown/blocked-site destinations.

Private helpers include observeForeground, windowModeFor, auditRestrictedWindowModes, launchWindowModeGate, isBrowserPackage, extractDomain, collect, launchGate and launchCooldownGate.

The Accessibility service must be explicitly enabled by the user. Android/OEM behaviour can interrupt it. Do not promise perfect monitoring.

### FocusMonitorService

A separate Service that queries UsageStatsManager events to infer the most recent foreground package and can launch GateActivity for restricted tiers. It is a fallback/monitoring component, not a guarantee of continuous execution. Its private helpers are foreground() and gate(tier,package).

### GateActivity and gate data

GateActivity:
- Loads GateUiLayer/GateUiOption from gate_layers.json.
- Presents layered friction tasks.
- Applies option penalty and layer progression.
- Resets or advances gate layer.
- Supports pause/cooldown and voice/listen-related interaction where available.
- Verifies submitted spoken/text response.
- Grants a temporary allowance through TierSessionManager.
- Returns user to the study context when required.

Public/internal methods include returnToStudy, choose, nextLayer, resetLayer, loadLayers, verify, startPause, listenToPrompt and grant.

Gate data is local. Do not add remote gate dependencies without an explicit product decision.

---

## 11. Site policy, browser and YouTube filter

### SitePolicy

Responsibilities:
- Store custom blocked domains and display names.
- Store custom browser-approved domains.
- Normalize domain values.
- Add/remove custom entries.
- Check whether a domain is allowed in the study browser.
- Check built-in/study domain classification.
- Decide whether a domain is blocked.

Functions include custom, customEntries, add, remove, normalize, customBrowserSites, isBrowserAllowed, addBrowserSite, removeBrowserSite, isBuiltIn, isStudy and isBlocked.

### BrowserActivity

- Extends SingleWindowActivity.
- Owns WebView lifecycle and URL field/navigation.
- navigate(raw) normalizes and attempts navigation.
- checkUrl(raw) checks URL/domain against policy before loading.
- Applies system-bar styling.
- Browser screen composable is StudyBrowserScreen.

Do not describe this as a general-purpose secure browser. Its policy is a client-side navigation gate and page filtering layer.

### YouTubeContentPolicy

- Bundled allowlist of study-channel cues includes the Physics Wallah ecosystem and exam-specific channels.
- Bundled disallow cues target gaming/entertainment.
- User can add custom allowed and blocked channel names.
- Explicit disallow cues take precedence over allow cues.
- Shorts are identified using URL/text heuristics.
- Educational title cues and entertainment/game cues are heuristic.
- Unknown titles may be incorrectly classified or left visible.
- Matching is text/name based, not verified channel-ID identity.

Main methods:
- defaultAllowedChannels(), defaultBlockedChannels().
- customAllowedChannels(), customBlockedChannels().
- setCustomAllowedChannels(), setCustomBlockedChannels().
- blockReason(context,accessibleText).
- Internal isClearlyShorts and containsPhrase helpers.

Raw page text is used locally for filtering and must not be added to the usage database or AI context. Tier 3 YouTube app restriction remains a separate backup restriction. The filter is not network-level.

---

## 12. Usage tracking and local analytics

### UsageTracker storage

SQLite database: vigil_usage.db, version 1.

Tables:
- app_sessions: app package, app label, start/end timestamps and measured duration.
- site_sessions: domain, browser package, start/end timestamps and measured duration.

Indexes exist on app_sessions.started_ms and site_sessions.started_ms. The DB helper is UsageDatabase. Active app/site sessions are temporarily tracked in SharedPreferences so current foreground time can be included before a session closes.

Minimum persisted session duration is approximately 1 second. Do not infer from this that AI automatically receives every raw session.

### Usage models

- UsageTotal(label,durationMs,launches).
- UsageActivity(title,durationMs,startedAt,kind).
- BrowserSiteTotal(browserPackage,domain,durationMs,visits).

### UsageTracker functions

- foregroundApp(context,packageName): switch active app session; ignore/close Vigil itself.
- website(context,rawDomain,browserPackage): normalize and switch active browser-domain session.
- closeAppSession(context), closeSiteSession(context): persist active session.
- todayAppDuration(context), todayLaunches(context), todaySiteVisits(context).
- topAppsToday(context,limit).
- browserBreakdownToday(context): per browser, nested website totals.
- recentToday(context,limit).
- aiReadySummaryToday(context), aiReadySummaryWeek(context): aggregate summaries for AI-eligible features.
- Internal dayStart, DB access and formatDuration helpers.

Browser reporting rule: browser app duration is counted once as the app aggregate. Recognized websites are a nested, non-additive breakdown. Do not add website totals to browser app totals again.

### AI usage boundary

Only Performance Analyst and Weekly Coach can receive aggregated usage summaries. Raw accessibility page text, browser page content, API keys and raw UI text are not AI context. App-open time is not evidence that the user studied.

---

## 13. Local event ledger and AI report history

StudyEventLedger database: vigil_event_ledger.db, version 1. It has an events table with event ID, type, timestamp and JSON payload, plus indexes by time and event type.

Methods:
- record(context,type,payload): append local event.
- recent(context,limit): query recent events.
- prune(context,retentionDays): remove old events; retention is clamped between 30 and 365 days.
- Internal SQLite Helper creates the schema.

AiReportHistory:
- SharedPreferences name vigil_ai_report_history.
- Stores up to 30 report entries.
- save(context,title,body): save report and record ai_report_saved event.
- recent(context,limit): return latest reports.

Events are a local audit trail, not a cloud analytics feed.

---

## 14. AI architecture and approval boundaries

### Files and responsibilities

AiIntegrationShell.kt:
- VigilAiProvider interface.
- Prompt builders for planner, local usage, revision priorities, follow-up practice and weekly coach.
- AiWorkload enum.
- AiProviderRouting selects High/Low provider type, labels/descriptions, configured state, account fallback order and API-key fallback.
- ProviderLimitException represents provider quota/rate-limit failure.

AiRequestExecutor.kt:
- generate(context,workload,prompt) selects accounts for the workload.
- request(account,prompt) dispatches to supported provider format.
- requestOpenAiCompatible(endpoint,account,prompt).
- requestGemini(endpoint,account,prompt).
- post(url,bearerKey,body,gemini) performs HTTP POST and parses response.
- Provider fallback stays within the selected workload tier.

AiSuite.kt:
- AiSuiteFeature enum: PLANNER, PERFORMANCE, NOTIFICATIONS, ASSISTANT, TEST_ANALYST, WEEKLY_COACH.
- AiContextBuilder.build(context,feature): creates scoped JSON context.
- AiFeaturePrompts.prompt(context,feature,request): prepares feature-specific prompt.
- AiOutputValidator.parseTaskDraft(...): validates task proposal output.
- AiDraftApproval.save/pending/approve/discard: explicit task-draft queue.

### Workload routing

Two active tiers:
- High: complex planning, full analysis, test analysis, weekly coaching, revision priorities, follow-up practice and deep assistant work.
- Low: short assistant replies, routine summaries and short support tasks.

Each tier supports up to 10 provider accounts. Quota/rate-limit fallback stays within the selected tier. High must not silently downgrade to Low. Legacy provider type 3 may be migrated into spare Low fallback capacity.

### Request path

1. UI chooses feature and prepares a request.
2. AiContextBuilder builds feature-scoped local context.
3. AiFeaturePrompts constructs prompt.
4. UI shows exact prompt/context for review.
5. User chooses Send reviewed prompt or Cancel.
6. AiRequestExecutor selects account and performs HTTP request.
7. Provider response is parsed.
8. Task draft output is validated by AiOutputValidator.
9. Valid task draft is stored by AiDraftApproval.
10. User explicitly approves/imports or discards.
11. AI report can be saved in AiReportHistory.

No automatic AI request should run in the background. Do not bypass the review/approval gates.

### Context boundaries

Depending on feature, AI context can include:
- Logical date and relevant tasks.
- Subject/chapter/topic/category/type, planned date/time/duration, priority/status, logged time and completion.
- User-entered test marks and counts.
- Sleep/rest/coaching and Coaching → Plan state.
- Chapter/topic progress.
- Backlog records and rollover history.
- Exams and weekly availability.
- Aggregated app/site usage only for Performance Analyst and Weekly Coach.

Missing data must be described as unknown. Never claim that app activity proves learning. Never include raw accessibility page text, full browser page content or API keys.

### AI Coach tools

- Coach conversation/request composer.
- Active task queue context.
- Approval queue.
- Revision priority workflow.
- Follow-up practice workflow.
- Recent report history.
- Structured syllabus progress JSON proposal.

AI may explain or propose. It must not silently change planner state, mark tasks complete, change settings or apply syllabus progress.

### Provider request safety

- User explicitly triggers every provider request.
- Exact prompt/context is shown before sending.
- API keys are encrypted at rest with Android Keystore.
- API keys are excluded from exports, prompts and logs.
- Provider terms and audience restrictions must permit use. Do not work around age restrictions with another person's account.
- Network access is required for provider calls.

---

## 15. Settings, provider credentials and encryption

### VigilSettingsStore

SharedPreferences name: vigil_settings. Provider encryption key alias: vigil.provider.keys.v1.

Main settings:
- Profile name.
- Friction gate layer count and pause seconds.
- Logical day conclude minute.
- Provider endpoint/model/accounts/keys.
- Tier window durations and focus timer settings.
- App tiers.
- Theme/appearance preferences.

Methods:
- profileName, setProfileName.
- frictionLayers, frictionPauseSeconds, setFrictionGate.
- dayConcludeMinute, setDayConcludeMinute.
- providerModel, setProviderModel.
- providerEndpoint, setProviderEndpoint.
- providerKeys, providerAccounts.
- setProviderAccounts, providerKey, setProviderKey, setProviderKeys.
- defaultEndpoint.
- exportJson, importJson.
- Internal readProviderAccounts, encryptProviderKey, decryptProviderKey and secretKey.

Provider account entries contain name, endpoint, model and API key. Up to 10 entries per active tier. Credentials use AES/GCM/NoPadding with an Android Keystore-backed secret key. Export deliberately omits API keys. Imported provider metadata requires credentials to be entered again.

### Settings import/export

VIGIL_SETTINGS_SCHEMA.md defines version 1:
- profile
- providers (High type 1, Low type 2)
- tier windows
- focus timer durations
- app tiers
- friction gate
- dayConcludeMinute
- theme

Legacy provider type 3 is accepted and mapped to Low fallback capacity. YouTube remains Tier 3 fallback. Never export secrets.

---

## 16. JSON schemas and backup formats

| Contract | File | Purpose |
|---|---|---|
| Planner task interchange v1 | app1/app/src/main/assets/AI_BACKLOG_SCHEMA.md | 1–500 task records, validation and task import/export. |
| AI suite contract | app1/app/src/main/assets/AI_SUITE_CONTRACT.md | AI features, request review, context boundaries and approval rules. |
| Syllabus progress v1 | app1/app/src/main/assets/AI_SYLLABUS_PROGRESS_SCHEMA.md | Local chapter/topic progress proposals. |
| Settings v1 | app1/app/src/main/assets/VIGIL_SETTINGS_SCHEMA.md | Settings import/export without API keys. |
| Full study backup v2 | Implemented in StudyIntelligenceEngine | Planner plus supported Study Setup collections, protected-time/coaching settings; API keys excluded. |
| Gate layers | app1/app/src/main/assets/gate_layers.json | Gate layer data. |
| JEE syllabus seed | app1/app/src/main/assets/jee-syllabus.md | Bundled syllabus seed reference. |

### Planner JSON v1

Root requires version=1 and tasks array of 1–500 objects. Required title is 1–120 characters. Supported category values include lecture, notes, question_practice, short_notes, revision, test, analysis, assignment and other. Date is YYYY-MM-DD; plannedStartMinute is 0–1439; plannedMinutes is 1–1440; priority is 1–3; status is pending, in_progress or completed. Additional exported fields can include test data and chapter/topic IDs.

### Syllabus progress v1

Exact schema identifier: vigil.syllabus-progress.v1. Supports up to 300 chapter entries and 5,000 topic entries. Matching uses subject + chapter + topic names, case-insensitive. Progress fields are lecture, notes, practice, chapter_test, revision and mastery; values are not_started, done or backlog. Preview does not write. Apply is an explicit local action. Missing records can be created locally.

### Full study backup

StudyIntelligenceEngine.exportBackup/importBackup handles full supported study backup v2. It includes planner and Study Setup collections plus protected-time/coaching settings. Restore merges planner tasks and replaces supported structured setup collections according to implementation. API keys are excluded. Verify schema/version compatibility before changing backup behaviour.

---

## 17. Android manifest and permissions

Current manifest declares:

| Permission / declaration | Purpose |
|---|---|
| QUERY_ALL_PACKAGES | Enumerate installed apps for the tier manager. |
| RECEIVE_BOOT_COMPLETED | Receive boot completion for startup/monitoring restoration. |
| RECORD_AUDIO | Voice/listen interaction in the friction gate where supported. |
| INTERNET | WebView and explicit AI provider requests. |
| POST_NOTIFICATIONS | Local reminders and test-result notifications on Android 13+. |
| Accessibility service binding | User-enabled SiteGuardService observation/enforcement. |

Queries include launcher activities, HTTPS browsable VIEW and the YouTube package.

Activities:
- BrowserActivity — non-exported.
- BlockedSiteActivity — non-exported.
- GateActivity — non-exported.
- MainActivity — exported launcher activity.

Services/receivers:
- SiteGuardService — exported only with BIND_ACCESSIBILITY_SERVICE permission and accessibility metadata.
- BootReceiver — non-exported, receives BOOT_COMPLETED.

The manifest currently sets allowBackup=false, resizeableActivity=false and the Vigil app theme. Do not add permissions casually. Confirm necessity, platform policy, runtime prompt and user-facing explanation before changing the manifest.

---

## 18. Build and GitHub Actions

### Gradle

- app1 is the Gradle root.
- app1/app is the Android application module.
- Gradle wrapper is generated by the workflow with Gradle 8.9.
- Java 17 is configured.
- Debug and release build types exist; minification is disabled for release.
- If signing secrets are configured, both debug and release use the supplied persistent PKCS12 signing key.

Environment variables:
- VIGIL_KEYSTORE_PATH
- VIGIL_KEYSTORE_PASSWORD
- VIGIL_KEY_ALIAS

Workflow secrets:
- VIGIL_KEYSTORE_BASE64
- VIGIL_KEYSTORE_PASSWORD
- VIGIL_KEY_ALIAS

Never commit keystore files or credentials.

### build-apk.yml

Triggers:
- Push changing track.json only.
- workflow_dispatch.

Steps:
1. Checkout.
2. Set up Temurin Java 17.
3. Set up Gradle 8.9.
4. Generate wrapper.
5. Restore optional persistent PKCS12 key from secret.
6. Run ./gradlew assembleDebug in app1.
7. Upload app-debug.apk as vigil-debug-apk artifact, retention 14 days.

Changes to ordinary Kotlin files alone do not trigger this workflow unless track.json is also changed or workflow_dispatch is used.

### cleanup-and-build.yml

Manual workflow only:
1. Delete previous artifacts.
2. Enumerate previous workflow runs.
3. Cancel active older runs.
4. Wait for them to stop.
5. Delete previous workflow runs.
6. Dispatch build-apk.yml on main.

This workflow intentionally targets main when it dispatches the build. Do not assume it builds the active PR branch.

### Build status and validation

The PR description records Actions build #141 as successful, but the inspected latest PR head SHA did not return a workflow run from the pull_request event lookup. Recheck Actions for the exact head SHA before claiming the latest manual commit was built. A successful build only proves compilation/package creation, not physical-device behaviour.

track.json is currently version 68. Increment it only when intentionally triggering the path-filtered build workflow; do not bump it for every documentation edit unless an APK build is wanted.

---

## 19. UI composable and helper inventory

AtelierUi.kt contains the bulk of UI and these top-level composables/helpers (private helpers are included to make navigation and maintenance easier to trace):

### Theme and primitives
- VigilAtelierTheme
- AText
- AtelierCard
- AtelierButton
- AtelierStamp
- SectionTitle
- MetricCard
- AtelierField
- AtelierDialog

### Shell and navigation
- VigilAtelierApp
- VigilPageHero
- VigilMetricPill
- ThemePopover
- BottomNavigation
- HubSheet
- HubRow
- ExamLockCard

### Today and sessions
- TodayTimerCard
- FocusTimerOverlayHost
- TimerMiniMetric
- TodayQueueCard
- DashboardScreen
- RecordedSessionsCard
- AtelierNotice
- QuickTile
- EmptyCard
- TimelineEntry

### Planner and chapter library
- PlannerScreen
- KkBadge
- KkStageDropdown
- KkInlineSelect
- KkChapterModal
- KkChapterSearchBox
- KkChapterCard
- ChapterTopicsScreen
- PlannerTasksPanel
- TaskCard
- TaskEditorDialog
- MarksDialog
- VigilCalendarDialog

Related private data/helper types:
- KkStageOpt
- KkChapterRowState
- KkTopicDraft
- TaskBadgeSpec
- TaskPrimaryActionSpec
- SubjectScoreDraft
- kkStageOptForTopic
- kkStageOptForChapter
- kkLetter

### Focus, schedule and reports
- CoachingScheduleCard
- ScheduleProtectionCard
- FocusScreen
- ReportsScreen
- TaskBadgeSpec
- TaskPrimaryActionSpec

### AI and settings
- AiStudioScreen
- AiCoachScreen
- ControlsScreen
- SettingsScreen
- YouTubeRulesSettings
- ProviderSettingsCard
- AtelierSecretField
- BacklogHub
- ThemeOption

### Browser, gate and lock
- VigilAppIcon
- StudyBrowserScreen
- BlockedSiteScreen
- GateScreen
- CooldownScreen
- ConfirmDialog
- LockDateDialog
- minimumLockDate
- SiteDialog
- TierDialog

### Other UI callbacks/helpers
- TaskEditorDialog.parseHm
- VigilCalendarDialog.syncYearRange, moveMonth, dateKey
- MarksDialog.addSubjectRow
- AiStudioScreen.generateWithProvider, sendReviewedPrompt
- AiCoachScreen.prepare, send

StudyPlanningPlus.kt additionally defines StudyPlanningPlusScreen and reusable SPText, SPField, SPButton and SPCard. StudyIntelligenceScreen.kt defines StudyIntelligenceScreen, SIHeading, SIField and SIAction.

When adding or changing a button, follow its callback into the activity/store and document the resulting state change. A button's presence in UI is not proof that its operation succeeds on all devices.

---

## 20. Important function/call relationships

Use these flows as the main debugging map.

### Complete a task from Planner

PlannerTasksPanel → TaskCard status callback → MainActivity.updateTask → StudyTopicStore.syncTaskChange(previous,current) → applyTaskCompletion or revertTaskCompletion → StudyBacklogStore.clearMatchingBacklogs → refreshUi.

### Complete a task while timer is bound

FocusTimerStore.finish("finish") → build FocusSessionRecord → persist session → update PlannerStore task loggedMinutes/status → StudyTopicStore.syncTaskChange → StudyEventLedger.record → reset timer state → UI refresh.

### Start a task

PlannerTasksPanel status callback → inspect other in_progress task → if one exists, show finish/stop decision; otherwise FocusTimerStore.bindTask(task.id) → MainActivity.updateTask(task.copy(status=in_progress)) → refresh UI.

### Edit/delete completed task

MainActivity.updateTask/removeTask → compare old/new task → StudyTopicStore.syncTaskChange or revertTaskCompletion → persist task collection → refresh UI. Preserve this ordering so task-linked syllabus progress does not remain credited after the task is removed or remapped.

### Link session to tasks

RecordedSessionsCard / TaskCard session editor → FocusTimerStore.updateSessionTaskBindings → FocusTimerStore.recentSessions/sessionsForTask → UI refresh. This does not change task status.

### Test result reminder

SmartFocusNotifications.evaluate → find due test with no score → create PendingIntent to MainActivity with open_page and open_marks_task_id → MainActivity.handleLaunchIntent → VigilAtelierApp LaunchedEffect → MarksDialog → MainActivity.updateTask.

### Day rollover

StudyPlanningStore.today → StudyPlanningStore.rollover → PlannerStore.all → create pending copies → PlannerStore.save → StudyBacklogStore.addFromRollover → StudyEventLedger.record → persist processed IDs/history.

### Study browser navigation

StudyBrowserScreen → BrowserActivity.navigate → BrowserActivity.checkUrl → SitePolicy.isBrowserAllowed / isStudy → WebView navigation → SiteGuardService visible text/domain observation → YouTubeContentPolicy.blockReason when applicable → UsageTracker.website for recognized domain session.

### App tier gate

SiteGuardService.observeForeground → AppPolicy.tier → TierSessionManager gate/remaining allowance → GateActivity or cooldown → GateScreen → TierSessionManager.markGateCompleted/grant path → return to target/study context.

### Usage reporting

SiteGuardService foreground/domain observations → UsageTracker.foregroundApp / website → active session in preferences → closeAppSession/closeSiteSession writes SQLite → ReportsScreen and UsageTracker summaries query DB. Browser app aggregate and website breakdown are not additive.

### AI request

AI Studio/Coach action → AiContextBuilder.build → AiFeaturePrompts.prompt / AiIntegrationShell prompt helper → show reviewed prompt → AiRequestExecutor.generate → AiProviderRouting account fallback → requestOpenAiCompatible or requestGemini → parse response → AiOutputValidator → AiDraftApproval queue → explicit user approval/discard.

### Full backup

Settings/Study Intelligence UI → StudyIntelligenceEngine.exportBackup or importBackup → PlannerStore and StudyPlanningStore/StudyTopicStore/settings collections → validate version and merge/replace supported records → refresh UI.

---

## 21. Known limitations and test checklist

These are not claims of completed QA. Verify them on the target physical device and Android version.

### Task and syllabus integration
- Complete lecture/notes/practice/revision/test/mastery tasks and verify only intended topic components change.
- Reopen, delete and remap completed tasks; verify snapshots restore prior state.
- Complete two tasks against the same topic, then reopen/delete one; verify remaining task credit remains.
- Complete chapter-wide task and topic-specific task combinations.
- Verify TASK badges appear/disappear consistently with task snapshots.
- Confirm general tasks do not change syllabus progress.
- Verify task completion from Today, Planner and timer all use the same synchronization path.

### Timer and sessions
- Start task → pause → resume → take planned break → resume study → finish.
- Check pause wall time is recorded separately from focus time.
- Verify task logged minutes and session totals.
- Verify free sessions and task-linked sessions.
- Link one session to multiple tasks and multiple sessions to one task.
- Edit session name/specification/task bindings and reopen app.
- Verify newest-first ordering and the 120-session retention cap.
- Verify old single-task session records still load.

### Planner and date
- Test Today/Past/Future restrictions.
- Test Move to Today.
- Test test-result JSON preview/apply and subject-wise breakdown.
- Test notification deep link opens the exact task marks editor.
- Test calendar month/year navigation, year grid, month grid, date bounds and Cancel.
- Test day rollover around both late-night and early-morning boundaries.
- Verify original tasks remain in Past and copies have new IDs/pending status.

### Study Setup and schedule
- Test sleep intervals crossing midnight.
- Test up to 12 rest slots and overlap rejection.
- Test coaching days/times and Coaching → Plan on/off.
- Verify AI/adaptive plans never schedule during sleep/rest.
- Verify coaching only becomes a fixed block when the setting says so.
- Test exam CRUD and availability conflicts.

### Monitoring and gate
- Enable Accessibility service and verify app tier transitions.
- Test gate layers, pause, voice permission path and temporary allowance.
- Test Tier 1/2/3 duration accounting and reset.
- Test window-mode restrictions on supported devices.
- Reboot and verify receiver/monitor restoration.
- Confirm service interruptions do not corrupt active usage/timer state.

### Browser and YouTube
- Test built-in and custom domains.
- Test direct YouTube watch links.
- Test Shorts and non-educational title filtering.
- Test allowlist/disallow precedence and user-defined channels.
- Test unknown/ambiguous titles and changing YouTube UI.
- Confirm raw page text is not persisted or sent to AI.
- Keep Tier 3 YouTube app restriction as backup.

### Usage, reports and AI
- Verify app sessions, launches and browser-domain durations.
- Ensure browser aggregate is not double-counted with website breakdown.
- Verify AI-ready summaries are aggregated and limited to eligible features.
- Verify event ledger and pruning.
- Test each provider endpoint/model and same-tier fallback.
- Confirm High never falls back to Low.
- Confirm prompt review and explicit approval are required.
- Test malformed task/syllabus JSON rejection.
- Confirm API keys are not exported or placed in prompts/logs.

### Platform/build
- Test notification permission denial/grant.
- Test installed-app visibility across Android versions.
- Test app icon cache.
- Verify signing key continuity if a persistent signing key is configured.
- Build the exact PR head, not only main.
- Verify build artifact corresponds to the expected commit.
- Physical-device testing remains mandatory; CI success is not runtime validation.

---

## 22. Documentation and repository consistency notes

- PR #11 is the active work PR targeting main. PR #10 was closed without merging according to the PR description.
- All further work for this change set belongs on feature/task-session-linking-reports-syllabus / PR #11 unless the repository owner explicitly changes that instruction.
- The latest inspected commit is a manual upload commit. Its diff includes test-marks deep-link handling, revised task status/horizon behaviour, topic TASK badges, task completion snapshot/revert logic, UI task-card redesign and notification changes. This guide incorporates those changes.
- README.md in the inspected branch contains an older line identifying PR #9 as current development PR. That line is stale relative to PR #11.
- app.readme has PR #11 scope and recent feature sections, but it is not a complete developer call-graph reference. Keep it as user-facing feature documentation; use devguide.md for architecture and implementation details.
- PR description records Actions build #141 succeeded. The latest inspected head SHA did not return a pull_request workflow run from the workflow-run lookup; verify exact SHA before treating the latest upload commit as built.
- track.json is version 78. Documentation-only changes do not require a version bump unless an APK build is deliberately requested.
- PR #12 on polish/report remains open and unmerged. Do not merge it, close it, create a replacement PR, or alter branch targeting unless explicitly requested.

---

## 23. How to maintain this guide

For every future code change:
1. Identify the owning screen/composable and its callback.
2. Trace callback → MainActivity or service → store/engine → persistence.
3. Update the screen interaction inventory.
4. Update function inventory and call-flow sections.
5. Update data model/storage/schema details.
6. Update manifest/permissions if changed.
7. Update build workflow details if changed.
8. Add regression tests/checklist items for changed behaviour.
9. Recheck README.md and app.readme for stale user-facing claims.
10. Record the exact branch/head SHA and whether that SHA was built/tested.

Never document a planned feature as implemented. Distinguish:
- implemented in source;
- exposed in the current UI;
- compiled in CI;
- physically tested on device.

Those are four different levels of confidence.

---

## 24. Current PR #12 implementation addendum — Test tasks, test analytics and Quizrr PDF

This section supersedes older test-task descriptions elsewhere in this guide wherever they conflict. It describes the current implementation on `polish/report`.

### 24.1 Test task creation rules

A test task is created by choosing the task type `test` / `Test / Paper Analysis` in `TaskEditorDialog`.

- Test tasks are always saved with `subject = "General"`. The subject selector is replaced by a fixed General test label; normal study tasks retain their subject selector.
- Test tasks have a separate coverage scope. The persisted `testScope` values are:
  - `full_syllabus`: includes all syllabus chapters at the selected class level.
  - `full_chapter`: exactly one selected chapter.
  - `multi_chapter`: one or more selected chapters.
  - `topic_wise`: one or more selected chapters plus at least one selected topic.
- `testClassSelection` stores `11th`, `12th`, or `11th + 12th` for full-syllabus tests.
- `testChapterIds` stores the selected chapter IDs; `testTopicIds` stores selected topic IDs. The topic picker is scoped to the selected chapters.
- Chapter selection uses the local `StudyPlanningStore.chapters()` catalogue; topic selection uses `StudyTopicStore.all()`. No syllabus names are sent to a provider unless the user explicitly starts PDF analysis.
- The chapter modal supports multi-selection for multi-chapter and topic-wise tests. Full Chapter mode enforces exactly one chapter. Full Syllabus mode selects chapters automatically from class level.
- Save validation rejects invalid scope, missing chapter selections, a full-chapter selection with anything other than one chapter, topic-wise tests with no topics, and a full-syllabus selection with no matching catalogue chapters.
- Legacy single-chapter fields `chapterId` and `topicId` remain for compatibility with existing planner/task-session links. The new lists are authoritative for test coverage.

### 24.2 Test task data model and persistence

`StudyTask` in `PlannerStore.kt` now includes:

| Field | Type | Meaning |
|---|---|---|
| `testPlatform` | String | Quizrr, MathonGo, PW, Manual or Other |
| `testScope` | String | One of the four coverage modes above |
| `testClassSelection` | String | Class selection for Full Syllabus |
| `testChapterIds` | List<String> | All selected chapter IDs |
| `testTopicIds` | List<String> | All selected topic IDs |
| `testRank` | Int? | Optional rank |
| `testPercentile` | Double? | Optional percentile from 0 to 100 |
| `testTotalQuestions` | Int? | Optional printed/entered total question count |
| `testBreakdownJson` | String | Compact JSON for imported chapter/topic performance breakdowns |

Existing result fields remain: score, maximum, correct, incorrect, skipped, duration, subject-wise `SubjectTestResult` rows, test notes and result reminder timestamp.

All new fields are stored in the local planner SharedPreferences JSON. `PlannerStore.toJson()` and `fromStored()` preserve them. Planner JSON export/import also carries these fields; older task records remain readable through defaults. The planner file version is unchanged because fields are additive and backward-compatible.

### 24.3 Task editor flow

Owner: `AtelierUi.kt`, composable `TaskEditorDialog`.

1. User selects Test / Paper Analysis.
2. Subject is fixed to General.
3. User selects a coverage mode.
4. Full Syllabus: choose 11th, 12th or both; chapter IDs are populated from the catalogue.
5. Full Chapter: open chapter modal and select one chapter.
6. Multi Chapter: open chapter modal and select multiple chapters.
7. Topic-wise: select multiple chapters, then open topic modal and select one or more topics across those chapters.
8. User selects platform and result-notification time.
9. Save validates scope and persists the metadata with the task.
10. For non-test tasks, test-specific fields are cleared/defaulted and the normal subject/chapter/topic workflow remains unchanged.

The standard task chapter/topic selector remains in place for non-test task types. Test coverage selection is separate and does not mutate the ordinary syllabus-task selection.

### 24.4 Manual test result capture

Owner: `AtelierUi.kt`, composable `MarksDialog`; persistence: `PlannerStore.kt`.

Manual result entry includes:
- Total obtained marks and maximum marks.
- Overall correct, incorrect and skipped counts.
- Total duration in minutes.
- Rank.
- Percentile.
- Total number of questions.
- Optional test analysis/mistake notes.
- Repeatable subject-wise rows with marks, maximum, question counts and duration.
- A helper to sum subject rows into overall totals.
- Existing JSON result import/export workflow.

Validation rules:
- Obtained marks cannot exceed maximum marks.
- Question counts must be non-negative and supplied together.
- Duration must be 1–1440 minutes when supplied.
- Rank must be a positive integer.
- Percentile must be within 0–100.
- Total questions must be a positive integer when supplied.

Do not infer a missing value from a blank field. Accuracy can be calculated only when the relevant correct/incorrect counts are present.

### 24.5 Quizrr PDF analysis — structured extraction

The user explicitly selects a PDF through the Android document picker. The file is held in memory for the selected analysis and sent only after the user taps the send action.

Files and call flow:

1. `AtelierUi.kt` — test task editor exposes the Quizrr PDF selection and result-review UI.
2. `MainActivity.kt` — `pickTestResultPdf()` starts the document picker; `onActivityResult()` reads and size-checks the selected PDF; `analyzePendingTestPdf()` builds the extraction prompt; `applyTestPdfAnalysis()` validates and applies the structured result.
3. `AiRequestExecutor.kt` — `analyzeTestPdf()` routes to configured high-capability Gemini accounts, with provider fallback. The request uses the PDF as inline application/pdf data. The PDF bytes are not persisted by this method.
4. `PlannerStore.kt` — stores accepted test fields and JSON breakdown.
5. `VigilReportExporter.kt` — includes accepted test metadata in Reports JSON data.
6. `AtelierUi.kt` — shows the extraction review and requires explicit confirmation before applying values.

Current extraction schema: `vigil.quizrr-result.v2`.

Top-level keys:
- `score`, `maximum`
- `rank`, `percentile`
- `totalQuestions`
- `correct`, `incorrect`, `skipped`
- `durationMinutes`
- `subjects[]`: subject marks, maximum, rank, percentile, total questions, correct/incorrect/skipped and duration.
- `chapters[]`: chapter/subject and marks/question breakdown where printed.
- `topics[]`: topic/chapter/subject and question breakdown where printed.
- `analysisNotes`: at most three short factual observations.

Extraction constraints:
- Return JSON only, without markdown or explanatory prose.
- Use null for values not printed or not legible.
- Do not infer rank, percentile, marks, counts, accuracy or duration.
- Do not invent chapter/topic rows.
- Unsupported breakdowns are empty arrays.
- Non-Quizrr documents return a schema-tagged error.
- The app validates the schema and core total marks before saving.
- Chapter/topic arrays are preserved in `testBreakdownJson`; the current UI shows their counts in the review panel. They are not yet expanded into an editable per-topic correction grid.

Privacy boundary:
- Selecting a file does not itself upload it.
- Upload occurs only after explicit user confirmation.
- The app displays a notice about provider data handling and advises redacting personal identifiers.
- Do not claim that provider-side retention or processing is controlled by Vigil.

### 24.6 Test analytics and Reports UI

Owner: `AtelierUi.kt`, `ReportsScreen`.

The Test Analytics tab includes:
- Weighted average, best and lowest score percentage.
- Overall question accuracy from complete count records only.
- Attempted question accuracy, skipped totals and average recorded duration.
- Latest score change versus the previous recorded test.
- Latest available rank and percentile.
- Score trend and subject-wise weighted performance.
- Per-test cards showing platform, coverage type, chapter count, score and available rank/percentile/question metadata.

`VigilReportExporter.kt` / `VigilReportAnalytics.build()` supplies shared local report JSON. Test entries include platform, score, question counts, duration, rank, percentile, total questions, scope, class selection, selected chapter/topic IDs and the accepted chapter/topic breakdown JSON.

The Reports UI uses the existing Atelier palette, cards, metrics, section headings and buttons. New test controls must continue to use those shared custom Compose components and must render correctly in all five app themes.

### 24.7 Relevant source file responsibilities

| File | Test/report responsibility |
|---|---|
| `AtelierUi.kt` | Task editor, scope picker modals, topic picker, MarksDialog, Quizrr review UI and Reports/Test Analytics visuals. |
| `PlannerStore.kt` | `StudyTask`, `SubjectTestResult`, task creation, local persistence, JSON serialization/import/export and test-result JSON validation. |
| `StudyPlanningPlus.kt` | `SyllabusChapter`, `StudyPlanningStore.chapters()`, `StudyTopic` and `StudyTopicStore.all()`; source of selectable chapters/topics. |
| `StudyIntelligenceEngine.kt` | Syllabus/topic intelligence, local study/test analytics and mastery calculations. |
| `MainActivity.kt` | Document picker, in-memory PDF state, prompt assembly, provider invocation handoff, schema validation, confirmation and task update. |
| `AiRequestExecutor.kt` | HTTPS Gemini PDF request, high-tier provider selection/fallback, request/response parsing and event logging. |
| `VigilReportExporter.kt` | Shared report JSON, complete profile and visual report data; includes test result metadata. |
| `ReportAnalyticsEngine.kt` | Shared deterministic Reports analytics and Weekly Coach summary facts. |
| `StudyEventLedger.kt` | Local audit events for AI requests and study/syllabus changes. |

### 24.8 Regression checklist for test changes

- Create each of the four test coverage types.
- Confirm every test task is saved with General subject.
- Full Syllabus: verify 11th, 12th and combined chapter selection.
- Full Chapter: verify exactly one chapter is required.
- Multi Chapter: verify multiple chapters survive save, app restart, edit and JSON export/import.
- Topic-wise: verify topics are limited to selected chapters and at least one is required.
- Change coverage mode and ensure stale topic IDs are not accidentally included.
- Confirm non-test task creation and ordinary subject/chapter/topic selection remain unchanged.
- Enter manual marks, rank, percentile, total questions and subject rows; close/reopen and confirm persistence.
- Validate invalid rank, percentile, duration, marks and question counts.
- Quizrr: choose PDF, cancel before sending, then analyse; verify JSON-only schema v2 response, null handling, review-before-save and persistence.
- Verify invalid/unsupported PDF response does not alter the task.
- Verify Reports Test Analytics uses only available data and does not treat missing values as zero.
- Verify all five themes and narrow phone layouts.
- Run the Android build before describing the branch as build-verified.



## 2026-12-23 follow-up — Plan test entry, Study break accounting, and recurring AI reports

### Planner test-task entry
- The Plan page's Today’s Plan workspace now exposes two distinct creation actions: ordinary task creation and direct Test task creation.
- The dedicated action opens the existing TaskEditorDialog in test mode, preselecting task type/category `test` and subject `General`.
- It reuses the same test scope controls, class selection, chapter/topic pickers, platform selector, schedule fields, persistence, task list, timer binding, and marks/PDF analysis workflow. It does not create a second test-task storage model.

### Reports → Study: break and unexpected-time accounting
- Study/break/unexpected duration totals must use `FocusSessionRecord.rawStudySeconds`, `rawBreakSeconds`, and `rawUnexpectedSeconds` as the source of truth.
- Phase logs are a detail/timeline source, not the aggregate duration authority. The timer records overtime as a separate phase kind while still counting it as study; pause markers are not study, planned-break, or unexpected-interruption time.
- The Study report now:
  - Includes overtime in the authoritative study duration.
  - Excludes `started` and `paused` marker rows from duration timelines.
  - Displays actual break and unexpected-interruption totals from session counters, including older sessions whose phase logs are absent/incomplete.
  - Displays planned break allowance separately from actual break duration.
  - Shows phase event counts only when phase logs exist and labels missing historical detail as unavailable rather than reporting a false zero.

### Quizrr PDF — observed source depth and next schema
The user-supplied Quizrr QFT PDF is 21 pages and contains eight major sections:
1. Overview: total and subject scores, attempted count, accuracy, positive score, marks lost, duration.
2. Performance analysis: correct, wrong, unattempted and unvisited counts, overall and subject-wise.
3. Score potential: actual score plus 25/50/75/100% error-reduction scenarios, overall and subject-wise.
4. Attempt analysis: perfect, wasted, overtime and confused attempts, overall and subject-wise.
5. Time analysis: subject time, attempts/accuracy and 30-minute question journey buckets.
6. Quality of time: time on correct, incorrect and unattempted questions, overall and subject-wise.
7. Difficulty analysis: easy/moderate/tough attempt correctness and non-attempt counts, overall and subject-wise.
8. Question journey and question-by-question analysis: ordered question visits and per-question subject, chapter, topic, difficulty, time, status, evaluation, attempt overview and question type.

Current PDF schema `vigil.quizrr-result.v2` is a compact marks/subject/chapter/topic summary. It is not yet a faithful representation of the full 21-page analysis. Do not describe v2 as full Quizrr analysis support.

Recommended next schema: `vigil.quizrr-result.v3`, retaining the v2 top-level totals and adding:
- `scorePotential`: actual and error-reduction scenarios by subject.
- `attemptAnalysis`: counts for perfect/wasted/overtime/confused by subject.
- `timeAnalysis`: per-subject time/attempt/accuracy and 30-minute time buckets.
- `timeQuality`: seconds on correct/incorrect/unattempted by subject and overall.
- `difficultyAnalysis`: easy/moderate/tough counts and outcomes by subject.
- `questions[]`: question number, subject, chapter, topic, question type, difficulty, time seconds, status, evaluation, attempt classification, overview, review flag and visit count when explicitly present.
- `questionJourney[]`: ordered time bucket and question/visit events where the PDF makes them readable.
- Preserve unknown fields as null; do not infer omitted source values. Keep original extracted JSON and source PDF association for auditability.
- Extract the PDF in bounded section/page batches if a single model response risks truncating 75 question rows. Validate IDs, ranges, count totals and cross-check subject aggregates locally. Never derive source facts from AI commentary.

### Recurring AI analysis — current implementation boundary
- Current AI Studio provides manual generation actions and persists generated text in AI report history. The current implementation inspected here does not yet demonstrate a scheduled day-end, weekend, or month-end worker/trigger. Do not tell users that automatic recurring analysis is already active until a scheduler, due-window state, and generation result are implemented and verified.
- Existing deterministic local analytics should calculate all totals/trends first. AI should interpret the measured data and produce recommendations; AI must not recalculate authoritative totals or treat app-open time as proof of learning.
- Routing recommendation consistent with the configured two-tier model: Low tier for daily and weekly summaries; High tier for monthly synthesis, repeated-mistake analysis and cross-period strategy. Display actual provider, model and tier used, including fallback.
- Every generated report should show: report type and covered logical period; trigger (automatic/manual); generated timestamp; provider/model/tier; status (scheduled/running/success/partial/failed/skipped); input coverage and missing data; source-record counts; deterministic facts; AI interpretations with confidence/evidence; recommendations with priority and reason; proposed planner changes as drafts only; error/retry details.
- Daily report response should cover actual vs planned study, completed/rolled-over/skipped tasks, focus/break/unexpected time, subject split, test/revision activity, blockers and up to three next-day actions.
- Weekly report should compare this week to the previous week, show consistency and plan adherence, subject balance, backlog/rollover trends, test movement, weak chapters, repeated mistakes and a realistic next-week adjustment proposal.
- Monthly report should show month-over-month trends, test score/rank/percentile movement, subject/chapter mastery evidence, syllabus/backlog movement, sustainable consistency, recurring bottlenecks and next-month strategy.
- All reports must separate measured facts, AI interpretation and proposed actions. Task/schedule imports require explicit Approve/Edit/Reject. No automatic mutation of tasks or schedules.
- Add a Report Run History/Automation Status area so users can see what ran, what data it used, which model responded, whether it succeeded, and what it recommended. A report that did not run or lacked source data must be explicitly marked, never silently omitted.


## 2026-12-24 — Scheduled AI intelligence, report archive, offline queue and persistent Coach notes

### Product decisions
- Daily, weekly and monthly report generation all route through the High capability tier (AiWorkload.WEEKLY_COACH, whose routing type is High). Low tier remains for short interactive AI Coach conversations.
- The AI Coach page now has a Saved Automation Reports archive with separate Daily, Weekly and Monthly filters. Completed reports and failed run records are stored locally; automation responses are also copied into the shared AI Coach conversation inbox.
- The scheduler requests a daily report and a separate next-day planning draft at each logical day conclusion; weekly reports run at the end of logical Sunday; monthly reports run at the end of the final logical date of the month.
- Daily/weekly/monthly reports are separate run types and period keys, so historical runs remain distinguishable.
- All suggestions remain advisory. Planner changes are never applied automatically.

### Scheduling and logical day boundaries
- Owner: VigilAiAutomation.kt.
- VigilSettingsStore.dayConcludeMinute(context) supplies the configured boundary.
- Daily alarm: every calendar day at the configured boundary. StudyPlanningStore.today(context) supplies the logical date key. This preserves the previous-calendar-day rule for boundaries in 00:00–06:00.
- Weekly alarm: Sunday at the configured boundary when boundary is after 06:00; Monday at that boundary when the logical Sunday concludes in the 00:00–06:00 window.
- Monthly alarm: final calendar date at the configured boundary when after 06:00; first calendar date of the next month when the final logical date concludes in the 00:00–06:00 window.
- Alarms are restored from MainActivity.onCreate/onResume and BootReceiver. Android may defer idle alarms; these are best-effort OS alarms, not a hard real-time guarantee.
- On each daily trigger, the engine queues both the daily report and next-day planning request. Weekly/monthly triggers queue their respective report types.

### Offline queue, retries and notifications
- SharedPreferences namespace: vigil_ai_automation.
- Queue key: queue; each job stores id, period, periodKey, creation time, status, attempt count and error.
- Duplicate queued/running requests for the same period key are suppressed.
- Queue statuses used: queued, running, completed, failed.
- Requests are not attempted without a validated internet connection. Failed/queued work is retried when the app resumes, on boot, or when the connectivity receiver fires.
- Successful reports are stored in the local archive and copied into AiChatStore; a notification is posted when a report completes.
- Archive key: history; retained archive is bounded to 200 entries.
- This implementation uses AlarmManager plus receiver/thread execution and connectivity broadcast retry. It is not WorkManager-backed; force-stop and some OEM background restrictions can delay work until the app is opened again. Do not promise execution while the OS has force-stopped the app.

### Next-day planning prompt context
- Uses AiContextBuilder.build(context, AiSuiteFeature.PLANNER), which includes planner tasks/status, syllabus and topic progress, exams, weekly availability, backlog rollover history, protected windows, sleep/rest/coaching settings and related study context.
- Adds compact AI Coach notes and the latest archived report as trend continuity context.
- Explicitly asks the High-tier model to prioritize exam proximity, full-syllabus tests/mocks, revision and remaining syllabus evidence rather than blindly filling time with backlog theory.
- Explicitly requests flexible windows, buffers and fallback options.
- Sleep, rest and coaching windows are constraints. Coaching-time planning remains governed by the existing coachingMayPlanProtectedTime setting; no override is silently enabled.
- Output is advisory; the existing human approval gate remains mandatory before planner changes.

### Persistent AI Coach notes
- Stored under vigil_ai_automation/coach_notes, with a maximum of 40,000 characters (roughly 10,000 tokens depending on language/tokenization).
- AI may return the exact markers:
  <Ai coach in app notes - update/add - start>
  followed by new facts and
  <Ai coach in app notes - update/add - end>.
- VigilAiAutomation.applyNoteUpdate extracts the block, sends both the complete current notes and new information to the High tier, asks it to return a complete concise replacement, validates the size and replaces the local notes.
- The full current notes are included in every scheduled report/planning prompt. No server-side memory is assumed.
- If compaction fails, the original response is retained and the existing notes are not overwritten.
- Direct Coach replies and automated replies both pass through note-update handling.

### AI Coach archive UI
- Owner: AtelierUi.kt, AiCoachScreen.
- Daily, Weekly and Monthly filters show saved report period keys, generated timestamps, status, and report body/error.
- The existing Automations tab remains available for the manual automation panel and inbox.
- Archive data is local; complete profile backup integration for the new archive and notes should be verified/added before describing them as included in backups.

### Source file responsibilities added/updated
| File | Responsibility |
|---|---|
| VigilAiAutomation.kt | Logical boundary scheduling, daily/weekly/monthly triggers, daily planning trigger, persistent queue, report archive, online check, high-tier requests, notification delivery, persistent notes and model-managed note compaction. |
| MainActivity.kt | Initializes schedules and attempts queued work on app creation/resume. |
| BootReceiver.kt | Restores automation alarms and retries pending work after boot. |
| AndroidManifest.xml | Registers automation/connectivity receivers and network-state permission. |
| AtelierUi.kt | Adds period-filtered report history in AI Coach and processes note update blocks from direct Coach responses. |
| AiChatStore.kt | Shared chronological Coach inbox containing direct and automated messages. |
| AiSuite.kt | Builds the local study context used by reports and next-day planning. |
| AiIntegrationShell.kt | Defines High/Low workload routing; WEEKLY_COACH and COMPLEX_REASONING route to High. |
| VigilSettingsStore.kt | Supplies configured day-conclude minute and provider account settings. |
| StudyPlanningPlus.kt | Supplies logical study date, rollover records, exams, availability and schedule context. |

### Important verification / known limitations
- Verify scheduled trigger behavior on a physical device with app process alive, app process killed, reboot, offline-at-trigger, network-restored, and OEM battery optimization enabled.
- AlarmManager may defer alarms in Doze; force-stopped apps cannot execute until relaunched. Queue retry on app resume is a recovery path.
- Current scheduler does not yet expose an editable automation enable/disable setting or a dedicated retry-now button.
- Report archive and notes need explicit complete-profile export/import wiring and schema-version migration review.
- Current notification uses the existing POST_NOTIFICATIONS permission; verify permission is granted on Android 13+.
- No live API-key test has been possible in this development pass. Provider response parsing, quota behavior and note-compaction round trips require a configured High-tier key.
- Build #160 is the first build for this automation implementation; report success/failure must be confirmed from Actions before marking the source as build-verified.


## 2026-12-24 — AI Coach experience and Automations control-centre redesign

### Page structure
- Owner: `AtelierUi.kt`, `AiCoachScreen(activity)` and `AiAutomationPanel(activity)`.
- The top-level page has two primary tabs: **AI Coach** and **Automations**.
- AI Coach contains four local sub-sections:
  - **Chat** — searchable chronological conversation, quick-start prompts, review-before-send flow and local conversation clearing.
  - **Insights** — automation findings, pending planner drafts and unfinished planner priorities.
  - **Memory** — view/edit/save/clear the complete local AI Coach notes document and show its character capacity.
  - **Reports** — filter daily/weekly/monthly automation archives and open/copy individual report details.
- The landing header summarizes unfinished tasks, pending AI draft approvals, automation findings and Low/High provider readiness.
- Chat messages are displayed with role/source labels and timestamps. Automation messages are visually distinguished from direct Coach messages.
- Chat requests include up to the 12 most recent locally saved conversation messages as continuity context. The exact generated prompt is shown for review before network transmission.
- Confirmed requests use `AiRequestExecutor.generate`; the user's message and response are persisted in `AiChatStore`, generated output is saved in `AiReportHistory`, and explicit note-update blocks are processed through `VigilAiAutomation.applyNoteUpdate`.
- Clearing the conversation calls `AiChatStore.clear`; it deliberately does not clear persistent notes or automation report history.

### Automations control centre
- Shows the configured logical day-conclude boundary and the daily, weekly and monthly schedule descriptions.
- Shows persistent queue counts for queued, running and failed jobs, and archive counts.
- Lists the queue's period, period key, attempt count, status and error.
- Retry action calls `VigilAiAutomation.processQueue`; the queue processor itself checks validated connectivity.
- Manual analysis actions cover daily performance, weekly coaching, monthly strategy, next-day planning and test weakness scan. Each uses the existing prompt builder and opens a review dialog before sending.
- Completed manual automation results are copied into `AiChatStore` with an `Automation ·` source and into `AiReportHistory`.
- Provider area shows configured High/Low account labels and local AI request event counts/statuses from `StudyEventLedger`. Token consumption is not measured by the current executor and must not be displayed as measured usage.
- Automation history supports All, Daily, Weekly, Monthly and Next-day planning filters.

### Existing data and API owners
| File / API | Responsibility |
|---|---|
| `AiChatStore.kt` — `recent`, `add`, `exportJson`, `importJson`, `clear` | Stores up to 200 chronological user/assistant messages locally; imports are validated and merged by message ID. |
| `VigilAiAutomation.kt` — `notes`, `saveNotes`, `applyNoteUpdate` | Local notes (40,000-character cap), model-assisted complete-note rewrite, and persistent storage. |
| `VigilAiAutomation.kt` — `queue`, `history`, `enqueue`, `processQueue` | Local scheduled-job queue, report archive, online check, request execution, completion/failure status and notifications. |
| `AiRequestExecutor.kt` — `generate` | Executes provider requests using workload-based High/Low routing and records request lifecycle events. |
| `AiProviderRouting` in `AiIntegrationShell.kt` | Routes complex reasoning, planning and coaching to High; routine assistant work to Low. |
| `AiDraftApproval` | Validates and retains proposed planner changes until explicit approval or rejection. |
| `AiReportHistory` | Stores up to 30 generated AI outputs locally. |
| `StudyEventLedger` | Stores local event metadata for AI request starts/successes/failures and other visible mutations. |

### Theme and interaction requirements
- All new UI uses the existing `AtelierCard`, `AtelierButton`, `AtelierField`, `AtelierStamp`, `MetricCard`, `AtelierNotice`, `AtelierDialog` and `LocalAtelier` palette.
- Do not introduce fixed colors for surfaces/text; all five themes (Obsidian, Paper, Nordic, Matcha, E-Ink) must remain legible.
- Keep the top-level AI Coach / Automations navigation visible and compact. Sub-navigation is horizontally scrollable for narrow phones.
- Keep network requests behind the prompt review/confirmation dialog. No AI suggestion is allowed to mutate planner tasks without the existing approval gate.

### Current limitations to test / future work
- The chat UI currently includes recent conversation text as prompt context, but does not yet provide per-message editing/deletion, multiple named conversation threads, or a dedicated attachment picker for a test/chapter/report.
- Automation findings are persisted as text messages. Structured evidence citations and individual accept/edit/dismiss state for non-planner recommendations are not yet represented as separate data objects.
- Memory management edits the complete notes document and can clear all notes; it does not yet expose individual observation records or per-observation deletion.
- API usage shows request counts and success/failure events only. Token counts, latency, estimated cost and per-model quota data are not currently collected.
- The queue retry button requests processing and the UI refreshes when the page is redrawn; a future observer/polling mechanism could provide live queue updates while a job is running.
- Schedule descriptions are informational; enable/disable controls and editable schedule settings are not part of this page. The configured day boundary remains managed in Settings.
- Verify notes and automation archive are included in complete-profile export/import before claiming complete backup coverage.
- Recheck all five themes, small-screen scrolling, empty states, long report content, offline queue recovery and the manual confirmation gate on a physical device.

---

## 2026-12-24 — Current open PR #13: AI Coach rebuild, conversations, notebooks and automation control centre

Historical PR #13 snapshot. The later implementation addendum at the end of this file is authoritative for the current branch head and supersedes this snapshot wherever details differ.

### PR scope and changed-file inventory

At the time of this historical snapshot, PR #13 contained 22 commits and the seven paths listed below. The PR has since expanded; see the current implementation addendum and live PR file list.

| Changed path | What this PR changes |
|---|---|
| `HTML pages/AI Coach.html` | Standalone dark AI Coach UI/UX prototype showing Overview, AI Coach and Automations tabs, responsive chat, drawers, dialogs, notebook and usage views. It is a reference page, not the Android runtime screen. |
| `app1/app/src/main/java/com/devyash/studyapp/AiChatStore.kt` | Local multi-conversation message store, conversation metadata, active conversation selection, import/export and clear operations. |
| `app1/app/src/main/java/com/devyash/studyapp/AiRequestExecutor.kt` | Captures provider-reported token usage for supported text and Gemini PDF requests; stores model/provider usage records. |
| `app1/app/src/main/java/com/devyash/studyapp/AiSuite.kt` | Keeps the study-context and output-validation/approval contracts used by Coach and planner drafts; the current prompt path includes durable-note instructions and separate task/syllabus proposal contracts. |
| `app1/app/src/main/java/com/devyash/studyapp/AtelierUi.kt` | Implements the Android Overview / AI Coach / Automations experience, rich response rendering, conversation history, notebook editor, model usage, existing-plan confirmation, automation configuration and run details. |
| `app1/app/src/main/java/com/devyash/studyapp/VigilAiAutomation.kt` | Adds five local notebooks, migration of legacy notes, per-automation prompt configuration and notebook routing, and preserves the scheduled queue/retry/report archive. |
| `track.json` | Build marker is currently version 85. This value is already part of the PR head; do not increment it merely for this documentation-only commit. |

No source files outside this list are changed by the current PR diff. Existing planner, reports, timer, syllabus and schedule stores are consumed as context but are not rewritten by this PR.

### 1. Android page structure

The native page is `AiCoachScreen(activity)` in `AtelierUi.kt`. It uses the existing Vigil Atelier Compose design system and has three top-level tabs:

1. **Overview**
   - Explains the study-context and human-approval model.
   - Shows counts for open planner tasks, pending AI planner drafts and automation findings.
   - Shows High- and Low-tier configured provider counts and today's started request count.
   - Shows the latest automation findings with a route into their corresponding conversation.
   - Provides Model usage and AI notebooks entry points.
   - Shows a reminder when planner drafts are waiting for approval.

2. **AI Coach**
   - Displays the currently selected conversation and its messages.
   - Opens past conversations through the history control.
   - Creates a new independent conversation.
   - Provides quick-start prompts for weak chapters, daily planning and test analysis.
   - Lets the user write a free-form request and review the exact prompt before sending.
   - Displays user and assistant messages with source labels and timestamps.
   - Renders headings, ordinary text, numbered lines, bullet lines and pipe-delimited table rows using `AiCoachRichContent`.
   - Provides Copy response and, where relevant, View planned tasks actions.
   - Displays proposed planner tasks in a dedicated approval section with Approve & add and Reject actions.
   - Provides the existing-plan confirmation dialog before a request to plan today is sent when today's planner already contains tasks.

3. **Automations**
   - Opens `AiAutomationPanel(activity, onOpenCoach)`.
   - Shows logical day boundary, queue counts, archive count and automation-message count.
   - Lists four scheduled workflows and their per-workflow configuration controls.
   - Provides five manual analysis actions, each with a prompt-review step.
   - Shows queued/running/failed jobs, retry action and refresh action.
   - Shows High/Low configured account counts, today's request count and recent request lifecycle events.
   - Filters archived runs and opens a run-details dialog.
   - Can open a completed automation result directly in its dedicated AI Coach conversation.

The standalone HTML prototype is useful for design review. It must not be described as a WebView implementation: the actual Android screen is native Compose.

### 2. Conversation data model and lifecycle

Owner: `AiChatStore.kt`.

- `AiChatMessage` stores `id`, `role`, `body`, `source`, `createdAt` and `conversationId`.
- `AiConversation` is derived from stored messages and contains ID, display title, latest timestamp, message count and source.
- The active conversation ID is stored separately. Older records without a conversation ID are read as the legacy `main` conversation.
- `startConversation` creates a UUID and makes it active. `selectConversation` changes the active ID.
- `messages(context, conversationId)` returns only that conversation's messages.
- Conversation titles are derived from the first user message (up to 52 characters), falling back to an automation/source label.
- Conversation history is sorted by most recent activity.
- The local message collection is capped at 200 messages. Each stored body is capped at 12,000 characters and source at 40 characters.
- User and assistant messages are saved locally. Automation messages are saved with an Automation source and a distinct conversation ID, rather than being mixed into the current user chat.
- `clearConversation` removes one conversation and returns the active selection to `main` if that thread was active. `clear` removes all messages and resets the active ID; it does not clear the separate automation notebooks or archive.
- JSON export includes IDs, role, body, source, timestamp and conversation ID. Import accepts at most 200 messages, validates role/body/length, merges by message ID, sorts by timestamp and retains the newest 200.
- The AI Coach request path includes up to the last 12 messages from the current conversation as continuity context, with each included message truncated to 1,800 characters.

### 3. Prompt review, existing-plan reminder and planner approval

The direct Coach request flow remains explicitly user-controlled:

1. The user writes or selects a request.
2. The screen classifies it into a feature/workload path: planner, test analyst, performance/weak-chapter analysis or general assistant.
3. Vigil builds the prompt from the selected feature, local study context, canonical syllabus and general-chat notes.
4. The last 12 conversation messages may be appended for continuity.
5. The exact generated prompt is shown in **Review before sending**.
6. Only **Confirm & send** starts the provider request. Cancel closes the review without sending.
7. The user's message and assistant response are saved in the selected conversation. A generated result is also added to AI report history.
8. An explicit note-update block is processed into the General chat notebook.
9. If the response is a valid task-draft JSON object, it is stored as a pending draft instead of being applied to Planner.

**Existing-plan guard:** when the request asks to plan today and today's plan already has one or more tasks, the UI first shows the current tasks and offers:
- **Review changes** — routes the user to Planner.
- **I know what I'm doing** — proceeds with the exact original user request retained in state; it does not replace the request with generic wording.
- **Cancel** — closes the reminder.

**Planner draft gate:** task drafts are parsed and validated before storage. The UI shows proposed task titles, dates and durations. Only **Approve & add** calls the approval store and writes tasks to Planner. **Reject** discards the pending draft. No model response directly edits existing planner tasks.

The task parser enforces the current planner file version, 1–100 tasks, valid non-empty titles up to 120 characters, known task categories, valid dates, durations of 1–1,440 minutes, priorities 1–3, pending-only status and valid optional start minutes. When context is supplied it also rejects protected sleep/rest/coaching intervals according to the applicable override and checks saved weekly availability. Syllabus-progress proposals remain a separate schema and approval path; they are not automatically applied by this Coach conversation flow.

### 4. Rich response rendering

Owner: `AiCoachRichContent` in `AtelierUi.kt`.

- Lines beginning with Markdown heading markers render as emphasized headings.
- Lines beginning with `- ` or `• ` render as bullet rows.
- Numbered lines render as numbered text.
- Pipe-delimited lines render as compact table-like rows; separator rows made from dashes/colons are omitted.
- Other lines render as ordinary response text.
- This is a lightweight line-oriented renderer, not a complete Markdown parser. Nested Markdown, code highlighting, links and complex table semantics are not guaranteed.
- Assistant messages provide a copy action. The planned-task viewer is a view of existing today's tasks, not an approval shortcut.

### 5. Five separate AI notebooks

Owner: `VigilAiAutomation.kt`, displayed and edited from `AtelierUi.kt`.

The old single notes string is replaced by a JSON object of separate notebook values:

| Notebook ID | UI label | Maximum size | Intended content |
|---|---|---:|---|
| `daily` | Daily analysis | 40,000 characters | Durable context for daily performance automation. |
| `next_day_plan` | Next-day planning | 40,000 characters | Context relevant to next-day planning. |
| `weekly` | Weekly coach | 40,000 characters | Durable context for weekly coaching. |
| `monthly` | Monthly strategy | 40,000 characters | Context relevant to monthly strategy. |
| `general_chat` | General chat | 70,000 characters | Persistent context for direct Coach chat and manual analyses routed to general chat. |

Notebook behavior:
- The notebook list shows each notebook's used/maximum character count and a usage bar.
- The user can open and edit a notebook, save it locally or close the editor.
- The data is stored on the device in the `vigil_ai_automation` SharedPreferences JSON value `coach_notebooks`.
- On first read, if the new notebook object does not exist, the previous `coach_notes` value is migrated into `general_chat`; other notebooks start empty.
- Existing `notes(context)` and `saveNotes(context, value)` compatibility methods now target General chat.
- The four scheduled workflows read the notebook matching their period ID. Manual analysis actions select a matching notebook (daily, weekly, monthly or next-day); the test weakness scan uses General chat.
- Note updates use the exact markers `<Ai coach in app notes - update/add - start>` and `<Ai coach in app notes - update/add - end>`. When a valid non-empty block is present, Vigil asks the High/complex-reasoning route to rewrite the complete selected notebook, preserving useful facts, merging duplicates and avoiding assumptions. The replacement must be non-empty and within that notebook's character limit. The marker block is removed from the displayed response after successful processing.
- A note update is not a direct append: it is a model-assisted rewrite of the bounded notebook. If processing fails, the caller retains the original response via its failure fallback.

### 6. Per-automation configuration

Four configuration keys are supported: `daily`, `next_day_plan`, `weekly` and `monthly`.

- Each automation has a Configure action.
- The editor allows up to 2,000 characters of additional instructions.
- Save stores the text locally as `automation_config_<id>`.
- Reset to defaults saves an empty configuration.
- The configured text is appended to that automation's generated prompt under an automation-specific user-configuration heading.
- Configuration changes the prompt guidance, not the scheduler's logical boundary or tier selection.
- All four scheduled workflows are marked High tier in the UI and use the High-capability coaching workload route.

### 7. Scheduled automations, queue and retry behavior

Owner: `VigilAiAutomation.kt`. This PR retains the scheduler/queue foundation and updates how results are attached to conversations and notebooks.

The four workflow IDs are:
- `daily` — daily performance report.
- `next_day_plan` — next-day plan draft, enqueued with the daily trigger.
- `weekly` — weekly coaching report.
- `monthly` — monthly strategy report.

Scheduling and execution:
- The daily, weekly and monthly triggers use the configured logical day-conclude minute from Settings.
- The weekly trigger handles a logical Sunday ending before 06:00 by concluding on calendar Monday.
- The monthly trigger handles a logical month end before 06:00 by concluding on the first calendar day of the following month.
- A daily trigger enqueues both daily analysis and next-day planning.
- Jobs are persisted locally in the `vigil_ai_automation` SharedPreferences queue and deduplicated while the same job is queued/running.
- Before execution, the scheduler checks for a validated active internet connection. If offline, it schedules another queue check after 10 minutes.
- Only one queue worker runs at a time. The oldest due queued/failed job is selected.
- A shared queue gate spaces successive attempts/jobs by 10 minutes.
- A failed job gets up to three attempts in its retry cycle. After the third failed attempt, the app records the failure, notifies the user and schedules the next retry cycle three hours later.
- A successful job is marked completed, archived, saved as an Automation message in its own conversation and surfaced through a notification.
- The UI exposes queue counts, job status, attempt count and technical error, plus a Retry queued / failed action and Refresh.
- Queue retry is a request to process eligible work; it does not bypass connectivity checks, the queue spacing gate or retry timing.

The scheduler uses AlarmManager and a BroadcastReceiver. Android Doze can defer alarms, and force-stopping the app prevents background execution until the app is launched again. App-resume/network-restoration retry paths remain important recovery behavior and must be tested on target devices.

### 8. Manual automation actions and run history

The Automations tab exposes five manual **Prepare** actions:
- Daily performance.
- Weekly coaching.
- Monthly strategy.
- Next-day planning.
- Test weakness scan.

Each action builds a prompt using the selected AI feature, local study context and the selected notebook, then shows a **Review automation request** dialog before sending. A successful manual run:
- Processes its note-update block against the selected notebook.
- Creates a separate `automation:manual:<timestamp>` conversation.
- Saves the response in AI Coach with an Automation source label.
- Adds the result to `AiReportHistory`.
- Records an `ai_automation_completed` event.

Archived run history is stored locally and capped at 200 records. The UI currently displays up to 60 recent records and supports All, Daily, Weekly, Monthly and Next-day planning filters. Each row can open run details. The details dialog shows period/key, status, creation time, model tier, attempts, retry time when present, and either the technical error or result body. Completed results have an Open result in AI Coach action. This deep link selects the automation's conversation ID.

### 9. Provider-reported token usage

Owner: `AiRequestExecutor.kt` and `AiUsageStore`, surfaced by the Model usage dialog in `AtelierUi.kt`.

- OpenAI-compatible chat-completions responses are inspected for `usage.prompt_tokens`, `usage.completion_tokens` and `usage.total_tokens`.
- Gemini text and Gemini PDF responses are inspected for `usageMetadata.promptTokenCount`, `usageMetadata.candidatesTokenCount` and `usageMetadata.totalTokenCount`.
- Each stored record includes model ID, configured provider/account name, nullable prompt/output/total token counts and occurrence time.
- The local usage history is capped at 500 records.
- Missing provider metadata is stored as unknown/null, not as zero.
- The Model usage dialog groups records by configured model and shows captured tokens for the current calendar day, recorded call count and the provider-managed allowance note.
- Provider APIs do not expose one consistent quota allowance through these integrations. The UI must not invent a daily quota, remaining quota, cost or percentage.
- The request executor still records request-started/succeeded/failed lifecycle events in StudyEventLedger. The Overview and Automations provider summaries use real local request counts; token totals are shown only where the provider actually returned usage metadata.
- Gemini PDF analysis is High-tier/Gemini-only, requires a non-empty PDF no larger than 15 MB, sends the bytes in the request, and records token metadata when returned. The implementation states that the selected PDF is processed in memory and does not retain a local copy or extracted PDF content.

Provider transport remains HTTPS-only, with response parsing for OpenAI-compatible and Gemini-style endpoints. A provider's rate/quota HTTP 429 is surfaced as a provider limit error. A request failure is recorded and provider fallback is attempted according to the existing provider-routing helper.

### 10. AI study context and output contracts used by this page

Owner: `AiSuite.kt`.

The context builder composes local records for the requested AI feature, including:
- Relevant planner tasks (up to 150), with test score/maximum/platform where present.
- Recent recorded focus sessions (up to 25), including subject/chapter/topic, study minutes, mode, focus score and efficiency.
- Chapter catalogue and topic progress across lecture, notes, practice, chapter test, revision and mastery.
- Topic backlog parts.
- Exams and weekly availability.
- Recent backlog rollover history (up to 30).
- Protected sleep/rest/coaching windows and whether coaching may be included in plans.
- Weekly execution report for performance/weekly-coach workloads.
- Chapter/test performance for the applicable analytical workloads.
- Aggregated weekly usage summary for performance and weekly coaching.

Feature prompts instruct the model to use only supplied evidence, avoid inventing marks/availability/mastery/completion, distinguish unknown data and never claim to have changed local data. The six feature types remain Planner, Performance, Notifications, Assistant, Test Analyst and Weekly Coach. Task proposals use the planner JSON version/schema and remain drafts. Syllabus proposals use the separate `vigil.syllabus-progress.v1` contract and require explicit preview/approval in the owning flow.

### 11. Existing-plan reminder fix retained in this PR

The reminder now has a dedicated **Review changes** action that routes directly to Planner. The **I know what I'm doing** action preserves and sends the exact original user request. This avoids replacing a specific request with generic text after the reminder. The reminder is shown only for recognized requests to plan today when today's plan already contains tasks.

The earlier compile fix for the retry-exhaustion notification is also retained: the notification helper receives the Context required to construct and post the notification.

### 12. Commit-by-commit scope in PR #13

The 22 commits currently on the PR branch, in chronological order:

1. `8ce4c60a08` — Fix missing Context in automation retry notification.
2. `d70a524e80` — Trigger APK build for automation notification fix.
3. `f346ed4e35` — Add exact-request confirmation for existing daily plans.
4. `cb9528d581` — Correct existing-plan reminder count interpolation.
5. `8de95324ad` — Trigger APK build for existing-plan prompt flow.
6. `98926d5105` — Add standalone AI Coach UI/UX preview.
7. `eac414dfa3` — Add separate AI Coach conversation history.
8. `a1540eb640` — Add separate AI Coach notebooks and automation settings.
9. `6dd253c9e4` — Wire automation-specific AI notebooks.
10. `68e95e820e` — Include general AI Coach notes in chat context.
11. `f3f7e2fdd0` — Rebuild AI Coach into Overview, chat and automation tabs.
12. `40456a0e78` — Add per-automation configuration controls.
13. `6e22ca7c5d` — Capture provider-reported AI token usage.
14. `d684dc2f98` — Pass context into PDF token usage capture.
15. `92b9d4c49a` — Show provider-reported token usage by model.
16. `c037925e3c` — Add automation run details and Coach deep links.
17. `19565e87b5` — Define durable note update contract for AI Coach.
18. `2d9d2e6bc0` — Render rich AI Coach replies and capture task drafts.
19. `91508bf559` — Correct rich message list formatting pattern.
20. `b7dd975f10` — Add planner review action to existing-plan reminder.
21. `cc2c288e2a` — Fix Kotlin prompt concatenation compile error.
22. `fa4593818c` — Trigger APK build after Kotlin compile fix.

The build-trigger commits update the existing root `track.json` marker. At the inspected PR head it is version 85. Documentation-only commits should not bump it unless an APK build is explicitly required.

### 13. Source ownership and important call paths

| Source | Current PR #13 responsibility |
|---|---|
| `AtelierUi.kt — AiCoachScreen` | Top-level tabs, overview metrics, chat rendering, past-chat selection, new conversations, prompt review, existing-plan reminder, notebook and usage dialogs, planner approval and navigation into automation results. |
| `AtelierUi.kt — AiCoachRichContent` | Lightweight rich-text/table/bullet/numbered response rendering. |
| `AtelierUi.kt — AiAutomationPanel` | Four automation cards/configuration dialogs, five manual runs, queue controls, provider/request summaries, archive filters and run details. |
| `AiChatStore.kt` | Local conversation and message persistence, IDs, active thread, history derivation, JSON import/export and clearing. |
| `AiSuite.kt — AiContextBuilder` | Builds bounded local study context for each AI feature. |
| `AiSuite.kt — AiFeaturePrompts` | Evidence rules, feature instructions, task/syllabus output contracts and note-update contract. |
| `AiSuite.kt — AiOutputValidator` | Validates task JSON, dates, durations, categories, priority, status, slots and protected-time/availability constraints. |
| `AiSuite.kt — AiDraftApproval` | Persists pending task drafts and applies them only after explicit approval. |
| `AiRequestExecutor.kt — generate` | HTTPS provider requests, fallback, response parsing and request lifecycle events. |
| `AiRequestExecutor.kt — analyzeTestPdf` | Gemini PDF upload/analysis path and usage metadata capture. |
| `AiRequestExecutor.kt — AiUsageStore` | Stores and reads up to 500 provider-reported usage records. |
| `VigilAiAutomation.kt — notebooks` | Notebook migration, read/write limits, notebook IDs and automation-specific user instructions. |
| `VigilAiAutomation.kt — applyNoteUpdate` | Marker parsing and High-tier full-notebook rewrite. |
| `VigilAiAutomation.kt — queue/scheduler` | Alarm scheduling, validated-network check, persistent queue, spacing, three-attempt retry cycles, three-hour retry delay, archive and notifications. |

### 14. Current implementation boundaries and verification checklist

The following are source-level facts, not claims of completed device/API verification:

- [ ] Build the exact PR head and inspect the Actions result. The latest commit message requests an APK build; the build outcome must be checked separately before claiming it succeeded.
- [ ] Test the three tabs and all dialogs on a narrow Android screen and each supported Atelier theme.
- [ ] Test creating, switching, reopening and clearing multiple conversations; verify legacy messages appear under `main`.
- [ ] Test message import/export validation and the 200-message cap.
- [ ] Test a direct Coach request with prompt review, Cancel, Confirm & send and a provider failure.
- [ ] Test the existing-plan reminder with a non-empty plan and verify the exact original request survives the **I know what I'm doing** path.
- [ ] Test task-draft parsing, rejection and approval; verify no task is written before approval.
- [ ] Test all five notebooks, character limits, legacy-note migration and each automation's notebook routing.
- [ ] Test explicit note-update blocks, including empty, malformed, over-limit and provider-failure cases.
- [ ] Test per-automation configuration save/reset and verify that it changes prompt guidance without changing schedule.
- [ ] Test daily, weekly and monthly boundary calculations, daily next-day-plan enqueue, queue de-duplication, offline recovery, 10-minute spacing, three failures, notification and three-hour retry.
- [ ] Test opening a completed automation result from Overview and from run details; verify it selects the correct dedicated conversation.
- [ ] Test provider usage metadata for Gemini and OpenAI-compatible responses, missing usage metadata, multiple model IDs and the 500-record cap. Confirm no quota/allowance is fabricated.
- [ ] Test Gemini PDF request limits and verify no PDF bytes or extracted content are persisted locally.
- [ ] Verify notes, conversation messages, automation archive and usage records are included or intentionally excluded in profile backup/restore. Do not claim backup coverage until the backup schema and import/export path are inspected and tested.
- [ ] Verify runtime behavior under Doze, force-stop, reboot, offline-at-trigger and network restoration on the target OEM device.

Known limitations:
- Rich response rendering is intentionally lightweight, not full Markdown.
- Conversation history is capped at 200 messages; individual messages are capped at 12,000 characters.
- The notebook UI edits a complete notebook document. It does not expose individual memory observations with per-item deletion.
- The model-assisted note compaction path requires a working High-tier provider and has not been proven merely by compiling.
- Token counts are only as complete as the metadata returned by each provider. Missing fields remain unknown. Provider quota allowances and costs are not calculated.
- The automation UI exposes retry/refresh but does not provide a dedicated immediate retry-now bypass; queue gates and retry schedule remain enforced.
- Automation scheduling still depends on Android alarm/background execution constraints.
- The current PR changes do not establish that all new conversation/notebook/usage/automation data is part of complete-profile backup/restore.
- A successful compile does not prove live provider requests, alarm delivery or notification permission behavior on a physical device.



## AI Coach prototype integration

The uploaded `vigil-ai-coach-ui.html` is a design/interaction reference; the Android implementation remains native Jetpack Compose.

- Overview exposes **Send & context** and the notebook editor. The chat composer has an attachment action and a visible selected-file chip.
- PDF and image selection use Android's document picker. Bytes are read only for an explicit send and are not copied into app storage or chat history. Both are limited to 15 MB and analyzed through a configured High-tier Gemini account.
- **Attach local study record** adds a bounded local study snapshot to the request.
- Long-press **Send now** opens **Send & Context Options**: attach/detach the five notebooks, open a notebook, choose Auto/Low/High routing, include/exclude study context, toggle the test-file guard and enable prompt review.
- Tier override changes the actual provider account pool. Media analysis remains High-tier Gemini-only.
- The test-analysis guard preserves the exact request and pauses likely test/mock/result-analysis requests without an attachment. The user can attach a PDF, send with the selected file or explicitly bypass the check.
- Prompt review shows the assembled request and requires **Confirm & send** before the provider call.
- Notebook updates accept the legacy marker pair and the prototype's `<ai note update notebook="...">` syntax. Notebook IDs are validated.
- Planner parsing accepts the prototype's named `<planner draft name="...">` wrapper while retaining schema validation and the existing approval gate.

The prototype's per-message memory diff viewer and partial planner approval/rejected-task follow-up are not included; the existing whole-draft approve/reject flow remains unchanged.


## 15. Bundled, tiered AI knowledge

Owner: AiKnowledgeBase.kt, AiSuite.kt, AiRequestExecutor.kt and app1/app/src/main/assets/ai_knowledge/.

### Tier 1 — always attached
Five Markdown files are bundled in app1/app/src/main/assets/ai_knowledge/tier1/: 00_CORE.md, 01_RETRIEVAL_PROTOCOL.md, 02_DATA_POLICY.md, 03_OUTPUT_AND_APPROVAL.md and 04_FILE_CATALOGUE.md. They define the assistant's evidence rules, data policy, retrieval protocol and approval requirements.

Tier 1 is appended to text generation requests and included in AI Suite prompt previews. PDF and image analysis also pass through the same knowledge executor.

### Tier 2 — on-demand local Markdown
All Tier 2 references are compiled into the APK under app1/app/src/main/assets/ai_knowledge/tier2/: chapter_catalogue.md, planner_task_schema.md, syllabus_progress_schema.md, study_data_dictionary.md, test_analysis_reference.md, scheduling_rules.md, backlog_mastery_reference.md, study_structure_change_schema.md and report_metrics_reference.md.

### Retrieval protocol
- Models emit a plain-text marker such as <vigil_fetch id="chapter_catalogue" />; provider-specific tool calling is not required.
- AiKnowledgeBase.execute validates IDs against a hard-coded allowlist and reads matching files with Android AssetManager.
- The app sends a follow-up completion containing the original request, previous response and retrieved reference text. It permits at most two retrieval rounds and three distinct files per round.
- No HTTP request, Hugging Face URL, user-entered repository setting, token, remote cache or network dependency is involved. Tier 2 works offline because files ship in the APK.
- Unknown IDs never become paths. Missing/corrupt bundled files produce an explicit retrieval error. Each file is limited to 180 KB and checked as non-empty text.

### Context and privacy
AiContextBuilder supplies feature-relevant local study records. Full chapter/topic schemas are retrieved only when needed. Personal study records remain local until the user explicitly sends a request that includes relevant context to their configured AI provider. No user data is uploaded to a knowledge repository.

### Provider compatibility
The retrieval protocol uses ordinary text markers, so it does not depend on provider-specific function calling. Configured providers can follow it as long as they return the marker in their text response.

## 15A. Automation-specific prompt library

Four standalone Markdown prompt files are bundled under app1/app/src/main/assets/ai_knowledge/automations/:
- daily_report.md — logical-day report and next-day observations.
- next_day_plan.md — next logical day planner proposal.
- weekly_report.md — seven-day trends and prior-period comparison.
- monthly_report.md — month-level progress, exam readiness and transition strategy.

VigilAiAutomation.runJob selects the matching file through AiKnowledgeBase.automationPrompt(context, period), then appends local report JSON, the relevant automation notebook, previous report context and automation-specific user instructions. Static Markdown contains instructions only; dynamic user data is never stored in these assets. All four prompts are compiled into the APK and readable offline.

## 16. AI Coach message rendering, study changes and background execution

- Every assistant response is rendered in a bordered message card. Markdown supports headings, bold/italic/strikethrough, inline code, fenced code, lists, quotes, tables and links; raw HTML is not executed.
- Planner proposals are parsed into the pending planner draft. Each proposed task has its own selection control; only selected tasks are imported after explicit approval. Reject all clears the pending draft.
- AI can propose chapter, topic and six-lane backlog add/edit/rename/delete operations using `<vigil_structure_update>` and the bundled Tier 2 `study_structure_change_schema.md`. Relevant requests receive a local snapshot of current chapters, topics, progress components and backlog items; this snapshot is sent only to the configured AI provider as part of that user request, never to a knowledge repository.
- Structure proposals are validated and staged locally. The AI Coach shows a change preview; only Approve & apply mutates local syllabus/topic/backlog stores. Reject discards the proposal. Chapter deletion also removes its topics and is called out in the preview.
- Tier 2 files are bundled in `app1/app/src/main/assets/ai_knowledge/tier2/` and loaded locally from Android assets. The app has no Hugging Face integration or external knowledge-repository dependency.
- User-specific study records, request prompts, API keys and usage history are not stored in bundled knowledge assets. The app reads only allowlisted static Markdown files from its APK. User study context is included in provider requests only when relevant to the user's prompt.
- User-triggered chat requests are queued through WorkManager. Request payload and selected attachment URI are stored locally; a connected-network constraint allows the request to continue after the Activity is closed or the user leaves the app. Results and formatted failures are written to the local conversation store and a completion notification is attempted.
- Provider and attachment failures are shown as Markdown error cards. PDF analysis currently requires a Gemini High-tier multimodal account; if unavailable, the response suggests attaching page screenshots instead. Image attachments use the same Gemini multimodal path. Local study record attachments remain local until explicitly included in a provider request.
- Background queue implementation: `AiChatWorker.kt`; request staging: `AiChatBackgroundJobs`; study change review: `AiStudyStructureDraftStore.kt`; knowledge fetch: `AiKnowledgeBase.kt`.
- Verification boundary: a GitHub build confirms compilation only. Local asset retrieval, each provider/model, PDF/image support and device background behavior require runtime testing on a device.


## 2026-12-27 — AI Coach syllabus sync and scheduled automation completion

### Natural-language syllabus and backlog updates
- AiStudyStructureDraftStore.capture now accepts both the full vigil_structure_update contract and the documented vigil.syllabus-progress.v1 JSON returned by ordinary AI Coach chat.
- A model response containing syllabus-progress JSON is normalized into the existing validated study-structure draft format, staged locally and shown in the same review flow. It does not write chapters, topics or backlog items until the user approves.
- This closes the previous gap where the prompt could request syllabus_progress_schema but the chat worker only captured the separate vigil_structure_update wrapper.
- AiDraftApproval now keeps multiple pending task proposals rather than replacing an earlier unapproved proposal. Approving selected tasks retains the unselected proposals.

### Scheduled report data and logical periods
- AiContextBuilder.buildAutomation assembles a period-scoped snapshot for daily, weekly, monthly and next-day-plan jobs.
- Snapshot includes planned/completed task fields and completion timestamps, recorded focus sessions, total/planned/unplanned/unexpected break metrics, all tracked app totals, separate website/domain totals and session rows, chapter/topic progress, all backlog lanes, exams, availability, protected windows and recent event-ledger entries.
- Website/domain totals are a nested browser breakdown and must not be added to browser app totals. App-open time is not study time.
- The automation range uses the same configured Day Conclude boundary as StudyPlanningStore.today(), not calendar midnight.
- At the daily boundary, the report key is the logical day that just concluded; the next-day plan key is the newly started logical day. Weekly and monthly report keys likewise refer to the period that just concluded.
- Default Day Conclude is 22:30. With a boundary after 06:00, logical date D runs from the previous calendar date at the boundary until D at the boundary. With a boundary at or before 06:00, logical date D runs from D at the boundary until the next calendar date at the boundary.

### Automated planner approval
- The scheduled next-day plan response is parsed through AiOutputValidator and staged in the same task approval queue used by chat proposals.
- If saved weekly availability exists, the automation requires task start slots and validates each proposal against availability and protected sleep/rest intervals.
- Tasks are not imported automatically. The AI Coach approval queue remains the only write path for proposed planner tasks.
- Completed automation outputs are saved to the Automation conversation, automation archive and AiReportHistory.

### Report coverage and execution
- Daily, weekly and monthly prompt files explicitly request task execution, focus study, planned/unplanned/unexpected breaks, app-by-app usage and website/domain breakdowns.
- Daily boundary queues Daily Report followed by Next-Day Plan. Queue execution remains single-worker, with 10-minute spacing, up to three attempts per retry cycle and a three-hour retry delay after exhaustion.
- Offline queue retry, Android Doze and force-stop limitations remain; alarm delivery and provider behavior still require device testing.

### Files changed in this pass
- app1/app/src/main/java/com/devyash/studyapp/AiSuite.kt — period-scoped automation evidence and multi-draft task approval.
- app1/app/src/main/java/com/devyash/studyapp/AiStudyStructureDraftStore.kt — natural-language syllabus progress JSON staging.
- app1/app/src/main/java/com/devyash/studyapp/VigilAiAutomation.kt — correct concluded-day keys, next-day task validation/staging and report archive integration.
- app1/app/src/main/assets/ai_knowledge/automations/ — expanded daily, weekly, monthly and next-day prompts.
- app1/app/src/main/assets/ai_knowledge/tier2/report_metrics_reference.md and app1/app/src/main/assets/AI_SUITE_CONTRACT.md — updated metric and execution contracts.

### Verification boundary
- Source changes are committed to PR #13 / polish/ai-coach. A GitHub Actions build and device/provider tests are still required before calling the feature complete.
- The scheduler cannot guarantee exact alarm timing under Android background restrictions. User data for scheduled reports is sent to the configured High-tier provider when each automation actually runs.


---

## 2026-12-28 — Current AI Coach request checklist and implementation status

This is the current status checklist for the open PR #13 branch `polish/ai-coach`. It supersedes the historical seven-file inventory and earlier feature-gap notes above. Status refers to source implementation; CI and physical-device verification are tracked separately.

| Requested feature | Current state | Implementation / boundary |
|---|---|---|
| AI remembers information in local notes | **Implemented** | Five local notebooks (`daily`, `next_day_plan`, `weekly`, `monthly`, `general_chat`) are stored in app-private SharedPreferences. Explicit durable note-update blocks are compacted through High-tier AI and saved locally. |
| AI automatically studies behaviour patterns | **Implemented** | Daily/weekly automation context includes plan-vs-actual tasks, focus sessions, app/site usage, rollovers and prior reports. Prompts now explicitly compare repeated patterns and require evidence across multiple observations. App-open time is not treated as proof of study. |
| Firm accountability personality | **Implemented** | Direct Coach and scheduled automation prompts require direct, specific, evidence-based accountability. They may call out missed commitments and contradictions, but must not shame, insult or guilt-trip. |
| Current task list in every chat message | **Implemented** | Every direct Coach prompt includes up to 250 current planner tasks, even when broader study context is disabled. |
| Attach PDFs and images | **Implemented** | AI Coach document picker accepts PDF and image attachments. The background worker reads the selected URI and sends the bytes through the configured High-tier Gemini multimodal path. |
| Selectively attach app usage data | **Implemented** | The composer checkbox attaches today's app and website totals/session rows using the same daily-report aggregation and browser/site accounting policy. It is opt-in per request. |
| Display-over-other-apps blocker | **Implemented in source; device test pending** | `SiteGuardService.kt` hosts the existing Gate/Cooldown/BlockedSite Compose screens in an accessibility overlay. Build #109 compiled successfully; overlay lifecycle, OEM behaviour and all blocker tiers still require physical-device testing. Existing emergency-exit behaviour was not changed. |
| Floating timer over other apps | **Implemented in source; device test pending** | While the user-enabled accessibility service is running, `SiteGuardService` shows a compact draggable timer chip over app windows. It displays remaining/elapsed time and the current phase, follows pause/break/overtime changes, remembers its screen position and disappears when the timer ends. It does not cover the full screen or intercept touches outside the chip. |
| Deliberate uninstall confirmation | **Implemented in app; Android controls remain authoritative** | Settings → General → Deliberate Uninstall requires the exact phrase `UNINSTALL VIGIL`, then opens Android's normal package-uninstall confirmation. This is only an in-app pause; Android Settings can still uninstall the app directly. |
| Accessibility / force-stop protection | **Not implemented by design** | Vigil does not block Android Settings, prevent disabling its accessibility service, evade force-stop, or resist uninstall. Android retains these controls. If the service is disabled or the app is force-stopped, overlays and monitoring stop until the user enables/reopens Vigil. |
| Emergency restart fallback | **Existing behaviour preserved** | The existing three-restarts-within-30-minutes emergency pause remains unchanged. No additional exit mechanism or OS-level lockout was added. |
| App-specific notification icons | **Implemented** | AI Coach, scheduled automation, focus-monitor, emergency-pause and study-block notifications now use the dedicated monochrome `vigil_notification.xml` vector. |
| High-tier automation routing | **Implemented** | Scheduled automation uses `AiWorkload.WEEKLY_COACH`, which maps to High tier. The UI labels all four scheduled workflows High tier. |
| Try the next High-tier API after every failure | **Implemented** | Shared provider fallback now advances to the next configured account after any request `Exception`, not only HTTP 429/quota failures. If all accounts fail, the last failure is surfaced. |
| Stop automatic retries | **Implemented per job** | Queued/failed automation cards expose **Stop automatic retries**. This marks that job cancelled and prevents future automatic attempts. It does not interrupt a job that is already running. |
| View actual scheduled automation prompts | **Implemented** | Configure dialog → **View actual scheduled prompt** shows and can copy the full prompt assembled for the next run, including current local source data, notebook, previous report and saved instructions. Data can naturally change before the actual execution time. |
| Edit additional automation instructions | **Implemented** | Each scheduled workflow has a 2,000-character local instruction field, save and reset-to-default controls. |
| Markdown rendering | **Implemented for common Markdown; advanced features limited** | Renders headings, paragraphs, bold, italic, strikethrough, inline code, highlighted spans (`==text==`), fenced code blocks, ordered/unordered/check lists, blockquotes, horizontal rules and basic pipe tables. HTTPS links are clickable; standalone HTTPS Markdown images load asynchronously with a 5 MB size cap and image decoding downsampling. Nested structures and syntax highlighting are not supported. |
| View raw AI response | **Implemented** | Assistant message cards expose **Raw**, showing the original Markdown source with Copy and Close actions. |

### Current implementation files

- `AiSuite.kt` — shared prompt construction, current task-list attachment, local notebook inclusion and firm accountability instructions.
- `VigilAiAutomation.kt` — local notebooks, automatic note updates, scheduled queue, High-tier scheduled prompt construction, exact prompt preview, retry scheduling/cancellation, report archive and notification delivery.
- `AiIntegrationShell.kt` — High/Low workload routing and ordered provider-account fallback.
- `AiChatWorker.kt` — background direct-chat execution, PDF/image attachment handling, response persistence and AI Coach notification.
- `AtelierUi.kt` — AI Coach composer and attachment controls, selective usage checkbox, Markdown renderer, Raw response view, automation configuration, actual scheduled-prompt viewer, retry-cancellation control, timer setup notice and deliberate uninstall confirmation.
- `SiteGuardService.kt` — accessibility overlays for app/site blocker screens and the draggable cross-app focus timer chip.
- `GateActivity.kt` — tier-2 friction-layer count.
- `AppIconCache.kt` — app icon cache used by the UI; not the notification glyph.
- `FocusMonitorService.kt`, `BootReceiver.kt`, `StudyPlanningPlus.kt` — other notification entry points now using the Vigil notification vector.
- `app1/app/src/main/res/drawable/vigil_notification.xml` — monochrome small-notification icon.
- `track.json` — build trigger marker.

### Verification boundary and device-test checklist

- Build #109 completed successfully for the accessibility-overlay changes. Build #110 completed successfully for the accountability, provider-fallback, retry-cancellation, scheduled-prompt viewer, notification-icon and Markdown-highlight changes. Build #111 completed successfully after correcting the preview period key to use the next scheduled AlarmManager trigger. Build #112 completed successfully with clickable HTTPS Markdown links and bounded asynchronous HTTPS Markdown-image rendering. Build #113 completed successfully with the floating timer overlay and deliberate in-app uninstall confirmation. The final commit after build #113 updates only this documentation; app source and `track.json` are unchanged.
- Build #113 compiled and uploaded the debug APK successfully. No claim is made that accessibility overlays, floating timer placement, speech input, OEM background execution or notification permission behaviour have been verified on a physical phone.
- After the next successful build, test: AI notebook update and persistence after app restart; recurring behaviour observations; planner task-list inclusion; PDF and image attachment; usage checkbox off/on; High-tier fallback across multiple deliberately invalid/valid accounts; scheduled prompt preview against a real run; cancellation of queued and failed retries; app-specific icons on Android notification shade; Markdown and Raw actions; blocker tiers 1/2/3, cooldown, websites/YouTube, focus lock and window mode; start a timer and switch through several apps; drag the floating chip; pause/resume and enter a break; verify it disappears after the session ends; test the in-app uninstall phrase and cancel Android's uninstall dialog.
- Scheduled retries remain subject to Android AlarmManager/Doze and force-stop restrictions documented above. Cancellation applies to queued/failed jobs, not an in-flight provider request.


## 2026-12-28 — Universal AI tool protocol and on-demand knowledge retrieval

### Universal instructions
- The five Tier 1 files under `app1/app/src/main/assets/ai_knowledge/tier1/` are injected into every provider-backed AI request by `AiKnowledgeBase.addTierOne`.
- `00_CORE.md` is the universal behaviour and tool catalogue. It describes only general capabilities and exact model-emitted tool markers; it contains no automation-specific workflow instructions.
- Automation-specific instructions remain in the four separate files under `ai_knowledge/automations/` and are loaded by `VigilAiAutomation` for their corresponding scheduled/manual automation request. They are not part of ordinary-chat task instructions.

### Model-callable tools and exact interfaces
- Knowledge retrieval: `<vigil_fetch id="DOCUMENT_ID" />`. The app matches the ID against the local allowlist in `AiKnowledgeBase.tierTwoFiles`, reads the bundled Markdown file and sends a follow-up request with its contents.
- Planner proposal: `<planner draft name="OPTIONAL_NAME">JSON</planner draft>`. `AiOutputValidator.parseTaskDraft` validates the JSON; `AiChatWorker` stages valid tasks in `AiDraftApproval`. Planner tasks are not imported until user approval.
- Syllabus progress proposal: return a JSON object with root `"schema":"vigil.syllabus-progress.v1"`. `AiStudyStructureDraftStore.capture` recognises the schema, normalises it to the study-structure draft format, validates it and stages it for user approval.
- Study structure proposal: `<vigil_structure_update>JSON</vigil_structure_update>`, with root `"schema":"vigil.study-structure.v1"`. `AiStudyStructureDraftStore.capture` validates and stages chapter/topic/backlog operations for approval.
- Notebook update: `<ai note update notebook="NOTEBOOK_ID">DURABLE_INFORMATION</ai note update>`. `VigilAiAutomation.applyNoteUpdate` merges the supplied information with the selected notebook using a High-tier request, validates the resulting size and saves the replacement locally. Supported IDs are `general_chat`, `daily`, `next_day_plan`, `weekly`, and `monthly`.
- PDF/image analysis is an app-provided request path for user attachments, not a model-emitted tool marker. It must not be described as a callable response tool.

### Knowledge library catalogue
The on-demand Tier 2 allowlist currently contains:
- `chapter_catalogue`
- `planner_task_schema`
- `syllabus_progress_schema`
- `study_data_dictionary`
- `test_analysis_reference`
- `scheduling_rules`
- `backlog_mastery_reference`
- `study_structure_change_schema`
- `report_metrics_reference`

The corresponding Markdown files are independent bundled assets in `ai_knowledge/tier2/`. Detailed JSON contracts remain in their own schema documents; the universal prompt describes how to request and use them.

### Retrieval execution
- `AiKnowledgeBase.execute` sends the universal instructions with the initial request, detects one or more `vigil_fetch` markers, loads all newly requested allowlisted documents and sends a follow-up containing the retrieved references.
- Retrieval continues when the model requests additional not-yet-loaded documents. There is no fixed per-round file count or fixed retrieval-round count.
- Already loaded documents are not fetched repeatedly. Unknown IDs are not treated as file paths and are reported to the model.
- The local allowlist and per-file size validation remain security boundaries; removing arbitrary request-count limits does not remove path validation.

### Verification boundary
- Source-level implementation updated on `ai/updts`.
- Android compilation and physical-device behaviour still require CI/device verification; do not describe this change as build-verified until a successful build is observed.


## 2026-12-28 — AI Coach export/import workspace (track 115)

### Verified reference documents
Created five bundled references under `app1/app/src/main/assets/ai_knowledge/coach/`:
- `planner_tasks.md` — PlannerStore model, AI draft validator, task approval lifecycle and logical-day rollover.
- `daily_report.md` — daily logical-period evidence and report JSON output.
- `syllabus_backlog_updates.md` — chapter/topic progress, full structure/backlog operations, schemas and approval lifecycle.
- `weekly_report.md` — seven-logical-day evidence, metrics and report output.
- `monthly_report.md` — calendar-month evidence, exam readiness and report output.

These were checked against the current Kotlin implementations, including `PlannerStore`, `AiOutputValidator`, `AiDraftApproval`, `AiContextBuilder.buildAutomation`, `StudyPlanningStore`, `StudyTopicStore`, `StudyBacklogStore`, `AiStudyStructureDraftStore`, `UsageTracker`, `StudyEventLedger` and `VigilAiAutomation`.

### Knowledge retrieval
- Added IDs `planner_tasks`, `daily_report`, `syllabus_backlog_updates`, `weekly_report`, `monthly_report` to `AiKnowledgeBase` allowlist.
- Updated the Tier 1 retrieval protocol and catalogue to list all five coach documents.

### New AI Coach workflow
- Replaced the previous AI Coach UI with five export cards: Planner Tasks, Daily Report, Syllabus & Backlog, Weekly Report and Monthly Report.
- Each action creates a local JSON or Markdown file and opens Android's share chooser with the attachment and instructions.
- The exported context includes current planner tasks, current chapters/topics/backlogs, seven-day focus/session and task evidence, period-specific data, app totals and separate website/domain totals. API keys are not included.
- Added JSON text input and document picker.
- Import supports planner v1 drafts, syllabus-progress v1, study-structure v1, report v1, and a combined `vigil.ai-coach-import.v1` envelope.
- Planner and syllabus/backlog changes are staged for explicit approval. Reports are saved to local `AiReportHistory`.
- The original Coach composable is preserved, uncompiled, in `app1/legacy/AiCoachScreen.kt.disabled`.
- Added a non-exported AndroidX FileProvider limited to `cache/ai_coach_exports/`.

### Important integration limitation
Android's share sheet can send the file and instructions to ChatGPT, Gemini, Claude or another compatible app. The receiving app controls its own new-chat flow and whether the file is attached/opened; Vigil cannot programmatically force a third-party app to create a chat and paste an attachment.

### Verification status
Source changes are committed to `ai/updts`. No successful Android build has yet been verified for track 115. A CI build and device test are still required, especially FileProvider sharing, attachment handling in target AI apps, JSON import validation, and approval flows.


### Build 115 correction
The first CI attempt for the rebuilt Coach screen exposed that the shared Markdown renderer helpers were located in the removed screen block. Their original implementations were restored as shared top-level helpers in `AtelierUi.kt`; the old page itself remains archived in `app1/legacy/AiCoachScreen.kt.disabled`. Track 116 triggers a fresh compilation. Its result must be checked before calling the feature build-verified.


## 24. First-run permissions, unlock identity and device backup (2027-01-02)

### First-run setup
- A fresh install opens the **Welcome to Vigil** setup page before the Dashboard.
- Accessibility opens Android Accessibility Settings. It is required for SiteGuardService app/browser observation, app blocking and accessibility overlays.
- Notification permission is requested on Android 13+.
- Vigil's current blocker and timer overlays use `TYPE_ACCESSIBILITY_OVERLAY`; a separate Display over other apps permission is not required.
- Usage access is not required because usage sessions are observed by the enabled accessibility service.
- Device Administrator is deliberately not requested. Vigil does not need device-admin powers, and Android's normal force-stop/uninstall controls remain available.
- The user may continue without granting permissions; blocking and unlock identity selection will remain unavailable until Accessibility is enabled.

### Screen-unlock identity
- SiteGuardService registers for screen-off, screen-on and `ACTION_USER_PRESENT`. It also checks accessibility events as a fallback to show the selector after unlock.
- The full-screen accessibility overlay asks **Yash**, **Lakshya** or **GUEST** on every unlock.
- Screen-off closes any active usage sessions and clears the active profile. A service restart also clears stale active identity before asking again.
- Only the Yash profile records app and website usage and timer app/domain observations. Selecting Lakshya or GUEST stops usage capture and pauses an active focus timer.
- AI prompt generation, AI Coach exports, test-PDF AI analysis and full personal backup export/restore require the Yash profile.
- The first Yash selection records `yash_tracking_started_at`. Usage reports and AI evidence exclude usage rows before that timestamp because earlier rows cannot reliably be attributed to Yash. The timestamp is carried in the usage-history backup.

### Service resilience and limits
- The Accessibility service is managed by Android independently of MainActivity. Closing the app's visible Activity does not itself disable the accessibility service.
- BootReceiver handles device boot and app replacement; on service reconnection, the identity session is reset and the unlock chooser is restored when the device is unlocked.
- Android can still force-stop, disable, restrict or uninstall an app. Vigil must not attempt to prevent system controls or claim guaranteed always-on operation. If Accessibility is disabled, the user must re-enable it in Android Settings.

### Full device backup
- Settings → Backup → **Export complete profile JSON** writes the supported complete-profile backup plus `usageHistory` from `vigil_usage.db` (app sessions and website sessions).
- **Import complete profile JSON** restores the supported profile/settings/study/session/AI inbox data and replaces the usage-history tables from the backup.
- Older complete-profile backups without `usageHistory` remain accepted; existing usage history is left untouched.
- Provider API keys remain excluded because they are encrypted with the original device's Android Keystore key. Re-enter them on the new device.
- Usage-history import is transactional and validates row counts, timestamps and durations before commit.


## 25. Assistive Ball, screen-region handoff and blocker/browser refinements (2027-01-02)

### Assistive Ball architecture
- `AssistiveBallController.kt` is owned by `SiteGuardService`, not MainActivity. It can therefore remain visible when the Vigil Activity is not in Recents, as long as Android keeps the Accessibility service enabled and the app is not force-stopped/restricted.
- The user grants Android's Display over other apps permission during first-run setup. The controller uses a single `TYPE_APPLICATION_OVERLAY` window and stores position, size and border width in `vigil_assistive_ball`.
- Ball size is adjustable from 42–84 dp; border width is adjustable from 1–8 dp. Drag position is clamped to the screen. A short, bounded fling animation (maximum 42 frames) applies friction and a damped edge bounce; it does not run continuously.
- The compact timer display updates through the existing one-second accessibility-service audit. It shows HH:MM:SS while a timer is active. Border state is green for study, orange for break, red for unexpected break, grey for paused and indigo for screen selection.
- Tap menu exposes timer pause/resume, planned break, unexpected break, end unexpected break, finish, start timer, open Vigil, open PW website and open the study browser.
- Android window layering is system-controlled. Application overlays cannot be guaranteed above every system/security/accessibility overlay. If a platform overlay is above Vigil's ball, Vigil cannot override that Android policy.

### Screen-region capture and Google Search handoff
- Holding the ball for three seconds calls `AccessibilityService.takeScreenshot` (Android 11+). A full-screen selection overlay lets the user drag a rectangle; the cropped bitmap is passed to a prompt chooser.
- Prompt choices are Explain it, Solve it and Answer only. The selected crop is saved temporarily under `cache/assistive_captures`, shared with Google Search using an image share intent, and deleted after 30 minutes on a best-effort basis.
- This is a handoff, not an automated AI Mode submission. Google Search may open its image/Lens flow or another supported share destination; Android and Google's app do not expose a stable public contract for forcing AI Mode, pasting the prompt into it and pressing Send.
- The crop is local to the device until the user chooses the external destination. It is not sent by Vigil to Vigil's own servers.

### Blocker and YouTube
- The blocker is rendered as a full-screen ComposeView using the Accessibility overlay window type; it does not intentionally launch Vigil's MainActivity. If Android rejects the floating blocker window, Vigil returns to Home and reports the failure rather than opening the main Activity as a fallback.
- The restricted YouTube browser runs its education-filter JavaScript after page load and uses a MutationObserver to keep filtering dynamically loaded cards and Shorts surfaces.
- Native YouTube accessibility text checks deny Shorts, configured blocked channels and unmatched non-educational windows. Native-app page structure is not a stable filtering API; the controlled study browser remains the more reliable filtering surface.

### Known limitations in this implementation
- Custom PNG/JPEG icon upload and crop UI are not yet included.
- The ball uses an application-overlay window and therefore cannot be guaranteed above Android system/security overlays or Vigil's higher-priority accessibility overlays.
- Google Search AI Mode cannot be forced to submit automatically; the implementation provides the selected image and prompt through Android's share handoff.
- Physical-device validation is required for vendor-specific overlay behaviour, screenshot capture, accessibility lifecycle and YouTube page changes.


## 25. Assistive ball completion pass (2027-01-02)
- The ball is hosted as an accessibility overlay so it can sit above ordinary application overlays; Android system windows may still cover it.
- Added a transparent image-picker Activity for PNG/JPEG selection, a circular crop preview with horizontal/vertical crop and zoom controls, and persisted crop settings.
- Custom icon decoding is sampled to bound bitmap memory and cached until the URI/crop settings change.
- The confirm control uses an actual 3-second hold before opening Explain/Solve/Answer-only choices.
- The ball can be raised after Vigil attaches its own blocker overlay.
- YouTube study filtering is injected on page finish and uses a throttled MutationObserver to hide Shorts and non-matching recommendations/videos. It applies only inside Vigil's WebView, not the native YouTube app.
- Google Search receives the selected crop and prompt through Android image sharing. Google does not expose a stable public API for forcing AI Mode selection and submission, so the final send step remains controlled by Google's UI.
- Build/device verification is pending.
