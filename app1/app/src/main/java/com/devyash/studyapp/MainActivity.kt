package com.devyash.studyapp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import org.json.JSONObject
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

    private val plannerImportRequest = 41
    private val settingsImportRequest = 42
    private val studyBackupImportRequest = 43

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appearance = getSharedPreferences("vigil_appearance", MODE_PRIVATE)
        darkTheme = appearance.getBoolean("espresso", false)
        if (!appearance.contains("theme")) {
            appearance.edit().putString("theme", if (darkTheme) "obsidian" else "paper").apply()
        }
        applySystemBars()
        handleLaunchIntent(intent)
        Thread { AppIconCache.prewarm(applicationContext) }.start()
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
    }

    fun consumePendingMarksTaskId() {
        pendingMarksTaskId = null
    }

    fun openMarksForTask(taskId: String) {
        currentPage = "Planner"
        pendingMarksTaskId = taskId
        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        UsageTracker.closeSiteSession(this)
        StudyPlanningStore.rollover(this)
        StudyBacklogStore.reconcileWithCompletedTasks(this)
        SmartFocusNotifications.evaluate(this, force = true)
        StudyEventLedger.prune(this)
        refreshUi()
    }

    fun navigateTo(page: String) {
        currentPage = page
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

    fun openExternal(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { showNotice("Could not open the link.") }
    }

    @Deprecated("Deprecated by Android; retained for minSdk 26 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != plannerImportRequest && requestCode != settingsImportRequest && requestCode != studyBackupImportRequest) return
        if (resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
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
