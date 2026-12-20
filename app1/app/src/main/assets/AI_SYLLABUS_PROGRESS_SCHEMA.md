# Vigil syllabus progress JSON contract

AI Coach can propose local syllabus progress updates using this versioned JSON object. This is a local import contract only; it does not expose or call a network endpoint.

```json
{
  "schema": "vigil.syllabus-progress.v1",
  "chapters": [
    {
      "subject": "Physics",
      "chapter": "Motion in a Plane",
      "status": "Learning"
    }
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

## Rules
- `schema` must equal `vigil.syllabus-progress.v1`.
- Chapter status: `not_started`, `learning`, `revision`, or `mastered`.
- Each topic progress field: `not_started`, `done`, or `backlog`.
- `backlog` means the learner has explicitly identified that part as unfinished and needing follow-up.
- AI must not mark anything done unless the learner explicitly reports completion.
- Matching chapters/topics are updated by subject + chapter + topic name; missing chapters/topics are created.
- Vigil validates the payload, shows a preview count, and requires the learner to approve applying it.
- No HTTP endpoint, automatic upload, or background application is part of this contract.
