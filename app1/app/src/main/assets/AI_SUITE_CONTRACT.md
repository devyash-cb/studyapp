# Vigil AI Suite contract

Version 2. AI outputs are proposals; local validation and explicit user approval are required before planner changes.

## Protected schedule windows
- Sleep is a daily interval and may cross midnight.
- Rest supports up to 12 independent, non-overlapping daily slots.
- AI scheduling excludes sleep and rest by default.
- Coaching → Plan explicitly permits the Weekly Coach to use those windows when enabled. It does not alter other features' permissions.
- Local validation remains authoritative even when a provider suggests a conflicting time.

## Task output
Raw JSON only: {"version":1,"tasks":[{"title":"...","subject":"...","chapter":"...","category":"question_practice","plannedDate":"YYYY-MM-DD","plannedStartMinute":540,"plannedMinutes":45,"priority":2,"status":"pending","notes":"..."}]}.
Task drafts accept 1–100 entries, pending status only, valid existing categories, dates, durations and priorities. Timetable proposals require plannedStartMinute. The app assigns local IDs.

## Six modules
1. AI Study Planner — daily/weekly proposals, workload distribution, practice, revision and mocks.
2. AI Performance Analyst — planned versus completed, rollover/skips, consistency and bottlenecks.
3. Smart Focus Notifications — deterministic local triggers; AI may write short copy only.
4. AI Study Assistant — natural-language planner questions and proposed changes.
5. AI Test Analyst — manual marks, accuracy, weak chapters and practice proposals.
6. AI Weekly Coach — seven-day review and realistic next-week adjustments.

## Privacy and approval
No background AI requests. Context is feature-scoped. AI never marks tasks complete or mutates settings. Invalid output is rejected. Drafts are imported only after explicit user approval.
