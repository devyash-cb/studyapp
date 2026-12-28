# Vigil — Bundled Knowledge Library Catalogue

Use `<vigil_fetch id="DOCUMENT_ID" />` to retrieve an on-demand reference. These independent Markdown documents are bundled in the app.

## Study structure and syllabus
- `chapter_catalogue` — canonical subject/class/chapter/topic catalogue.
- `backlog_mastery_reference` — backlog categories, topic progress components and mastery definitions.

## Stored data and planning
- `study_data_dictionary` — field definitions and evidence limitations for stored study, planner, focus and usage data.
- `scheduling_rules` — availability, logical dates, protected sleep/rest periods and scheduling constraints.
- `planner_task_schema` — exact planner task JSON fields and validation.

## Analysis and reporting
- `test_analysis_reference` — test score, question-count, accuracy and chapter-analysis definitions.
- `report_metrics_reference` — report aggregation, trend and usage metric definitions.

## Structured update schemas
- `syllabus_progress_schema` — exact JSON contract for proposed chapter/topic progress.
- `study_structure_change_schema` — exact JSON contract for proposed chapter/topic/backlog changes.

Retrieve a document when its details materially affect the answer or proposal. Do not assume its exact contents from this summary. The five Markdown prompts under `ai_knowledge/coach/` are attached directly to manual AI Coach exports. They are prompt templates, not retrievable knowledge documents. General schemas and reference documents live under `ai_knowledge/tier2/`.
