package com.devyash.studyapp

import android.content.ContentValues
import android.content.Context
import android.os.SystemClock
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class UsageTotal(val label: String, val durationMs: Long, val launches: Int)
data class UsageActivity(val title: String, val durationMs: Long, val startedAt: Long, val kind: String)
data class BrowserSiteTotal(val browserPackage: String, val domain: String, val durationMs: Long, val visits: Int)

private class UsageDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "vigil_usage.db", null, 1) {

    private val appContext = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE app_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                package_name TEXT NOT NULL,
                app_label TEXT NOT NULL,
                started_ms INTEGER NOT NULL,
                ended_ms INTEGER NOT NULL,
                duration_ms INTEGER NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE site_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                domain TEXT NOT NULL,
                browser_package TEXT NOT NULL,
                started_ms INTEGER NOT NULL,
                ended_ms INTEGER NOT NULL,
                duration_ms INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX app_sessions_started ON app_sessions(started_ms)")
        db.execSQL("CREATE INDEX site_sessions_started ON site_sessions(started_ms)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun addApp(pkg: String, label: String, start: Long, end: Long, measuredDuration: Long) {
        val duration = measuredDuration.coerceIn(0L, 86_400_000L)
        if (duration < 1_000L) return
        val values = ContentValues().apply {
            put("package_name", pkg)
            put("app_label", label)
            put("started_ms", start)
            put("ended_ms", end)
            put("duration_ms", duration)
        }
        writableDatabase.insert("app_sessions", null, values)
        StudyEventLedger.record(appContext, "app_session_closed", JSONObject()
            .put("appLabel", label.take(100)).put("package", pkg.take(160))
            .put("durationMs", duration).put("startedAt", start))
    }

    fun addSite(domain: String, browser: String, start: Long, end: Long, measuredDuration: Long) {
        val duration = measuredDuration.coerceAtLeast(0L)
        if (duration < 1_000L) return
        val values = ContentValues().apply {
            put("domain", domain)
            put("browser_package", browser)
            put("started_ms", start)
            put("ended_ms", end)
            put("duration_ms", duration)
        }
        writableDatabase.insert("site_sessions", null, values)
        StudyEventLedger.record(appContext, "website_session_closed", JSONObject()
            .put("domain", domain.take(253)).put("browser", browser.take(160))
            .put("durationMs", duration).put("startedAt", start))
    }

    fun appDuration(since: Long): Long =
        readableDatabase.rawQuery(
            "SELECT MIN(86400000, COALESCE(SUM(CASE WHEN started_ms >= ? THEN duration_ms ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END),0)) FROM app_sessions WHERE ended_ms > ?",
            arrayOf(since.toString(), since.toString(), since.toString())
        ).use { if (it.moveToFirst()) it.getLong(0) else 0L }

    fun appLaunches(since: Long): Int =
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM app_sessions WHERE started_ms >= ?",
            arrayOf(since.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun siteVisits(since: Long): Int =
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM site_sessions WHERE started_ms >= ?",
            arrayOf(since.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun topApps(since: Long, limit: Int): List<UsageTotal> {
        val result = mutableListOf<UsageTotal>()
        readableDatabase.rawQuery(
            """SELECT app_label,
                      MIN(86400000, SUM(CASE WHEN started_ms >= ? THEN duration_ms
                          ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END)),
                      SUM(CASE WHEN started_ms >= ? THEN 1 ELSE 0 END)
               FROM app_sessions WHERE ended_ms > ?
               GROUP BY package_name, app_label
               ORDER BY MIN(86400000, SUM(CASE WHEN started_ms >= ? THEN duration_ms
                          ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END)) DESC LIMIT ?""",
            arrayOf(
                since.toString(), since.toString(), since.toString(), since.toString(),
                since.toString(), since.toString(), limit.toString()
            )
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(UsageTotal(cursor.getString(0), cursor.getLong(1), cursor.getInt(2)))
            }
        }
        return result
    }

    fun siteTotals(since: Long): List<BrowserSiteTotal> {
        val result = mutableListOf<BrowserSiteTotal>()
        readableDatabase.rawQuery(
            """SELECT browser_package, domain,
                      MIN(86400000, SUM(CASE WHEN started_ms >= ? THEN duration_ms
                          ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END)),
                      COUNT(*)
               FROM site_sessions WHERE ended_ms > ?
               GROUP BY browser_package, domain
               ORDER BY 3 DESC""",
            arrayOf(since.toString(), since.toString(), since.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(BrowserSiteTotal(cursor.getString(0), cursor.getString(1), cursor.getLong(2), cursor.getInt(3)))
            }
        }
        return result
    }

    fun recent(since: Long, limit: Int): List<UsageActivity> {
        val result = mutableListOf<UsageActivity>()
        readableDatabase.rawQuery(
            """SELECT title, duration_ms, started_ms, kind FROM (
                 SELECT 'Opened ' || app_label AS title,
                        MIN(86400000, CASE WHEN started_ms >= ? THEN duration_ms
                             ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END) AS duration_ms,
                        started_ms, 'app' AS kind
                 FROM app_sessions WHERE ended_ms > ?
                 UNION ALL
                 SELECT domain AS title,
                        MIN(86400000, CASE WHEN started_ms >= ? THEN duration_ms
                             ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END) AS duration_ms,
                        started_ms, 'site' AS kind
                 FROM site_sessions WHERE ended_ms > ?
               ) ORDER BY started_ms DESC LIMIT ?""",
            arrayOf(since.toString(), since.toString(), since.toString(),
                since.toString(), since.toString(), since.toString(), limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(UsageActivity(cursor.getString(0), cursor.getLong(1), cursor.getLong(2), cursor.getString(3)))
            }
        }
        return result
    }

    fun aiSummary(start: Long, end: Long): String {
        val rows = mutableListOf<UsageActivity>()
        readableDatabase.rawQuery(
            """SELECT title, duration_ms, started_ms, kind FROM (
                 SELECT 'Opened ' || app_label AS title,
                        MIN(86400000, CASE WHEN started_ms >= ? THEN duration_ms
                             ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END) AS duration_ms,
                        started_ms, 'app' AS kind
                 FROM app_sessions WHERE started_ms < ? AND ended_ms >= ?
                 UNION ALL
                 SELECT domain AS title,
                        MIN(86400000, CASE WHEN started_ms >= ? THEN duration_ms
                             ELSE MIN(duration_ms, MAX(0, ended_ms - ?)) END) AS duration_ms,
                        started_ms, 'site' AS kind
                 FROM site_sessions WHERE started_ms < ? AND ended_ms >= ?
               ) WHERE duration_ms >= 180000 ORDER BY started_ms ASC""",
            arrayOf(start.toString(), start.toString(), end.toString(), start.toString(),
                start.toString(), start.toString(), end.toString(), start.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(UsageActivity(cursor.getString(0), cursor.getLong(1), cursor.getLong(2), cursor.getString(3)))
            }
        }
        if (rows.isEmpty()) return "No app or website session of 3 minutes or longer in this period."
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        return rows.joinToString("\n") {
            "${timeFormat.format(Date(it.startedAt))}  ${it.title} — ${formatDuration(it.durationMs)}"
        }
    }

    fun exportJson(): JSONObject {
        val apps = JSONArray()
        readableDatabase.rawQuery(
            "SELECT package_name, app_label, started_ms, ended_ms, duration_ms FROM app_sessions ORDER BY id", null
        ).use { cursor ->
            while (cursor.moveToNext()) apps.put(JSONObject()
                .put("package", cursor.getString(0)).put("label", cursor.getString(1))
                .put("startedAt", cursor.getLong(2)).put("endedAt", cursor.getLong(3))
                .put("durationMs", cursor.getLong(4)))
        }
        val sites = JSONArray()
        readableDatabase.rawQuery(
            "SELECT domain, browser_package, started_ms, ended_ms, duration_ms FROM site_sessions ORDER BY id", null
        ).use { cursor ->
            while (cursor.moveToNext()) sites.put(JSONObject()
                .put("domain", cursor.getString(0)).put("browser", cursor.getString(1))
                .put("startedAt", cursor.getLong(2)).put("endedAt", cursor.getLong(3))
                .put("durationMs", cursor.getLong(4)))
        }
        return JSONObject().put("schema", "vigil.usage-history.v1")
            .put("trackedSince", VigilUserSession.trackingStartedAt(appContext))
            .put("appSessions", apps).put("websiteSessions", sites)
    }

    fun importJson(root: JSONObject) {
        require(root.optString("schema") == "vigil.usage-history.v1") { "Unsupported usage-history backup." }
        val apps = root.optJSONArray("appSessions") ?: JSONArray()
        val sites = root.optJSONArray("websiteSessions") ?: JSONArray()
        require(apps.length() <= 100_000 && sites.length() <= 100_000) { "Usage-history backup is too large." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("app_sessions", null, null)
            db.delete("site_sessions", null, null)
            for (i in 0 until apps.length()) {
                val row = apps.optJSONObject(i) ?: error("Invalid app usage row.")
                val pkg = row.optString("package").take(200)
                val label = row.optString("label").take(200)
                val start = row.optLong("startedAt", -1L)
                val end = row.optLong("endedAt", -1L)
                val duration = row.optLong("durationMs", -1L)
                require(pkg.isNotBlank() && start >= 0 && end >= start && duration in 1_000L..86_400_000L) { "Invalid app usage row." }
                db.insert("app_sessions", null, ContentValues().apply {
                    put("package_name", pkg); put("app_label", label)
                    put("started_ms", start); put("ended_ms", end); put("duration_ms", duration)
                })
            }
            for (i in 0 until sites.length()) {
                val row = sites.optJSONObject(i) ?: error("Invalid website usage row.")
                val domain = row.optString("domain").take(253)
                val browser = row.optString("browser").take(200)
                val start = row.optLong("startedAt", -1L)
                val end = row.optLong("endedAt", -1L)
                val duration = row.optLong("durationMs", -1L)
                require(domain.contains('.') && start >= 0 && end >= start && duration in 1_000L..604_800_000L) { "Invalid website usage row." }
                db.insert("site_sessions", null, ContentValues().apply {
                    put("domain", domain); put("browser_package", browser)
                    put("started_ms", start); put("ended_ms", end); put("duration_ms", duration)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

object UsageTracker {
    private const val STATE = "usage_active"
    private const val APP_PKG = "app_package"
    private const val APP_LABEL = "app_label"
    private const val APP_START = "app_start"
    private const val APP_START_ELAPSED = "app_start_elapsed"
    private const val SITE_DOMAIN = "site_domain"
    private const val SITE_BROWSER = "site_browser"
    private const val SITE_START = "site_start"
    private const val SITE_START_ELAPSED = "site_start_elapsed"

    @Volatile private var database: UsageDatabase? = null

    private fun db(context: Context): UsageDatabase =
        database ?: synchronized(this) {
            database ?: UsageDatabase(context).also { database = it }
        }

    fun exportJson(context: Context): JSONObject {
        require(VigilUserSession.isTracked(context)) { "Select Yash before exporting tracked usage history." }
        closeAppSession(context)
        closeSiteSession(context)
        return db(context).exportJson()
    }

    fun importJson(context: Context, root: JSONObject) {
        require(VigilUserSession.isTracked(context)) { "Select Yash before restoring tracked usage history." }
        context.getSharedPreferences(STATE, Context.MODE_PRIVATE).edit().clear().apply()
        db(context).importJson(root)
        VigilUserSession.setTrackingStartedAt(context, root.optLong("trackedSince", 0L))
    }

    fun foregroundApp(context: Context, packageName: String) {
        if (!VigilUserSession.isTracked(context)) {
            closeAppSession(context)
            closeSiteSession(context)
            return
        }
        if (packageName.isBlank() || packageName == context.packageName) {
            closeAppSession(context)
            closeSiteSession(context)
            return
        }
        val appInfo = runCatching {
            context.packageManager.getApplicationInfo(packageName, 0)
        }.getOrNull()
        if (appInfo == null) {
            closeAppSession(context)
            closeSiteSession(context)
            return
        }
        // Only user-visible launchable apps are tracked. This naturally excludes
        // background Android services/components while retaining launchable OEM apps.
        val launchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)
        }.getOrNull()
        if (launchIntent?.component == null) {
            closeAppSession(context)
            closeSiteSession(context)
            return
        }
        if (packageName.contains("inputmethod", ignoreCase = true) ||
            packageName.contains("keyboard", ignoreCase = true) ||
            packageName.contains("honeyboard", ignoreCase = true)
        ) {
            closeAppSession(context)
            closeSiteSession(context)
            return
        }
        if (packageName.contains("launcher", ignoreCase = true)) {
            closeAppSession(context)
            closeSiteSession(context)
            return
        }
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        if (prefs.getString(APP_PKG, "") == packageName &&
            prefs.getLong(APP_START_ELAPSED, 0L) <= SystemClock.elapsedRealtime()
        ) return
        closeAppSession(context)
        closeSiteSession(context)
        val label = runCatching {
            context.packageManager.getApplicationLabel(
                context.packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        }.getOrDefault(packageName)
        prefs.edit()
            .putString(APP_PKG, packageName)
            .putString(APP_LABEL, label)
            .putLong(APP_START, System.currentTimeMillis())
            .putLong(APP_START_ELAPSED, SystemClock.elapsedRealtime())
            .apply()
    }

    fun website(context: Context, rawDomain: String, browserPackage: String) {
        if (!VigilUserSession.isTracked(context)) {
            closeSiteSession(context)
            return
        }
        val domain = rawDomain.lowercase(Locale.ROOT).removePrefix("www.").trim().trimEnd('.')
        if (domain.isBlank() || !domain.contains('.')) return
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        if (prefs.getString(SITE_DOMAIN, "") == domain &&
            prefs.getString(SITE_BROWSER, "") == browserPackage
        ) return
        closeSiteSession(context)
        prefs.edit()
            .putString(SITE_DOMAIN, domain)
            .putString(SITE_BROWSER, browserPackage)
            .putLong(SITE_START, System.currentTimeMillis())
            .putLong(SITE_START_ELAPSED, SystemClock.elapsedRealtime())
            .apply()
    }

    fun closeAppSession(context: Context) {
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val pkg = prefs.getString(APP_PKG, null) ?: return
        val label = prefs.getString(APP_LABEL, pkg) ?: pkg
        val start = prefs.getLong(APP_START, 0L)
        val elapsedStart = prefs.getLong(APP_START_ELAPSED, 0L)
        val measured = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L)
            else (System.currentTimeMillis() - start).coerceAtLeast(0L)
        db(context).addApp(pkg, label, start, System.currentTimeMillis(), measured)
        prefs.edit().remove(APP_PKG).remove(APP_LABEL).remove(APP_START)
            .remove(APP_START_ELAPSED).apply()
    }

    fun closeSiteSession(context: Context) {
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val domain = prefs.getString(SITE_DOMAIN, null) ?: return
        val browser = prefs.getString(SITE_BROWSER, "") ?: ""
        val start = prefs.getLong(SITE_START, 0L)
        val elapsedStart = prefs.getLong(SITE_START_ELAPSED, 0L)
        val measured = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L)
            else (System.currentTimeMillis() - start).coerceAtLeast(0L)
        db(context).addSite(domain, browser, start, System.currentTimeMillis(), measured)
        prefs.edit().remove(SITE_DOMAIN).remove(SITE_BROWSER).remove(SITE_START)
            .remove(SITE_START_ELAPSED).apply()
    }

    fun todayAppDuration(context: Context): Long {
        if (!VigilUserSession.isTracked(context)) return 0L
        val start = maxOf(dayStart(), VigilUserSession.trackingStartedAt(context))
        val stored = db(context).appDuration(start)
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val activeStart = prefs.getLong(APP_START, 0L)
        val elapsedStart = prefs.getLong(APP_START_ELAPSED, 0L)
        val wallSlice = (System.currentTimeMillis() - maxOf(activeStart, start)).coerceAtLeast(0L)
        val elapsedSlice = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wallSlice
        return (stored + if (activeStart > 0L) minOf(wallSlice, elapsedSlice) else 0L).coerceAtMost(86_400_000L)
    }

    fun todayLaunches(context: Context): Int {
        if (!VigilUserSession.isTracked(context)) return 0
        val start = maxOf(dayStart(), VigilUserSession.trackingStartedAt(context))
        val stored = db(context).appLaunches(start)
        val activeStart = context.getSharedPreferences(STATE, Context.MODE_PRIVATE).getLong(APP_START, 0L)
        return stored + if (activeStart >= start) 1 else 0
    }

    fun todaySiteVisits(context: Context): Int {
        if (!VigilUserSession.isTracked(context)) return 0
        val start = maxOf(dayStart(), VigilUserSession.trackingStartedAt(context))
        val stored = db(context).siteVisits(start)
        val activeStart = context.getSharedPreferences(STATE, Context.MODE_PRIVATE).getLong(SITE_START, 0L)
        return stored + if (activeStart >= start) 1 else 0
    }

    fun topAppsToday(context: Context, limit: Int = 5): List<UsageTotal> {
        if (!VigilUserSession.isTracked(context)) return emptyList()
        val start = maxOf(dayStart(), VigilUserSession.trackingStartedAt(context))
        val items = db(context).topApps(start, limit).toMutableList()
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val pkg = prefs.getString(APP_PKG, null)
        if (pkg != null) {
            val label = prefs.getString(APP_LABEL, pkg) ?: pkg
            val activeStart = prefs.getLong(APP_START, start)
            val elapsedStart = prefs.getLong(APP_START_ELAPSED, 0L)
            val wallSlice = (System.currentTimeMillis() - maxOf(activeStart, start)).coerceAtLeast(0L)
            val elapsedSlice = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wallSlice
            val duration = minOf(wallSlice, elapsedSlice)
            val launchesToday = if (activeStart >= start) 1 else 0
            val existing = items.indexOfFirst { it.label == label }
            if (existing >= 0) {
                items[existing] = items[existing].copy(
                    durationMs = (items[existing].durationMs + duration).coerceAtMost(86_400_000L),
                    launches = items[existing].launches + launchesToday
                )
            } else {
                items.add(UsageTotal(label, duration.coerceAtMost(86_400_000L), launchesToday))
            }
        }
        return items.sortedByDescending { it.durationMs }.take(limit)
    }

    /** Website time is a nested breakdown of browser app time, never added to app totals. */
    fun browserBreakdownToday(context: Context): Map<String, List<UsageTotal>> {
        if (!VigilUserSession.isTracked(context)) return emptyMap()
        val start = maxOf(dayStart(), VigilUserSession.trackingStartedAt(context))
        val totals = db(context).siteTotals(start).toMutableList()
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val activeDomain = prefs.getString(SITE_DOMAIN, null)
        val activeBrowser = prefs.getString(SITE_BROWSER, null)
        if (!activeDomain.isNullOrBlank() && !activeBrowser.isNullOrBlank()) {
            val started = prefs.getLong(SITE_START, System.currentTimeMillis())
            val elapsedStart = prefs.getLong(SITE_START_ELAPSED, 0L)
            val wall = (System.currentTimeMillis() - maxOf(started, start)).coerceAtLeast(0L)
            val elapsed = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wall
            val duration = minOf(wall, elapsed)
            val index = totals.indexOfFirst { it.browserPackage == activeBrowser && it.domain == activeDomain }
            if (index >= 0) totals[index] = totals[index].copy(durationMs = (totals[index].durationMs + duration).coerceAtMost(86_400_000L), visits = totals[index].visits + if (started >= start) 1 else 0)
            else totals.add(BrowserSiteTotal(activeBrowser, activeDomain, duration, if (started >= start) 1 else 0))
        }
        return totals.groupBy { item ->
            runCatching {
                context.packageManager.getApplicationLabel(
                    context.packageManager.getApplicationInfo(item.browserPackage, 0)
                ).toString()
            }.getOrDefault(item.browserPackage.ifBlank { "Browser" })
        }.mapValues { (_, sites) ->
            sites.groupBy { it.domain }.map { (domain, entries) ->
                UsageTotal(domain, entries.sumOf { it.durationMs }.coerceAtMost(86_400_000L), entries.sumOf { it.visits })
            }.sortedByDescending { it.durationMs }
        }
    }

    /** Historical app/site session rows for report ranges; nested website rows remain separate. */
    fun recentHistory(context: Context, since: Long, limit: Int = 1000): List<UsageActivity> {
        if (!VigilUserSession.isTracked(context)) return emptyList()
        val effectiveSince = maxOf(since, VigilUserSession.trackingStartedAt(context))
        val labels = SitePolicy.customEntries(context).associate { it.first to it.second }
        val rows = db(context).recent(effectiveSince, limit.coerceIn(1, 5000)).map { item ->
            if (item.kind == "site") {
                val displayName = labels[item.title].orEmpty()
                if (displayName.isBlank()) item else item.copy(title = item.title + " (" + displayName + ")")
            } else item
        }.toMutableList()

        // Include sessions still open at the automation boundary; otherwise the last
        // foreground app/site would be absent from the end-of-day report.
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.getString(APP_PKG, null)?.let { packageName ->
            val started = prefs.getLong(APP_START, now)
            if (now > started) {
                val from = maxOf(started, effectiveSince)
                val wall = (now - from).coerceAtLeast(0L)
                val elapsedStart = prefs.getLong(APP_START_ELAPSED, 0L)
                val elapsed = if (started >= effectiveSince && elapsedStart > 0L)
                    (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wall
                val label = prefs.getString(APP_LABEL, packageName) ?: packageName
                rows.add(UsageActivity("Opened " + label, minOf(wall, elapsed), from, "app"))
            }
        }
        prefs.getString(SITE_DOMAIN, null)?.let { domain ->
            val started = prefs.getLong(SITE_START, now)
            if (now > started) {
                val from = maxOf(started, effectiveSince)
                val wall = (now - from).coerceAtLeast(0L)
                val elapsedStart = prefs.getLong(SITE_START_ELAPSED, 0L)
                val elapsed = if (started >= effectiveSince && elapsedStart > 0L)
                    (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wall
                val displayName = labels[domain].orEmpty()
                val title = if (displayName.isBlank()) domain else domain + " (" + displayName + ")"
                rows.add(UsageActivity(title, minOf(wall, elapsed), from, "site"))
            }
        }
        return rows.sortedByDescending { it.startedAt }.take(limit.coerceIn(1, 5000))
    }

    fun recentToday(context: Context, limit: Int = 12): List<UsageActivity> {
        if (!VigilUserSession.isTracked(context)) return emptyList()
        val start = maxOf(dayStart(), VigilUserSession.trackingStartedAt(context))
        val labels = SitePolicy.customEntries(context).associate { it.first to it.second }
        val items = db(context).recent(start, limit).map { item ->
            if (item.kind == "site") {
                val displayName = labels[item.title].orEmpty()
                if (displayName.isBlank()) item else item.copy(title = "${item.title} ($displayName)")
            } else item
        }.toMutableList()
        val prefs = context.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.getString(APP_PKG, null)?.let {
            val started = prefs.getLong(APP_START, now)
            val elapsedStart = prefs.getLong(APP_START_ELAPSED, 0L)
            val wallSlice = (now - maxOf(started, start)).coerceAtLeast(0L)
            val elapsedSlice = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wallSlice
            items.add(UsageActivity("Opened ${prefs.getString(APP_LABEL, it)}",
                minOf(wallSlice, elapsedSlice).coerceAtMost(86_400_000L), started, "app"))
        }
        prefs.getString(SITE_DOMAIN, null)?.let {
            val started = prefs.getLong(SITE_START, now)
            val displayName = labels[it].orEmpty()
            val title = if (displayName.isBlank()) it else "$it ($displayName)"
            val elapsedStart = prefs.getLong(SITE_START_ELAPSED, 0L)
            val wallSlice = (now - maxOf(started, start)).coerceAtLeast(0L)
            val elapsedSlice = if (elapsedStart > 0L) (SystemClock.elapsedRealtime() - elapsedStart).coerceAtLeast(0L) else wallSlice
            items.add(UsageActivity(title,
                minOf(wallSlice, elapsedSlice).coerceAtMost(86_400_000L), started, "site"))
        }
        return items.sortedByDescending { it.startedAt }.take(limit)
    }

    fun aiReadySummaryToday(context: Context): String {
        if (!VigilUserSession.isTracked(context)) return "No Yash tracking session is active."
        var summary = db(context).aiSummary(maxOf(dayStart(), VigilUserSession.trackingStartedAt(context)), System.currentTimeMillis())
        SitePolicy.customEntries(context).forEach { (domain, displayName) ->
            if (displayName.isNotBlank()) summary = summary.replace(domain, "$domain ($displayName)")
        }
        return summary
    }

    fun aiReadySummaryWeek(context: Context): String {
        if (!VigilUserSession.isTracked(context)) return "No Yash tracking session is active."
        val end = System.currentTimeMillis()
        val start = maxOf(end - 7L * 24L * 60L * 60L * 1000L, VigilUserSession.trackingStartedAt(context))
        var summary = db(context).aiSummary(start, end)
        SitePolicy.customEntries(context).forEach { (domain, displayName) ->
            if (displayName.isNotBlank()) summary = summary.replace(domain, "$domain ($displayName)")
        }
        return summary
    }

    private fun dayStart(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}
