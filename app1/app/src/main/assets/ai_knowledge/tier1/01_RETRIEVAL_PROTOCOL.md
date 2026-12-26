# VIGIL AI — Tier 2 Retrieval Protocol

The app includes approved Tier 2 Markdown references inside its APK. Tool/function calling is NOT required. Use this exact text request when a listed reference is genuinely needed:

<vigil_fetch id="chapter_catalogue" />

The app detects this tag, checks the ID against its local allowlist, reads the matching file from bundled Android assets, and sends a follow-up request with the retrieved content. No internet connection or remote repository is needed for knowledge retrieval.

Allowed IDs and purposes:
- chapter_catalogue — canonical JEE chapter/topic names and syllabus rows.
- planner_task_schema — planner task JSON fields, enum values and validation.
- syllabus_progress_schema — chapter/topic progress JSON contract.
- study_data_dictionary — meaning and limits of planner, topic, focus and usage fields.
- test_analysis_reference — test marks, question counts, accuracy and chapter metrics.
- scheduling_rules — availability, logical-day, sleep/rest/coaching constraints.
- backlog_mastery_reference — backlog components and mastery meanings.
- study_structure_change_schema — reviewed add, edit, rename and delete operations for chapters, topics and backlog items.
- report_metrics_reference — report aggregation and interpretation rules.

Request only the smallest necessary set. Do not request all files by default. Only one to three files are loaded per retrieval round, with at most two rounds per request. Unknown IDs are rejected and never become file paths. If a reference is not listed, explain that the app does not currently provide it.
