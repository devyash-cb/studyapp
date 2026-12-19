# Vigil AI Suite — what exists and what is planned

This document describes the AI request flow, local study intelligence and known limits. UI availability is not proof that every provider or Android behavior has been physically verified.

## The six tools

1. **AI Study Planner** — suggests tasks and a timetable from the planner information and the request you provide.
2. **AI Performance Analyst** — reviews saved task statuses and the weekly app/site usage summary. App-open time is not proof of studying.
3. **Smart Focus Notifications** — includes deterministic local due-task checks and Android notification delivery. It requires notification permission and periodic checks from Vigil's accessibility service. Opening the app performs one check; if the service is stopped, background reminders are not guaranteed.
4. **AI Study Assistant** — answers study-planning questions and can suggest task changes as a draft.
5. **AI Test Analyst** — reviews test marks that you manually saved on planner tasks. It cannot analyse marks that were never entered.
6. **AI Weekly Coach** — reviews saved planner tasks and the previous seven days of qualifying local app/site usage, then suggests realistic adjustments.

## What information reaches the AI?

The local context builder currently sends:
- Today's date.
- Up to 150 relevant saved planner tasks, including title, subject, chapter, category, planned date, planned duration, priority, status, saved test marks and optional start time.
- Sleep/rest window labels.
- Whether Coaching → Plan is enabled.
- A weekly app/site usage summary for Performance Analyst and Weekly Coach only.

Study Setup stores the user's own syllabus chapters, optional weightage, exam dates and weekly availability blocks. It does not import an official syllabus or infer free hours. The AI must treat missing information as unknown.

## Timetable protection

- Sleep is one daily time interval and can cross midnight.
- Rest can contain up to 12 separate, non-overlapping slots.
- Timetable proposals must include a start minute.
- Local validation checks the full task duration against protected time.
- Sleep and rest are blocked by default.
- **Coaching → Plan** is an explicit exception for Weekly Coach only. It does not grant other AI tools permission to schedule over sleep or rest.

## Task suggestions and approval

When an AI response proposes tasks:
1. The app expects raw JSON using planner format version 1.
2. The local validator checks the fields, dates, durations, priorities, statuses, start times and protected-time conflicts.
3. The app stores the valid tasks as a pending draft.
4. The user can review the draft and either approve/import it or discard it.

The AI cannot silently add tasks, mark tasks complete or change focus settings. Normal user-created/imported planner tasks remain separate from AI draft approval.

## Mandatory data review

Before any provider-backed request, Vigil displays the exact generated prompt, including the selected feature context, saved planner records and (only for Performance Analyst / Weekly Coach) qualifying usage summary. The user must explicitly confirm **Send reviewed prompt**. Cancel sends nothing. API keys are not included in prompt content. No AI request runs in the background.

## Local Study Intelligence

- Subtopic records are stored locally under a subject and chapter.
- Chapter analytics group manually entered test marks by subject and chapter. Optional correct/incorrect/skipped counts and test duration produce derived accuracy and average time-per-question; missing fields are never inferred.
- Weekly reporting uses planner dates/statuses and rollover history. App usage is never counted as proof of study.
- Adaptive timetable generation creates a local reviewable draft using saved availability, task priorities and protected sleep/rest windows. It does not mutate planner tasks.
- Versioned study backup includes planner tasks, syllabus chapters, subtopics, exams, availability, rollover history and sleep/rest settings. Provider API keys are excluded. Restore merges planner tasks and replaces the structured Study Setup collections.

## Current limits

- Study Setup provides a separate local chapter-progress tracker; it is user-entered, not an official syllabus import.
- Exam dates and available study hours are not structured profile settings yet.
- Performance and test-analysis quality depends on the records entered by the user. Question-level error patterns are not available because individual question IDs and error categories are not stored.
- Reminders require Android notification permission and the periodic Vigil check to be running.
- A prompt or button being present does not mean the entire planned feature is complete.

## High / Low workload routing

Vigil has exactly two active AI workload tiers, each with up to 10 provider configurations:

- **High:** AI Study Planner, full AI Performance Analyst, AI Test Analyst, Weekly Coach, revision priorities, follow-up practice, deep Study Assistant mode, and complex multi-step reasoning.
- **Low:** quick Study Assistant replies, Smart Focus Notifications, short tasks, daily summaries, and chat summaries.

The selected tier is explicit and stable for the entire request. Quota/rate-limit failover tries the next configured account within the same tier only. A High request never silently falls back to Low. Legacy Type 3 notification-provider settings are retained and may fill unused Low-tier fallback slots; they are not exposed as a third tier.

## Provider and privacy notes

- Requests are started by the user; no AI request is intended to run automatically in the background.
- Provider API keys are stored encrypted at rest using Android Keystore and are omitted from settings exports.
- Never commit keys to source control or include them in the APK.
- Google AI Studio and Gemini API use require the developer to be 18+, and the Gemini API terms restrict API clients directed at or likely to be accessed by under-18s. Do not configure a parent's key in Vigil as a workaround; use mock mode or a provider whose terms permit this app and audience.

## Structured study context

The local context builder can now include:
- User-entered syllabus chapters, progress status and optional weightage.
- User-entered exam names and dates.
- User-entered weekly availability blocks.
- Recent backlog rollover history.
- Existing planner tasks, marks, optional question counts/test duration and protected sleep/rest windows.

Availability is not inferred. If blocks exist, a dated AI timetable task must fit wholly inside one saved block; the local validator checks this before a draft can be approved. The app does not claim an official syllabus or official chapter weightage unless the user enters it.
