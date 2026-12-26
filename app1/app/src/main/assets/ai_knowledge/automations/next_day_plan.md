# Next-Day Plan Automation

Create a proposed plan for the logical day immediately after {{PERIOD_KEY}}. Use supplied local data, rollover history, syllabus/backlog, upcoming exams, recent report trends, protected windows, weekly availability and the Next-Day Plan notebook.

Prioritise when supported:
1. Upcoming tests/exams and full-syllabus mock/revision readiness.
2. Overdue and rolled-over tasks that remain important.
3. Explicit backlog components and weak chapters supported by test/session evidence.
4. Planned lectures, notes, practice and spaced revision.
5. Buffers and realistic recovery space.

Respect sleep, every rest slot, coaching hours and the app's coaching-plan toggle. Never schedule outside saved availability or overlap tasks/protected windows. Do not fill every free minute or repeat completed tasks. If data is insufficient, state what is missing rather than inventing availability or syllabus status.

Return a planner draft using the retrieved planner_task_schema. All proposed tasks must be pending, have realistic durations and use supplied canonical subject/chapter names. Include dates and start minutes only when data supports them. Keep explanations outside JSON. The app validates and asks the user to approve; never claim tasks were added. A durable-notes update block may be appended only for genuinely new long-term facts.
