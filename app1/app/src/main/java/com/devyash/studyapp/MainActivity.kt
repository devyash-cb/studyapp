package com.devyash.studyapp

import android.app.Activity
import android.app.DatePickerDialog
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.content.ClipboardManager
import android.content.ClipData
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.PopupWindow
import android.widget.*
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : Activity() {
    private var currentPage = "Dashboard"
    private lateinit var pageHost: LinearLayout
    private lateinit var navHost: LinearLayout
    private var activePanel: LinearLayout? = null
    private var drawerAnchor: View? = null
    private var drawer: PopupWindow? = null
    private val plannerImportRequest = 41

    private val bg = Color.rgb(8, 12, 20)
    private val surface = Color.rgb(16, 23, 38)
    private val surface2 = Color.rgb(21, 30, 49)
    private val text = Color.rgb(248, 250, 252)
    private val muted = Color.rgb(148, 163, 184)
    private val accent = Color.rgb(94, 234, 212)
    private val purple = Color.rgb(167, 139, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        render()
        if (AppPolicy.end(this) == 0L) pickDate()
    }

    private fun render() {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = rounded(surface2, 22).apply {
                setStroke(dp(1), Color.rgb(43, 54, 77))
            }
        }
        val headerParams = LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(14), dp(12), dp(14), dp(8))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val menuButton = label("☰", 23, text, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(7), dp(5), dp(12), dp(5))
            contentDescription = "Open navigation menu"
            setOnClickListener { showDrawer(this) }
        }
        drawerAnchor = menuButton
        top.addView(menuButton, LinearLayout.LayoutParams(dp(42), dp(42)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        brand.addView(ImageView(this).apply {
            setImageResource(R.drawable.vigil_launcher_foreground)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Vigil"
        }, LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(10) })
        brand.addView(label("VIGIL", 15, text, true))
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(label("LOCAL TRACKING", 9, accent, true))
        header.addView(top)
        header.addView(label(currentPage, 26, text, true).apply { setPadding(0, dp(10), 0, dp(1)) })
        header.addView(label(pageSubtitle(), 12, muted))
        shell.addView(header, headerParams)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        pageHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(18))
        }
        scroll.addView(pageHost)
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        navHost = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(8), dp(6), dp(8))
            background = rounded(surface, 18)
        }
        val navWrap = LinearLayout(this).apply {
            setPadding(dp(12), dp(4), dp(12), dp(10))
            setBackgroundColor(bg)
        }
        navWrap.addView(navHost, LinearLayout.LayoutParams(-1, dp(58)))
        shell.addView(navWrap)
        setContentView(shell)

        when (currentPage) {
            "Dashboard" -> dashboard()
            "Planner" -> planner()
            "Focus" -> focus()
            "Reports" -> reports()
            "AI Studio" -> aiStudio()
            else -> settings()
        }
        buildNavigation()
    }

    override fun onResume() {
        super.onResume()
        UsageTracker.closeSiteSession(this)
    }

    private fun trackingEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabled.contains(SiteGuardService::class.java.name, ignoreCase = true)
    }

    private fun pageSubtitle(): String = when (currentPage) {
        "Dashboard" -> "Your study command centre"
        "Planner" -> "Plan lectures, practice, revision and tests"
        "Focus" -> "Protect your attention one session at a time"
        "Reports" -> "Understand consistency, not just screen time"
        "AI Studio" -> "A private workspace for future AI assistance"
        else -> "Control your study environment"
    }

    private fun dashboard() {
        val date = AppPolicy.end(this)
        val tracking = trackingEnabled()
        panel {
            addView(label("YOUR NEXT MILESTONE", 10, accent, true))
            addView(label(if (date == 0L) "Lock date not configured" else DateFormat.getDateInstance(DateFormat.LONG).format(Date(date)), 23, text, true))
            addView(label("JEE preparation lock date", 12, muted))
            row {
                addView(pill("FOCUS SYSTEM", "ACTIVE", accent), LinearLayout.LayoutParams(0, -2, 1f))
                addView(pill("TRACKING", if (tracking) "ACTIVE" else "ENABLE", if (tracking) accent else purple), LinearLayout.LayoutParams(0, -2, 1f))
            }
            action("Review lock date", false) { pickDate() }
        }

        sectionTitle("TODAY AT A GLANCE")
        row {
            addView(metric("App usage", formatDuration(UsageTracker.todayAppDuration(this@MainActivity)), "Tracked time", accent),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("App launches", UsageTracker.todayLaunches(this@MainActivity).toString(), "Opened today", purple),
                LinearLayout.LayoutParams(0, -2, 1f))
        }
        row {
            addView(metric("Website sessions", UsageTracker.todaySiteVisits(this@MainActivity).toString(), "Visited today", purple),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("Apps tracked", UsageTracker.topAppsToday(this@MainActivity, 50).size.toString(), "Used today", accent),
                LinearLayout.LayoutParams(0, -2, 1f))
        }

        sectionTitle("TOP APPS TODAY")
        val topApps = UsageTracker.topAppsToday(this@MainActivity)
        if (topApps.isEmpty()) {
            panel {
                addView(label("No app sessions recorded yet", 15, text, true))
                addView(label("Enable Vigil's accessibility service to start recording app activity.", 12, muted))
                action("Open accessibility settings", true) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            }
        } else {
            topApps.forEach { item ->
                panel {
                    row {
                        addView(label(item.label, 13, text, true), LinearLayout.LayoutParams(0, -2, 1f))
                        addView(label(formatDuration(item.durationMs), 12, accent, true))
                    }
                    addView(label("${item.launches} recorded sessions", 10, muted))
                }
            }
        }

        sectionTitle("QUICK ACCESS")
        row {
            addView(shortcut("Open study browser", "Approved study websites") {
                startActivity(Intent(this@MainActivity, BrowserActivity::class.java))
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(shortcut("Manage app tiers", "Free · Tier 1 · Tier 2 · Tier 3") { picker() },
                LinearLayout.LayoutParams(0, -2, 1f))
        }

        sectionTitle("RECENT ACTIVITY")
        val recent = UsageTracker.recentToday(this@MainActivity, 6)
        if (recent.isEmpty()) {
            panel { addView(label("Your app and website sessions will appear here.", 12, muted)) }
        } else {
            recent.forEach { item ->
                panel {
                    row {
                        addView(label(item.title, 12, text, true), LinearLayout.LayoutParams(0, -2, 1f))
                        addView(label(formatDuration(item.durationMs), 11, accent, true))
                    }
                    addView(label("Duration used · Started ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(item.startedAt))}", 10, muted))
                }
            }
        }
    }

    private fun planner() {
        val tasks = PlannerStore.all(this)
        val pending = tasks.count { it.status != "completed" }
        val completed = tasks.count { it.status == "completed" }
        val minutes = tasks.filter { it.status != "completed" }.sumOf { it.plannedMinutes }

        panel {
            addView(label("YOUR STUDY PLAN", 10, accent, true))
            addView(label("Make progress visible.", 24, text, true).apply {
                setPadding(0, dp(5), 0, dp(4))
            })
            addView(label("A practical backlog for lectures, notes, practice, revision and tests.", 12, muted))
            row {
                addView(metric("Pending", pending.toString(), "Tasks to work on", purple),
                    LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(7) })
                addView(metric("Completed", completed.toString(), "Marked by you", accent),
                    LinearLayout.LayoutParams(0, -2, 1f))
            }
            addView(label("$minutes planned minutes remaining", 11, muted))
            action("＋ Create a task", true) { showTaskEditor() }
            action("Import planner JSON", false) { importPlannerJson() }
        }

        sectionTitle("BACKLOG", "Tasks stay on this device until you choose to export them")
        if (tasks.isEmpty()) {
            panel {
                addView(label("Your planner is ready.", 17, text, true))
                addView(label("Start with one concrete task. You can organise it by subject, chapter and study activity.", 12, muted))
                action("Add your first task", true) { showTaskEditor() }
            }
        } else {
            val categoryLabels = mapOf(
                "lecture" to "Lectures", "notes" to "Notes",
                "question_practice" to "Question practice", "short_notes" to "Short notes",
                "revision" to "Revision", "test" to "Tests", "analysis" to "Test analysis",
                "assignment" to "Assignments", "other" to "Other"
            )
            tasks.groupBy { it.category }.forEach { (category, grouped) ->
                sectionTitle(categoryLabels[category] ?: category.replace('_', ' ').uppercase(),
                    "${grouped.size} task${if (grouped.size == 1) "" else "s"}")
                grouped.forEach { task ->
                    panel {
                        row {
                            addView(label(task.title, 15, text, true),
                                LinearLayout.LayoutParams(0, -2, 1f))
                            addView(label(
                                when (task.status) {
                                    "completed" -> "DONE"
                                    "in_progress" -> "IN PROGRESS"
                                    else -> "PENDING"
                                }, 9, if (task.status == "completed") accent else purple, true
                            ))
                        }
                        val contextLine = listOf(task.subject, task.chapter).filter { it.isNotBlank() }.joinToString(" · ")
                        if (contextLine.isNotBlank()) addView(label(contextLine, 11, muted))
                        addView(label(
                            listOf(task.plannedDate.ifBlank { "No date" }, "${task.plannedMinutes} min",
                                "Priority ${task.priority}").joinToString("  •  "),
                            10, muted
                        ))
                        if (task.category == "test" && task.testScore != null && task.testMaximum != null) {
                            val percent = if (task.testMaximum > 0) task.testScore / task.testMaximum * 100.0 else 0.0
                            addView(label("Score: ${task.testScore}/${task.testMaximum}  ·  ${"%.1f".format(Locale.getDefault(), percent)}%",
                                12, accent, true))
                        }
                        if (task.notes.isNotBlank()) addView(label(task.notes, 11, muted))
                        row {
                            val nextStatus = when (task.status) {
                                "pending" -> "in_progress"
                                "in_progress" -> "completed"
                                else -> "pending"
                            }
                            val statusAction = when (task.status) {
                                "pending" -> "Start"
                                "in_progress" -> "Mark done"
                                else -> "Reopen"
                            }
                            addView(label(statusAction, 11, accent, true).apply {
                                setPadding(dp(8), dp(8), dp(12), dp(8))
                                setOnClickListener {
                                    PlannerStore.update(this@MainActivity, task.copy(status = nextStatus))
                                    render()
                                }
                            })
                            if (task.category == "test") {
                                addView(label("Record marks", 11, purple, true).apply {
                                    setPadding(dp(8), dp(8), dp(12), dp(8))
                                    setOnClickListener { recordTestMarks(task) }
                                })
                            }
                            addView(label("Delete", 11, muted, true).apply {
                                setPadding(dp(8), dp(8), dp(8), dp(8))
                                setOnClickListener {
                                    AlertDialog.Builder(this@MainActivity)
                                        .setMessage("Delete this planner task?")
                                        .setNegativeButton("Cancel", null)
                                        .setPositiveButton("Delete") { _, _ ->
                                            PlannerStore.remove(this@MainActivity, task.id)
                                            render()
                                        }.show()
                                }
                            })
                        }
                    }
                }
            }
        }
        panel {
            addView(label("PLANNER DATA", 10, accent, true))
            addView(label("Import a JSON plan generated by an AI assistant or prepared manually. Review it before importing. Test marks and completion are always recorded by you.", 12, muted))
            action("View AI JSON schema", false) {
                copyText("Vigil planner schema", "See app/src/main/assets/AI_BACKLOG_SCHEMA.md for the version 1 JSON contract.")
            }
        }
    }

    private fun showTaskEditor() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(4))
        }
        fun field(hintText: String, inputType: Int = android.text.InputType.TYPE_CLASS_TEXT): EditText {
            return EditText(this).apply {
                hint = hintText
                setSingleLine(hintText != "Notes")
                this.inputType = inputType
                setTextColor(this@MainActivity.text)
                setHintTextColor(this@MainActivity.muted)
            }.also { form.addView(it) }
        }
        val titleInput = field("Task title")
        val subjectInput = field("Subject (optional)")
        val chapterInput = field("Chapter / topic (optional)")
        val category = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                PlannerStore.categories.map { it.replace('_', ' ').replaceFirstChar { ch -> ch.uppercase() } })
        }
        form.addView(category)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        val dateInput = field("Planned date (YYYY-MM-DD)").apply { setText(today) }
        val minutesInput = field("Planned minutes", android.text.InputType.TYPE_CLASS_NUMBER).apply { setText("45") }
        val priorityInput = field("Priority (1–3)", android.text.InputType.TYPE_CLASS_NUMBER).apply { setText("2") }
        val notesInput = field("Notes")
        AlertDialog.Builder(this)
            .setTitle("New study task")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val titleValue = titleInput.text.toString().trim()
                        val minutes = minutesInput.text.toString().toIntOrNull() ?: 45
                        val priority = priorityInput.text.toString().toIntOrNull() ?: 2
                        if (titleValue.isBlank()) {
                            titleInput.error = "Enter a task title"
                            return@setOnClickListener
                        }
                        if (minutes !in 1..1440 || priority !in 1..3) {
                            Toast.makeText(this, "Minutes must be 1–1440 and priority 1–3.", Toast.LENGTH_LONG).show()
                            return@setOnClickListener
                        }
                        val dateValue = dateInput.text.toString().trim()
                        if (dateValue.isNotBlank() && runCatching {
                                SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(dateValue)
                            }.getOrNull() == null) {
                            dateInput.error = "Use YYYY-MM-DD"
                            return@setOnClickListener
                        }
                        val categoryId = PlannerStore.categories[category.selectedItemPosition]
                        PlannerStore.add(this, PlannerStore.newTask(
                            titleValue, subjectInput.text.toString(), chapterInput.text.toString(),
                            categoryId, dateInput.text.toString(), minutes, priority, notesInput.text.toString()
                        ))
                        dialog.dismiss()
                        render()
                    }
                }
                dialog.show()
            }
    }

    private fun recordTestMarks(task: StudyTask) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val score = EditText(this).apply {
            hint = "Marks obtained"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val maximum = EditText(this).apply {
            hint = "Maximum marks"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        form.addView(score); form.addView(maximum)
        AlertDialog.Builder(this).setTitle("Record test result").setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val got = score.text.toString().toDoubleOrNull()
                val total = maximum.text.toString().toDoubleOrNull()
                if (got == null || total == null || total <= 0 || got < 0 || got > total) {
                    Toast.makeText(this, "Enter valid marks (obtained cannot exceed maximum).", Toast.LENGTH_LONG).show()
                } else {
                    PlannerStore.update(this, task.copy(testScore = got, testMaximum = total))
                    render()
                }
            }.show()
    }

    private fun importPlannerJson() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, plannerImportRequest)
    }

    @Deprecated("Deprecated in Android API; retained for minSdk 26 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != plannerImportRequest || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not read the selected file.")
        }.onSuccess { raw ->
            runCatching { PlannerStore.importJson(this, raw) }
                .onSuccess { count ->
                    Toast.makeText(this, "Imported $count planner tasks.", Toast.LENGTH_LONG).show()
                    render()
                }
                .onFailure { error ->
                    AlertDialog.Builder(this).setTitle("Import not completed")
                        .setMessage(error.message ?: "The JSON file is invalid.")
                        .setPositiveButton("OK", null).show()
                }
        }.onFailure {
            Toast.makeText(this, it.message ?: "Could not read file.", Toast.LENGTH_LONG).show()
        }
    }

    private fun aiStudio() {
        panel {
            addView(label("VIGIL AI WORKSPACE", 10, accent, true))
            addView(label("An integration-ready workspace.", 23, text, true))
            addView(label("The provider boundary and prompt builders are in place. No AI provider is connected in this build, and nothing is uploaded automatically.", 12, muted))
            addView(pill("CONNECTION", "NOT CONNECTED", purple))
        }
        sectionTitle("PREPARE STUDY CONTEXT", "Review what is copied before sharing it with any AI service")
        panel {
            addView(label("Planner context", 16, text, true))
            addView(label("Create a structured prompt from your current backlog. It does not include app-usage history.", 12, muted))
            action("Copy planner prompt", true) {
                copyText("Vigil planner prompt", AiIntegrationShell.plannerPrompt(PlannerStore.all(this@MainActivity)))
            }
        }
        panel {
            addView(label("Usage summary", 16, text, true))
            addView(label("A local preview can be copied manually. Only sessions of 3 minutes or longer are included in the existing summary.", 12, muted))
            action("Copy today's usage summary", false) {
                copyText("Vigil usage summary", AiIntegrationShell.localUsagePrompt(
                    UsageTracker.aiReadySummaryToday(this@MainActivity)
                ))
            }
        }
        panel {
            addView(label("INTEGRATION CONTRACT", 10, accent, true))
            addView(label("Future providers implement VigilAiProvider. AI-generated planner JSON must follow the version 1 schema and be reviewed before import.", 12, muted))
            action("Copy JSON schema reference", false) {
                copyText("Vigil planner schema", "app/src/main/assets/AI_BACKLOG_SCHEMA.md · version 1 · tasks[]")
            }
        }
    }

    private fun copyText(title: String, value: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(title, value))
        Toast.makeText(this, "Copied. Nothing was uploaded.", Toast.LENGTH_SHORT).show()
    }

    private fun focus() {
        panel {
            addView(label("FOCUS SESSION", 10, accent, true))
            addView(label("Make the next block count.", 22, text, true))
            addView(label("Use the existing app and website restrictions while studying.", 12, muted))
            val timer = label("00:00:00", 38, text, true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(18), 0, dp(18))
            }
            addView(timer)
            action("Start focus timer", true) { showNotice("Focus timer setup is not available yet.") }
        }
        sectionTitle("FOCUS TOOLS")
        panel {
            addView(label("Pomodoro", 16, text, true))
            addView(label("Study, short break and long break cycles.", 12, muted))
            action("Configure cycles", false) { showNotice("Pomodoro settings are not available yet.") }
        }
        panel {
            addView(label("APP & WEBSITE RESTRICTIONS", 16, text, true))
            addView(label("Tier gates and the restricted study browser are enabled through Accessibility.", 12, muted))
            action("Open study browser", true) { startActivity(Intent(this@MainActivity, BrowserActivity::class.java)) }
            action("Manage installed app tiers", false) { picker() }
            action("Accessibility settings", false) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
    }

    private fun reports() {
        panel {
            addView(label("USAGE OVERVIEW", 10, accent, true))
            addView(label("App and website activity recorded on this device.", 20, text, true))
            addView(label("Sessions are stored locally. No activity is sent to an AI service in this version.", 12, muted))
        }
        sectionTitle("TODAY")
        row {
            addView(metric("App usage", formatDuration(UsageTracker.todayAppDuration(this@MainActivity)), "Total tracked time", accent),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("App launches", UsageTracker.todayLaunches(this@MainActivity).toString(), "Recorded sessions", purple),
                LinearLayout.LayoutParams(0, -2, 1f))
        }
        row {
            addView(metric("Website sessions", UsageTracker.todaySiteVisits(this@MainActivity).toString(), "Recorded visits", purple),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("Apps used", UsageTracker.topAppsToday(this@MainActivity, 50).size.toString(), "Unique apps", accent),
                LinearLayout.LayoutParams(0, -2, 1f))
        }

        sectionTitle("APP USAGE")
        val totals = UsageTracker.topAppsToday(this, 20)
        if (totals.isEmpty()) {
            panel { addView(label("No completed app sessions have been recorded today.", 12, muted)) }
        } else {
            totals.forEach { item ->
                panel {
                    row {
                        addView(label(item.label, 13, text, true), LinearLayout.LayoutParams(0, -2, 1f))
                        addView(label(formatDuration(item.durationMs), 12, accent, true))
                    }
                    addView(label("${item.launches} sessions", 10, muted))
                }
            }
        }

        sectionTitle("RECENT APP & WEBSITE SESSIONS")
        val recent = UsageTracker.recentToday(this@MainActivity, 20)
        if (recent.isEmpty()) {
            panel { addView(label("No sessions recorded yet.", 12, muted)) }
        } else {
            recent.forEach { item ->
                panel {
                    row {
                        addView(label(item.title, 12, text, true), LinearLayout.LayoutParams(0, -2, 1f))
                        addView(label(formatDuration(item.durationMs), 11, accent, true))
                    }
                    addView(label("Started at " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(item.startedAt)), 10, muted))
                }
            }
        }

        sectionTitle("AI SUMMARY PREVIEW", "Only sessions lasting 3 minutes or longer are included")
        panel {
            val summary = UsageTracker.aiReadySummaryToday(this@MainActivity)
            addView(label(summary, 11, text).apply { setTextIsSelectable(true) })
        }
    }

    private fun settings() {
        panel {
            addView(label("FOCUS CONFIGURATION", 10, accent, true))
            addView(label("Your restrictions stay in place.", 20, text, true))
            val date = AppPolicy.end(this@MainActivity)
            addView(label("JEE lock date: " + if (date == 0L) "Not set" else DateFormat.getDateInstance().format(Date(date)), 12, muted))
            action("Set / extend lock date", false) { pickDate() }
            action("Enable app + website blocking", true) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        sectionTitle("APP TIERS", "Existing gate configuration")
        val names = listOf("FREE TIER", "TIER 1 · 10-MINUTE SESSION", "TIER 2 · 30-LAYER GATE", "TIER 3 · LOCKED")
        val descriptions = listOf(
            "Essential apps remain available.",
            "Quick accountability gate; each app has its own session.",
            "Thirty editable layers with read-aloud verification.",
            "Blocked until the configured lock date."
        )
        for (tier in 0..3) {
            panel {
                addView(label(names[tier], 11, accent, true))
                addView(label(descriptions[tier], 12, muted))
                AppPolicy.all(this@MainActivity).filter { it.tier == tier }.forEach {
                    addView(appChip(it), LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(7) })
                }
            }
        }
        action("＋ Add / move installed apps", true) { picker() }
        action("＋ Add a distracting website", false) { addDomain() }
        SitePolicy.customEntries(this).forEach { (domain, displayName) ->
            val display = if (displayName.isBlank()) domain else "$domain ($displayName)"
            action("Remove custom block: $display", false) {
                SitePolicy.remove(this, domain)
                render()
            }
        }
        panel {
            addView(label("EMERGENCY RECOVERY", 11, purple, true))
            addView(label("Resume monitoring after the emergency pause condition has been cleared.", 12, muted))
            action("Resume monitoring", false) {
                getSharedPreferences("boot", 0).edit().putBoolean("emergency_pause", false).putInt("count", 0).apply()
                Toast.makeText(this@MainActivity, "Monitoring recovery setting updated.", Toast.LENGTH_SHORT).show()
            }
        }
    }


    private fun appChip(entry: AppPolicy.Entry): View {
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(7), dp(12), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.rgb(11, 16, 27))
                cornerRadius = dp(9).toFloat()
                setStroke(dp(1), Color.argb(28, 255, 255, 255))
            }
        }
        val icon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(21), dp(21)).apply { marginEnd = dp(8) }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageDrawable(runCatching {
                packageManager.getApplicationIcon(entry.pkg)
            }.getOrElse { packageManager.getDefaultActivityIcon() })
            contentDescription = entry.label
        }
        chip.addView(icon)
        chip.addView(label(entry.label, 12, text))
        return chip
    }

    private fun buildNavigation() {
        val items = listOf("Dashboard" to "⌂", "Planner" to "▦", "Focus" to "◎", "Reports" to "▤")
        items.forEach { (name, icon) ->
            val selected = currentPage == name
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(3), dp(2), dp(2))
                background = if (selected) rounded(surface2, 13) else null
                setOnClickListener { navigate(name) }
            }
            item.addView(label(icon, 19, if (selected) accent else muted, true).apply { gravity = Gravity.CENTER })
            item.addView(label(if (name == "Dashboard") "Home" else name, 9,
                if (selected) text else muted, selected).apply { gravity = Gravity.CENTER })
            navHost.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private fun showDrawer(anchor: View) {
        drawer?.dismiss()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = rounded(surface2, 18).apply {
                setStroke(dp(1), Color.rgb(43, 54, 77))
            }
        }
        content.addView(label("VIGIL MENU", 10, accent, true).apply {
            setPadding(dp(10), dp(8), dp(10), dp(10))
        })
        val entries = listOf(
            "Dashboard" to "Home",
            "Planner" to "Study planner",
            "Focus" to "Focus sessions",
            "Reports" to "Usage reports",
            "AI Studio" to "AI workspace",
            "Settings" to "App tiers & controls",
            "Study browser" to "Approved study sites"
        )
        entries.forEach { (page, title) ->
            val item = label(title, 14, if (currentPage == page) accent else text, page == currentPage).apply {
                setPadding(dp(12), dp(13), dp(12), dp(13))
                background = if (currentPage == page) rounded(surface, 12) else null
                setOnClickListener {
                    drawer?.dismiss()
                    if (page == "Study browser") {
                        startActivity(Intent(this@MainActivity, BrowserActivity::class.java))
                    } else navigate(page)
                }
            }
            content.addView(item, LinearLayout.LayoutParams(-1, -2))
        }
        drawer = PopupWindow(content, dp(238), -2, true).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(rounded(surface2, 18))
            elevation = dp(16).toFloat()
            showAsDropDown(anchor, 0, dp(8), Gravity.START)
        }
    }

    private fun navigate(page: String) {
        currentPage = page
        render()
    }

    private fun sectionTitle(title: String, subtitle: String = "") {
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(18), dp(2), dp(8))
        }
        block.addView(label(title, 12, text, true))
        if (subtitle.isNotBlank()) block.addView(label(subtitle, 10, muted))
        pageHost.addView(block)
    }

    private fun panel(build: LinearLayout.() -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(surface, 18).apply {
                setStroke(dp(1), Color.rgb(31, 43, 63))
            }
            elevation = dp(1).toFloat()
        }
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(10)
        activePanel = box
        box.build()
        activePanel = null
        pageHost.addView(box, params)
    }

    private fun row(build: LinearLayout.() -> Unit) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            build()
        }
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(9)
        (activePanel ?: pageHost).addView(line, params)
    }

    private fun metric(title: String, value: String, note: String, color: Int): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(13), dp(10), dp(13))
            background = rounded(surface, 16)
            addView(label(title, 11, muted))
            addView(label(value, 25, color, true).apply { setPadding(0, dp(5), 0, dp(2)) })
            addView(label(note, 9, muted))
        }
        return box
    }

    private fun pill(title: String, value: String, color: Int): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = rounded(surface2, 12)
            addView(label(title, 9, muted, true))
            addView(label(value, 11, color, true))
        }
    }

    private fun shortcut(title: String, subtitle: String, click: () -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(13), dp(12), dp(13))
            background = rounded(surface, 15)
            addView(label(title, 12, text, true))
            addView(label(subtitle, 10, muted))
            setOnClickListener { click() }
        }
    }

    private fun action(title: String, primary: Boolean, click: () -> Unit) {
        val view = label(title, 12, if (primary) bg else accent, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(13), dp(11), dp(13), dp(11))
            background = rounded(if (primary) accent else surface2, 12)
            setOnClickListener { click() }
        }
        val params = LinearLayout.LayoutParams(-1, -2)
        params.topMargin = dp(9)
        (activePanel ?: pageHost).addView(view, params)
    }

    private fun divider() {
        val line = View(this).apply { setBackgroundColor(Color.rgb(43, 54, 77)) }
        (activePanel ?: pageHost).addView(line, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(6)
            bottomMargin = dp(6)
        })
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = true
        }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showNotice(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun addDomain() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(4))
        }
        val domainInput = EditText(this).apply { hint = "example.com" }
        val nameInput = EditText(this).apply { hint = "Display name (optional)" }
        form.addView(domainInput)
        form.addView(nameInput)
        AlertDialog.Builder(this)
            .setTitle("Add distracting website")
            .setMessage("Built-in blocked sites and approved study sites cannot be changed here.")
            .setView(form)
            .setPositiveButton("Add") { _, _ ->
                SitePolicy.add(this, domainInput.text.toString(), nameInput.text.toString())
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun pickDate() {
        val now = Calendar.getInstance()
        val min = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 22)
            if (now.get(Calendar.MONTH) > Calendar.JANUARY ||
                (now.get(Calendar.MONTH) == Calendar.JANUARY && now.get(Calendar.DAY_OF_MONTH) > 22)
            ) add(Calendar.YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val lower = maxOf(min.timeInMillis, AppPolicy.end(this))
        val cal = Calendar.getInstance().apply { timeInMillis = lower }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val chosen = Calendar.getInstance().apply {
                    set(year, month, day, 23, 59, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis
                if (chosen >= lower) {
                    AppPolicy.setEnd(this, chosen)
                    render()
                } else {
                    Toast.makeText(this, "The date can only be extended.", Toast.LENGTH_LONG).show()
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.minDate = lower }.show()
    }

    private fun picker() {
        val apps = AppPolicy.installed(this)
        AlertDialog.Builder(this)
            .setTitle("Choose installed app")
            .setItems(apps.map { it.label + " · Tier " + it.tier }.toTypedArray()) { _, index ->
                val entry = apps[index]
                val options = arrayOf("Free", "Tier 1", "Tier 2", "Tier 3")
                AlertDialog.Builder(this)
                    .setTitle(entry.label)
                    .setItems(options) { _, tier ->
                        if (entry.pkg == "com.google.android.youtube" && tier != 3) {
                            Toast.makeText(this, "YouTube stays in Tier 3", Toast.LENGTH_SHORT).show()
                        } else {
                            AppPolicy.put(this, AppPolicy.Entry(entry.pkg, entry.label, tier))
                            render()
                        }
                    }
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
