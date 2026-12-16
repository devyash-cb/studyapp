# Vigil AI integration and planner backlog schema

This document is the contract for any AI assistant that prepares a planner import file for Vigil. The app validates the JSON locally before adding records. An AI integration must never assume that a generated task was saved until the user imports and confirms it.

## File format

The root must be a JSON object with a `version` integer and a `tasks` array:

```json
{
  "version": 1,
  "tasks": [
    {
      "title": "Complete Chemical Bonding DPP",
      "subject": "Chemistry",
      "chapter": "Chemical Bonding",
      "category": "question_practice",
      "plannedDate": "2026-12-16",
      "plannedMinutes": 45,
      "priority": 2,
      "status": "pending",
      "notes": "Attempt independently, then review mistakes."
    }
  ]
}
```

## Allowed fields

- `title` (required string, 1–120 characters)
- `subject` (optional string, up to 60 characters)
- `chapter` (optional string, up to 100 characters)
- `category` (required enum): `lecture`, `notes`, `question_practice`, `short_notes`, `revision`, `test`, `analysis`, `assignment`, `other`
- `plannedDate` (optional ISO date: `YYYY-MM-DD`)
- `plannedMinutes` (optional integer, 1–1440)
- `priority` (optional integer, 1–3; 3 is highest)
- `status` (optional enum): `pending`, `in_progress`, `completed`
- `notes` (optional string, up to 1000 characters)

Unknown fields should be ignored by compatible importers. Invalid tasks must be rejected with a clear error; never silently reinterpret a category or date. The app assigns its own local ID and creation timestamp.

## AI integration boundary

AI-generated plans are suggestions. The user must review and import them. Do not fabricate completion, test marks, study time, or usage records. Do not include private app-usage history in an AI request unless the user explicitly chooses to share a selected summary. Stage 2 stores planner data locally and does not call an AI provider.
