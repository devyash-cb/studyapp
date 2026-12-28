# Vigil — Bundled Knowledge Library Catalogue

Use `<vigil_fetch id="DOCUMENT_ID" />` to retrieve an on-demand reference. These independent Markdown documents are bundled in the app.

## Study structure and syllabus
- `chapter_catalogue` — canonical subject/class/chapter/topic catalogue.
- `backlog_mastery_reference` — backlog categories, topic progress components and mastery definitions.
- `syllabus_backlog_updates` — verified progress and structure JSON contracts, backlog operations and approval lifecycle.

## Stored data and planning
- `study_data_dictionary` — field definitions and evidence limitations for stored study, planner, focus and usage data.
- `scheduling_rules` — availability, logical dates, protected sleep/rest periods and scheduling constraints.
- `planner_task_schema` — exact planner task JSON fields and validation.
- `planner_tasks` — planner model, AI task draft validation, approval flow, test fields and rollover behaviour.

## Analysis and reporting
- `test_analysis_reference` — test score, question-count, accuracy and chapter-analysis definitions.
- `report_metrics_reference` — report aggregation, trend and usage metric definitions.
- `daily_report` — daily report data contract, logical-day boundaries and required output.
- `weekly_report` — seven-day evidence, comparisons, report sections and JSON output.
- `monthly_report` — calendar-month evidence, exam readiness and JSON output.

## Structured update schemas
- `syllabus_progress_schema` — exact JSON contract for proposed chapter/topic progress.
- `study_structure_change_schema` — exact JSON contract for proposed chapter/topic/backlog changes.

Retrieve a document when its details materially affect the answer or proposal. Do not assume its exact contents from this summary. Coach documents live under `ai_knowledge/coach/`; general schemas live under `ai_knowledge/tier2/`.
