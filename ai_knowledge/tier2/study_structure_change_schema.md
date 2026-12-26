# Vigil Study Structure Change Schema v1

Return a single JSON object inside this exact wrapper:

<vigil_structure_update>
{
  "schema": "vigil.study-structure.v1",
  "chapters": [],
  "topics": [],
  "backlogs": []
}
</vigil_structure_update>

The app validates the complete change set and shows a preview. It applies nothing until the user explicitly chooses Approve & apply. Never claim a change has already been saved.

## Chapter operations
Each chapter row supports:
- action: "upsert" (default) or "delete"
- subject: required, max 60 characters
- chapter: required, max 120 characters
- status: not_started, learning, revision, mastered
- classLevel: 11, 12, or 0 when unknown
- weightage: optional number from 0 to 100
- For renaming/moving an existing chapter, provide matchSubject and matchChapter with its current name, then subject and chapter with the new name.
- For a delete, identify the existing chapter by subject and chapter. Deleting a chapter also deletes its topics; warn the user in the preview.

## Topic operations
Each topic row supports:
- action: "upsert" (default) or "delete"
- subject, chapter, topic: required
- progress: optional object with lecture, notes, practice, chapter_test, revision, mastery
- Each progress value must be not_started, done, or backlog.
- To rename a topic, provide matchTopic with its current title and topic with the new title.
- A topic must belong to a chapter in the final proposed chapter list.
- Never mark done unless the user explicitly reported completion. If the user says a chapter is a backlog, use backlog for the relevant components; do not mark all components done.

## Backlog operations
Each backlog row supports:
- action: "upsert" (default) or "delete"
- type: deferred, lecture, notes, practice, test_doubts, chapter_debt
- title: required, max 120 characters
- subject: optional, max 60 characters
- chapter: optional, max 100 characters
- note: optional, max 500 characters
- done: optional boolean
- For an existing item, use its id from the supplied local snapshot. If no id is supplied, identify it with matchTitle plus type, subject and chapter.
- For a delete, use id or matchTitle with type/subject/chapter.

## Rules
- Return only the wrapper and JSON when a structure update is requested.
- Include only rows that need changes. Omitted records remain unchanged.
- Use exact current local IDs where supplied; do not invent IDs.
- Keep chapter, topic and backlog operations in separate arrays.
- A rename is an upsert matched against the old name, not a delete plus an unrelated add.
- Do not add guessed syllabus chapters or claim official exam inclusion.
- Maximums: 300 chapter operations, 5,000 topic operations, 1,000 backlog operations.
- The user reviews the summary and must approve before any changes are applied.
