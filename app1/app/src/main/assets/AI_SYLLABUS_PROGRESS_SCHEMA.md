# Vigil syllabus progress JSON — v1

AI Coach may propose syllabus progress updates using this local JSON contract. This is a local validate/preview/apply flow. AI Coach can prepare the same JSON from ordinary chat and stage it in its syllabus/backlog approval card. It does **not** expose an HTTP endpoint or silently apply changes in the background.

## Example

```json
{
  "schema": "vigil.syllabus-progress.v1",
  "chapters": [
    { "subject": "Physics", "chapter": "Motion in a Plane", "status": "learning" }
  ],
  "topics": [
    {
      "subject": "Physics",
      "chapter": "Motion in a Plane",
      "topic": "Projectile motion",
      "progress": {
        "lecture": "done",
        "notes": "backlog",
        "practice": "not_started",
        "chapter_test": "not_started",
        "revision": "backlog",
        "mastery": "not_started"
      }
    }
  ]
}
```

## Root fields

| Field | Requirement |
|---|---|
| `schema` | Required exact value `vigil.syllabus-progress.v1` |
| `chapters` | Optional array, at most 300 entries |
| `topics` | Optional array, at most 5,000 entries |

Each chapter requires nonblank `subject`, `chapter`, and `status`. Chapter status accepts `not_started`, `learning`, `revision`, `mastered` (space-separated forms are normalized).

Each topic requires nonblank `subject`, `chapter`, `topic`. The `progress` object may contain:
- `lecture`
- `notes`
- `practice`
- `chapter_test`
- `revision`
- `mastery`

Each supplied progress value must be `not_started`, `done` or `backlog`. Missing component fields default to `not_started` during validation/application.

## Matching and effects

- Entries match existing chapters/topics by subject + chapter + topic names (case-insensitive matching).
- Missing chapter/topic records are created locally.
- Explicit `not_started` resets a component; `done` records completion; `backlog` adds the component to the backlog view.
- Chapter mastery is synchronized only when all linked topic mastery components are done.
- AI must never mark a component done unless the learner explicitly reported completion.
- The app validates the payload and shows a preview before the user applies it. AI Coach chat responses are normalized into the same local approval flow. Preview is not a write. A chapter is marked Mastered only when every linked topic mastery component is done.

## Example workflow

1. Ask AI Coach to prepare a JSON update based only on the learner's stated progress.
2. Copy the JSON into Planner → Chapters & Topics → **AI progress JSON**.
3. Tap Preview and inspect the listed chapter/topic changes.
4. Apply only if the preview matches the learner's actual position.

Do not paste API keys, private account information or unrelated personal data into this schema.
