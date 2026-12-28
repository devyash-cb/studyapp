package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AiCoachImportProcessor {
    fun process(context: Context, raw: String): String {
        require(raw.isNotBlank()) { "Paste or select an AI JSON response first." }
        require(raw.length <= 2_000_000) { "The response is too large to import." }
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val root = JSONObject(cleaned)
        var tasksAdded = 0
        var structureChanges = 0
        var reportsSaved = 0
        val schema = root.optString("schema")

        fun stageTasks(value: JSONObject) {
            val parsed = AiOutputValidator.parseTaskDraft(value.toString(), context)
            require(parsed.isNotEmpty()) { "No planner tasks were returned." }
            AiDraftApproval.save(context, parsed)
            tasksAdded += parsed.size
        }
        fun stageProgress(value: JSONObject) {
            AiStudyStructureDraftStore.capture(context, value.toString())
            structureChanges++
        }
        fun stageStructure(value: JSONObject) {
            val wrapper = "<vigil_structure_update>\n" + value.toString(2) + "\n</vigil_structure_update>"
            AiStudyStructureDraftStore.capture(context, wrapper)
            structureChanges++
        }
        fun saveReport(value: JSONObject) {
            require(value.optString("schema") == "vigil.ai-report.v1") { "Unsupported report schema." }
            val title = value.optString("title").trim()
            val body = value.optString("body").trim()
            require(title.isNotBlank() && title.length <= 100 && body.isNotBlank() && body.length <= 12000) {
                "Report needs a title and a non-empty body (maximum 12,000 characters)."
            }
            require(value.optString("period") in setOf("daily", "weekly", "monthly")) { "Report period must be daily, weekly or monthly." }
            AiReportHistory.save(context, title, body)
            reportsSaved++
        }

        when (schema) {
            "vigil.ai-report.v1" -> saveReport(root)
            "vigil.syllabus-progress.v1" -> stageProgress(root)
            "vigil.study-structure.v1" -> stageStructure(root)
            "vigil.ai-coach-import.v1" -> {
                root.optJSONObject("tasks")?.let(::stageTasks)
                root.optJSONObject("syllabusProgress")?.let(::stageProgress)
                root.optJSONObject("studyStructure")?.let(::stageStructure)
                root.optJSONObject("report")?.let(::saveReport)
                root.optJSONArray("reports")?.let { rows ->
                    require(rows.length() <= 30) { "A maximum of 30 reports can be imported at once." }
                    for (i in 0 until rows.length()) saveReport(rows.getJSONObject(i))
                }
                require(tasksAdded + structureChanges + reportsSaved > 0) { "No supported updates were found." }
            }
            else -> {
                if (root.optInt("version", -1) == PlannerStore.FILE_VERSION && root.has("tasks")) stageTasks(root)
                else error("Unsupported JSON. Use planner v1, vigil.syllabus-progress.v1, vigil.study-structure.v1, vigil.ai-report.v1 or vigil.ai-coach-import.v1.")
            }
        }
        val result = buildList {
            if (tasksAdded > 0) add("$tasksAdded planner task(s) staged for approval")
            if (structureChanges > 0) add("syllabus/backlog changes staged for approval")
            if (reportsSaved > 0) add("$reportsSaved report(s) saved to local AI report history")
        }
        StudyEventLedger.record(context, "ai_coach_json_imported",
            JSONObject().put("tasksStaged", tasksAdded).put("structureStaged", structureChanges).put("reportsSaved", reportsSaved))
        return result.joinToString("; ") + "."
    }
}
