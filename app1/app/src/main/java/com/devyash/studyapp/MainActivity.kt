package com.devyash.studyapp

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import android.widget.ScrollView
import android.widget.TextView
import android.view.ViewGroup
import android.graphics.Typeface
import org.json.JSONObject
import org.json.JSONArray
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : SingleWindowActivity() {
    var currentPage by mutableStateOf("Dashboard")
        private set
    var uiRevision by mutableIntStateOf(0)
        private set
    var settingsRevision by mutableIntStateOf(0)
        private set
    var darkTheme by mutableStateOf(false)
        private set
    var pendingMarksTaskId by mutableStateOf<String?>(null)
        private set
    var pendingTestPdfTaskId by mutableStateOf<String?>(null)
        private set
    var pendingTestPdfAnalysis by mutableStateOf<String?>(null)
        private set
    var pendingTestPdfBytes by mutableStateOf<ByteArray?>(null)
        private set
    var pendingTestPdfName by mutableStateOf<String?>(null)
        private set
    var testPdfAnalysisStatus by mutableStateOf<String?>(null)
        private set

    private val plannerImportRequest = 41
    private val settingsImportRequest = 42
    private val studyBackupImportRequest = 43
    private val testPdfImportRequest = 44
    private val exportCompleteRequest = 45
    private val exportReportPdfRequest = 46
    private val exportReportJsonRequest = 47
    private val exportTasksRequest = 48
    private val importCompleteRequest = 49

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReporter.setCurrentPage(this, currentPage)
        val appearance = getSharedPreferences("vigil_appearance", MODE_PRIVATE)
        darkTheme = appearance.getBoolean("espresso", false)
        if (!appearance.contains("theme")) {
            appearance.edit().putString("theme", if (darkTheme) "obsidian" else "paper").apply()
        }
        applySystemBars()
        handleLaunchIntent(intent)
        if (!getSharedPreferences("vigil_onboarding", MODE_PRIVATE).getBoolean("completed", false)) {
            currentPage = "Startup"
        }
        CrashReporter.setCurrentPage(this, currentPage)
        Thread(Runnable {
            runCatching {
                VigilAiAutomation.scheduleAll(applicationContext)
                VigilAiAutomation.processQueue(applicationContext)
            }
        }, "Vigil-startup-maintenance").start()
        Thread(Runnable { AppIconCache.prewarm(applicationContext) }, "Vigil-icon-prewarm").start()
        setContent {
            VigilAtelierTheme(darkTheme) {
                VigilAtelierApp(
                    activity = this,
                    page = currentPage,
                    darkTheme = darkTheme,
                    revision = uiRevision,
                    onNavigate = ::navigate,
                    onToggleTheme = ::toggleTheme,
                    onSelectTheme = ::selectTheme
                )
            }
        }
        window.decorView.post { showPendingCrashReport() }
    }

    private fun showPendingCrashReport() {
        val report = CrashReporter.readReport(this) ?: return
        val body = TextView(this).apply {
            text = report
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(24, 12, 24, 20)
        }
        val copyButton = android.widget.Button(this).apply {
            text = "COPY FULL REPORT"
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Vigil crash report", report))
                Toast.makeText(this@MainActivity, "Crash report copied", Toast.LENGTH_SHORT).show()
            }
        }
        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            addView(copyButton, android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            val scroll = ScrollView(this@MainActivity).apply {
                addView(body, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            addView(scroll, android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            ))
            setPadding(20, 8, 20, 0)
        }
        AlertDialog.Builder(this)
            .setTitle("Vigil recovered a crash report")
            .setMessage("The previous app session crashed. This report is saved locally and will remain available until app data is cleared.")
            .setView(content)
            .setPositiveButton("Close", null)
            .show()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
        refreshUi()
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val openPage = intent.getStringExtra("open_page")
        if (!openPage.isNullOrBlank()) currentPage = openPage
        val marksId = intent.getStringExtra("open_marks_task_id")
        if (!marksId.isNullOrBlank()) {
            currentPage = "Planner"
            pendingMarksTaskId = marksId
            intent.removeExtra("open_marks_task_id")
        }
        CrashReporter.setCurrentPage(this, currentPage)
    }

    fun consumePendingMarksTaskId() {
        pendingMarksTaskId = null
    }

    fun openMarksForTask(taskId: String) {
        currentPage = "Planner"
        CrashReporter.setCurrentPage(this, currentPage)
        pendingMarksTaskId = taskId
        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        UsageTracker.closeSiteSession(this)
        Thread(Runnable {
            runCatching {
                VigilAiAutomation.scheduleAll(applicationContext)
                VigilAiAutomation.processQueue(applicationContext)
            }
        }, "Vigil-resume-maintenance").start()
        StudyPlanningStore.rollover(this)
        StudyBacklogStore.reconcileWithCompletedTasks(this)
        SmartFocusNotifications.evaluate(this, force = true)
        StudyEventLedger.prune(this)
        refreshUi()
    }

    fun navigateTo(page: String) {
        currentPage = page
        CrashReporter.setCurrentPage(this, page)
        refreshUi()
    }

    private fun navigate(page: String) {
        navigateTo(page)
    }

    fun toggleTheme() {
        val appearance = getSharedPreferences("vigil_appearance", MODE_PRIVATE)
        val themes = listOf("obsidian", "paper", "nordic", "matcha", "eink")
        val current = appearance.getString("theme", if (darkTheme) "obsidian" else "paper")
        val next = themes[(themes.indexOf(current).coerceAtLeast(0) + 1) % themes.size]
        darkTheme = next == "obsidian" || next == "matcha"
        appearance.edit().putString("theme", next).putBoolean("espresso", darkTheme).apply()
        applySystemBars()
        refreshUi()
    }

    fun selectTheme(theme: String) {
        if (theme !in setOf("obsidian", "paper", "nordic", "matcha", "eink")) return
        darkTheme = theme == "obsidian" || theme == "matcha"
        getSharedPreferences("vigil_appearance", MODE_PRIVATE).edit()
            .putString("theme", theme).putBoolean("espresso", darkTheme).apply()
        applySystemBars()
        refreshUi()
    }

    private fun applySystemBars() {
        val appearance = getSharedPreferences("vigil_appearance", MODE_PRIVATE)
        val theme = appearance.getString("theme", if (darkTheme) "obsidian" else "paper")
        val barColor = when (theme) {
            "obsidian" -> "#0B0E14"
            "matcha" -> "#0F1713"
            "nordic" -> "#EDF2F7"
            "eink" -> "#F8F8F8"
            else -> "#F6F3EC"
        }
        window.statusBarColor = android.graphics.Color.parseColor(barColor)
        window.navigationBarColor = android.graphics.Color.parseColor(barColor)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (darkTheme) 0 else
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 73)
        } else {
            SmartFocusNotifications.evaluate(this)
        }
    }

    fun switchUserProfile(profile: String) {
        if (profile !in setOf("YASH", "LAKSHYA", "GUEST")) return
        UsageTracker.closeAppSession(this)
        UsageTracker.closeSiteSession(this)
        if (profile != "YASH" && FocusTimerStore.snapshot(this).active) {
            FocusTimerStore.pause(this)
        }
        VigilUserSession.select(this, profile)
        refreshUi()
        showNotice("Active user changed to " + profile.lowercase().replaceFirstChar { it.uppercase() } + ".")
    }

    fun refreshUi() {
        uiRevision++
    }

    fun trackingEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabled.contains(SiteGuardService::class.java.name, ignoreCase = true)
    }

    fun finishStartupSetup() {
        getSharedPreferences("vigil_onboarding", MODE_PRIVATE).edit()
            .putBoolean("completed", true).apply()
        navigateTo("Dashboard")
    }

    fun addTask(task: StudyTask) {
        PlannerStore.add(this, task)
        StudyEventLedger.record(this, "task_created", JSONObject()
            .put("taskId", task.id).put("category", task.category).put("subject", task.subject))
        refreshUi()
        showNotice("Task saved to this device.")
    }

    fun updateTask(task: StudyTask) {
        val previous = PlannerStore.all(this).firstOrNull { it.id == task.id }
        PlannerStore.update(this, task)
        StudyTopicStore.syncTaskChange(this, previous, task)
        StudyEventLedger.record(this, "task_updated", JSONObject()
            .put("taskId", task.id)
            .put("previousStatus", previous?.status ?: JSONObject.NULL)
            .put("newStatus", task.status)
            .put("category", task.category))
        refreshUi()
    }

    fun removeTask(id: String) {
        if (FocusTimerStore.snapshot(this).boundTaskId == id) FocusTimerStore.bindTask(this, null)
        val previous = PlannerStore.all(this).firstOrNull { it.id == id }
        PlannerStore.remove(this, id)
        if (previous != null) StudyTopicStore.syncTaskChange(this, previous, null)
        StudyEventLedger.record(this, "task_deleted", JSONObject()
            .put("taskId", id).put("category", previous?.category ?: JSONObject.NULL))
        refreshUi()
    }

    fun importPlannerJson() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, plannerImportRequest)
    }

    fun importSettingsJson() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, settingsImportRequest)
    }

    fun importStudyBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, studyBackupImportRequest)
    }

    private fun createExportDocument(requestCode: Int, mime: String, fileName: String) {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mime
            putExtra(Intent.EXTRA_TITLE, fileName)
        }
        startActivityForResult(intent, requestCode)
    }

    fun exportCompleteProfile() {
        if (!VigilUserSession.isTracked(this)) {
            showNotice("Select Yash at screen unlock before exporting tracked personal data.")
            return
        }
        createExportDocument(exportCompleteRequest, "application/json", "Vigil-Full-Device-Backup.json")
    }
    fun exportVisualReportPdf() = createExportDocument(exportReportPdfRequest, "application/pdf", "Vigil-Visual-Reports.pdf")
    fun exportVisualReportJson() = createExportDocument(exportReportJsonRequest, "application/json", "Vigil-Visual-Reports.json")
    fun exportTasksJson() = createExportDocument(exportTasksRequest, "application/json", "Vigil-Tasks.json")

    fun importCompleteProfile() {
        if (!VigilUserSession.isTracked(this)) {
            showNotice("Select Yash at screen unlock before restoring personal tracked data.")
            return
        }
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, importCompleteRequest)
    }

    private fun writeExport(uri: Uri, requestCode: Int) {
        val bytes = when (requestCode) {
            exportCompleteRequest -> JSONObject(VigilReportAnalytics.completeProfileJson(this))
                .put("usageHistory", UsageTracker.exportJson(this))
                .put("deviceBackupVersion", 2)
                .toString(2).toByteArray(Charsets.UTF_8)
            exportReportPdfRequest -> VigilReportAnalytics.visualReportPdf(this)
            exportReportJsonRequest -> VigilReportAnalytics.visualReportJson(this).toByteArray(Charsets.UTF_8)
            exportTasksRequest -> PlannerStore.exportJson(this).toByteArray(Charsets.UTF_8)
            else -> error("Unknown export type.")
        }
        contentResolver.openOutputStream(uri, "w")?.use { it.write(bytes) }
            ?: error("Could not open the selected destination.")
        showNotice("Export saved successfully.")
    }

    private fun restoreCompleteProfile(raw: String) {
        val root = JSONObject(raw)
        require(root.optString("format") == "vigil-complete-profile" && root.optInt("version") == 1) {
            "Unsupported complete profile backup."
        }
        val settings = root.getJSONObject("settings")
        val study = root.getJSONObject("studyBackup")
        require(settings.optInt("version", -1) == 1) { "Unsupported settings backup version." }
        require(study.optString("format") == "vigil-study-backup" && study.optInt("version") == 2) {
            "Unsupported study backup version."
        }
        StudyIntelligenceEngine.importBackup(this, study.toString())
        VigilSettingsStore.importJson(this, settings.toString())
        root.optJSONArray("focusSessions")?.let { FocusTimerStore.importSessions(this, it) }
        root.optJSONArray("aiCoachInbox")?.let { AiChatStore.importJson(this, it) }
        root.optJSONObject("usageHistory")?.let { UsageTracker.importJson(this, it) }
        darkTheme = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
        settingsRevision++
        applySystemBars()
        StudyBacklogStore.reconcileWithCompletedTasks(this)
        refreshUi()
        showNotice("Full device backup restored, including app and website usage history. API keys must be entered again on this device.")
    }

    fun pickTestResultPdf(taskId: String) {
        require(PlannerStore.all(this).any { it.id == taskId }) { "Save the test task before attaching a PDF." }
        pendingTestPdfTaskId = taskId
        pendingTestPdfAnalysis = null
        pendingTestPdfBytes = null
        pendingTestPdfName = null
        testPdfAnalysisStatus = "Choose the Quizrr result PDF."
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/pdf"
        }
        startActivityForResult(intent, testPdfImportRequest)
    }

    fun discardTestPdfAnalysis() {
        pendingTestPdfTaskId = null
        pendingTestPdfAnalysis = null
        pendingTestPdfBytes = null
        pendingTestPdfName = null
        testPdfAnalysisStatus = null
        refreshUi()
    }

    fun analyzePendingTestPdf() {
        if (!VigilUserSession.isTracked(this)) {
            testPdfAnalysisStatus = "Select Yash at screen unlock before sending tracked study data to AI."
            refreshUi()
            return
        }
        val taskId = pendingTestPdfTaskId ?: return
        val bytes = pendingTestPdfBytes ?: return
        testPdfAnalysisStatus = "Sending the selected PDF to Gemini for analysis…"
        Thread {
            val result = runCatching {
                val task = PlannerStore.all(this).firstOrNull { it.id == taskId }
                    ?: error("The test task no longer exists.")
                val scopeChapters = StudyPlanningStore.chapters(this).filter { it.id in task.testChapterIds }
                val scopeTopics = StudyTopicStore.all(this).filter { it.id in task.testTopicIds }
                val prompt = listOf(
                    "Extract structured test-result facts from this Quizrr PDF for Vigil. Be concise; do not write a long narrative.",
                    "Return ONLY valid JSON. No markdown, code fences, commentary, invented values, or extra keys.",
                    "Schema: vigil.quizrr-result.v2. Extract total marks, maximum marks, rank, percentile, total questions, correct, incorrect, skipped, duration, subject rows and chapter/topic rows when printed.",
                    """{"schema":"vigil.quizrr-result.v2","score":null,"maximum":null,"rank":null,"percentile":null,"totalQuestions":null,"correct":null,"incorrect":null,"skipped":null,"durationMinutes":null,"subjects":[{"subject":"Physics","score":null,"maximum":null,"rank":null,"percentile":null,"totalQuestions":null,"correct":null,"incorrect":null,"skipped":null,"durationMinutes":null}],"chapters":[{"chapter":"Chapter name","subject":"Physics","score":null,"maximum":null,"correct":null,"incorrect":null,"skipped":null}],"topics":[{"topic":"Topic name","chapter":"Chapter name","subject":"Physics","correct":null,"incorrect":null,"skipped":null}],"analysisNotes":"At most 3 short factual observations; empty if none."}""",
                    "Use null for every unavailable or illegible value. Never infer rank, percentile, marks, counts, accuracy or duration.",
                    "Never invent chapter/topic rows. Only include breakdown rows explicitly printed in the PDF; otherwise return empty arrays.",
                    "Test: " + task.title + ". Scope: " + task.testScope + ". Class: " + task.testClassSelection +
                        ". Chapters: " + scopeChapters.joinToString { it.subject + " / " + it.chapter } +
                        ". Topics: " + scopeTopics.joinToString { it.chapter + " / " + it.title } + ".",
                    """If this is not a Quizrr test-result PDF, return {"schema":"vigil.quizrr-result.v2","error":"Not a supported Quizrr result PDF."}."""
                ).joinToString("\n")
                AiRequestExecutor.analyzeTestPdf(this, prompt, bytes)
            }
            runOnUiThread {
                result.onSuccess { output ->
                    val first = output.indexOf('{')
                    val last = output.lastIndexOf('}')
                    pendingTestPdfAnalysis = if (first >= 0 && last > first) output.substring(first, last + 1) else output.trim()
                    pendingTestPdfBytes = null
                    testPdfAnalysisStatus = "Analysis ready. Review extracted values before saving."
                }.onFailure { error ->
                    pendingTestPdfAnalysis = null
                    testPdfAnalysisStatus = error.message ?: "PDF analysis failed."
                }
                refreshUi()
            }
        }.start()
    }

    fun applyTestPdfAnalysis(taskId: String, raw: String) {
        val task = PlannerStore.all(this).firstOrNull { it.id == taskId } ?: error("The test task no longer exists.")
        val first = raw.indexOf('{')
        val last = raw.lastIndexOf('}')
        require(first >= 0 && last > first) { "The model did not return a JSON result." }
        val root = JSONObject(raw.substring(first, last + 1))
        require(root.optString("schema") == "vigil.quizrr-result.v2") { "Unsupported PDF analysis schema." }
        require(root.optString("error").isBlank()) { root.optString("error") }
        var score = root.optDouble("score", Double.NaN)
        var maximum = root.optDouble("maximum", Double.NaN)
        val correct = if (root.isNull("correct")) null else root.optInt("correct", -1).takeIf { it >= 0 }
        val incorrect = if (root.isNull("incorrect")) null else root.optInt("incorrect", -1).takeIf { it >= 0 }
        val skipped = if (root.isNull("skipped")) null else root.optInt("skipped", -1).takeIf { it >= 0 }
        val duration = if (root.isNull("durationMinutes")) null else root.optInt("durationMinutes", -1).takeIf { it in 1..1440 }
        val rank = if (root.isNull("rank")) null else root.optInt("rank", -1).takeIf { it > 0 }
        val percentile = if (root.isNull("percentile")) null else root.optDouble("percentile", -1.0).takeIf { it in 0.0..100.0 }
        val totalQuestions = if (root.isNull("totalQuestions")) null else root.optInt("totalQuestions", -1).takeIf { it > 0 }
        val rows = root.optJSONArray("subjects") ?: JSONArray()
        require(rows.length() <= 20) { "Too many subject breakdown rows." }
        val subjectResults = (0 until rows.length()).mapNotNull { index ->
            val item = rows.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("subject").trim()
            val marks = item.optDouble("score", Double.NaN)
            val max = item.optDouble("maximum", Double.NaN)
            // Partial subject rows stay in raw JSON; only complete marks rows feed weighted analytics.
            if (name.isBlank() || marks.isNaN() || max.isNaN() || max <= 0.0 || marks < 0.0 || marks > max) return@mapNotNull null
            SubjectTestResult(name.take(60), marks, max,
                if (item.isNull("correct")) null else item.optInt("correct").takeIf { it >= 0 },
                if (item.isNull("incorrect")) null else item.optInt("incorrect").takeIf { it >= 0 },
                if (item.isNull("skipped")) null else item.optInt("skipped").takeIf { it >= 0 },
                if (item.isNull("durationMinutes")) null else item.optInt("durationMinutes").takeIf { it in 1..1440 })
        }
        if (score.isNaN() && subjectResults.isNotEmpty()) score = subjectResults.sumOf { it.score }
        if (maximum.isNaN() && subjectResults.isNotEmpty()) maximum = subjectResults.sumOf { it.maximum }
        require(!score.isNaN() && !maximum.isNaN() && maximum > 0.0 && score >= 0.0 && score <= maximum) {
            "The PDF does not contain a valid total score or complete subject marks."
        }
        updateTask(task.copy(testScore = score, testMaximum = maximum,
            correctAnswers = correct, incorrectAnswers = incorrect, skippedQuestions = skipped,
            testDurationMinutes = duration, subjectResults = subjectResults,
            testNotes = root.optString("analysisNotes").take(500), testPlatform = "Quizrr",
            testRank = rank, testPercentile = percentile, testTotalQuestions = totalQuestions,
            testBreakdownJson = JSONObject()
                .put("subjects", rows)
                .put("chapters", root.optJSONArray("chapters") ?: JSONArray())
                .put("topics", root.optJSONArray("topics") ?: JSONArray()).toString().take(12000)))
        discardTestPdfAnalysis()
        showNotice("Reviewed Quizrr result saved to the test task.")
    }

    fun openExternal(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { showNotice("Could not open the link.") }
    }

    @Deprecated("Deprecated by Android; retained for minSdk 26 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode !in setOf(plannerImportRequest, settingsImportRequest, studyBackupImportRequest, testPdfImportRequest, exportCompleteRequest, exportReportPdfRequest, exportReportJsonRequest, exportTasksRequest, importCompleteRequest)) return
        if (resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        if (requestCode in setOf(exportCompleteRequest, exportReportPdfRequest, exportReportJsonRequest, exportTasksRequest)) {
            runCatching { writeExport(uri, requestCode) }.onFailure { showNotice(it.message ?: "Export failed.") }
            return
        }

        if (requestCode == importCompleteRequest) {
            runCatching {
                val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read the selected backup.")
                restoreCompleteProfile(raw)
            }.onFailure { showNotice(it.message ?: "Complete profile import failed.") }
            return
        }
        if (requestCode == testPdfImportRequest) {
            runCatching {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read the selected PDF.")
                require(bytes.isNotEmpty() && bytes.size <= 15 * 1024 * 1024) { "Choose a non-empty PDF smaller than 15 MB." }
                pendingTestPdfBytes = bytes
                pendingTestPdfName = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected PDF"
                pendingTestPdfAnalysis = null
                testPdfAnalysisStatus = "PDF selected. Confirm before sending it to Gemini."
            }.onFailure { error ->
                pendingTestPdfBytes = null
                testPdfAnalysisStatus = error.message ?: "Could not read the selected PDF."
            }
            refreshUi()
            return
        }
        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not read the selected file.")
        }.onSuccess { raw ->
            if (requestCode == plannerImportRequest) {
                val isTestResult = runCatching { JSONObject(raw).optString("schema") == PlannerStore.TEST_RESULT_SCHEMA }.getOrDefault(false)
                if (isTestResult) {
                    runCatching { PlannerStore.applyTestResultJson(this, raw) }
                        .onSuccess { count -> showNotice("Updated $count test result(s)."); refreshUi() }
                        .onFailure { error -> showNotice(error.message ?: "The test result JSON is invalid.") }
                } else {
                    runCatching { PlannerStore.importJson(this, raw) }
                        .onSuccess { count ->
                            StudyBacklogStore.reconcileWithCompletedTasks(this)
                            showNotice("Imported $count planner tasks.")
                            refreshUi()
                        }
                        .onFailure { error -> showNotice(error.message ?: "The JSON file is invalid.") }
                }
            } else if (requestCode == studyBackupImportRequest) {
                runCatching { StudyIntelligenceEngine.importBackup(this, raw) }
                    .onSuccess { count -> showNotice("Study backup restored. Imported " + count + " tasks."); refreshUi() }
                    .onFailure { error -> showNotice(error.message ?: "The study backup is invalid.") }
            } else {
                runCatching { VigilSettingsStore.importJson(this, raw) }
                    .onSuccess {
                        darkTheme = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
                        settingsRevision++
                        applySystemBars()
                        showNotice("Settings imported. API keys were not included in the file.")
                        refreshUi()
                    }
                    .onFailure { error -> showNotice(error.message ?: "The settings JSON is invalid.") }
            }
        }.onFailure {
            showNotice(it.message ?: "Could not read file.")
        }
    }

    fun copyText(title: String, value: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(title, value))
        showNotice("Copied. Nothing was uploaded.")
    }

    fun openBrowser() {
        startActivity(Intent(this, BrowserActivity::class.java))
    }

    fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openAssistiveBallOverlaySettings() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } else {
            refreshUi()
        }
    }

    fun showNotice(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    fun setLockDate(value: Long) {
        AppPolicy.setEnd(this, value)
        refreshUi()
    }

    fun installedApps() = AppPolicy.installed(this)
    fun visibleTierApps() = AppPolicy.all(this)

    fun setAppTier(entry: AppPolicy.Entry) {
        if (entry.pkg == "com.google.android.youtube" && entry.tier != 3) {
            showNotice("YouTube stays in Tier 3.")
            return
        }
        AppPolicy.put(this, entry)
        refreshUi()
    }

    fun addBlockedSite(domain: String, displayName: String) {
        SitePolicy.add(this, domain, displayName)
        refreshUi()
    }

    fun removeBlockedSite(domain: String) {
        SitePolicy.remove(this, domain)
        refreshUi()
    }

    fun resumeMonitoring() {
        getSharedPreferences("boot", 0).edit()
            .putBoolean("emergency_pause", false)
            .putInt("count", 0)
            .apply()
        showNotice("Monitoring recovery setting updated.")
        refreshUi()
    }
}
