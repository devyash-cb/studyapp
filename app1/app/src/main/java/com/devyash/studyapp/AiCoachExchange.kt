package com.devyash.studyapp

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object AiCoachExchange {
    data class ShareFile(val file: File, val uri: android.net.Uri, val mime: String, val title: String, val prompt: String)

    fun create(context: Context, kind: String): ShareFile {
        require(kind in setOf("planner", "daily", "syllabus", "weekly", "monthly"))
        val today = StudyPlanningStore.today(context)
        val period = when (kind) { "daily" -> "daily"; "weekly" -> "weekly"; "monthly" -> "monthly"; else -> "weekly" }
        val evidence = AiContextBuilder.buildAutomation(context, period, today)
        val recentSevenDayEvidence = if (period == "weekly") evidence
            else AiContextBuilder.buildAutomation(context, "weekly", today)
        val syllabus = JSONObject(AiStructureContextBuilder.build(context))
        val tasks = JSONObject(PlannerStore.exportJson(context))
        val prompt = when (kind) {
            "planner" -> "Use the attached Vigil data to propose a realistic planner update. Return JSON only using planner task JSON v1: {\"version\":1,\"tasks\":[...]}. Keep every proposed task status=pending. Respect protected time and availability. Do not invent progress."
            "syllabus" -> "Review the attached current syllabus, topic progress and backlogs. Return only a valid vigil.syllabus-progress.v1 JSON object for progress-only changes, or a vigil.study-structure.v1 object inside <vigil_structure_update> for chapter/topic/backlog structure changes. Include only evidence-backed changes; never infer mastery."
            "daily" -> "Generate a complete Daily Report for logical date $today. Return JSON only: {\"schema\":\"vigil.ai-report.v1\",\"period\":\"daily\",\"title\":\"Daily Report — $today\",\"body\":\"Markdown report\"}. Do not modify tasks or syllabus."
            "weekly" -> "Generate a seven-logical-day Weekly Report ending $today. Return JSON only using schema vigil.ai-report.v1, period weekly, title and body fields. Compare with the previous seven days only where comparable data exists. Do not modify tasks or syllabus."
            else -> "Generate a calendar-month Monthly Report for the month containing $today. Return JSON only using schema vigil.ai-report.v1, period monthly, title and body fields. Compare with the previous month only where comparable data exists. Do not modify tasks or syllabus."
        }
        val root = JSONObject()
            .put("schema", "vigil.ai-coach-share.v1")
            .put("requestType", kind)
            .put("generatedAt", System.currentTimeMillis())
            .put("logicalToday", today)
            .put("instructions", prompt)
            .put("currentPlanner", tasks)
            .put("currentSyllabusAndBacklogs", syllabus)
            .put("recentSevenDayEvidence", recentSevenDayEvidence)
            .put("periodEvidence", evidence)
            .put("usagePolicy", "Website/domain usage is nested browser detail; do not add it to app totals. App use is not proof of study.")
        val isJson = kind == "planner" || kind == "syllabus"
        val title = when (kind) {
            "planner" -> "Planner task update"
            "daily" -> "Daily report"
            "syllabus" -> "Syllabus and backlog update"
            "weekly" -> "Weekly report"
            else -> "Monthly report"
        }
        val content = if (isJson) root.toString(2) else buildString {
            appendLine("# Vigil AI Coach — $title")
            appendLine()
            appendLine(prompt)
            appendLine()
            appendLine("## Local evidence (JSON)")
            appendLine("```json")
            appendLine(root.toString(2))
            appendLine("```")
        }
        val folder = File(context.cacheDir, "ai_coach_exports").apply { mkdirs() }
        val extension = if (isJson) "json" else "md"
        val file = File(folder, "vigil_${kind}_${today}.$extension")
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        return ShareFile(file, uri, if (isJson) "application/json" else "text/markdown", title, prompt)
    }

    fun shareIntent(context: Context, item: ShareFile): Intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mime
        putExtra(Intent.EXTRA_STREAM, item.uri)
        putExtra(Intent.EXTRA_SUBJECT, "Vigil — ${item.title}")
        putExtra(Intent.EXTRA_TEXT, item.prompt + "\n\nPlease use the attached Vigil data file and return the requested structured response.")
        clipData = ClipData.newUri(context.contentResolver, item.file.name, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
