# Vigil

**Vigil is an Android app that helps you protect study time and organise study tasks.**

Think of it as three simple tools in one app:

1. **Focus guard** — applies the app and website rules you choose.
2. **Study planner** — keeps a list of the work you want to finish.
3. **AI study helper** — can review the information you have saved and suggest what to do next.

Vigil is built with Kotlin and Jetpack Compose. Your planner and usage records are stored on your phone.

## Start using Vigil

### 1. Set up your study tasks

Open **Planner** and tap **Create a task**.

For every task, you can enter:
- **Title:** what you need to do, such as “Finish Chemical Bonding questions”.
- **Subject:** Physics, Chemistry, Maths, etc.
- **Chapter:** the chapter this task belongs to.
- **Category:** lecture, notes, question practice, revision, test, analysis, assignment or other.
- **Date:** when you plan to do it.
- **Minutes:** how long you think it will take.
- **Priority:** 1 (normal) to 3 (highest).
- **Status:** pending, in progress or completed.

**How to enter your syllabus:** Open **Study Setup** from the utility hub and add your subjects and chapters. You can set each chapter's progress and optionally enter its weightage. Planner tasks remain useful for individual lectures, practice sets and revisions within each chapter.
- Chemistry · Chemical Bonding · Watch remaining lectures
- Chemistry · Chemical Bonding · Finish module questions
- Chemistry · Chemical Bonding · Revise mistakes

Mark a task completed only when that particular piece of work is actually finished. This gives the AI a more honest picture of your progress.

### 2. Enter your backlog

A backlog is simply work you still need to do.

- Add each unfinished chapter or activity as a task.
- Put its subject and chapter in the matching fields.
- Give it a realistic duration and priority.
- Leave it **Pending** if you have not started, or set it to **In progress** if you have started.
- Add a planned date if you have chosen one.

The Planner shows pending and completed totals. It does not yet calculate a separate, automatic chapter-backlog dashboard or infer unfinished syllabus from your video history.

### 3. Record test marks

Create a task with the **Test** category. Open its marks action and enter:
- Marks obtained
- Maximum marks

Vigil saves these numbers with that task. The AI can use saved marks, but chapter-wise test analysis is only as complete as the marks and chapter names you enter.

### 4. Protect sleep and rest

In Planner, use the **Protected time** card:
- Set your daily sleep start and end time. Sleep can cross midnight.
- Add up to 12 separate rest slots.
- Rest slots cannot overlap one another.
- Set recurring coaching days and hours on the **Focus** page (days 1–7 mean Monday–Sunday).
- Keep **Coaching → Plan** OFF to omit coaching sessions from adaptive timetable drafts, or turn it ON to insert them as fixed blocks. Study tasks will not overlap those blocks.
- Sleep and rest remain protected regardless of the coaching toggle.

### 5. Understand what the AI can see

Vigil builds a small context from the information already stored on your phone.

It can currently send:
- Your saved task titles, subjects, chapters, categories, dates, planned minutes, priorities and statuses.
- Test marks saved on tasks.
- Your sleep and rest windows.
- A weekly app/website usage summary for Performance Analyst and Weekly Coach only.

It does **not** automatically know:
- Your official syllabus or chapter weightage unless you enter the chapters and optional weightage yourself.
- Which lectures you have watched or understood.
- Your exam dates unless you include them in a request or task note.
- Your school/coaching timetable or free hours.
- Whether app-open time was genuine study.

Do not expect it to guess missing facts. Add the information to your tasks or request, and check its suggestions.

## Structured study setup

Open **Study Setup** from the utility hub to maintain information that previously had to be typed into AI requests:

- **Syllabus:** add subjects and chapters, optionally enter chapter weightage, and cycle each chapter through Not started → Learning → Revision → Mastered. Progress is based only on the chapters you entered.
- **Exam calendar:** save, edit and remove exam names, dates and notes.
- **Weekly availability:** save and remove non-overlapping day/time blocks for school, coaching or available study time. AI timetable drafts are checked against these blocks when a date and start time are supplied.
- **Test trends:** recorded test marks appear in a score trend and average.
- **Backlog rollover:** pending/in-progress tasks with past dates move to today when Vigil opens. A local history records the previous and new date.
- **Smart Focus Notifications:** opt in to a local reminder when a task with a planned start time becomes due. Android notification permission is required. The trigger is deterministic and does not depend on AI.

These records are stored locally in a dedicated SharedPreferences store. The existing planner JSON v1 remains compatible as a task-only interchange format. Use Study Intelligence → Backup & Restore for the separate version 2 full study backup, which includes Study Setup records, coaching days/hours and protected sleep/rest settings.

## AI tools

The AI Studio currently shows six request modes:

| Tool | What it is meant to help with |
|---|---|
| AI Study Planner | Suggest a study timetable and tasks |
| AI Performance Analyst | Review planned work, completion and usage patterns |
| Smart Focus Notifications | Deterministic local reminders for scheduled tasks; AI can separately suggest supportive wording |
| AI Study Assistant | Answer study-planning questions and suggest task changes |
| AI Test Analyst | Review the test marks you entered |
| AI Weekly Coach | Review the last week and suggest realistic changes |

AI requests are started by tapping a tool. AI-generated task lists are checked locally and kept as drafts. You must tap **Approve & import** before those draft tasks are added to your planner. You can discard a draft instead.

**Feature status:** Study Setup now stores user-entered syllabus chapters, exams and weekly availability, displays test-score trends, records backlog rollovers and provides opt-in local reminders. These records are not an automatically imported official syllabus. Reminders require Android notification permission and periodic checks from the Accessibility service. Opening Vigil performs a one-time check; if the service is stopped, background reminders are not guaranteed.

## Connecting an AI provider

Vigil uses two workload tiers: **High** for complex planning, test analysis and deep reasoning, and **Low** for short answers, summaries and routine assistance. Each tier supports up to 10 independent provider entries, each with its own name, HTTPS endpoint, model ID and API key. Keys are encrypted on the device using Android Keystore. Settings exports deliberately leave keys out. Legacy Type 3 notification-provider entries are retained and exposed as spare Low-tier fallback slots, without deleting their encrypted data.

Google Gemini endpoints exist in the generic provider layer, but they are **not an appropriate provider for this teen-focused app**: Google AI Studio and Gemini API use require the developer to be 18+, and Google's API terms restrict use in apps directed at or likely to be accessed by under-18s. A parent's account does not remove that restriction for Vigil. Do not configure a parent's key in this app as a workaround. Keep AI in mock/offline test mode or use a provider whose terms explicitly permit this app and its audience. See Google's [AI Studio age requirements](https://support.google.com/googleone/answer/16105039) and [Gemini API terms](https://ai.google.dev/gemini-api/terms).

Never post an API key in a chat, screenshot, issue, README or Git commit. Never put a shared secret directly into the APK source code.

## How the app is built

Imagine Vigil as a small school:

- **Screens (Jetpack Compose):** the classrooms you see and tap.
- **PlannerStore:** the notebook where study tasks are saved.
- **UsageTracker:** the diary of app and website sessions.
- **VigilSettingsStore:** the settings cupboard, including encrypted provider credentials.
- **StudyScheduleSettings:** the calendar that remembers sleep and rest windows.
- **AiContextBuilder:** the messenger that selects relevant saved information for an AI request.
- **AiRequestExecutor:** the part that sends a request to the selected provider and receives its answer.
- **SiteGuardService:** the Android accessibility service that observes app/site activity and applies focus rules.

### Where the data lives

| Data | Current storage |
|---|---|
| Study tasks and test marks | Local JSON in Android SharedPreferences |
| App and website sessions | Local SQLite database |
| Provider settings | SharedPreferences; API keys encrypted with Android Keystore |
| Sleep, rest and Coaching → Plan | Local SharedPreferences |
| AI task drafts awaiting approval | Local SharedPreferences |

This is a local-first design. An AI provider receives information only when you explicitly start a request. Review the prompt/context before sending.

## Study Intelligence additions

Open **Study Intelligence** from the utility hub.

- **Subtopic hierarchy:** add subject → chapter → topic/subtopic records and cycle each through Not started, Learning, Revision and Mastered. These are user-entered records; Vigil does not claim to import the official JEE/CBSE syllabus.
- **Chapter performance:** planner test marks are grouped by subject and chapter. The test-entry dialog also accepts correct, incorrect and skipped question counts plus test duration. The dashboard derives accuracy from correct/incorrect attempts and average seconds per question from the entered counts and duration. These metrics appear only when those optional fields are supplied.
- **Weekly intelligence report:** planned tasks, completed tasks, completion percentage, overdue count, rollover count and completed planned minutes by subject. App-open time is never treated as proof of learning.
- **Adaptive timetable draft:** generates a local, deterministic draft from pending tasks and saved weekly availability. When Coaching → Plan is ON, saved coaching sessions are inserted as fixed blocks and study tasks cannot overlap them. Sleep/rest windows remain protected. The draft is review-only and does not silently edit the planner.
- **Full study backup:** copy a versioned JSON backup containing planner tasks, marks, question counts, test duration, syllabus chapters, subtopics, exams, availability, rollover history and sleep/rest settings. Restore through the file picker. Restoring merges imported planner tasks with existing tasks; it replaces the structured Study Setup collections. API keys are excluded.

### AI data review

Every provider-backed AI action now opens a review dialog showing the exact prompt and context before sending. Canceling the dialog sends nothing. Requests remain user-triggered; API keys are not included in prompt context.

### YouTube policy correction

The PW channel allowlist is now consulted by the live accessibility filter. Explicitly blocked channels take precedence; a matched allowlisted channel bypasses title-based entertainment cues. The same visible-text policy applies to feed and search-result text when YouTube exposes it to Android accessibility. Channel matching is still name-based rather than verified channel-ID matching.

### Test analytics update

Test tasks now support optional question-level records: correct, incorrect, skipped and total test duration. Chapter analytics aggregate those records and calculate:
- Marks percentage average across recorded tests.
- Accuracy = correct ÷ (correct + incorrect); skipped questions are excluded from the accuracy denominator.
- Average time per question = recorded duration ÷ (correct + incorrect + skipped).
- The app does not infer missing question counts or duration. Older tests remain valid and continue contributing marks averages.

## Remaining work and verification status

The following items are intentionally not described as complete:

- **Official syllabus data:** JEE/CBSE chapter imports, verified weightage datasets and automatic syllabus updates are not bundled. Chapters and subtopics are user-entered.
- **Deeper test analysis:** Marks averages, optional question accuracy and time-per-question are available when entered. Historical trend charts, individual-question error categories and repeated-mistake detection still need question-level identity/error capture.
- **Timetable intelligence:** Drafts are deterministic, use saved weekly availability and protected time, and require review. Automatic school/coaching timetable import, task dependencies, workload balancing and learned rescheduling remain future work.
- **YouTube filtering:** Channel names and title cues are matched from Android accessibility text. Verified channel IDs, reliable per-card removal, complete multilingual semantic classification and physical-device regression testing remain outstanding. YouTube stays in Tier 3 as a fallback.
- **Reminders:** Notification permission and periodic Accessibility checks are required. Android may stop the service; exact-time delivery is not guaranteed.
- **AI providers:** Provider endpoint compatibility, quotas, live response quality and age/audience eligibility must be validated with a provider whose terms permit this app and its users. No provider should be configured by bypassing age restrictions.
- **Android window behavior:** PiP and split-screen handling varies by Android version and manufacturer; Vigil cannot guarantee control over another app's window modes.

A successful GitHub Actions build verifies compilation and APK packaging only. It does not replace physical-device testing of accessibility filtering, reminders, AI provider behavior or manufacturer-specific window handling.

## Browser usage reporting

The Reports page shows each browser's combined app time (including its home page and websites) once. Website domains appear indented beneath that browser as a breakdown of the combined time; they are not added again to the app total. Domain recognition depends on what the browser exposes through Android Accessibility, so some pages or private browser modes may not reveal a domain.

## Important limits

- App usage is not proof that you studied or learned.
- YouTube filtering depends on Android accessibility information and is best-effort. It is not a network-level YouTube filter.
- Shorts and picture-in-picture behaviour can vary by YouTube and Android version.
- Vigil cannot guarantee that it can pause another app's media.
- Keep Android Accessibility enabled only if you understand and accept the access it gives the app.

## Build information

- Android application ID: `com.devyash.studyapp`
- Minimum SDK: 26
- Target SDK: 35
- Java/Kotlin target: 17
- APK workflow: [Build Vigil APK](.github/workflows/build-apk.yml)
- Current feature work: [PR #7](https://github.com/devyash-cb/studyapp/pull/7)

A build is considered verified only when the Actions run for the latest PR commit succeeds and its APK artifact is available.
