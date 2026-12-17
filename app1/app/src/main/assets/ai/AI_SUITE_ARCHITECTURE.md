# Vigil AI Suite — implementation contract

## Modules
1. AI Study Planner — syllabus-aware daily/weekly plan drafts, exam-date prioritisation, availability and workload constraints.
2. Performance Analyst — planned vs completed, rollover/skipped work, study/device-usage aggregates and subject consistency.
3. Smart Focus Notifications — deterministic local triggers; AI may only phrase a concise message.
4. Study Assistant — task creation, planner Q&A and schedule-change previews.
5. Test Analyst — manually entered test marks, chapter breakdowns, accuracy trends and revision priorities.
6. Weekly Coach — weekly review, app-switch patterns and realistic next-week adjustments.

## Non-negotiable approval boundary
- Provider output is untrusted input. Parse against a feature-specific JSON contract and validate locally.
- AI can propose additions, edits and removals but cannot write planner, marks, availability or completion state.
- Every mutation is stored as a draft, displayed as a before/after diff, and committed only after an explicit user approval.
- Approval is scoped to the exact reviewed draft. Any edit/regeneration invalidates the prior approval.
- Keep an undo snapshot for each approved batch. Never let AI mark a task complete.

## Availability and protected time
- Sleep: recurring protected windows; planner must never schedule study in them.
- Rest: allow multiple small recurring or date-specific slots; planner must never schedule study in them.
- Coaching: recurring coaching slots. Each slot has an independent **Plan during this coaching slot** toggle. Default OFF. When OFF, it is protected. When ON, the planner may use that slot as available study time.
- Sleep/rest are always protected; the coaching toggle never overrides them.
- Support windows crossing midnight and selected weekdays.
- Fixed commitments are protected. Respect the user's daily study ceiling and reserve buffer; default to planning at most 80% of declared available study time.
- Keep at least one movable/flexible block where possible. Never schedule over a locked task or a completed task.

## Shared context
Use one context builder with a feature-specific allowlist. Supply only the date range and records needed by that feature:
- profile preferences and exam dates;
- syllabus/chapter metadata and backlog/task state;
- availability windows and daily workload limits;
- aggregated usage and app-switch counts (not raw browsing history);
- manually entered test totals and chapter breakdowns;
- notification preferences and weekly goals.

Missing fields must be represented as unknown/not supplied, never guessed. App-open time is not proof of studying.

## Structured output
Every feature returns an envelope with schema version, feature name, summary, proposed changes, warnings and missing data. Reject malformed dates, unsupported operations, duplicate IDs, invalid durations, protected-time overlaps, daily-cap violations and conflicting locked tasks.

## Data migration strategy
- Preserve existing SharedPreferences planner tasks and the existing usage SQLite database.
- Add a separate Room-backed study database in a later migration step; do not destructively rewrite either legacy store.
- Import legacy tasks idempotently using stable source IDs. Keep source records until migration verification passes.
- Store availability, tests, task history, AI drafts and approval snapshots in the new study store.

## UI direction
Retain the existing Vigil Atelier visual language while making navigation clearer: a compact dashboard, distinct Planner / Insights / Tests / Coach sections, consistent spacing and clearer visual hierarchy. Use custom Compose components, not default platform dialogs. Put protected-time setup in Planner availability settings and show protected regions on the timetable.

## Rollout
1. Domain contracts and availability rules.
2. Persistent models/migration and context builder.
3. JSON validation + approval/import pipeline.
4. Planner and availability UI.
5. Test Analyst and Performance Analyst.
6. Weekly Coach and Study Assistant.
7. Deterministic focus triggers and notification copy.
8. End-to-end tests, build verification and device testing.

YouTube filtering/PiP reliability remains a separate repair track: accessibility-based suppression is best-effort and must be tested on the actual device. Do not represent a restricted banner as proof that playback was stopped.
