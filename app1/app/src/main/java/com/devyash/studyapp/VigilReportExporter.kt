package com.devyash.studyapp

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shared, deterministic report data used by the Reports screen, exports and AI context. */
object VigilReportAnalytics {
    fun build(context: Context): JSONObject {
        val tasks = PlannerStore.all(context)
        val sessions = FocusTimerStore.recentSessions(context, 500)
        val tests = tasks.filter { it.testScore != null && it.testMaximum != null && it.testMaximum!! > 0.0 }
        val topics = StudyTopicStore.all(context)
        val mastered = topics.count { it.status.equals("Mastered", true) }
        val now = StudyPlanningStore.today(context)
        val weekStart = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).let { format ->
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.DAY_OF_YEAR, -6)
            format.format(cal.time)
        }
        val weekSessions = sessions.filter { it.date in weekStart..now }
        val weekTasks = tasks.filter { it.plannedDate in weekStart..now }
        val subjectSeconds = JSONObject()
        weekSessions.groupBy { it.subject.ifBlank { "Unassigned" } }.forEach { (subject, rows) ->
            subjectSeconds.put(subject, rows.sumOf { it.rawStudySeconds })
        }
        val sessionArray = JSONArray()
        sessions.forEach { session ->
            sessionArray.put(JSONObject()
                .put("id", session.id).put("date", session.date).put("endedAt", session.endedAt)
                .put("title", session.displayName).put("mode", session.mode)
                .put("subject", session.subject).put("chapter", session.chapter).put("topic", session.topic)
                .put("studySeconds", session.rawStudySeconds).put("breakSeconds", session.rawBreakSeconds)
                .put("unexpectedSeconds", session.rawUnexpectedSeconds)
                .put("focusScore", session.focusScore).put("efficiency", session.efficiency))
        }
        val testArray = JSONArray()
        tests.forEach { task ->
            testArray.put(JSONObject().put("taskId", task.id).put("title", task.title)
                .put("platform", task.testPlatform).put("date", task.plannedDate)
                .put("subject", task.subject).put("chapter", task.chapter)
                .put("score", task.testScore).put("maximum", task.testMaximum)
                .put("correct", task.correctAnswers ?: JSONObject.NULL)
                .put("incorrect", task.incorrectAnswers ?: JSONObject.NULL)
                .put("skipped", task.skippedQuestions ?: JSONObject.NULL)
                .put("durationMinutes", task.testDurationMinutes ?: JSONObject.NULL)
                .put("rank", task.testRank ?: JSONObject.NULL)
                .put("percentile", task.testPercentile ?: JSONObject.NULL)
                .put("totalQuestions", task.testTotalQuestions ?: JSONObject.NULL)
                .put("scope", task.testScope)
                .put("classSelection", task.testClassSelection)
                .put("chapterIds", JSONArray(task.testChapterIds))
                .put("topicIds", JSONArray(task.testTopicIds))
                .put("breakdown", runCatching { JSONObject(task.testBreakdownJson) }.getOrDefault(JSONObject())))
        }
        val taskArray = JSONArray()
        tasks.forEach { task ->
            taskArray.put(JSONObject().put("id", task.id).put("title", task.title)
                .put("subject", task.subject).put("chapter", task.chapter)
                .put("plannedDate", task.plannedDate).put("plannedMinutes", task.plannedMinutes)
                .put("loggedMinutes", task.loggedMinutes).put("status", task.status)
                .put("category", task.category).put("testPlatform", task.testPlatform))
        }
        val backlogArray = JSONArray()
        StudyBacklogStore.all(context).forEach { item ->
            backlogArray.put(JSONObject().put("title", item.title).put("type", item.type)
                .put("subject", item.subject).put("chapter", item.chapter)
                .put("done", item.done).put("createdAt", item.createdAt))
        }
        val avgScore = if (tests.isEmpty()) JSONObject.NULL else
            tests.sumOf { it.testScore!! } / tests.sumOf { it.testMaximum!! }.coerceAtLeast(1.0) * 100.0
        val dailyFocus = JSONArray().also { array ->
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            val label = java.text.SimpleDateFormat("EEE", Locale.getDefault())
            for (offset in 6 downTo 0) {
                val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -offset) }
                val date = fmt.format(cal.time)
                array.put(JSONObject().put("date", date).put("day", label.format(cal.time))
                    .put("studySeconds", weekSessions.filter { it.date == date }.sumOf { it.rawStudySeconds }))
            }
        }
        val topicStatus = JSONObject().also { status ->
            listOf("Not started", "Learning", "Revision", "Mastered").forEach { key ->
                status.put(key, topics.count { it.status.equals(key, true) })
            }
        }
        val chapterMastery = JSONArray().also { array ->
            topics.groupBy { it.subject to it.chapter }.forEach { (key, rows) ->
                array.put(JSONObject().put("subject", key.first).put("chapter", key.second)
                    .put("totalTopics", rows.size).put("masteredTopics", rows.count { it.status.equals("Mastered", true) }))
            }
        }
        val usageApps = JSONArray().also { array ->
            UsageTracker.topAppsToday(context, 30).forEach { item ->
                array.put(JSONObject().put("app", item.label).put("launches", item.launches).put("durationMs", item.durationMs)
                    .put("websites", JSONArray().also { sites ->
                        UsageTracker.browserBreakdownToday(context)[item.label].orEmpty().forEach { site ->
                            sites.put(JSONObject().put("site", site.label).put("durationMs", site.durationMs))
                        }
                    }))
            }
        }
        val backlogItems = StudyBacklogStore.all(context)
        val backlogSummary = JSONObject().put("total", backlogItems.size)
            .put("completed", backlogItems.count { it.done }).put("open", backlogItems.count { !it.done })
        return JSONObject()
            .put("schema", "vigil.visual-report.v1")
            .put("generatedAt", System.currentTimeMillis())
            .put("logicalToday", now)
            .put("summary", JSONObject()
                .put("focusedStudySeconds", weekSessions.sumOf { it.rawStudySeconds })
                .put("breakSeconds", weekSessions.sumOf { it.rawBreakSeconds })
                .put("unexpectedSeconds", weekSessions.sumOf { it.rawUnexpectedSeconds })
                .put("sessionCount", weekSessions.size)
                .put("plannedTasks", weekTasks.size)
                .put("completedTasks", weekTasks.count { it.status == "completed" })
                .put("overdueTasks", tasks.count { it.status != "completed" && it.plannedDate.isNotBlank() && it.plannedDate < now })
                .put("testCount", tests.size).put("averageTestPercent", avgScore)
                .put("masteredTopics", mastered).put("totalTopics", topics.size))
            .put("subjectStudySeconds", subjectSeconds)
            .put("dailyFocusTrend", dailyFocus).put("topicStatus", topicStatus)
            .put("chapterMastery", chapterMastery).put("backlogSummary", backlogSummary)
            .put("todayAppUsage", usageApps)
            .put("sessions", sessionArray).put("tests", testArray)
            .put("tasks", taskArray).put("backlog", backlogArray)
            .put("weeklyUsageSummary", UsageTracker.aiReadySummaryWeek(context))
            .put("recentEvents", JSONArray().also { array ->
                StudyEventLedger.recent(context, 100).forEach { event ->
                    array.put(JSONObject().put("type", event.type).put("occurredAt", event.occurredAt).put("payload", event.payload))
                }
            })
    }

    fun completeProfileJson(context: Context): String {
        val sessions = JSONArray()
        FocusTimerStore.recentSessions(context, 500).forEach { row ->
            sessions.put(JSONObject().put("id", row.id).put("date", row.date).put("endedAt", row.endedAt)
                .put("mode", row.mode).put("taskId", row.taskId ?: JSONObject.NULL).put("taskTitle", row.taskTitle)
                .put("subject", row.subject).put("chapter", row.chapter).put("topic", row.topic)
                .put("studyMinutes", row.studyMinutes).put("rawStudySeconds", row.rawStudySeconds)
                .put("estimatedMinutes", row.estimatedMinutes).put("breakMinutes", row.breakMinutes)
                .put("plannedBreakMinutes", row.plannedBreakMinutes).put("unexpectedMinutes", row.unexpectedMinutes)
                .put("extendedShieldLock", row.extendedShieldLock).put("endedReason", row.endedReason)
                .put("focusScore", row.focusScore).put("efficiency", row.efficiency)
                .put("phases", JSONArray().also { phases -> row.phases.forEach { phase ->
                    phases.put(JSONObject().put("kind", phase.kind).put("label", phase.label)
                        .put("durationSec", phase.durationSec).put("endedAt", phase.endedAt))
                } })
                .put("appsUsedDuringSession", JSONArray(row.appsUsedDuringSession))
                .put("displayName", row.displayName).put("specification", row.specification)
                .put("taskIds", JSONArray(row.taskIds)).put("rawBreakSeconds", row.rawBreakSeconds)
                .put("rawUnexpectedSeconds", row.rawUnexpectedSeconds))
        }
        return JSONObject().put("format", "vigil-complete-profile").put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("settings", JSONObject(VigilSettingsStore.exportJson(context)))
            .put("studyBackup", JSONObject(StudyIntelligenceEngine.exportBackup(context)))
            .put("focusSessions", sessions)
            .put("aiCoachInbox", AiChatStore.exportJson(context))
            .put("visualReports", build(context))
            .toString(2)
    }

    fun visualReportJson(context: Context): String = build(context).toString(2)

    fun visualReportPdf(context: Context): ByteArray {
        val data = build(context)
        val summary = data.getJSONObject("summary")
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(22, 30, 48)
            textSize = 25f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(36, 67, 116)
            textSize = 14f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(48, 56, 70)
            textSize = 10.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(105, 115, 130)
            textSize = 8.5f
        }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 0f
        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            canvas!!.drawColor(android.graphics.Color.WHITE)
            y = 52f
            canvas!!.drawText("VIGIL  /  STUDY REPORT", margin, y, mutedPaint)
            y += 36f
        }
        fun finishPage() { page?.let { document.finishPage(it) }; page = null; canvas = null }
        fun line(text: String, paint: Paint = bodyPaint, gap: Float = 17f) {
            if (y > pageHeight - 55f) { finishPage(); startPage() }
            canvas!!.drawText(text.take(100), margin, y, paint)
            y += gap
        }
        startPage()
        line("Study & Performance Report", titlePaint, 28f)
        line("Generated " + SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(data.optLong("generatedAt"))), mutedPaint, 28f)
        line("WEEKLY OVERVIEW", headingPaint, 23f)
        line("Focused study: " + summary.optLong("focusedStudySeconds") / 3600 + "h " + (summary.optLong("focusedStudySeconds") % 3600) / 60 + "m")
        line("Recorded sessions: " + summary.optInt("sessionCount"))
        line("Planned tasks completed: " + summary.optInt("completedTasks") + " / " + summary.optInt("plannedTasks"))
        line("Overdue tasks: " + summary.optInt("overdueTasks"))
        line("Average test score: " + if (summary.isNull("averageTestPercent")) "Not available" else String.format(Locale.getDefault(), "%.1f%%", summary.optDouble("averageTestPercent")))
        line("Syllabus mastery: " + summary.optInt("masteredTopics") + " / " + summary.optInt("totalTopics") + " topics")
        y += 12f
        line("7-DAY FOCUS TREND", headingPaint, 23f)
        val trend = data.optJSONArray("dailyFocusTrend") ?: JSONArray()
        val maxTrendSeconds = (0 until trend.length()).maxOfOrNull {
            trend.optJSONObject(it)?.optLong("studySeconds") ?: 0L
        } ?: 1L
        for (i in 0 until trend.length()) {
            val row = trend.optJSONObject(i) ?: continue
            val seconds = row.optLong("studySeconds")
            line(row.optString("day") + "  " + (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m")
            val barWidth = (seconds.toFloat() / maxTrendSeconds.toFloat() * 300f).coerceIn(0f, 300f)
            canvas!!.drawRoundRect(margin, y - 9f, margin + 300f, y - 3f, 3f, 3f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(232, 237, 245) })
            canvas!!.drawRoundRect(margin, y - 9f, margin + barWidth, y - 3f, 3f, 3f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(92, 89, 220) })
            y += 5f
        }
        y += 8f
        line("SUBJECT STUDY DISTRIBUTION", headingPaint, 23f)
        val subjects = data.optJSONObject("subjectStudySeconds") ?: JSONObject()
        val keys = subjects.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val seconds = subjects.optLong(key)
            line(key + ": " + seconds / 3600 + "h " + (seconds % 3600) / 60 + "m")
        }
        y += 12f
        line("TEST HISTORY", headingPaint, 23f)
        val tests = data.optJSONArray("tests") ?: JSONArray()
        for (i in 0 until tests.length()) {
            val test = tests.optJSONObject(i) ?: continue
            val pct = test.optDouble("score") / test.optDouble("maximum").coerceAtLeast(1.0) * 100.0
            line(test.optString("title") + " · " + test.optString("platform") + " · " +
                String.format(Locale.getDefault(), "%.1f%%", pct))
            line(test.optString("subject") + " / " + test.optString("chapter") + " · " +
                test.optString("score") + " / " + test.optString("maximum"), mutedPaint, 14f)
        }
        y += 12f
        line("SYLLABUS MASTERY", headingPaint, 23f)
        val statuses = data.optJSONObject("topicStatus") ?: JSONObject()
        line("Mastered: ${statuses.optInt("Mastered")} · Learning: ${statuses.optInt("Learning")}")
        line("Revision: ${statuses.optInt("Revision")} · Not started: ${statuses.optInt("Not started")}")
        val chapters = data.optJSONArray("chapterMastery") ?: JSONArray()
        for (i in 0 until chapters.length()) {
            val chapter = chapters.optJSONObject(i) ?: continue
            line(chapter.optString("subject") + " / " + chapter.optString("chapter") + " · " +
                chapter.optInt("masteredTopics") + " / " + chapter.optInt("totalTopics") + " mastered", mutedPaint, 14f)
        }
        val backlog = data.optJSONObject("backlogSummary") ?: JSONObject()
        line("Backlog: ${backlog.optInt("completed")} completed · ${backlog.optInt("open")} open")
        y += 12f
        y += 12f
        line("APP & WEBSITE ACTIVITY", headingPaint, 23f)
        val apps = data.optJSONArray("todayAppUsage") ?: JSONArray()
        for (i in 0 until apps.length()) {
            val app = apps.optJSONObject(i) ?: continue
            val duration = app.optLong("durationMs") / 60000L
            line(app.optString("app") + " · " + duration + " min · " + app.optInt("launches") + " sessions")
            val sites = app.optJSONArray("websites") ?: JSONArray()
            for (j in 0 until minOf(sites.length(), 5)) {
                val site = sites.optJSONObject(j) ?: continue
                line("  " + site.optString("site") + " · " + site.optLong("durationMs") / 60000L + " min", mutedPaint, 13f)
            }
        }
        val usageSummary = data.optString("weeklyUsageSummary")
        if (usageSummary.isNotBlank()) {
            line("WEEKLY USAGE NOTES", headingPaint, 20f)
            usageSummary.lines().take(8).forEach { line(it, mutedPaint, 13f) }
        }
        y += 12f
        line("TASK EXECUTION", headingPaint, 23f)
        val tasks = data.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until tasks.length()) {
            val task = tasks.optJSONObject(i) ?: continue
            line(task.optString("title") + " · " + task.optString("status") + " · " + task.optString("plannedDate"))
            line(task.optString("subject") + " / " + task.optString("chapter") + " · " +
                task.optInt("loggedMinutes") + " logged min", mutedPaint, 14f)
        }
        finishPage()
        val output = ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }
}