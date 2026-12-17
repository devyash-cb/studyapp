# How Vigil works — simple guide

This folder contains the Android app.

## The simple picture

When you tap something:
1. A screen made with **Jetpack Compose** shows the page.
2. The screen reads or changes information using a small Kotlin file called a store.
3. If you ask AI for help, Vigil collects the relevant saved information.
4. Vigil sends the request to the provider you configured.
5. If the AI suggests new tasks, Vigil checks them and shows you a draft.
6. The tasks are added only after you press **Approve & import**.

The AI is an adviser. It is not allowed to silently mark your work complete or rewrite your planner.

## Main parts

| File | Job |
|---|---|
| `AtelierUi.kt` | The screens, buttons, cards and dialogs you see |
| `PlannerStore.kt` | Saves study tasks and test marks on the phone |
| `StudyScheduleSettings.kt` | Saves sleep, rest, recurring coaching hours and the Coaching → Plan setting |
| `AiSuite.kt` | Chooses information for each AI tool, writes its instructions and checks task drafts |
| `AiIntegrationShell.kt` | Runs provider requests and chooses configured provider accounts |
| `VigilSettingsStore.kt` | Saves app settings and encrypted API keys |
| `UsageTracker.kt` | Saves app and website usage sessions in SQLite |
| `SiteGuardService.kt` | Watches accessible app/site activity and applies focus rules |

## What is saved today?

### Study planner
A task has a title, subject, chapter, category, planned date, planned minutes, priority, status and notes. It can also have test marks and a start time.

Tasks are stored as JSON in Android SharedPreferences. Study Setup stores chapter progress, exams, availability blocks and rollover history separately in its own local SharedPreferences file.

### Usage diary
App and website sessions are stored in a local SQLite database. Reports show browser app time once as a combined total, with per-domain time nested underneath as a non-additive breakdown. Domain recognition depends on accessible browser text. The AI weekly summary filters short sessions according to the app's existing three-minute rule. Usage time must never be described as confirmed study time.

### Protected time
Sleep is saved as one daily interval. Rest is saved as up to 12 separate non-overlapping slots. The local validator checks proposed timetable tasks against those windows. Recurring coaching days and hours are configured on Focus. When Coaching → Plan is ON, adaptive drafts include coaching as fixed blocks and avoid overlapping study tasks; OFF omits those blocks. Sleep and rest remain protected either way.

### AI
The six AI request modes use feature-scoped context. The context can now include saved planner tasks, protected time, user-entered syllabus chapters, exams, weekly availability and rollover history; weekly app/site summaries remain limited to Performance Analyst and Weekly Coach.

## Study Setup additions

The **Study Setup** page is backed by `StudyPlanningPlus.kt`:

- Syllabus chapter records with user-entered status and optional weightage.
- Exam calendar records with date and note, including edit and remove actions.
- Weekly availability blocks with overlap validation and removal actions.
- Test score trend derived from manually entered Test task marks.
- Automatic daily rollover of unfinished past-date tasks, with local history.
- Optional deterministic reminders for tasks that have a planned start time.

The AI context builder now includes saved syllabus, exams, weekly availability and recent rollover history. AI timetable drafts are rejected locally when a scheduled task falls outside a saved availability block. Empty availability means no availability restriction has been configured; it does not mean the app knows the user's free hours.

## Current development status

**Working foundation**
- Local planner tasks and task status.
- Manual test marks, question counts (correct/incorrect/skipped) and test duration attached to test tasks.
- Local app/site usage records.
- Provider settings with encrypted-at-rest API keys.
- Sleep/rest settings and protected-time validation.
- AI request execution and draft approval for task suggestions.

**Partly implemented / still needs work**
- Six AI request modes are exposed in AI Studio; analysis quality depends on how much data the user has entered.
- Importing an official syllabus automatically; the user must enter chapters and availability.
- Historical trend charts, repeated-mistake analysis and subject-consistency metrics across multiple exam sessions.
- Reliable exact-time reminders if the Accessibility service is stopped; the current reminder engine depends on periodic service checks.
- Reliable YouTube Shorts and PiP handling across devices.

## Study Intelligence

StudyIntelligenceEngine.kt provides local, deterministic calculations:

- Subtopics extend the syllabus hierarchy below each manually entered chapter.
- Chapter metrics group manually entered test marks and optional correct/incorrect/skipped counts plus duration by subject and chapter. Accuracy excludes skipped questions; time-per-question includes all recorded questions.
- Weekly reports compare planner tasks due in the previous seven days with completed tasks and rollover history.
- Adaptive timetable generation creates a reviewable draft using saved availability, task priority, protected sleep/rest intervals and optional fixed coaching blocks.
- Version 2 study backup exports planner tasks, syllabus, subtopics, exams, availability, rollover history, sleep/rest settings and recurring coaching days/hours. Restore merges planner tasks and replaces the structured Study Setup collections. Provider credentials are never exported.

StudyIntelligenceScreen.kt exposes the report, chapter metrics, subtopic tracker, adaptive draft and backup/restore controls. The Study Intelligence destination is available from the utility hub.

AI provider requests now require an explicit review of the exact prompt/context. A user must confirm the reviewed prompt before any network request begins.

YouTube allowlist matching is now active in YouTubeContentPolicy.blockReason: blocked-channel rules take precedence, then allowlisted channel matches bypass title heuristics. Matching remains dependent on channel names being exposed in accessibility text.

## Remaining limitations (not represented as completed)

- Official JEE/CBSE syllabus downloads/imports and verified chapter-weightage datasets are not bundled.
- Question-level correct/incorrect/skipped counts and time-per-question are now captured when entered on a test task. Repeated-mistake analysis is still unavailable because individual question identities and error categories are not recorded.
- Availability conflict-free optimisation beyond saved-block validation and automatic school/coaching timetable detection still need expansion.
- Adaptive drafts are deterministic and reviewable, not machine-learned; they do not yet balance every task-task dependency or automatically infer coaching/school schedules. Coaching hours must be entered manually on Focus.
- YouTube channel matching is not based on verified channel IDs. Accessibility visibility and per-card blocking remain best-effort; physical-device validation is still required. YouTube remains in Tier 3 as the whole-app backup.
- Exact-time reminders are not guaranteed if Android stops the Accessibility service; no exact-alarm guarantee is claimed.
- Provider compatibility, quotas and live AI response quality still require testing with a permitted provider. The app must follow the provider's age and audience terms.
- Split-screen/PiP behavior remains device- and Android-version-dependent.
## Safety and privacy rules

- Do not put API keys in source code, GitHub or screenshots.
- Do not send AI requests automatically in the background.
- Do not treat app-open time as proof of learning.
- Validate AI task suggestions locally.
- Ask the user before importing an AI-generated task draft.
- Never let AI mark tasks completed.
- Keep protected sleep/rest windows blocked unless the one explicit Weekly Coach setting allows otherwise.
