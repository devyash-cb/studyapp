# Vigil planner data — simple format guide

Vigil saves study work as a list of tasks. A task is one small piece of work, not necessarily an entire chapter.

## How to represent your syllabus

There is not yet a separate syllabus database. Until one is built, make tasks for each chapter and each important activity.

Example:
- Physics · Laws of Motion · Finish lectures
- Physics · Laws of Motion · Solve module questions
- Physics · Laws of Motion · Revise mistakes

Use the task status to show what is really happening:
- `pending`: not started / still to do.
- `in_progress`: started but not finished.
- `completed`: finished by you.

A collection of pending or in-progress tasks is your current backlog. Vigil does not infer syllabus progress from YouTube history.

## JSON format

Use this format to import or export planner tasks:

```json
{
  "version": 1,
  "tasks": [
    {
      "title": "Finish Chemical Bonding PYQs",
      "subject": "Chemistry",
      "chapter": "Chemical Bonding",
      "category": "question_practice",
      "plannedDate": "2026-12-18",
      "plannedStartMinute": 540,
      "plannedMinutes": 45,
      "priority": 3,
      "status": "pending",
      "notes": "Review incorrect questions"
    }
  ]
}
```

## Field meanings

| Field | Meaning |
|---|---|
| `version` | Must be the number 1 |
| `tasks` | A list of 1–500 tasks for normal planner import |
| `title` | Required task name, 1–120 characters |
| `subject` | Optional subject, up to 60 characters |
| `chapter` | Optional chapter/topic, up to 100 characters |
| `category` | One of the categories below |
| `plannedDate` | Optional date in YYYY-MM-DD format |
| `plannedStartMinute` | Optional local time as minutes after midnight; 540 means 09:00. Must be 0–1439 |
| `plannedMinutes` | Optional task duration, 1–1440 minutes |
| `priority` | 1 (normal), 2 (higher), 3 (highest) |
| `status` | `pending`, `in_progress` or `completed` |
| `notes` | Optional note, up to 1,000 characters |

Categories:
`lecture`, `notes`, `question_practice`, `short_notes`, `revision`, `test`, `analysis`, `assignment`, `other`.

Normal planner JSON import adds validated tasks to the planner. AI-generated task drafts use a separate flow: they must be locally validated and then explicitly approved by the user before they are added.

## Test marks

A task can also store `testScore` and `testMaximum`. These are entered manually in the app's Record test result action. They are saved with the task, but are not part of the normal JSON import example above.

## AI timetable rules

- AI timetable proposals must include `plannedStartMinute`.
- Sleep and rest windows are checked locally for the whole task duration.
- Sleep may cross midnight.
- Up to 12 separate, non-overlapping rest slots are supported.
- Coaching → Plan allows only Weekly Coach proposals to use protected time when the setting is ON.
- Old version 1 JSON files without `plannedStartMinute` remain valid.

## What is not represented yet

The current task format does not have dedicated fields for:
- Official syllabus/chapter completion percentage.
- Exam name and exam date.
- Chapter weightage.
- School/coaching timetable or weekly free hours.
- Separate rollover history or a full study-session record.

Until those are added, put important context in task notes or the AI request itself. Do not pretend those notes are a structured syllabus database.

## Additional structured records

The planner task JSON v1 format remains task-only for backwards compatibility. Newer Study Setup records are stored separately on the device:

- Syllabus chapters: subject, chapter, progress status and optional user-entered weightage.
- Exams: title, date and note.
- Weekly availability: day number (1 Monday through 7 Sunday), start minute, end minute and label.
- Rollover history: task title and previous/new planned dates.

The app's AI context can include these records. They are not yet included in planner JSON import/export.
