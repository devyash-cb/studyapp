package com.devyash.studyapp

import android.app.Activity
import android.app.DatePickerDialog
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

class MainActivity : Activity() {
    private var currentPage = "Dashboard"
    private lateinit var pageHost: LinearLayout
    private lateinit var navHost: LinearLayout
    private var activePanel: LinearLayout? = null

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
            else -> settings()
        }
        buildNavigation()
    }

    override fun onResume() {\n        super.onResume()\n        UsageTracker.closeSiteSession(this)\n    }\n\n    private fun trackingEnabled(): Boolean {\n        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()\n        return enabled.contains(SiteGuardService::class.java.name, ignoreCase = true)\n    }\n\n    private fun pageSubtitle(): String = when (currentPage) {
        "Dashboard" -> "Your study command centre"
        "Planner" -> "Turn intentions into a realistic schedule"
        "Focus" -> "Start a focused session and protect your attention"
        "Reports" -> "Understand consistency, not just screen time"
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
            addView(metric("App usage", formatDuration(UsageTracker.todayAppDuration(this)), "Tracked time", accent),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("App launches", UsageTracker.todayLaunches(this).toString(), "Opened today", purple),
                LinearLayout.LayoutParams(0, -2, 1f))
        }
        row {
            addView(metric("Website sessions", UsageTracker.todaySiteVisits(this).toString(), "Visited today", purple),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("Apps tracked", UsageTracker.topAppsToday(this, 50).size.toString(), "Used today", accent),
                LinearLayout.LayoutParams(0, -2, 1f))
        }

        sectionTitle("TOP APPS TODAY")
        val topApps = UsageTracker.topAppsToday(this)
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
        val recent = UsageTracker.recentToday(this, 6)
        if (recent.isEmpty()) {
            panel { addView(label("Your app and website sessions will appear here.", 12, muted)) }
        } else {
            recent.forEach { item ->
                panel {
                    row {
                        addView(label(item.title, 12, text, true), LinearLayout.LayoutParams(0, -2, 1f))
                        addView(label(formatDuration(item.durationMs), 11, accent, true))
                    }
                }
            }
        }
    }

    private fun planner() {
        panel {
            addView(label("DAILY PLANNER", 10, accent, true))
            addView(label("Build a day you can actually complete.", 21, text, true))
            addView(label("Timetable • subject targets • chapter backlog • revision • deadlines", 12, muted))
            action("＋ Add a task", true) { showNotice("Task entry is not available yet.") }
        }
        sectionTitle("SCHEDULE")
        panel {
            addView(label("Your timetable", 16, text, true))
            addView(label("Add study blocks and revision sessions here when planner editing is available.", 12, muted))
            val slots = listOf("Morning study block", "Afternoon study block", "Evening revision", "Break / personal time")
            slots.forEachIndexed { index, name ->
                row {
                    addView(label(listOf("07:00", "12:00", "16:00", "20:00")[index], 11, accent, true),
                        LinearLayout.LayoutParams(dp(58), -2))
                    addView(label(name, 13, muted))
                    addView(label("—", 13, muted, true),
                        LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END })
                }
                divider()
            }
        }
        sectionTitle("BACKLOG & TARGETS")
        row {
            metric("Pending tasks", "—", "No tasks entered", purple)
            metric("Due soon", "—", "No deadlines entered", accent)
        }
        panel {
            addView(label("SMART RESCHEDULING", 10, purple, true))
            addView(label("Unfinished tasks will remain incomplete when a schedule changes.", 12, muted))
        }
        panel {
            addView(label("PROGRESS RECORDS", 10, accent, true))
            addView(label("Planned, timer-recorded and user-confirmed completion are separate records.", 13, text))
        }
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
            addView(metric("App usage", formatDuration(UsageTracker.todayAppDuration(this)), "Total tracked time", accent),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("App launches", UsageTracker.todayLaunches(this).toString(), "Recorded sessions", purple),
                LinearLayout.LayoutParams(0, -2, 1f))
        }
        row {
            addView(metric("Website sessions", UsageTracker.todaySiteVisits(this).toString(), "Recorded visits", purple),
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
            addView(metric("Apps used", UsageTracker.topAppsToday(this, 50).size.toString(), "Unique apps", accent),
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
        val recent = UsageTracker.recentToday(this, 20)
        if (recent.isEmpty()) {
            panel { addView(label("No sessions recorded yet.", 12, muted)) }
        } else {
            recent.forEach { item ->
                panel {
                    row {
                        addView(label(item.title, 12, text, true), LinearLayout.LayoutParams(0, -2, 1f))
                        addView(label(formatDuration(item.durationMs), 11, accent, true))
                    }
                    addView(label(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(item.startedAt)), 10, muted))
                }
            }
        }

        sectionTitle("AI SUMMARY PREVIEW", "Only sessions lasting 3 minutes or longer are included")
        panel {
            val summary = UsageTracker.aiReadySummaryToday(this)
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
        SitePolicy.custom(this).sorted().forEach { domain ->
            action("Remove custom block: $domain", false) {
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
        panel {
            addView(label("COMING IN LATER BATCHES", 11, accent, true))
            addView(label("Local tracking database • profile selection • academic profile import • AI provider keys and privacy controls • backup/export", 12, muted))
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
        val items = listOf("Dashboard" to "⌂", "Planner" to "▦", "Focus" to "◎", "Reports" to "▥", "Settings" to "⚙")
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
            item.addView(label(name, 9, if (selected) text else muted, selected).apply { gravity = Gravity.CENTER })
            navHost.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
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
            background = rounded(surface, 18)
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
        val input = EditText(this).apply { hint = "example.com" }
        AlertDialog.Builder(this)
            .setTitle("Add distracting website")
            .setMessage("Built-in blocked sites and approved study sites cannot be changed here.")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                SitePolicy.add(this, input.text.toString())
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
