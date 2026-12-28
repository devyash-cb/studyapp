# Vigil AI Suite and AI Coach contract

This document describes implemented request paths and explicit approval boundaries. A visible control is not proof of provider compatibility or device-level behaviour.

## AI Studio modes

1. **AI Study Planner** — proposes a timetable/task set using relevant planner context.
2. **AI Performance Analyst** — reviews planner execution and aggregated app/site usage.
3. **Smart Focus Notifications** — local deterministic due-task reminders; AI may separately suggest wording.
4. **AI Study Assistant** — answers study/planning questions and proposes changes.
5. **AI Test Analyst** — analyses marks and optional question counts/duration entered by the user.
6. **AI Weekly Coach** — reviews recent planner activity and qualifying aggregated usage.

## AI Coach workspace

The rebuilt Coach workspace has five manual export cards:
- Planner task proposals
- Daily report
- Syllabus and backlog updates
- Weekly report
- Monthly report

Each card creates a local `.json` or `.md` attachment containing its task instructions plus relevant current local evidence. The context includes current planner tasks, current chapters/topics/backlogs, recent seven-day focus sessions and task activity, period-specific report data, app usage and separate website/domain usage. API keys are excluded.

The app opens Android's share chooser with the generated file and instructions. A receiving AI app controls its own new-chat and attachment behaviour; Vigil cannot force another app to create a chat or paste the file.

The Coach import panel accepts pasted JSON or a selected JSON file:
- Planner v1 proposals are validated and staged in `AiDraftApproval`.
- `vigil.syllabus-progress.v1` and `vigil.study-structure.v1` proposals are validated and staged in `AiStudyStructureDraftStore`.
- `vigil.ai-report.v1` outputs are saved in local `AiReportHistory`.
- `vigil.ai-coach-import.v1` can combine task, syllabus, structure and report payloads.

Planner and syllabus/backlog updates remain subject to explicit approval. Reports are stored locally. The previous Coach screen source is preserved, uncompiled, at `app1/legacy/AiCoachScreen.kt.disabled`.

## Request review and approval

1. The user selects a tool and starts a request.
2. Vigil builds the feature-scoped prompt from local data.
3. The exact prompt/context is shown in a review dialog.
4. **Send reviewed prompt** sends the request; **Cancel** sends nothing.
5. Results may include a task draft or syllabus update.
6. Task drafts are validated and shown in the approval queue. **Approve & import** / **Approve & add** applies them; **Discard** rejects them.
7. Syllabus-progress JSON from ordinary chat and full study-structure change sets are validated and previewed in the AI Coach approval card; the user explicitly chooses Approve & apply.

Manual Coach requests remain user-triggered and use the prompt-review gate. Scheduled automations run at the configured logical-day boundaries using the saved automation instructions and configured High-tier provider; each run does not require a separate manual prompt confirmation. Generated planner tasks still require explicit approval before import. Copy actions copy the prompt, brief or generated result without applying it.

## Context available

Depending on the selected feature and request, context can include:
- Current logical date and relevant saved tasks (title, subject, chapter/topic, category/type, date, start, duration, priority, status, logged time and completion data).
- Test marks, maximum marks, correct/incorrect/skipped counts and test duration when entered.
- Protected sleep/rest, coaching days/hours and Coaching → Plan state.
- User-entered syllabus chapters and topic-level lecture/notes/practice/chapter-test/revision/mastery progress.
- Explicit component backlogs, manual backlog records and rollover history.
- Exams and weekly availability.
- Period-scoped focus sessions, planned/unplanned/unexpected break metrics, planner completion records, all tracked app totals and separately grouped website/domain usage for scheduled reports.
- Website/domain totals are nested browser detail and are not added to browser app totals.

Missing data must be described as unknown. App-open time is not proof of study. Raw accessibility text, full browser page contents and API keys are not AI context.

## Workload routing

Two active tiers:
- **High:** complex planning, full analysis, test analysis, weekly coaching, revision priorities, follow-up practice and deep assistant work.
- **Low:** short assistant replies, routine summaries and short support tasks.

Each tier supports up to 10 provider accounts. Quota/rate-limit fallback remains inside the selected tier; High must not silently downgrade to Low. Legacy Type 3 provider entries may be retained/migrated as Low fallback slots.

## Timetable and protected time

- Sleep may cross midnight; up to 12 non-overlapping rest slots are supported.
- Dated timetable tasks require a start minute and are locally checked against protected intervals and saved availability.
- Coaching is a fixed block only when the relevant Coaching → Plan setting is enabled for the eligible planning flow.
- Sleep/rest remain protected.
- AI drafts are reviewable proposals, not automatic schedule mutations.

## Privacy and provider constraints

- Manual requests are user-triggered and prompt-reviewed. Scheduled automation requests send the period-relevant local records to the configured provider automatically when their alarm runs.
- Only bundled static instructions are local knowledge assets; user study records are assembled at runtime and are not written into those assets.
- API keys are encrypted at rest using Android Keystore and excluded from exports and prompts.
- Use only provider services whose terms permit this app and its intended audience. Do not bypass age requirements using another person's credentials.
- No endpoint is defined for syllabus progress; the JSON contract is local-only.
- AI quality depends on completeness of user-entered data and provider response quality.

## Scheduled automation behavior

- At the configured Day Conclude time, Vigil queues a Daily Report for the logical day that just ended and a Next-Day Plan for the newly started logical day.
- The weekly report runs at the logical Sunday boundary; the monthly report runs at the logical month-end boundary.
- Queue jobs run one at a time with 10-minute spacing. Each job gets up to three attempts; after three failures, Vigil notifies the user and schedules another retry cycle after three hours. Offline work is retried through the queue.
- Reports are saved in AI Coach and local report history. The next-day planner proposal is validated and staged in the task approval queue; it is not imported automatically.
- Android Doze, force-stop and device background limits can delay or pause alarm execution.

## Limits

- No automatic official syllabus import or verified weightage inference.
- No proof of learning from usage records.
- Question-level mistake-pattern analysis requires richer per-question records than currently stored.
- Provider compatibility, quotas, live output quality, accessibility service uptime and device-specific behaviours require testing.
