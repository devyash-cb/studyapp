package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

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
    val completedAt: Long? = null
)

object PlannerStore {
    const val FILE_VERSION = 1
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
        chapterId: String? = null, topicId: String? = null, taskType: String = "practice"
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
        notes = notes.trim().take(1000), chapterId = chapterId, topicId = topicId, taskType = taskType
    )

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
                completedAt = if (item.isNull("completedAt")) null else item.optLong("completedAt")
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
                .put("taskType", task.taskType).put("loggedMinutes", task.loggedMinutes).put("completedAt", task.completedAt ?: JSONObject.NULL))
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
        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
    )
}
