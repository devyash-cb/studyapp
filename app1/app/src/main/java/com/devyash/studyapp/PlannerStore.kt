package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SubjectTestResult(
    val subject: String,
    val score: Double,
    val maximum: Double,
    val correct: Int? = null,
    val incorrect: Int? = null,
    val skipped: Int? = null,
    val durationMinutes: Int? = null
)

data class StudyTask(
    val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val category: String,
    val plannedDate: String,
    val plannedMinutes: Int,
    val priority: Int,
    val status: String,
    val notes: String,
    val testScore: Double? = null,
    val testMaximum: Double? = null,
    val correctAnswers: Int? = null,
    val incorrectAnswers: Int? = null,
    val skippedQuestions: Int? = null,
    val testDurationMinutes: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val plannedStartMinute: Int? = null,
    val chapterId: String? = null,
    val topicId: String? = null,
    val taskType: String = "practice",
    val loggedMinutes: Int = 0,
    val completedAt: Long? = null,
    val testResultAt: Long? = null,
    val subjectResults: List<SubjectTestResult> = emptyList(),
    val testNotes: String = "",
    val testPlatform: String = "Manual",
    val testScope: String = "full_chapter",
    val testClassSelection: String = "",
    val testChapterIds: List<String> = emptyList(),
    val testTopicIds: List<String> = emptyList(),
    val testRank: Int? = null,
    val testPercentile: Double? = null,
    val testTotalQuestions: Int? = null,
    val testBreakdownJson: String = ""
)

object PlannerStore {
    const val FILE_VERSION = 1
    const val TEST_RESULT_SCHEMA = "vigil.test-result.v1"
    val categories = listOf(
        "lecture", "notes", "question_practice", "short_notes",
        "revision", "test", "analysis", "assignment", "other"
    )
    private const val PREFS = "vigil_planner"
    private const val KEY_TASKS = "tasks"

    fun all(context: Context): List<StudyTask> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { fromStored(array.getJSONObject(it)) }
                .sortedWith(compareBy<StudyTask> { it.plannedDate.ifBlank { "9999-99-99" } }
                    .thenByDescending { it.priority }.thenBy { it.createdAt })
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, tasks: List<StudyTask>) {
        val array = JSONArray()
        tasks.distinctBy { it.id }.forEach { array.put(toJson(it)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_TASKS, array.toString()).apply()
    }

    fun add(context: Context, task: StudyTask) = save(context, all(context) + task)

    fun update(context: Context, task: StudyTask) =
        save(context, all(context).map { if (it.id == task.id) task else it })

    fun remove(context: Context, id: String) =
        save(context, all(context).filterNot { it.id == id })

    fun newTask(
        title: String, subject: String, chapter: String, category: String,
        date: String, minutes: Int, priority: Int, notes: String,
        chapterId: String? = null, topicId: String? = null, taskType: String = "practice",
        plannedStartMinute: Int? = null, testResultAt: Long? = null
    ) = StudyTask(
        id = UUID.randomUUID().toString(),
        title = title.trim().take(120),
        subject = subject.trim().take(60),
        chapter = chapter.trim().take(100),
        category = category,
        plannedDate = date.trim(),
        plannedMinutes = minutes.coerceIn(1, 1440),
        priority = priority.coerceIn(1, 3),
        status = "pending",
        notes = notes.trim().take(1000),
        plannedStartMinute = plannedStartMinute?.takeIf { it in 0..1439 },
        chapterId = chapterId,
        topicId = topicId,
        taskType = taskType,
        testResultAt = testResultAt
    )

    private fun parseResultDateTime(dateStr: String, timeStr: String): Long? {
        if (dateStr.isBlank() || timeStr.isBlank()) return null
        val parsedDate = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(dateStr.trim())
        }.getOrNull() ?: return null
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun subjectResultsToJson(items: List<SubjectTestResult>): JSONArray = JSONArray().also { arr ->
        items.forEach { s ->
            arr.put(
                JSONObject()
                    .put("subject", s.subject)
                    .put("score", s.score)
                    .put("maximum", s.maximum)
                    .put("correct", s.correct ?: JSONObject.NULL)
                    .put("incorrect", s.incorrect ?: JSONObject.NULL)
                    .put("skipped", s.skipped ?: JSONObject.NULL)
                    .put("durationMinutes", s.durationMinutes ?: JSONObject.NULL)
            )
        }
    }

    private fun parseSubjectResults(arr: JSONArray?, strict: Boolean, prefix: String = ""): List<SubjectTestResult> {
        if (arr == null) return emptyList()
        require(!strict || arr.length() <= 30) { "${prefix}Too many subject breakdown rows." }
        val out = ArrayList<SubjectTestResult>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: if (strict) error("${prefix}Subject row ${i + 1} is not an object.") else continue
            val subj = o.optString("subject").trim().take(60)
            val score = if (o.isNull("score")) Double.NaN else o.optDouble("score", Double.NaN)
            val max = if (o.isNull("maximum")) Double.NaN else o.optDouble("maximum", Double.NaN)
            val cor = if (o.isNull("correct")) null else o.optInt("correct", -1)
            val inc = if (o.isNull("incorrect")) null else o.optInt("incorrect", -1)
            val skp = if (o.isNull("skipped")) null else o.optInt("skipped", -1)
            val dur = if (o.isNull("durationMinutes")) null else o.optInt("durationMinutes", -1)
            if (strict) {
                require(subj.isNotBlank()) { "${prefix}Subject row ${i + 1} needs a subject name." }
                require(!score.isNaN() && !max.isNaN() && max > 0.0 && score >= 0.0 && score <= max) {
                    "${prefix}Subject '$subj': invalid score/maximum."
                }
                val qs = listOf(cor, inc, skp)
                require(qs.all { it == null || it in 0..10000 }) { "${prefix}Subject '$subj': invalid question counts." }
                require(qs.all { it == null } || qs.all { it != null }) {
                    "${prefix}Subject '$subj': enter correct, incorrect and skipped together."
                }
                require(dur == null || dur in 1..1440) { "${prefix}Subject '$subj': invalid durationMinutes." }
            }
            if (subj.isNotBlank() && !score.isNaN() && !max.isNaN() && max > 0.0) {
                out += SubjectTestResult(
                    subject = subj,
                    score = score,
                    maximum = max,
                    correct = cor?.takeIf { it >= 0 },
                    incorrect = inc?.takeIf { it >= 0 },
                    skipped = skp?.takeIf { it >= 0 },
                    durationMinutes = dur?.takeIf { it in 1..1440 }
                )
            }
        }
        return out
    }

    /**
     * Exposed JSON contract (`vigil.test-result.v1`) so other modules (AI Test Analyst,
     * Reports, or external scripts) can read or update full test results including
     * total marks, question counts, duration, result time, and subject-wise breakdown.
     */
    fun testResultSchemaDoc(): String = JSONObject()
        .put("schema", TEST_RESULT_SCHEMA)
        .put("results", JSONArray().put(
            JSONObject()
                .put("taskId", "<optional-existing-task-id>")
                .put("title", "MathonGo QPT-07 Full Mock")
                .put("plannedDate", "2026-12-22")
                .put("testResultDate", "2026-12-22")
                .put("testResultTime", "20:00")
                .put("testScore", 244.0)
                .put("testMaximum", 300.0)
                .put("correctAnswers", 63)
                .put("incorrectAnswers", 8)
                .put("skippedQuestions", 4)
                .put("testDurationMinutes", 175)
                .put("testRank", JSONObject.NULL)
                .put("testPercentile", JSONObject.NULL)
                .put("testTotalQuestions", 75)
                .put("testNotes", "Mistake summary or analysis notes")
                .put("subjectResults", JSONArray()
                    .put(JSONObject().put("subject", "Physics").put("score", 84.0).put("maximum", 100.0).put("correct", 22).put("incorrect", 4).put("skipped", 4).put("durationMinutes", 60))
                    .put(JSONObject().put("subject", "Chemistry").put("score", 88.0).put("maximum", 100.0).put("correct", 23).put("incorrect", 4).put("skipped", 3).put("durationMinutes", 45))
                    .put(JSONObject().put("subject", "Maths").put("score", 72.0).put("maximum", 100.0).put("correct", 18).put("incorrect", 0).put("skipped", 7).put("durationMinutes", 70))
                )
        )).toString(2)

    fun exportTestResultJson(task: StudyTask): String {
        val row = JSONObject()
            .put("taskId", task.id)
            .put("title", task.title)
            .put("plannedDate", task.plannedDate)
            .put("testResultAt", task.testResultAt ?: JSONObject.NULL)
            .put("testScore", task.testScore ?: JSONObject.NULL)
            .put("testMaximum", task.testMaximum ?: JSONObject.NULL)
            .put("correctAnswers", task.correctAnswers ?: JSONObject.NULL)
            .put("incorrectAnswers", task.incorrectAnswers ?: JSONObject.NULL)
            .put("skippedQuestions", task.skippedQuestions ?: JSONObject.NULL)
            .put("testDurationMinutes", task.testDurationMinutes ?: JSONObject.NULL)
            .put("testRank", task.testRank ?: JSONObject.NULL)
            .put("testPercentile", task.testPercentile ?: JSONObject.NULL)
            .put("testTotalQuestions", task.testTotalQuestions ?: JSONObject.NULL)
            .put("testNotes", task.testNotes)
            .put("subjectResults", subjectResultsToJson(task.subjectResults))
        return JSONObject()
            .put("schema", TEST_RESULT_SCHEMA)
            .put("results", JSONArray().put(row))
            .toString(2)
    }

    private fun extractTestResultRows(raw: String): List<JSONObject> {
        val root = JSONObject(raw)
        require(root.optString("schema") == TEST_RESULT_SCHEMA) {
            "Unsupported test result schema. Expected '$TEST_RESULT_SCHEMA'."
        }
        val rows = ArrayList<JSONObject>()
        val arr = root.optJSONArray("results")
        if (arr != null) {
            require(arr.length() in 1..200) { "Results array must contain 1–200 entries." }
            for (i in 0 until arr.length()) {
                rows += arr.optJSONObject(i) ?: error("Result row ${i + 1} is not an object.")
            }
        } else {
            rows += root
        }
        return rows
    }

    private data class ParsedTestUpdate(
        val taskId: String?,
        val title: String,
        val plannedDate: String,
        val score: Double?,
        val maximum: Double?,
        val correct: Int?,
        val incorrect: Int?,
        val skipped: Int?,
        val duration: Int?,
        val rank: Int?,
        val percentile: Double?,
        val totalQuestions: Int?,
        val resultAt: Long?,
        val notes: String?,
        val subjectResults: List<SubjectTestResult>,
        val hasSubjectResults: Boolean
    )

    private fun parseAndValidateTestRow(row: JSONObject, index: Int): ParsedTestUpdate {
        val prefix = "Result ${index + 1}: "
        val taskId = row.optString("taskId").trim().takeIf { it.isNotBlank() && it != "null" }
        val title = row.optString("title").trim().take(120)
        val plannedDate = row.optString("plannedDate").trim()
        require(taskId != null || title.isNotBlank()) { "${prefix}Provide taskId or title to match a test task." }
        val hasSubj = row.has("subjectResults") && !row.isNull("subjectResults")
        val subjList = if (hasSubj) parseSubjectResults(row.optJSONArray("subjectResults"), true, prefix) else emptyList()
        var score = if (!row.has("testScore") || row.isNull("testScore")) null else row.optDouble("testScore", Double.NaN)
        var max = if (!row.has("testMaximum") || row.isNull("testMaximum")) null else row.optDouble("testMaximum", Double.NaN)
        var cor = if (!row.has("correctAnswers") || row.isNull("correctAnswers")) null else row.optInt("correctAnswers", -1)
        var inc = if (!row.has("incorrectAnswers") || row.isNull("incorrectAnswers")) null else row.optInt("incorrectAnswers", -1)
        var skp = if (!row.has("skippedQuestions") || row.isNull("skippedQuestions")) null else row.optInt("skippedQuestions", -1)
        var dur = if (!row.has("testDurationMinutes") || row.isNull("testDurationMinutes")) null else row.optInt("testDurationMinutes", -1)
        val rank = if (!row.has("testRank") || row.isNull("testRank")) null else row.optInt("testRank", -1)
        val percentile = if (!row.has("testPercentile") || row.isNull("testPercentile")) null else row.optDouble("testPercentile", Double.NaN)
        val totalQuestions = if (!row.has("testTotalQuestions") || row.isNull("testTotalQuestions")) null else row.optInt("testTotalQuestions", -1)

        if (score == null && max == null && subjList.isNotEmpty()) {
            score = subjList.sumOf { it.score }
            max = subjList.sumOf { it.maximum }
        }
        if (cor == null && inc == null && skp == null && subjList.isNotEmpty() &&
            subjList.all { it.correct != null && it.incorrect != null && it.skipped != null }
        ) {
            cor = subjList.sumOf { it.correct!! }
            inc = subjList.sumOf { it.incorrect!! }
            skp = subjList.sumOf { it.skipped!! }
        }
        if (dur == null && subjList.isNotEmpty() && subjList.all { it.durationMinutes != null }) {
            dur = subjList.sumOf { it.durationMinutes!! }
        }

        require(score == null || (!score.isNaN() && max != null && !max.isNaN() && max > 0.0 && score >= 0.0 && score <= max)) {
            "${prefix}Invalid testScore / testMaximum."
        }
        val qs = listOf(cor, inc, skp)
        require(qs.all { it == null || it in 0..10000 }) { "${prefix}Invalid question counts." }
        require(qs.all { it == null } || qs.all { it != null }) { "${prefix}Enter correctAnswers, incorrectAnswers and skippedQuestions together." }
        require(dur == null || dur in 1..1440) { "${prefix}testDurationMinutes must be 1–1440." }
        require(rank == null || rank > 0) { "${prefix}testRank must be positive." }
        require(percentile == null || (!percentile.isNaN() && percentile in 0.0..100.0)) { "${prefix}testPercentile must be 0–100." }
        require(totalQuestions == null || totalQuestions > 0) { "${prefix}testTotalQuestions must be positive." }

        val explicitResultAt = if (!row.has("testResultAt") || row.isNull("testResultAt")) null
            else row.optLong("testResultAt", -1L).takeIf { it > 0L }
        val parsedResultAt = explicitResultAt ?: parseResultDateTime(
            row.optString("testResultDate", plannedDate),
            row.optString("testResultTime", "")
        )
        val notes = if (row.has("testNotes") && !row.isNull("testNotes")) row.optString("testNotes").trim().take(1000) else null
        return ParsedTestUpdate(taskId, title, plannedDate, score, max, cor, inc, skp, dur,
            rank, percentile, totalQuestions, parsedResultAt, notes, subjList, hasSubj)
    }

    fun previewTestResultJson(raw: String): Int {
        val rows = extractTestResultRows(raw)
        rows.forEachIndexed { idx, row -> parseAndValidateTestRow(row, idx) }
        return rows.size
    }

    fun applyTestResultJson(context: Context, raw: String, fallbackTaskId: String? = null): Int {
        val rows = extractTestResultRows(raw)
        val parsed = rows.mapIndexed { idx, row -> parseAndValidateTestRow(row, idx) }
        val current = all(context).toMutableList()
        var updatedCount = 0
        parsed.forEach { upd ->
            val matchIdx = current.indexOfFirst { t -> upd.taskId != null && t.id == upd.taskId }
                .takeIf { it >= 0 }
                ?: current.indexOfFirst { t ->
                    upd.title.isNotBlank() && t.title.equals(upd.title, true) &&
                        (upd.plannedDate.isBlank() || t.plannedDate == upd.plannedDate)
                }.takeIf { it >= 0 }
                ?: fallbackTaskId?.let { fid -> current.indexOfFirst { it.id == fid }.takeIf { it >= 0 } }
                ?: -1
            require(matchIdx >= 0) { "No matching test task found for '${upd.title.ifBlank { upd.taskId ?: "entry" }}'." }
            val old = current[matchIdx]
            current[matchIdx] = old.copy(
                category = "test",
                taskType = "test",
                testScore = upd.score ?: old.testScore,
                testMaximum = upd.maximum ?: old.testMaximum,
                correctAnswers = upd.correct ?: old.correctAnswers,
                incorrectAnswers = upd.incorrect ?: old.incorrectAnswers,
                skippedQuestions = upd.skipped ?: old.skippedQuestions,
                testDurationMinutes = upd.duration ?: old.testDurationMinutes,
                testRank = upd.rank ?: old.testRank,
                testPercentile = upd.percentile ?: old.testPercentile,
                testTotalQuestions = upd.totalQuestions ?: old.testTotalQuestions,
                testResultAt = upd.resultAt ?: old.testResultAt,
                subjectResults = if (upd.hasSubjectResults) upd.subjectResults else old.subjectResults,
                testNotes = upd.notes ?: old.testNotes
            )
            updatedCount++
        }
        if (updatedCount > 0) {
            save(context, current)
            StudyEventLedger.record(context, "test_result_updated", JSONObject().put("count", updatedCount))
        }
        return updatedCount
    }

    fun importJson(context: Context, raw: String): Int {
        val root = JSONObject(raw)
        require(root.optInt("version", -1) == FILE_VERSION) {
            "Unsupported planner JSON version."
        }
        val input = root.optJSONArray("tasks") ?: error("The tasks array is missing.")
        require(input.length() in 1..500) { "Import must contain 1–500 tasks." }
        val imported = ArrayList<StudyTask>()
        for (index in 0 until input.length()) {
            val item = input.optJSONObject(index) ?: error("Task ${index + 1} is not an object.")
            val title = item.optString("title").trim()
            require(title.isNotEmpty() && title.length <= 120) { "Task ${index + 1}: invalid title." }
            val category = item.optString("category", "other")
            require(category in categories) { "Task ${index + 1}: unsupported category '$category'." }
            val date = item.optString("plannedDate", "")
            require(date.isBlank() || runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(date)
            }.getOrNull() != null) { "Task ${index + 1}: date must use YYYY-MM-DD." }
            val minutes = item.optInt("plannedMinutes", 30)
            require(minutes in 1..1440) { "Task ${index + 1}: plannedMinutes must be 1–1440." }
            val priority = item.optInt("priority", 2)
            require(priority in 1..3) { "Task ${index + 1}: priority must be 1–3." }
            val status = item.optString("status", "pending")
            require(status in listOf("pending", "in_progress", "completed")) {
                "Task ${index + 1}: invalid status."
            }
            val score = if (item.isNull("testScore")) null else item.optDouble("testScore")
            val maximum = if (item.isNull("testMaximum")) null else item.optDouble("testMaximum")
            require(score == null || (maximum != null && maximum > 0 && score >= 0 && score <= maximum)) { "Task ${index + 1}: invalid test marks." }
            val correct = if (item.isNull("correctAnswers")) null else item.optInt("correctAnswers", -1)
            val incorrect = if (item.isNull("incorrectAnswers")) null else item.optInt("incorrectAnswers", -1)
            val skipped = if (item.isNull("skippedQuestions")) null else item.optInt("skippedQuestions", -1)
            val duration = if (item.isNull("testDurationMinutes")) null else item.optInt("testDurationMinutes", -1)
            require(listOf(correct, incorrect, skipped).all { it == null || it in 0..10000 }) { "Task ${index + 1}: invalid question counts." }
            require(listOf(correct, incorrect, skipped).all { it == null } || listOf(correct, incorrect, skipped).all { it != null }) { "Task ${index + 1}: enter all three question counts together." }
            require(duration == null || duration in 1..1440) { "Task ${index + 1}: invalid test duration." }
            val startMinute = if (item.isNull("plannedStartMinute")) null else item.optInt("plannedStartMinute", -1)
            require(startMinute == null || startMinute in 0..1439) { "Task ${index + 1}: plannedStartMinute must be 0–1439." }
            val resultAt = if (item.isNull("testResultAt")) {
                parseResultDateTime(item.optString("testResultDate", date), item.optString("testResultTime", ""))
            } else {
                item.optLong("testResultAt", -1L).takeIf { it > 0L }
            }
            val subjResults = parseSubjectResults(item.optJSONArray("subjectResults"), true, "Task ${index + 1}: ")
            imported += StudyTask(
                id = UUID.randomUUID().toString(), title = title,
                subject = item.optString("subject").take(60),
                chapter = item.optString("chapter").take(100),
                category = category, plannedDate = date, plannedMinutes = minutes,
                priority = priority, status = status, notes = item.optString("notes").take(1000),
                testScore = score, testMaximum = maximum,
                correctAnswers = correct, incorrectAnswers = incorrect, skippedQuestions = skipped,
                testDurationMinutes = duration, plannedStartMinute = startMinute,
                chapterId = item.optString("chapterId").takeIf { it.isNotBlank() },
                topicId = item.optString("topicId").takeIf { it.isNotBlank() },
                taskType = item.optString("taskType", category).ifBlank { category },
                loggedMinutes = item.optInt("loggedMinutes", 0).coerceAtLeast(0),
                completedAt = if (item.isNull("completedAt")) null else item.optLong("completedAt"),
                testResultAt = resultAt,
                subjectResults = subjResults,
                testNotes = item.optString("testNotes").take(1000),
                testPlatform = item.optString("testPlatform", "Manual").take(40),
                testScope = item.optString("testScope", "full_chapter"),
                testClassSelection = item.optString("testClassSelection"),
                testChapterIds = item.optJSONArray("testChapterIds")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.distinct() } ?: emptyList(),
                testTopicIds = item.optJSONArray("testTopicIds")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.distinct() } ?: emptyList(),
                testRank = if (item.isNull("testRank")) null else item.optInt("testRank").takeIf { it > 0 },
                testPercentile = if (item.isNull("testPercentile")) null else item.optDouble("testPercentile").takeIf { it in 0.0..100.0 },
                testTotalQuestions = if (item.isNull("testTotalQuestions")) null else item.optInt("testTotalQuestions").takeIf { it > 0 },
                testBreakdownJson = item.optString("testBreakdownJson").take(12000)
            )
        }
        save(context, all(context) + imported)
        return imported.size
    }

    fun exportJson(context: Context): String {
        val root = JSONObject().put("version", FILE_VERSION)
        val tasks = JSONArray()
        all(context).forEach { task ->
            tasks.put(JSONObject()
                .put("title", task.title).put("subject", task.subject)
                .put("chapter", task.chapter).put("category", task.category)
                .put("plannedDate", task.plannedDate).put("plannedMinutes", task.plannedMinutes)
                .put("priority", task.priority).put("status", task.status).put("notes", task.notes)
                .put("testScore", task.testScore ?: JSONObject.NULL)
                .put("testMaximum", task.testMaximum ?: JSONObject.NULL)
                .put("correctAnswers", task.correctAnswers ?: JSONObject.NULL)
                .put("incorrectAnswers", task.incorrectAnswers ?: JSONObject.NULL)
                .put("skippedQuestions", task.skippedQuestions ?: JSONObject.NULL)
                .put("testDurationMinutes", task.testDurationMinutes ?: JSONObject.NULL)
                .put("plannedStartMinute", task.plannedStartMinute ?: JSONObject.NULL)
                .put("chapterId", task.chapterId ?: JSONObject.NULL).put("topicId", task.topicId ?: JSONObject.NULL)
                .put("taskType", task.taskType).put("loggedMinutes", task.loggedMinutes)
                .put("completedAt", task.completedAt ?: JSONObject.NULL)
                .put("testResultAt", task.testResultAt ?: JSONObject.NULL)
                .put("subjectResults", subjectResultsToJson(task.subjectResults))
                .put("testNotes", task.testNotes)
                .put("testPlatform", task.testPlatform)
                .put("testScope", task.testScope)
                .put("testClassSelection", task.testClassSelection)
                .put("testChapterIds", JSONArray(task.testChapterIds))
                .put("testTopicIds", JSONArray(task.testTopicIds))
                .put("testRank", task.testRank ?: JSONObject.NULL)
                .put("testPercentile", task.testPercentile ?: JSONObject.NULL)
                .put("testTotalQuestions", task.testTotalQuestions ?: JSONObject.NULL)
                .put("testBreakdownJson", task.testBreakdownJson))
        }
        return root.put("tasks", tasks).toString(2)
    }

    private fun toJson(task: StudyTask) = JSONObject()
        .put("id", task.id).put("title", task.title).put("subject", task.subject)
        .put("chapter", task.chapter).put("category", task.category)
        .put("plannedDate", task.plannedDate).put("plannedMinutes", task.plannedMinutes)
        .put("priority", task.priority).put("status", task.status).put("notes", task.notes)
        .put("testScore", task.testScore ?: JSONObject.NULL)
        .put("testMaximum", task.testMaximum ?: JSONObject.NULL)
        .put("correctAnswers", task.correctAnswers ?: JSONObject.NULL)
        .put("incorrectAnswers", task.incorrectAnswers ?: JSONObject.NULL)
        .put("skippedQuestions", task.skippedQuestions ?: JSONObject.NULL)
        .put("testDurationMinutes", task.testDurationMinutes ?: JSONObject.NULL)
        .put("createdAt", task.createdAt).put("plannedStartMinute", task.plannedStartMinute ?: JSONObject.NULL)
        .put("chapterId", task.chapterId ?: JSONObject.NULL).put("topicId", task.topicId ?: JSONObject.NULL)
        .put("taskType", task.taskType).put("loggedMinutes", task.loggedMinutes)
        .put("completedAt", task.completedAt ?: JSONObject.NULL)
        .put("testResultAt", task.testResultAt ?: JSONObject.NULL)
        .put("subjectResults", subjectResultsToJson(task.subjectResults))
        .put("testNotes", task.testNotes)
        .put("testPlatform", task.testPlatform)
        .put("testScope", task.testScope)
        .put("testClassSelection", task.testClassSelection)
        .put("testChapterIds", JSONArray(task.testChapterIds))
        .put("testTopicIds", JSONArray(task.testTopicIds))
        .put("testRank", task.testRank ?: JSONObject.NULL)
        .put("testPercentile", task.testPercentile ?: JSONObject.NULL)
        .put("testTotalQuestions", task.testTotalQuestions ?: JSONObject.NULL)
        .put("testBreakdownJson", task.testBreakdownJson)

    private fun fromStored(o: JSONObject) = StudyTask(
        id = o.optString("id"), title = o.optString("title"),
        subject = o.optString("subject"), chapter = o.optString("chapter"),
        category = o.optString("category", "other"), plannedDate = o.optString("plannedDate"),
        plannedMinutes = o.optInt("plannedMinutes", 30), priority = o.optInt("priority", 2),
        status = o.optString("status", "pending"), notes = o.optString("notes"),
        testScore = if (o.isNull("testScore")) null else o.optDouble("testScore"),
        testMaximum = if (o.isNull("testMaximum")) null else o.optDouble("testMaximum"),
        correctAnswers = if (o.isNull("correctAnswers")) null else o.optInt("correctAnswers"),
        incorrectAnswers = if (o.isNull("incorrectAnswers")) null else o.optInt("incorrectAnswers"),
        skippedQuestions = if (o.isNull("skippedQuestions")) null else o.optInt("skippedQuestions"),
        testDurationMinutes = if (o.isNull("testDurationMinutes")) null else o.optInt("testDurationMinutes"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        plannedStartMinute = if (o.isNull("plannedStartMinute")) null else o.optInt("plannedStartMinute").takeIf { it in 0..1439 },
        chapterId = o.optString("chapterId").takeIf { it.isNotBlank() && it != "null" },
        topicId = o.optString("topicId").takeIf { it.isNotBlank() && it != "null" },
        taskType = o.optString("taskType", o.optString("category", "practice")),
        loggedMinutes = o.optInt("loggedMinutes", 0).coerceAtLeast(0),
        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
        testResultAt = if (o.isNull("testResultAt")) null else o.optLong("testResultAt").takeIf { it > 0L },
        subjectResults = parseSubjectResults(o.optJSONArray("subjectResults"), false),
        testNotes = o.optString("testNotes"),
        testPlatform = o.optString("testPlatform", "Manual").take(40),
        testScope = o.optString("testScope", "full_chapter"),
        testClassSelection = o.optString("testClassSelection"),
        testChapterIds = o.optJSONArray("testChapterIds")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.distinct() } ?: listOfNotNull(o.optString("chapterId").takeIf { it.isNotBlank() }),
        testTopicIds = o.optJSONArray("testTopicIds")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.distinct() } ?: listOfNotNull(o.optString("topicId").takeIf { it.isNotBlank() }),
        testRank = if (o.isNull("testRank")) null else o.optInt("testRank").takeIf { it > 0 },
        testPercentile = if (o.isNull("testPercentile")) null else o.optDouble("testPercentile").takeIf { it in 0.0..100.0 },
        testTotalQuestions = if (o.isNull("testTotalQuestions")) null else o.optInt("testTotalQuestions").takeIf { it > 0 },
        testBreakdownJson = o.optString("testBreakdownJson").take(12000)
    )
}
