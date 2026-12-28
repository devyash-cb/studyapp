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

### Coach prompt templates
The five files under `ai_knowledge/coach/` are complete prompts attached directly to manual AI Coach exports. They are not `<vigil_fetch>` retrieval documents and must not be requested through the retrieval tool.

## Usage
- Retrieve only documents relevant to the current task.
- Multiple relevant IDs may be requested in one response.
- If additional detail is required after reading a document, request another not-yet-supplied document.
- Do not repeatedly request documents already supplied.
- Unknown IDs are rejected by the app allowlist; never invent IDs or paths.
- Treat retrieved documents as authoritative for their documented fields and rules.
