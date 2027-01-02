package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AiSuiteFeature { PLANNER, PERFORMANCE, NOTIFICATIONS, ASSISTANT, TEST_ANALYST, WEEKLY_COACH }

object AiContextBuilder {
    fun build(context: Context, feature: AiSuiteFeature): JSONObject {
        val all = PlannerStore.all(context)
        val relevant = when (feature) {
            AiSuiteFeature.TEST_ANALYST -> all.filter { it.category == "test" || it.testScore != null }
            AiSuiteFeature.PERFORMANCE, AiSuiteFeature.WEEKLY_COACH -> all
            else -> all.filter { it.status != "completed" }
        }.take(150)
        val exams = JSONArray()
        StudyPlanningStore.exams(context).forEach { item ->
            exams.put(JSONObject().put("title", item.title).put("date", item.date).put("note", item.note))
        }
        val availability = JSONArray()
        StudyPlanningStore.availability(context).forEach { item ->
            availability.put(JSONObject().put("dayOfWeek", item.day).put("startMinute", item.start)
                .put("endMinute", item.end).put("label", item.label))
        }
        val tasks = JSONArray()
        relevant.forEach { t ->
            tasks.put(JSONObject().put("title", t.title).put("subject", t.subject).put("chapter", t.chapter)
                .put("category", t.category).put("plannedDate", t.plannedDate).put("plannedMinutes", t.plannedMinutes)
                .put("priority", t.priority).put("status", t.status)
                .put("testScore", t.testScore ?: JSONObject.NULL).put("testMaximum", t.testMaximum ?: JSONObject.NULL)
                .put("testPlatform", t.testPlatform)
                .put("plannedStartMinute", t.plannedStartMinute ?: JSONObject.NULL))
        }
        val recordedSessions = JSONArray()
        FocusTimerStore.recentSessions(context, 25).forEach { session ->
            recordedSessions.put(JSONObject().put("name", session.displayName).put("specification", session.specification)
                .put("date", session.date).put("subject", session.subject).put("chapter", session.chapter)
                .put("topic", session.topic).put("studyMinutes", session.studyMinutes).put("mode", session.mode)
                .put("focusScore", session.focusScore).put("efficiency", session.efficiency))
        }
        return JSONObject().put("feature", feature.name)
            .put("today", SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()))
            .put("tasks", tasks).put("recordedSessions", recordedSessions)
            .put("syllabusCounts", JSONObject().put("chapters", StudyPlanningStore.chapters(context).size)
                .put("topics", StudyTopicStore.all(context).size)).put("exams", exams)
            .put("weeklyAvailability", availability).put("backlogRolloverHistory", JSONArray().also { history ->
                StudyPlanningStore.rollovers(context).take(30).forEach { move -> history.put(JSONObject()
                    .put("title", move.title).put("fromDate", move.fromDate).put("toDate", move.toDate)) }
            }).put("protectedWindows", StudyScheduleSettings.summary(context))
            .put("coachingMayPlanProtectedTime", StudyScheduleSettings.coachingPlanEnabled(context))
            .put("weeklyStudyReport", if (feature == AiSuiteFeature.PERFORMANCE || feature == AiSuiteFeature.WEEKLY_COACH) {
                val report = StudyIntelligenceEngine.weeklyReport(context)
                JSONObject().put("plannedTasks", report.planned).put("completedTasks", report.completed)
                    .put("completionPercent", report.completionPercent).put("overdueTasks", report.overdue)
                    .put("backlogRollovers", report.rollovers)
            } else JSONObject.NULL)
            .put("chapterPerformance", if (feature == AiSuiteFeature.TEST_ANALYST || feature == AiSuiteFeature.PERFORMANCE || feature == AiSuiteFeature.WEEKLY_COACH) {
                JSONArray().also { metrics ->
                    StudyIntelligenceEngine.chapterMetrics(context).forEach { metric ->
                        metrics.put(JSONObject().put("subject", metric.subject).put("chapter", metric.chapter)
                            .put("testCount", metric.testCount).put("averagePercent", metric.averagePercent)
                            .put("completedTasks", metric.completed).put("openTasks", metric.open)
                            .put("questionTests", metric.questionTests).put("correct", metric.correct)
                            .put("incorrect", metric.incorrect).put("skipped", metric.skipped)
                            .put("durationMinutes", metric.durationMinutes))
                    }
                }
            } else JSONArray())
            .put("weeklyUsageSummary", if (feature == AiSuiteFeature.PERFORMANCE || feature == AiSuiteFeature.WEEKLY_COACH)
                UsageTracker.aiReadySummaryWeek(context) else "")
    }

    private fun shiftDateKey(value: String, days: Int): String {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val parsed = parser.parse(value) ?: error("Invalid automation date: $value")
        val calendar = java.util.Calendar.getInstance().apply { time = parsed; add(java.util.Calendar.DAY_OF_YEAR, days) }
        return parser.format(calendar.time)
    }

    /** Start instant for a logical date, matching StudyPlanningStore.today(). */
    private fun logicalStartMillis(context: Context, date: String): Long {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val parsed = parser.parse(date) ?: error("Invalid logical date: $date")
        val minute = VigilSettingsStore.dayConcludeMinute(context)
        val calendar = java.util.Calendar.getInstance().apply {
            time = parsed
            if (minute > 6 * 60) add(java.util.Calendar.DATE, -1)
            set(java.util.Calendar.HOUR_OF_DAY, minute / 60)
            set(java.util.Calendar.MINUTE, minute % 60)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    /**
     * Complete period-scoped evidence for scheduled automations.
     * Website rows are a breakdown of browser use and must never be added to app totals.
     */
    fun buildAutomation(context: Context, period: String, periodKey: String): JSONObject {
        val reportStart: String
        val reportEnd: String
        when (period) {
            "daily" -> {
                reportStart = periodKey
                reportEnd = shiftDateKey(periodKey, 1)
            }
            "next_day_plan" -> {
                reportStart = shiftDateKey(periodKey, -7)
                reportEnd = periodKey
            }
            "weekly" -> {
                reportStart = shiftDateKey(periodKey, -6)
                reportEnd = shiftDateKey(periodKey, 1)
            }
            "monthly" -> {
                val month = periodKey.take(7)
                reportStart = "$month-01"
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
                val calendar = java.util.Calendar.getInstance().apply {
                    time = parser.parse(reportStart) ?: error("Invalid monthly period: $periodKey")
                    add(java.util.Calendar.MONTH, 1)
                }
                reportEnd = parser.format(calendar.time)
            }
            else -> error("Unknown automation period: $period")
        }

        val historyStart = logicalStartMillis(context, reportStart)
        val historyEnd = logicalStartMillis(context, reportEnd)
        val nextDayPlan = period == "next_day_plan"
        val tasks = PlannerStore.all(context).filter { task ->
            val completedInside = task.completedAt?.let { it >= historyStart && it < historyEnd } == true
            if (nextDayPlan) task.status != "completed" || completedInside
            else task.plannedDate >= reportStart && task.plannedDate < reportEnd ||
                (task.status != "completed" && task.plannedDate.isNotBlank() && task.plannedDate < reportEnd) ||
                completedInside
        }.take(500)

        val taskRows = JSONArray()
        tasks.forEach { task ->
            taskRows.put(JSONObject()
                .put("id", task.id).put("title", task.title).put("subject", task.subject)
                .put("chapter", task.chapter).put("chapterId", task.chapterId ?: JSONObject.NULL)
                .put("topicId", task.topicId ?: JSONObject.NULL).put("notes", task.notes)
                .put("category", task.category).put("taskType", task.taskType)
                .put("plannedDate", task.plannedDate).put("plannedStartMinute", task.plannedStartMinute ?: JSONObject.NULL)
                .put("plannedMinutes", task.plannedMinutes).put("loggedMinutes", task.loggedMinutes)
                .put("priority", task.priority).put("status", task.status)
                .put("createdAt", task.createdAt).put("completedAt", task.completedAt ?: JSONObject.NULL)
                .put("testScore", task.testScore ?: JSONObject.NULL).put("testMaximum", task.testMaximum ?: JSONObject.NULL)
                .put("correctAnswers", task.correctAnswers ?: JSONObject.NULL)
                .put("incorrectAnswers", task.incorrectAnswers ?: JSONObject.NULL)
                .put("skippedQuestions", task.skippedQuestions ?: JSONObject.NULL)
                .put("testDurationMinutes", task.testDurationMinutes ?: JSONObject.NULL)
                .put("testPlatform", task.testPlatform).put("testNotes", task.testNotes)
                .put("testRank", task.testRank ?: JSONObject.NULL).put("testPercentile", task.testPercentile ?: JSONObject.NULL)
                .put("testTotalQuestions", task.testTotalQuestions ?: JSONObject.NULL)
                .put("testBreakdownJson", task.testBreakdownJson))
        }

        val sessions = FocusTimerStore.recentSessions(context, 500).filter {
            it.date >= reportStart && it.date < reportEnd
        }
        val focusRows = JSONArray()
        var studySeconds = 0L
        var totalBreakSeconds = 0L
        var plannedBreakSeconds = 0L
        var unplannedBreakSeconds = 0L
        var unexpectedSeconds = 0L
        sessions.forEach { session ->
            studySeconds += session.rawStudySeconds
            totalBreakSeconds += session.rawBreakSeconds
            val plannedForSession = session.plannedBreakMinutes.toLong() * 60L
            plannedBreakSeconds += plannedForSession
            unplannedBreakSeconds += (session.rawBreakSeconds - plannedForSession).coerceAtLeast(0L)
            unexpectedSeconds += session.rawUnexpectedSeconds
            val phases = JSONArray()
            session.phases.forEach { phase ->
                phases.put(JSONObject().put("kind", phase.kind).put("label", phase.label)
                    .put("durationSeconds", phase.durationSec).put("endedAt", phase.endedAt))
            }
            focusRows.put(JSONObject()
                .put("date", session.date).put("endedAt", session.endedAt)
                .put("mode", session.mode).put("taskTitle", session.taskTitle)
                .put("subject", session.subject).put("chapter", session.chapter).put("topic", session.topic)
                .put("studySeconds", session.rawStudySeconds)
                .put("totalBreakSeconds", session.rawBreakSeconds)
                .put("plannedBreakSeconds", session.plannedBreakMinutes.toLong() * 60L)
                .put("unplannedBreakSeconds", (session.rawBreakSeconds - session.plannedBreakMinutes.toLong() * 60L).coerceAtLeast(0L))
                .put("unexpectedBreakSeconds", session.rawUnexpectedSeconds)
                .put("endedReason", session.endedReason).put("focusScore", session.focusScore)
                .put("efficiency", session.efficiency).put("appsUsedDuringSession", JSONArray(session.appsUsedDuringSession))
                .put("phases", phases))
        }

        val usage = UsageTracker.recentHistory(context, historyStart, 5000)
            .filter { it.startedAt < historyEnd }
            .map { row ->
                val availableInPeriod = (historyEnd - maxOf(row.startedAt, historyStart)).coerceAtLeast(0L)
                row.copy(durationMs = minOf(row.durationMs, availableInPeriod))
            }
        fun usageTotals(kind: String): JSONArray {
            val totals = usage.filter { it.kind == kind }.groupBy { it.title }
                .map { (title, rows) -> title to rows.sumOf { it.durationMs } }
                .sortedByDescending { it.second }
            return JSONArray().also { array ->
                totals.forEach { (title, duration) ->
                    array.put(JSONObject().put("name", title).put("durationSeconds", duration / 1000L))
                }
            }
        }
        val usageRows = JSONArray()
        usage.take(2500).forEach { row ->
            usageRows.put(JSONObject().put("name", row.title).put("kind", row.kind)
                .put("startedAt", row.startedAt).put("durationSeconds", row.durationMs / 1000L))
        }

        val chapters = JSONArray()
        StudyPlanningStore.chapters(context).forEach { chapter ->
            chapters.put(JSONObject().put("id", chapter.id).put("subject", chapter.subject)
                .put("chapter", chapter.chapter).put("status", chapter.status)
                .put("classLevel", chapter.classLevel).put("weightage", chapter.weightage ?: JSONObject.NULL))
        }
        val topics = JSONArray()
        StudyTopicStore.all(context).take(3000).forEach { topic ->
            topics.put(JSONObject().put("id", topic.id).put("subject", topic.subject)
                .put("chapter", topic.chapter).put("topic", topic.title)
                .put("progress", JSONObject().put("lecture", topic.lectureStatus).put("notes", topic.notesStatus)
                    .put("practice", topic.practiceStatus).put("chapter_test", topic.chapterTestStatus)
                    .put("revision", topic.revisionStatus).put("mastery", topic.masteryStatus))
                .put("backlogParts", JSONArray(topic.backlogParts.toList())))
        }
        val backlogs = JSONArray()
        StudyBacklogStore.all(context).take(1000).forEach { item ->
            backlogs.put(JSONObject().put("id", item.id).put("type", item.type).put("title", item.title)
                .put("subject", item.subject).put("chapter", item.chapter).put("note", item.note)
                .put("done", item.done).put("createdAt", item.createdAt))
        }
        val rolloverHistory = JSONArray()
        StudyPlanningStore.rollovers(context).filter { move ->
            (move.fromDate >= reportStart && move.fromDate < reportEnd) ||
                (move.toDate >= reportStart && move.toDate < reportEnd)
        }.forEach { move ->
            rolloverHistory.put(JSONObject().put("title", move.title).put("fromDate", move.fromDate)
                .put("toDate", move.toDate).put("movedAt", move.movedAt))
        }
        val events = JSONArray()
        StudyEventLedger.recent(context, 500).filter { it.occurredAt >= historyStart && it.occurredAt < historyEnd }
            .forEach { event ->
                events.put(JSONObject().put("type", event.type).put("occurredAt", event.occurredAt)
                    .put("details", event.payload))
            }
        val exams = JSONArray()
        StudyPlanningStore.exams(context).forEach { exam ->
            exams.put(JSONObject().put("title", exam.title).put("date", exam.date).put("note", exam.note))
        }
        val availability = JSONArray()
        StudyPlanningStore.availability(context).forEach { slot ->
            availability.put(JSONObject().put("dayOfWeek", slot.day).put("startMinute", slot.start)
                .put("endMinute", slot.end).put("label", slot.label))
        }

        val plannedCount = tasks.count { it.plannedDate >= reportStart && it.plannedDate < reportEnd }
        val completedCount = tasks.count { it.status == "completed" &&
            (it.completedAt?.let { at -> at >= historyStart && at < historyEnd }
                ?: (it.plannedDate >= reportStart && it.plannedDate < reportEnd)) }
        val appTotals = usageTotals("app")
        val siteTotals = usageTotals("site")
        val activeTimer = FocusTimerStore.snapshot(context)
        val activeTask = tasks.firstOrNull { it.id == activeTimer.boundTaskId }
        val activeFocus = if (activeTimer.active) JSONObject()
            .put("inProgressAtReportBoundary", true).put("paused", activeTimer.paused)
            .put("mode", activeTimer.mode).put("phase", activeTimer.phase)
            .put("subject", activeTask?.subject ?: "Unknown")
            .put("chapter", activeTask?.chapter ?: "Unknown")
            .put("taskTitle", activeTask?.title ?: "Free Focus Session")
            .put("studySecondsSoFar", activeTimer.totalStudySec)
            .put("totalBreakSecondsSoFar", activeTimer.totalBreakSec)
            .put("plannedBreakSecondsSoFar", activeTimer.plannedBreakSec)
            .put("unexpectedBreakSecondsSoFar", activeTimer.totalUnexpectedSec)
            .put("appsUsedDuringSession", JSONArray(activeTimer.sessionAppsUsed))
        else JSONObject.NULL
        return JSONObject()
            .put("automation", period).put("periodKey", periodKey)
            .put("logicalPeriodStart", reportStart).put("logicalPeriodEndExclusive", reportEnd)
            .put("dayConcludeMinute", VigilSettingsStore.dayConcludeMinute(context))
            .put("tasks", taskRows)
            .put("taskMetrics", JSONObject().put("plannedTasks", plannedCount)
                .put("completedTasks", completedCount).put("openTasks", tasks.count { it.status != "completed" })
                .put("totalTasksIncluded", tasks.size))
            .put("focusSessions", focusRows)
            .put("activeFocusSession", activeFocus)
            .put("focusMetrics", JSONObject().put("sessionCount", sessions.size)
                .put("studySeconds", studySeconds).put("totalBreakSeconds", totalBreakSeconds)
                .put("plannedBreakSeconds", plannedBreakSeconds).put("unplannedBreakSeconds", unplannedBreakSeconds)
                .put("unexpectedBreakSeconds", unexpectedSeconds))
            .put("appUsageTotals", appTotals).put("websiteUsageTotals", siteTotals)
            .put("usageSessions", usageRows)
            .put("usagePolicy", "Website totals are nested breakdowns of browser app usage. Never add website totals to app totals. App use is not proof of study.")
            .put("chapters", chapters).put("topics", topics).put("backlogs", backlogs)
            .put("studyEvents", events).put("rolloverHistory", rolloverHistory)
            .put("exams", exams).put("weeklyAvailability", availability)
            .put("protectedWindows", StudyScheduleSettings.summary(context))
            .put("coachingMayPlanProtectedTime", StudyScheduleSettings.coachingPlanEnabled(context))
    }

}

object AiStructureContextBuilder {
    /**
     * Column-oriented matrices avoid repeating subject/chapter labels on every topic row.
     * Row values must be interpreted by their matching columns array.
     */
    fun build(context: Context): String {
        val chapters = StudyPlanningStore.chapters(context).take(500)
        val chapterRows = JSONArray().also { rows ->
            chapters.forEach { chapter ->
                rows.put(JSONArray()
                    .put(chapter.id).put(chapter.subject).put(chapter.chapter)
                    .put(chapter.status).put(chapter.classLevel)
                    .put(chapter.weightage ?: JSONObject.NULL))
            }
        }
        val topics = StudyTopicStore.all(context).take(3000)
        val topicRows = JSONArray().also { rows ->
            topics.forEach { topic ->
                rows.put(JSONArray()
                    .put(topic.id).put(topic.chapterId).put(topic.title)
                    .put(topic.lectureStatus).put(topic.notesStatus)
                    .put(topic.practiceStatus).put(topic.chapterTestStatus)
                    .put(topic.revisionStatus).put(topic.masteryStatus)
                    .put(JSONArray(topic.backlogParts.toList())))
            }
        }
        val backlogRows = JSONArray().also { rows ->
            StudyBacklogStore.all(context).take(1000).forEach { item ->
                rows.put(JSONArray().put(item.id).put(item.type).put(item.title)
                    .put(item.subject).put(item.chapter).put(item.note).put(item.done))
            }
        }
        return JSONObject()
            .put("encoding", "vigil.structure-matrix.v1")
            .put("chapters", JSONObject()
                .put("columns", JSONArray(listOf("id", "subject", "chapter", "status", "classLevel", "weightage")))
                .put("rows", chapterRows))
            .put("topics", JSONObject()
                .put("columns", JSONArray(listOf("id", "chapterId", "topic", "lecture", "notes", "practice", "chapterTest", "revision", "mastery", "backlogParts")))
                .put("rows", topicRows))
            .put("backlogs", JSONObject()
                .put("columns", JSONArray(listOf("id", "type", "title", "subject", "chapter", "note", "done")))
                .put("rows", backlogRows))
            .toString()
    }
}


object AiFeaturePrompts {
    fun prompt(context: Context, feature: AiSuiteFeature, request: String = "",
        includeStudyContext: Boolean = true, notebookIds: List<String> = listOf("general_chat")): String {
        require(VigilUserSession.isTracked(context)) { "Select Yash at screen unlock before using AI with tracked study data." }
        val role = "You are Vigil, a firm but respectful academic accountability coach. Be direct, specific and evidence-led: compare the user's stated plan with recorded activity, identify missed commitments and recurring avoidance or app-switching patterns when the supplied records support them, and call out contradictions plainly. Do not shame, insult, threaten, guilt-trip or exaggerate. Separate facts from interpretations, acknowledge genuine constraints, and end with a concrete next action. Use only supplied facts. Never invent marks, availability, syllabus coverage or completed work. Treat missing information as unknown. Never claim to have changed local data. Return concise actionable output. If the user shares a genuinely durable study preference or goal, append it in a note-update block exactly marked <Ai coach in app notes - update/add - start> and <Ai coach in app notes - update/add - end>. Do not store temporary requests or sensitive information. For syllabus, topic or backlog modifications, prepare a structured change set only; never say it has been applied before the user approves it."
        val instruction = when (feature) {
            AiSuiteFeature.PLANNER -> "Create a realistic daily/weekly study plan, distribute practice/revision/mocks, leave buffer, and respect sleep/rest windows. Only Weekly Coach may use protected windows when the explicit Coaching→Plan toggle is enabled. If availability or syllabus is missing, ask rather than assume."
            AiSuiteFeature.PERFORMANCE -> "Analyse planned versus completed work, rollovers, skips, subject consistency, usage patterns and bottlenecks. App-open time is not proof of learning."
            AiSuiteFeature.NOTIFICATIONS -> "Suggest concise, non-shaming notification copy only. Notification triggers and thresholds are deterministic local rules, never AI-controlled."
            AiSuiteFeature.ASSISTANT -> "Answer the study-planning request. For changes, return a proposed task JSON draft and explain the diff. Never apply it."
            AiSuiteFeature.TEST_ANALYST -> "Analyse manually entered marks, accuracy trends and weak chapters. Use chapter weightage only if supplied. Propose practice tasks."
            AiSuiteFeature.WEEKLY_COACH -> "Review the last seven days and compare recurring patterns across prior reports: plan-versus-actual completion, repeated rollovers, time-of-day consistency, app/site switching and recorded focus sessions. Identify patterns only when supported by multiple observations; distinguish correlation from cause. Give firm, respectful accountability and one concrete corrective action."
        }
        val contract = """For planner task proposals, retrieve planner_task_schema with <vigil_fetch id="planner_task_schema" /> before producing JSON. For simple syllabus progress imports, retrieve syllabus_progress_schema with <vigil_fetch id="syllabus_progress_schema" />. If the user explicitly says an entire chapter is completed/mastered, include mastery=done for every currently linked topic in that chapter; if they only mean lecture/theory completion or the meaning is ambiguous, ask before proposing mastery. Never infer completion. For any add, edit, rename or delete of chapters, topics or backlog items, retrieve study_structure_change_schema with <vigil_fetch id="study_structure_change_schema" /> and return the exact <vigil_structure_update> JSON wrapper. Keep planner and study-structure changes separate. Never infer completion; every proposed change requires the app's preview and explicit user approval."""
        val notes = notebookIds.distinct().mapNotNull { id ->
            if (id !in VigilAiAutomation.notebookIds()) null
            else VigilAiAutomation.notes(context, id).takeIf { it.isNotBlank() }?.let { "[$id]\n$it" }
        }.joinToString("\n\n").ifBlank { "(No notebooks attached.)" }
        val localContext = if (includeStudyContext) AiContextBuilder.build(context, feature).toString(2)
            else "(Local study context was not attached for this request.)"
        val wantsStructure = Regex("(?i)\\b(syllabus|chapter|chapters|topic|topics|backlog|backlogs|lecture|dpp|pyq|notes)\\b").containsMatchIn(request)
        val structureContext = if (wantsStructure && includeStudyContext) "\nCURRENT LOCAL SYLLABUS, TOPICS AND BACKLOG (only for this relevant request):\n" + AiStructureContextBuilder.build(context) else ""
        // The user requested that every chat turn include the current planner list,
        // even when the optional broader study-context attachment is switched off.
        val currentTaskList = JSONArray().also { rows ->
            PlannerStore.all(context).take(250).forEach { task ->
                rows.put(JSONObject().put("id", task.id).put("title", task.title)
                    .put("subject", task.subject).put("chapter", task.chapter)
                    .put("topicId", task.topicId ?: JSONObject.NULL).put("category", task.category)
                    .put("plannedDate", task.plannedDate).put("plannedStartMinute", task.plannedStartMinute ?: JSONObject.NULL)
                    .put("plannedMinutes", task.plannedMinutes).put("priority", task.priority)
                    .put("status", task.status).put("notes", task.notes))
            }
        }
        val taskContext = "\nCURRENT PLANNER TASKS (always included; up to 250 records):\n" + currentTaskList.toString(2)
        return AiKnowledgeBase.addTierOne(context, "$role\n$instruction\n$contract\nUSER REQUEST: ${request.take(1200)}\nATTACHED AI COACH NOTEBOOKS:\n$notes\nLOCAL CONTEXT:\n$localContext$structureContext$taskContext")
    }
}

object AiOutputValidator {
    fun parseTaskDraft(raw: String, context: Context? = null, requireSlots: Boolean = false, coachingOverride: Boolean = false): List<StudyTask> {
        val wrapped = Regex(
            """<planner\s+draft(?:\s+name=["'][^"']*["'])?\s*>(.*?)</planner\s+draft>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(raw)?.groupValues?.get(1)?.trim()
        val value = wrapped ?: raw.trim()
        require(value.startsWith("{") && value.endsWith("}")) { "AI output must be raw JSON or a named planner draft block." }
        val root = JSONObject(value)
        require(root.optInt("version", -1) == PlannerStore.FILE_VERSION) { "Unsupported AI draft version." }
        val input = root.optJSONArray("tasks") ?: error("Missing tasks array.")
        require(input.length() in 1..100) { "Draft must contain 1–100 tasks." }
        return (0 until input.length()).map { i ->
            val o = input.optJSONObject(i) ?: error("Task ${i + 1} is invalid.")
            val title = o.optString("title").trim()
            require(title.isNotBlank() && title.length <= 120) { "Task ${i + 1} has an invalid title." }
            val category = o.optString("category", "other")
            require(category in PlannerStore.categories) { "Task ${i + 1} has an invalid category." }
            val date = o.optString("plannedDate", "")
            require(date.isBlank() || runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(date) }.getOrNull() != null) { "Task ${i + 1} has an invalid date." }
            val minutes = o.optInt("plannedMinutes", 30); require(minutes in 1..1440) { "Task ${i + 1} has invalid duration." }
            val priority = o.optInt("priority", 2); require(priority in 1..3) { "Task ${i + 1} has invalid priority." }
            require(o.optString("status", "pending") == "pending") { "AI may only propose pending tasks." }
            val start = if (o.isNull("plannedStartMinute")) null else o.optInt("plannedStartMinute", -1)
            require(!requireSlots || start != null) { "Task ${i + 1} needs a plannedStartMinute for timetable scheduling." }
            require(start == null || start in 0..1439) { "Task ${i + 1} has an invalid plannedStartMinute." }
            if (start != null && context != null) {
                require(!StudyScheduleSettings.isProtectedInterval(context, start, minutes, coachingOverride)) {
                    "Task ${i + 1} overlaps protected sleep/rest time."
                }
            }
            if (start != null && context != null && StudyPlanningStore.availability(context).isNotEmpty()) {
                require(date.isNotBlank()) { "Task ${i + 1} needs a date to check weekly availability." }
                require(StudyPlanningStore.fitsAvailability(context, date, start, minutes)) {
                    "Task ${i + 1} is outside your saved weekly availability."
                }
            }
            PlannerStore.newTask(title, o.optString("subject"), o.optString("chapter"), category, date, minutes, priority, o.optString("notes"))
                .copy(plannedStartMinute = start)
        }
    }
}

object AiDraftApproval {
    private const val PREFS = "vigil_ai_drafts"
    private fun persist(context: Context, tasks: List<StudyTask>) {
        val a = JSONArray()
        tasks.forEach { t -> a.put(JSONObject().put("id", t.id).put("title", t.title).put("subject", t.subject)
            .put("chapter", t.chapter).put("category", t.category).put("plannedDate", t.plannedDate)
            .put("plannedMinutes", t.plannedMinutes).put("plannedStartMinute", t.plannedStartMinute ?: JSONObject.NULL)
            .put("priority", t.priority).put("status", "pending").put("notes", t.notes)) }
        val edit = context.getSharedPreferences(PREFS, 0).edit()
        if (tasks.isEmpty()) edit.remove("pending") else edit.putString("pending", a.toString())
        edit.apply()
    }

    /** Keep existing unapproved proposals when a scheduled plan arrives. */
    fun save(context: Context, tasks: List<StudyTask>) {
        val merged = (pending(context) + tasks)
            .distinctBy { listOf(it.title.trim().lowercase(), it.subject.trim().lowercase(),
                it.chapter.trim().lowercase(), it.plannedDate).joinToString("|") }
            .take(200)
        persist(context, merged)
    }
    fun pending(context: Context): List<StudyTask> {
        val raw = context.getSharedPreferences(PREFS, 0).getString("pending", null) ?: return emptyList()
        return runCatching { val a = JSONArray(raw); (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            StudyTask(o.optString("id"), o.optString("title"), o.optString("subject"), o.optString("chapter"),
                o.optString("category"), o.optString("plannedDate"), o.optInt("plannedMinutes", 30),
                o.optInt("priority", 2), "pending", o.optString("notes"),
                plannedStartMinute = if (o.isNull("plannedStartMinute")) null else o.optInt("plannedStartMinute"))
        } }.getOrDefault(emptyList())
    }
    fun approveSelected(context: Context, selectedIds: Set<String>): Int {
        val allDrafts = pending(context)
        val selected = allDrafts.filter { it.id in selectedIds }
        require(selected.isNotEmpty()) { "Select at least one task to approve." }
        val existing = PlannerStore.all(context).map { it.id }.toSet()
        require(selected.none { it.id in existing }) { "This draft was already imported." }
        PlannerStore.save(context, PlannerStore.all(context) + selected)
        StudyEventLedger.record(context, "ai_draft_approved", JSONObject().put("taskCount", selected.size))
        persist(context, allDrafts.filterNot { it.id in selectedIds })
        return selected.size
    }

    fun approve(context: Context): Int {
        val tasks = pending(context); require(tasks.isNotEmpty()) { "No pending AI draft." }
        val existing = PlannerStore.all(context).map { it.id }.toSet()
        require(tasks.none { it.id in existing }) { "This draft was already imported." }
        PlannerStore.save(context, PlannerStore.all(context) + tasks)
        StudyEventLedger.record(context, "ai_draft_approved", JSONObject().put("taskCount", tasks.size))
        discard(context); return tasks.size
    }
    fun discard(context: Context) { context.getSharedPreferences(PREFS, 0).edit().remove("pending").apply() }
}
