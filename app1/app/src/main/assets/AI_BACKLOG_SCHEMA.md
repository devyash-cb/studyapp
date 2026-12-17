# Vigil Planner and AI Output Contract

Version: 1

Vigil keeps planner tasks locally. AI features use the same validated planner JSON format when suggesting new tasks.

## Planner JSON

```json
{
  "version": 1,
  "tasks": [
    {
      "title": "Practice electrostatics PYQs",
      "subject": "Physics",
      "chapter": "Electrostatics",
      "category": "question_practice",
      "plannedDate": "2026-12-17",
      "plannedMinutes": 45,
      "priority": 3,
      "status": "pending",
      "notes": "Review incorrect questions after the set."
    }
  ]
}
```

- `version`: required integer, currently 1.
- `tasks`: required array with 1–500 task objects for import.
- `title`: required, 1–120 characters.
- `subject`: optional, up to 60 characters.
- `chapter`: optional, up to 100 characters.
- `category`: one of `lecture`, `notes`, `question_practice`, `short_notes`, `revision`, `test`, `analysis`, `assignment`, `other`.
- `plannedDate`: optional ISO date `YYYY-MM-DD`.
- `plannedMinutes`: optional integer 1–1440.
- `priority`: optional integer 1–3; 3 is highest.
- `status`: optional `pending`, `in_progress`, or `completed`.
- `notes`: optional, up to 1,000 characters.

The app creates local IDs and timestamps during import. Imported AI suggestions are never marked complete by the AI. The user must review and import them.

## AI features and workload routing

| Feature | Workload | Provider type |
|---|---|---:|
| Revision priorities | `REVISION_PRIORITIES` | Type 1 — deep reasoning |
| Follow-up practice plan | `FOLLOW_UP_PRACTICE` | Type 1 — deep reasoning |
| AI Weekly Coach | `WEEKLY_COACH` | Type 1 — deep reasoning |
| Existing daily planner | `PLANNING` | Type 1 — deep reasoning |
| Routine summaries | `SUMMARY` | Type 2 |
| Short notifications | `NOTIFICATION` | Type 3 |

The three study features make an explicit user-triggered request to a configured provider. Type 1 provider accounts are tried in saved order; only a confirmed HTTP 429 quota/rate-limit response advances to the next account. Authentication, invalid-request and other errors are surfaced.

## Inputs and accuracy

- Revision priorities use saved task subject/chapter/category/status and manually entered test marks where available.
- Follow-up practice uses the same planner/test records and asks for a realistic sequence with focused questions, error review and spaced revision.
- Weekly Coach uses the previous seven days of locally recorded app/site sessions that meet the existing three-minute sharing threshold, plus saved planner records. It reviews activity patterns, app switching visible in qualifying sessions, planned-versus-recorded activity and realistic next-week adjustments.
- App-open time is not proof of learning. Missing marks, untracked time, tasks without dates and incomplete tracking must be identified as unknown, not invented.
- Weekly Coach receives saved planner tasks with their planned dates; it must use those dates to distinguish tasks in the review window from older backlog items.

## Privacy and provider behaviour

- No AI call runs automatically or in the background.
- Tapping Generate sends that feature's selected prompt to the configured provider endpoint over HTTPS.
- The Weekly Coach prompt includes qualifying app labels/domains and session times/durations, as well as planner task details. Review the prompt preview before sending.
- Copy actions only place the prompt on the clipboard and do not themselves upload it.
- API keys are read from Android Keystore-encrypted local provider settings and are not included in exports.
- Provider endpoints must use HTTPS. Never bundle a shared API key in the APK.
- Generated output is displayed for review. It does not silently edit planner tasks, change restrictions or mark work complete.

 
## Timetable scheduling extension
Tasks may include `plannedStartMinute` (0–1439), the local minute after midnight. AI timetable proposals must include a start minute. The local validator checks the entire proposed duration against sleep and rest windows, including sleep intervals that cross midnight. The Coaching → Plan toggle is the only exception and applies only to Weekly Coach proposals when explicitly enabled. Existing JSON v1 files remain importable; the new field is optional for legacy backlog imports.
