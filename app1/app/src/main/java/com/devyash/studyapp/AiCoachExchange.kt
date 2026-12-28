package com.devyash.studyapp

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object AiCoachExchange {
    data class ShareFile(val file: File, val uri: android.net.Uri, val mime: String, val title: String, val prompt: String)

    fun shiftDate(value: String, days: Int): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val parsed = parser.parse(value) ?: error("Invalid logical date: $value")
        return parser.format(Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, days)
        }.time)
    }

    fun create(context: Context, kind: String, planningDate: String? = null): ShareFile {
        require(kind in setOf("planner", "daily", "syllabus", "weekly", "monthly"))
        val logicalToday = StudyPlanningStore.today(context)
        val targetDate = if (kind == "planner") planningDate ?: logicalToday else logicalToday
        val targetDayLabel = when (targetDate) {
            logicalToday -> "today"
            shiftDate(logicalToday, 1) -> "tomorrow"
            else -> targetDate
        }
        val promptId = when (kind) {
            "planner" -> "planner_tasks"
            "daily" -> "daily_report"
            "syllabus" -> "syllabus_backlog_updates"
            "weekly" -> "weekly_report"
            else -> "monthly_report"
        }
        val prompt = AiKnowledgeBase.coachPrompt(context, promptId)
            .replace("{{PLAN_DATE}}", targetDate)
            .replace("{{PLAN_DAY_LABEL}}", targetDayLabel)
            .replace("{{LOGICAL_TODAY}}", logicalToday)

        val evidencePeriod = when (kind) {
            "planner", "syllabus" -> "next_day_plan"
            "daily" -> "daily"
            "weekly" -> "weekly"
            else -> "monthly"
        }
        val evidenceKey = if (kind == "planner" && targetDate == logicalToday) shiftDate(targetDate, 1) else if (kind == "planner") targetDate else logicalToday
        val evidence = AiContextBuilder.buildAutomation(context, evidencePeriod, evidenceKey)
        val recentSevenDayEvidence = when (kind) {
            "weekly", "planner" -> JSONObject.NULL
            else -> AiContextBuilder.buildAutomation(context, "weekly", logicalToday)
        }
        val root = JSONObject()
            .put("schema", "vigil.ai-coach-share.v1")
            .put("requestType", kind)
            .put("generatedAt", System.currentTimeMillis())
            .put("logicalToday", logicalToday)
            .put("selectedPlanningDate", if (kind == "planner") targetDate else JSONObject.NULL)
            .put("selectedPlanningDay", if (kind == "planner") targetDayLabel else JSONObject.NULL)
            .put("dayConcludeMinute", VigilSettingsStore.dayConcludeMinute(context))
            .put("currentPlanner", JSONObject(PlannerStore.exportJson(context)))
            .put("currentSyllabusAndBacklogs", JSONObject(AiStructureContextBuilder.build(context)))
            .put("recentSevenDayEvidence", recentSevenDayEvidence)
            .put("periodEvidence", evidence)
            .put("usagePolicy", "Website/domain usage is a breakdown of browser use, not additional time to add to app totals. App use is not proof of studying. Use only supplied records; distinguish missing data from zero.")

        val title = when (kind) {
            "planner" -> "Plan $targetDayLabel · $targetDate"
            "daily" -> "Daily report · $logicalToday"
            "syllabus" -> "Syllabus and backlog update"
            "weekly" -> "Weekly report · $logicalToday"
            else -> "Monthly report · $logicalToday"
        }
        val content = buildString {
            appendLine("# VIGIL AI COACH — $title")
            appendLine()
            appendLine("> This file contains the task-specific prompt followed by the local Vigil data. Follow the prompt and return the exact structured response requested.")
            appendLine()
            appendLine("## AI prompt")
            appendLine()
            appendLine(prompt.trim())
            appendLine()
            appendLine("## Request metadata and Vigil data")
            appendLine()
            appendLine("```json")
            appendLine(root.toString(2))
            appendLine("```")
        }
        val folder = File(context.cacheDir, "ai_coach_exports").apply { mkdirs() }
        val dateSuffix = if (kind == "planner") targetDate else logicalToday
        val file = File(folder, "vigil_${kind}_${dateSuffix}.md")
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        return ShareFile(file, uri, "text/markdown", title, prompt)
    }

    fun shareIntent(context: Context, item: ShareFile): Intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mime
        putExtra(Intent.EXTRA_STREAM, item.uri)
        putExtra(Intent.EXTRA_SUBJECT, "Vigil — ${item.title}")
        putExtra(Intent.EXTRA_TEXT, "Please read the attached Vigil AI Coach Markdown file. It contains the full task prompt and relevant local data. Follow its output schema and return the requested JSON response.")
        clipData = ClipData.newUri(context.contentResolver, item.file.name, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
