# VIGIL — Developer Guide

> **Source of truth:** updated against the current open PR #12 working branch after the test-task scope, test-result metadata and Quizrr PDF pipeline changes.
>
> **Repository:** devyash-cb/studyapp  
> **Active PR:** #12 — Reports, test analytics and study workflow improvements  
> **Branch:** polish/report  
> **Base:** main  
> **Latest inspected branch head before this documentation update:** 93a84d7883463b6c605b6ef41f1a31ebc1245ba2  
> **track.json:** version 78
> **Latest CI:** build #158 succeeded for head 93a84d7883463b6c605b6ef41f1a31ebc1245ba2.  
> **Merge state:** PR #12 remains open; do not merge unless explicitly requested.
>
> The guide is maintained against the PR branch, not the default branch. Source code remains authoritative. CI compilation and physical Android-device verification must be recorded separately.

This is an implementation and maintenance guide, not a claim that every Android/device behaviour has been physically verified. Source code is authoritative when this guide and UI copy disagree. Update this file whenever a feature, screen, callback, permission, storage key, schema, service or build workflow changes.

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
