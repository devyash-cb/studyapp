# Planner tasks and backlog — JSON v1

This contract describes planner task interchange. It is separate from the syllabus progress contract and the full study backup.

## Task model

A task is a specific unit of work. A chapter may have many tasks (lecture, notes, practice, revision, test, analysis, assignment).

```json
{
  "version": 1,
  "tasks": [{
    "title": "Finish Chemical Bonding PYQs",
    "subject": "Chemistry",
    "chapter": "Chemical Bonding",
    "category": "question_practice",
    "plannedDate": "2026-12-22",
    "plannedStartMinute": 540,
    "plannedMinutes": 45,
    "priority": 3,
    "status": "pending",
    "notes": "Review incorrect questions"
  }]
}
```

## Fields and validation

| Field | Meaning / constraint |
|---|---|
| `version` | Required integer 1 |
| `tasks` | Required array containing 1–500 task objects |
| `title` | Required, 1–120 characters |
| `subject` | Optional, up to 60 characters; General/custom values are allowed |
| `chapter` | Optional, up to 100 characters; General/custom values are allowed |
| `category` | `lecture`, `notes`, `question_practice`, `short_notes`, `revision`, `test`, `analysis`, `assignment`, `other` |
| `plannedDate` | Optional `YYYY-MM-DD`; UI creation is today/future only |
| `plannedStartMinute` | Optional local minute after midnight, 0–1439 |
| `plannedMinutes` | 1–1440 |
| `priority` | 1 normal, 2 higher, 3 highest |
| `status` | `pending`, `in_progress`, `completed` |
| `notes` | Optional, up to 1,000 characters |

The app may also export `testScore`, `testMaximum`, `correctAnswers`, `incorrectAnswers`, `skippedQuestions`, `testDurationMinutes`, `chapterId`, `topicId`, `taskType`, `loggedMinutes` and `completedAt`. Older files without these fields remain valid.

## Planner actions

- Create, edit, delete and change status on current/future tasks.
- Past tasks are read-only and cannot be selected as a new task date.
- Record test marks and optional question counts/duration.
- Copy JSON to clipboard or export/share JSON through the explicit Copy / export choice.
- Import validates before adding tasks.
- AI-generated tasks use a separate draft queue and require explicit approval; normal import does not bypass AI approval.

## Logical-day rollover

The user-configured Day Conclude time defines the logical date. Unfinished tasks due on the concluded logical day are copied to the next logical day as new pending tasks; the original remains. A boundary from 00:00 through 05:59 assigns times before the boundary to the previous logical date. The app guards against duplicate rollover processing.

## Six backlog categories

`deferred`, `lecture`, `notes`, `practice`, `test_doubts`, `chapter_debt`.

Backlog items have title, type, optional subject/chapter/note, done state and creation time. Topic component backlogs (lecture, notes, practice, chapter_test, revision, mastery) are tracked with syllabus progress and surfaced in the Backlog hub.

## What this file does not represent

Planner JSON v1 does not include the entire syllabus catalogue, per-topic component progress, exams, availability, timer sessions, usage records, provider settings or API keys. Use the full study backup for supported Study Setup collections. Use `AI_SYLLABUS_PROGRESS_SCHEMA.md` for AI Coach syllabus updates.
