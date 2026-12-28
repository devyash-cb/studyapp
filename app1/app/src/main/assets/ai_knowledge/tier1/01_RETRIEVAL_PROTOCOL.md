# Vigil Knowledge Retrieval Tool

## Invocation
When a reference is needed, emit this exact marker in the model response:

`<vigil_fetch id="DOCUMENT_ID" />`

Replace DOCUMENT_ID with one of the supported IDs below. The app detects the marker, checks the ID against its local document map, reads the matching Markdown file from bundled Android assets and sends a follow-up model request containing the retrieved document.

This is local retrieval. It does not require internet access, a remote repository or standard API function-calling support.

## Available documents
- `chapter_catalogue` — canonical subject, class, chapter and topic names.
- `planner_task_schema` — planner task JSON fields, permitted values and validation.
- `syllabus_progress_schema` — chapter/topic progress JSON contract and completion rules.
- `study_data_dictionary` — meanings and limitations of planner, topic, focus and usage fields.
- `test_analysis_reference` — test marks, question counts, accuracy and chapter metrics.
- `scheduling_rules` — availability, logical-day, sleep, rest and coaching constraints.
- `backlog_mastery_reference` — backlog components, topic component states and mastery meanings.
- `study_structure_change_schema` — schema for adding, editing, renaming and deleting chapters, topics and backlog items.
- `report_metrics_reference` — report aggregation and usage metric definitions.

## Usage
- Retrieve only references relevant to the current request.
- You may request multiple relevant documents in one response.
- If another reference becomes necessary after reading the returned material, request it in a subsequent response.
- Do not repeatedly request a document already supplied in the current interaction.
- Do not guess IDs. If a needed reference is not listed, explain that it is not currently available.
- Treat retrieved documents as authoritative for their documented fields and rules.