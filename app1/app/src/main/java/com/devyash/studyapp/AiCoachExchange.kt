package com.devyash.studyapp

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object AiCoachExchange {
    private const val EXPORT_DIRECTORY = "ai_coach_exports"
    private const val CLEANUP_DELAY_MINUTES = 30L
    private const val CLEANUP_FILE_KEY = "export_file_name"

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
        require(VigilUserSession.isTracked(context)) { "Select Yash at screen unlock before sharing tracked study data with AI." }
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
            .plus("\n\nSTRUCTURE DATA DECODING: data.currentSyllabusAndBacklogs uses vigil.structure-matrix.v1. For each table, map every row position to the column at the same index. Chapter rows are [id, subject, chapter, status, classLevel, weightage]. Topic rows are [id, chapterId, topic, lecture, notes, practice, chapterTest, revision, mastery, backlogParts]; resolve topic chapterId against chapters.rows column id instead of repeating subject/chapter names. Backlog rows are [id, type, title, subject, chapter, note, done]. Preserve IDs and all row values exactly.")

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
        val data = JSONObject()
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

        // The selected frontier model receives one portable JSON file: task prompt + structured Vigil data.
        val export = JSONObject()
            .put("schema", "vigil.ai-coach-export.v1")
            .put("title", title)
            .put("prompt", prompt.trim())
            .put("data", data)

        val folder = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
        deleteExpiredExports(folder)
        val safeDate = if (kind == "planner") targetDate else logicalToday
        val fileName = "vigil_${kind}_${safeDate}_${System.currentTimeMillis()}.json"
        val file = File(folder, fileName)
        file.writeText(export.toString(2), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        // Sharing must never depend on WorkManager being initialized. Some devices or
        // startup states can reject WorkManager access; the export remains shareable and
        // the next export also prunes files older than 30 minutes.
        runCatching { scheduleCleanup(context.applicationContext, fileName) }
        return ShareFile(file, uri, "application/json", title, prompt)
    }

    private fun deleteExpiredExports(folder: File) {
        val cutoff = System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(CLEANUP_DELAY_MINUTES)
        folder.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() <= cutoff) file.delete()
        }
    }

    private fun scheduleCleanup(context: Context, fileName: String) {
        val request = OneTimeWorkRequestBuilder<AiCoachExportCleanupWorker>()
            .setInitialDelay(CLEANUP_DELAY_MINUTES, TimeUnit.MINUTES)
            .setInputData(Data.Builder().putString(CLEANUP_FILE_KEY, fileName).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "ai_coach_export_cleanup_$fileName",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun shareIntent(context: Context, item: ShareFile): Intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mime
        putExtra(Intent.EXTRA_STREAM, item.uri)
        putExtra(Intent.EXTRA_SUBJECT, "Vigil — ${item.title}")
        // Do not attach the JSON payload as EXTRA_TEXT: Android Binder has a small transaction limit.
        clipData = ClipData.newUri(context.contentResolver, item.file.name, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** Removes one shared AI Coach export after its 30-minute cache lifetime. */
class AiCoachExportCleanupWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    override fun doWork(): Result {
        val fileName = inputData.getString("export_file_name") ?: return Result.failure()
        // Only accept a plain filename inside Vigil's dedicated export cache directory.
        if (File(fileName).name != fileName || fileName.contains('/') || fileName.contains('\\')) {
            return Result.failure()
        }
        val folder = File(applicationContext.cacheDir, "ai_coach_exports")
        val target = File(folder, fileName)
        if (target.isFile) target.delete()
        return Result.success()
    }
}
