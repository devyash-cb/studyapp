package com.devyash.studyapp

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SiteGuardService : AccessibilityService() {
    private var lastBlocked = ""
    private var lastApp = ""
    private var previousGrantValid = false
    private var gateShowing = false
    private var lastGateAt = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var screenReceiverRegistered = false
    private var screenOff = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOff = true
                    UsageTracker.closeAppSession(this@SiteGuardService)
                    UsageTracker.closeSiteSession(this@SiteGuardService)
                    TierSessionManager.leaveForeground(this@SiteGuardService)
                    lastApp = ""
                    previousGrantValid = false
                }
                Intent.ACTION_SCREEN_ON -> screenOff = false
            }
        }
    }

    private val knownBrowsers = setOf(
        "com.android.chrome", "com.brave.browser", "com.microsoft.emmx",
        "org.mozilla.firefox", "com.sec.android.app.sbrowser", "com.opera.browser",
        "com.opera.gx", "com.vivaldi.browser", "com.duckduckgo.mobile.android",
        "com.kiwibrowser.browser", "com.ecosia.android", "com.yandex.browser",
        "com.UCMobile.intl", "com.jio.web", "com.mi.globalbrowser",
        "com.vivo.browser", "com.oppo.browser", "com.android.browser"
    )

    private val browserPackages: Set<String> by lazy {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val discovered = packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = runCatching {
                    packageManager.getApplicationLabel(info.activityInfo.applicationInfo)
                        .toString().lowercase()
                }.getOrDefault("")
                val name = pkg.lowercase()
                if (label.contains("browser") ||
                    listOf("chrome", "firefox", "brave", "opera", "vivaldi", "edge",
                        "browser", "duckduckgo", "kiwi", "samsung", "yandex", "ecosia")
                        .any { name.contains(it) }
                ) pkg else null
            }.toSet()
        knownBrowsers + discovered
    }

    private val periodicAudit = object : Runnable {
        override fun run() {
            val foreground = if (screenOff) "" else rootInActiveWindow?.packageName?.toString().orEmpty()
            if (foreground.isNotBlank()) observeForeground(foreground, true)
            handler.postDelayed(this, if (screenOff) 60_000L else 1_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(periodicAudit)
        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(screenReceiver, filter)
            }
            screenReceiverRegistered = true
        }
        handler.postDelayed(periodicAudit, 1_000L)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isBlank()) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            observeForeground(pkg, false)
        }

        if (pkg !in browserPackages) {
            lastBlocked = ""
            return
        }

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) return

        val root = rootInActiveWindow ?: return
        val found = StringBuilder()
        collect(root, found, 0)
        event.text?.forEach { found.append(' ').append(it) }
        event.contentDescription?.let { found.append(' ').append(it) }

        val pageText = found.toString().lowercase()
        extractDomain(pageText)?.let { UsageTracker.website(this, it, pkg) }

        val blocked = (SitePolicy.builtInBlocked + SitePolicy.custom(this)).firstOrNull { domain ->
            Regex("(^|[^a-z0-9.-])" + Regex.escape(domain) + "([^a-z0-9.-]|$)")
                .containsMatchIn(pageText)
        }
        if (blocked != null && lastBlocked != blocked) {
            lastBlocked = blocked
            startActivity(
                Intent(this, BlockedSiteActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("domain", blocked)
            )
        } else if (blocked == null) {
            lastBlocked = ""
        }
    }

    private fun observeForeground(pkg: String, periodic: Boolean) {
        if (screenOff) return
        if (pkg == "com.android.systemui") {
            // Recents / system navigation is not app usage; close the previous session
            // instead of counting the time spent browsing Recents as the last app.
            UsageTracker.closeAppSession(this)
            UsageTracker.closeSiteSession(this)
            TierSessionManager.leaveForeground(this)
            lastApp = ""
            previousGrantValid = false
            return
        }
        if (pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true) ||
            pkg.contains("honeyboard", ignoreCase = true)
        ) return

        if (pkg == packageName) {
            UsageTracker.closeAppSession(this)
            TierSessionManager.leaveForeground(this)
            lastApp = ""
            previousGrantValid = false
            gateShowing = false
            lastBlocked = ""
            return
        }

        UsageTracker.foregroundApp(this, pkg)

        val emergencyPause = getSharedPreferences("boot", 0)
            .getBoolean("emergency_pause", false)
        if (emergencyPause || gateShowing) return

        val tier = AppPolicy.tier(this, pkg)
        val exhausted = TierSessionManager.onForeground(this, pkg, tier)

        if (tier == 3 && AppPolicy.active(this) && lastApp != pkg) {
            launchGate(3, pkg)
        } else if ((tier == 1 || tier == 2) && exhausted &&
            (lastApp != pkg || periodic)
        ) {
            launchCooldownGate(tier, pkg)
        } else if ((tier == 1 || tier == 2) && !exhausted &&
            !TierSessionManager.gateCompleted(this, pkg, tier) &&
            (lastApp != pkg || periodic)
        ) {
            launchGate(tier, pkg)
        }

        previousGrantValid = !exhausted
        lastApp = pkg
    }

    private fun extractDomain(text: String): String? {
        val match = Regex(
            """(?:https?://)?(?:www\.)?([a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)+)""",
            RegexOption.IGNORE_CASE
        ).find(text) ?: return null
        val host = match.groupValues[1].lowercase().removePrefix("www.")
        return host.takeIf { it.contains('.') && !it.endsWith(".png") && !it.endsWith(".jpg") }
    }

    private fun collect(node: AccessibilityNodeInfo, out: StringBuilder, depth: Int) {
        if (depth > 12 || out.length > 12_000) return
        node.text?.let { out.append(' ').append(it) }
        node.contentDescription?.let { out.append(' ').append(it) }
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { collect(it, out, depth + 1) }
        }
    }

    private fun launchGate(tier: Int, pkg: String) {
        val now = System.currentTimeMillis()
        if (now - lastGateAt < 1_500L) return
        lastGateAt = now
        gateShowing = true
        startActivity(
            Intent(this, GateActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("tier", tier)
                .putExtra("target_package", pkg)
        )
    }

    private fun launchCooldownGate(tier: Int, pkg: String) {
        if (gateShowing) return
        gateShowing = true
        startActivity(
            Intent(this, GateActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("tier", tier)
                .putExtra("target_package", pkg)
                .putExtra("cooldown_mode", true)
        )
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(periodicAudit)
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        UsageTracker.closeAppSession(this)
        UsageTracker.closeSiteSession(this)
        super.onDestroy()
    }
}
