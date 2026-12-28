# Planner Task JSON v1
Root object: {"version":1,"tasks":[...]}.
Each task requires title (1–120 chars). Optional fields:
- subject (up to 60 chars)
- chapter (up to 100 chars)
- category: lecture, notes, question_practice, short_notes, revision, test, analysis, assignment, other
- plannedDate: YYYY-MM-DD
- plannedStartMinute: integer 0–1439
- plannedMinutes: integer 1–1440
- priority: integer 1–3
- status: pending, in_progress, completed
- notes: up to 1,000 chars
Task arrays must contain 1–500 items. Do not invent optional fields. For AI proposals, use pending status and provide realistic durations. The app validates task data and holds it as a draft until user approval. Never claim the planner was changed.
