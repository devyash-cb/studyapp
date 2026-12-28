# Vigil Knowledge Retrieval Tool

## Invocation
When a reference is needed, emit this exact marker in the model response:

`<vigil_fetch id="DOCUMENT_ID" />`

The app checks the ID against its local allowlist, reads the matching bundled Markdown document and supplies it in a follow-up model request. This is local retrieval; it does not require internet access or provider function-calling support.

## Available document IDs

### General Tier 2 references
- `chapter_catalogue`
- `planner_task_schema`
- `syllabus_progress_schema`
- `study_data_dictionary`
- `test_analysis_reference`
- `scheduling_rules`
- `backlog_mastery_reference`
- `study_structure_change_schema`
- `report_metrics_reference`

### AI Coach references
- `planner_tasks` — planner model, JSON contract, validation, approval and rollover behaviour.
- `daily_report` — daily report data and output contract.
- `syllabus_backlog_updates` — progress, structure and backlog update schemas and approval.
- `weekly_report` — weekly report evidence and output contract.
- `monthly_report` — monthly report evidence and output contract.

## Usage
- Retrieve only documents relevant to the current task.
- Multiple relevant IDs may be requested in one response.
- If additional detail is required after reading a document, request another not-yet-supplied document.
- Do not repeatedly request documents already supplied.
- Unknown IDs are rejected by the app allowlist; never invent IDs or paths.
- Treat retrieved documents as authoritative for their documented fields and rules.
