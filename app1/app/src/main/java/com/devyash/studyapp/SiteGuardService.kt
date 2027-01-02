package com.devyash.studyapp

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.net.Uri
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import androidx.core.content.FileProvider
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.PixelFormat
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.os.Bundle
import java.util.Locale
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil

class SiteGuardService : AccessibilityService(), LifecycleOwner, SavedStateRegistryOwner {
    private val serviceLifecycle = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = serviceLifecycle
    override val savedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
    }
    private var overlayView: ComposeView? = null
    private var overlayTarget = ""
    private var overlayTier = 0
    private var overlayDomain = ""
    private var overlayCooldown = false
    private var overlayLayerIndex by mutableIntStateOf(0)
    private var overlayPauseLabel by mutableStateOf("")
    private var overlayStatus by mutableStateOf("Read the text aloud (70% word match required).")
    private var overlayTyped by mutableStateOf("")
    private var overlaySpeechVerified by mutableStateOf(false)
    private var overlayCanContinue by mutableStateOf(false)
    private var overlayChoiceSelected = false
    private var overlayLayers = emptyList<GateUiLayer>()
    private var overlayPauseSeconds = 10
    private var overlayTimer: Runnable? = null
    private var overlaySpeech: SpeechRecognizer? = null

    // A compact, draggable timer chip. It is an accessibility overlay, so it
    // appears over other apps only while this user-enabled service is running.
    private var timerOverlayView: LinearLayout? = null
    private var timerOverlayClock: TextView? = null
    private var timerOverlayPhase: TextView? = null
    private var userChooserView: LinearLayout? = null
    private var assistiveBall: AssistiveBallController? = null
    private var selectionWindow: Pair<ScreenSelectionOverlay, WindowManager>? = null
    private var promptWindow: LinearLayout? = null

    private var lastBlocked = ""
    private var lastYoutubeBlock = ""
    private var lastYoutubeGateAt = 0L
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
                    getSharedPreferences("vigil_user_chooser", MODE_PRIVATE).edit()
                        .putLong("screen_off_at_ms", System.currentTimeMillis()).apply()
                    UsageTracker.closeAppSession(this@SiteGuardService)
                    UsageTracker.closeSiteSession(this@SiteGuardService)
                    removeUserChooser()
                    TierSessionManager.leaveForeground(this@SiteGuardService)
                    lastApp = ""
                    previousGrantValid = false
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOff = false
                    handler.removeCallbacks(periodicAudit)
                    handler.post(periodicAudit)
                }
                Intent.ACTION_USER_PRESENT -> {
                    screenOff = false
                    val prefs = getSharedPreferences("vigil_user_chooser", MODE_PRIVATE)
                    val screenOffAt = prefs.getLong("screen_off_at_ms", 0L)
                    prefs.edit().remove("screen_off_at_ms").apply()
                    val lockedFor = if (screenOffAt > 0L) System.currentTimeMillis() - screenOffAt else 0L
                    if (lockedFor >= 10L * 60L * 1000L) {
                        VigilUserSession.clear(this@SiteGuardService)
                        showUserChooser()
                    }
                    handler.removeCallbacks(periodicAudit)
                    handler.post(periodicAudit)
                }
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
            syncTimerOverlay()
            val foreground = if (screenOff) "" else rootInActiveWindow?.packageName?.toString().orEmpty()
            if (foreground.isNotBlank()) observeForeground(foreground, true)
            if (!screenOff) {
                auditRestrictedWindowModes()
                SmartFocusNotifications.evaluate(this@SiteGuardService)
            }
            handler.postDelayed(this, if (screenOff) 60_000L else 1_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceLifecycle.currentState = Lifecycle.State.RESUMED
        handler.removeCallbacks(periodicAudit)
        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(screenReceiver, filter)
            }
            screenReceiverRegistered = true
        }
        if (android.provider.Settings.canDrawOverlays(this)) {
            if (assistiveBall == null) {
                assistiveBall = AssistiveBallController(
                    this,
                    onScreenSelect = ::beginScreenSelection,
                    onOpenVigil = { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) },
                    onOpenStudyBrowser = { startActivity(Intent(this, BrowserActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                    onTimerAction = ::handleAssistiveTimerAction
                )
            }
            assistiveBall?.show()
        }
        syncTimerOverlay()
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        screenOff = keyguard.isKeyguardLocked
        UsageTracker.closeAppSession(this)
        UsageTracker.closeSiteSession(this)
        handler.postDelayed(periodicAudit, 1_000L)
    }

    private fun showUserChooser() {
        if (screenOff || userChooserView != null) return
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(34, 40, 34, 40)
            setBackgroundColor(Color.rgb(11, 14, 20))
        }
        val title = TextView(this).apply {
            text = "WHO IS USING VIGIL?"
            textSize = 23f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Choose the current user. Only Yash's app and website activity is added to Yash's study tracking and AI context."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 26)
        }
        panel.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        panel.addView(subtitle, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        listOf("Yash" to "YASH", "Lakshya" to "LAKSHYA", "GUEST" to "GUEST").forEach { (label, profile) ->
            val button = android.widget.Button(this).apply {
                text = label
                textSize = 17f
                isAllCaps = false
                setOnClickListener {
                    UsageTracker.closeAppSession(this@SiteGuardService)
                    UsageTracker.closeSiteSession(this@SiteGuardService)
                    if (profile != "YASH" && FocusTimerStore.snapshot(this@SiteGuardService).active) {
                        FocusTimerStore.pause(this@SiteGuardService)
                    }
                    VigilUserSession.select(this@SiteGuardService, profile)
                    removeUserChooser()
                    handler.removeCallbacks(periodicAudit)
                    handler.post(periodicAudit)
                }
            }
            panel.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = 12
            })
        }
        userChooserView = panel
        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        runCatching { windowManager.addView(panel, params) }
            .onFailure {
                userChooserView = null
                android.util.Log.e("VigilUserSession", "Could not show unlock user chooser", it)
            }
    }

    private fun removeUserChooser() {
        val view = userChooserView ?: return
        userChooserView = null
        runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(view) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            handler.removeCallbacks(periodicAudit)
            handler.post(periodicAudit)
            return
        }
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isBlank()) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            observeForeground(pkg, false)
        }

        if (pkg == YouTubeContentPolicy.YOUTUBE_PACKAGE) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
            ) {
                val root = rootInActiveWindow ?: return
                val found = StringBuilder()
                collect(root, found, 0)
                event.text?.forEach { found.append(' ').append(it) }
                event.contentDescription?.let { found.append(' ').append(it) }
                val reason = YouTubeContentPolicy.blockReason(this, found.toString())
                if (reason != null) {
                    val now = System.currentTimeMillis()
                    if (reason != lastYoutubeBlock && now - lastYoutubeGateAt >= 1_200L) {
                        lastYoutubeBlock = reason
                        lastYoutubeGateAt = now
                        showSiteOverlay("YouTube · $reason")
                    }
                } else {
                    lastYoutubeBlock = ""
                }
            }
            return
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
        val observedDomain = extractDomain(pageText)
        if (observedDomain != null) {
            UsageTracker.website(this, observedDomain, pkg)
            if (VigilUserSession.isTracked(this)) FocusTimerStore.recordUsage(this, observedDomain)
        } else if (isBrowserPackage(pkg)) {
            // A browser home/new-tab page is still included in the browser app total,
            // but must not keep the previous website's timer running.
            UsageTracker.closeSiteSession(this)
        }

        val blocked = (SitePolicy.builtInBlocked + SitePolicy.custom(this)).firstOrNull { domain ->
            Regex("(^|[^a-z0-9.-])" + Regex.escape(domain) + "([^a-z0-9.-]|$)")
                .containsMatchIn(pageText)
        }
        if (blocked != null && lastBlocked != blocked) {
            lastBlocked = blocked
            showSiteOverlay(blocked)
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

        val focusState = FocusTimerStore.snapshot(this)
        val essentialDuringFocus = setOf(
            "com.android.phone", "com.android.dialer", "com.google.android.dialer",
            "com.android.contacts", "com.google.android.contacts",
            "com.android.mms", "com.google.android.apps.messaging", "com.samsung.android.messaging",
            "com.android.camera", "com.google.android.GoogleCamera", "com.sec.android.app.camera",
            "com.android.emergency", "com.android.systemui"
        )
        if (focusState.active && focusState.extendedShieldLock && focusState.phase != "break" &&
            pkg != packageName && pkg !in essentialDuringFocus
        ) {
            UsageTracker.closeAppSession(this)
            UsageTracker.closeSiteSession(this)
            if (!gateShowing && System.currentTimeMillis() - lastGateAt >= 1_000L) {
                lastGateAt = System.currentTimeMillis()
                gateShowing = true
                showSiteOverlay("Extended Shield Lock · It's time to focus — no distractions.")
                handler.postDelayed({ gateShowing = false }, 900L)
            }
            return
        }

        if (pkg == packageName) {
            UsageTracker.closeAppSession(this)
            TierSessionManager.leaveForeground(this)
            lastApp = ""
            previousGrantValid = false
            gateShowing = false
            lastBlocked = ""
            lastYoutubeBlock = ""
            return
        }

        UsageTracker.foregroundApp(this, pkg)
        FocusTimerStore.recordUsage(this, pkg)

        val emergencyPause = getSharedPreferences("boot", 0)
            .getBoolean("emergency_pause", false)
        if (emergencyPause || gateShowing) return

        val tier = AppPolicy.tier(this, pkg)
        val exhausted = TierSessionManager.onForeground(this, pkg, tier)
        val windowMode = windowModeFor(pkg)
        if (tier > 0 && windowMode.isNotBlank()) {
            launchWindowModeGate(tier, pkg, windowMode)
            previousGrantValid = !exhausted
            lastApp = pkg
            return
        }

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

    /**
     * Window bounds provide a best-effort signal for another app's PiP/split-screen state.
     * Android does not expose another package's isInPictureInPictureMode() directly.
     */
    private fun windowModeFor(pkg: String): String {
        val metrics = resources.displayMetrics
        val screenArea = metrics.widthPixels.toLong() * metrics.heightPixels.toLong()
        if (screenArea <= 0L) return ""
        val appWindows = windows.mapNotNull { window ->
            if (window.type != android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION) return@mapNotNull null
            val root = runCatching { window.root }.getOrNull() ?: return@mapNotNull null
            val windowPkg = root.packageName?.toString().orEmpty()
            root.recycle()
            if (windowPkg.isBlank() || windowPkg == packageName || windowPkg == "com.android.systemui") return@mapNotNull null
            val bounds = Rect()
            window.getBoundsInScreen(bounds)
            val area = bounds.width().coerceAtLeast(0).toLong() * bounds.height().coerceAtLeast(0).toLong()
            if (area <= 0L) null else windowPkg to area
        }
        val targetArea = appWindows.firstOrNull { it.first == pkg }?.second ?: return ""
        if (targetArea < screenArea * 35L / 100L) return "pip"
        val substantialWindows = appWindows.count { it.second >= screenArea * 30L / 100L }
        return if (substantialWindows >= 2) "split" else ""
    }

    private fun auditRestrictedWindowModes() {
        // Do not re-trigger while Vigil's own full-screen blocker is already visible.
        if (rootInActiveWindow?.packageName?.toString() == packageName) return
        val candidates = windows.mapNotNull { window ->
            if (window.type != android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION) return@mapNotNull null
            val root = runCatching { window.root }.getOrNull() ?: return@mapNotNull null
            val pkg = root.packageName?.toString().orEmpty()
            root.recycle()
            pkg.takeIf { it.isNotBlank() && it != packageName && it != "com.android.systemui" }
        }.distinct()
        var detected = false
        for (pkg in candidates) {
            val tier = AppPolicy.tier(this, pkg)
            if (tier <= 0) continue
            val mode = windowModeFor(pkg)
            if (mode.isBlank()) continue
            detected = true
            TierSessionManager.onForeground(this, pkg, tier)
            launchWindowModeGate(tier, pkg, mode)
            break
        }
    }

    /**
     * Leave the multi-window/PiP task first, then put the ordinary full-screen gate on top.
     * This mirrors the user-visible blocker flow rather than creating a second tiny PiP window.
     */
    private fun launchWindowModeGate(tier: Int, pkg: String, mode: String) {
        if (gateShowing) return
        val now = System.currentTimeMillis()
        if (now - lastGateAt < 1_000L) return
        lastGateAt = now
        gateShowing = true
        // Keep the restricted app underneath and attach Vigil's full-screen
        // accessibility overlay directly; do not launch or foreground Vigil's Activity.
        handler.post {
            runCatching {
                showGateOverlay(tier, pkg, false)
            }.onFailure {
                gateShowing = false
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }
    }
    private fun isBrowserPackage(pkg: String): Boolean = pkg in setOf(
        "com.android.chrome", "org.mozilla.firefox", "com.brave.browser",
        "com.microsoft.emmx", "com.opera.browser", "com.sec.android.app.sbrowser",
        "com.vivaldi.browser", "com.duckduckgo.mobile.android", "com.kiwibrowser.browser",
        "com.UCMobile.intl"
    )

    private fun extractDomain(text: String): String? {
        val match = Regex(
            """(?:https?://)?(?:www\.)?([a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)+)""",
            RegexOption.IGNORE_CASE
        ).find(text) ?: return null
        val host = match.groupValues[1].lowercase().removePrefix("www.")
        return host.takeIf { it.contains('.') && !it.endsWith(".png") && !it.endsWith(".jpg") }
    }

    private fun collect(node: AccessibilityNodeInfo, out: StringBuilder, depth: Int) {
        if (depth > 12 || out.length > 12_000 || !node.isVisibleToUser) return
        node.text?.let { out.append(' ').append(it) }
        node.contentDescription?.let { out.append(' ').append(it) }
        node.viewIdResourceName?.let { out.append(' ').append(it) }
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { collect(it, out, depth + 1) }
        }
    }

    private fun launchGate(tier: Int, pkg: String) {
        val now = System.currentTimeMillis()
        if (now - lastGateAt < 1_500L) return
        lastGateAt = now
        gateShowing = true
        showGateOverlay(tier, pkg, false)
    }

    private fun launchCooldownGate(tier: Int, pkg: String) {
        if (gateShowing) return
        gateShowing = true
        showGateOverlay(tier, pkg, true)
    }


    private fun showSiteOverlay(domain: String) {
        if (overlayView != null) return
        overlayDomain = domain
        overlayTarget = ""
        overlayTier = 0
        attachBlockerOverlay {
            val dark = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
            VigilAtelierTheme(dark) {
                BlockedSiteScreen(domain, onBrowser = {
                    startActivity(Intent(this, BrowserActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    removeBlockerOverlay()
                }, onClose = { removeBlockerOverlay() })
            }
        }
    }

    private fun showGateOverlay(tier: Int, pkg: String, cooldown: Boolean) {
        if (overlayView != null) {
            if (overlayTarget == pkg && overlayTier == tier) return
            removeBlockerOverlay()
        }
        overlayTarget = pkg
        overlayTier = tier
        overlayCooldown = cooldown
        overlayLayerIndex = 0
        overlayLayers = loadBlockerLayers().take(if (tier == 2) 30 else 1)
        overlayPauseSeconds = VigilSettingsStore.frictionPauseSeconds(this)
        overlayPauseLabel = ""
        overlayTyped = ""
        overlaySpeechVerified = false
        overlayCanContinue = false
        overlayChoiceSelected = false
        overlayStatus = "Read the text aloud (70% word match required)."
        attachBlockerOverlay {
            val dark = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
            VigilAtelierTheme(dark) {
                if (overlayCooldown && overlayTier in 1..2) {
                    CooldownScreen(overlayTarget, overlayTier) {
                        packageManager.getLaunchIntentForPackage(overlayTarget)?.let { launch ->
                            startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        removeBlockerOverlay()
                    }
                } else {
                    val lock = AppPolicy.end(this@SiteGuardService)
                    val days = if (lock > 0L) ceil((lock - System.currentTimeMillis()).coerceAtLeast(0L) / 86400000.0).toInt() else null
                    GateScreen(
                        tier = overlayTier,
                        targetDate = lock,
                        targetText = if (lock > 0L) DateFormat.getDateInstance(DateFormat.LONG).format(Date(lock)) else "Not configured",
                        daysRemaining = days,
                        layer = overlayLayers.getOrNull(overlayLayerIndex),
                        layerIndex = overlayLayerIndex,
                        layerCount = overlayLayers.size,
                        pauseSeconds = overlayPauseSeconds,
                        pauseLabel = overlayPauseLabel,
                        status = overlayStatus,
                        typed = overlayTyped,
                        speechVerified = overlaySpeechVerified,
                        canContinue = overlayCanContinue,
                        onChoice = { penalty ->
                            if (overlayTier == 1) {
                                TierSessionManager.markGateCompleted(this@SiteGuardService, overlayTarget, overlayTier)
                                removeBlockerOverlay()
                            } else if (overlayTier == 2 && overlaySpeechVerified) {
                                overlayPauseSeconds = (overlayPauseSeconds + penalty).coerceAtMost(60)
                                startBlockerPause()
                            }
                        },
                        onTypedChange = { overlayTyped = it },
                        onVerify = { verifyBlockerText(overlayTyped) },
                        onListen = { listenBlockerPrompt() },
                        onNext = { advanceBlockerLayer() },
                        onReturn = {
                            // The blocked app remains underneath this overlay. Leave it before
                            // removing the gate, or it is foregrounded and immediately blocked again.
                            performGlobalAction(GLOBAL_ACTION_HOME)
                            removeBlockerOverlay()
                        }
                    )
                }
            }
        }
    }

    private fun attachBlockerOverlay(content: @androidx.compose.runtime.Composable () -> Unit) {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        view.setTag(androidx.lifecycle.runtime.R.id.view_tree_lifecycle_owner, this)
        view.setTag(androidx.savedstate.R.id.view_tree_saved_state_registry_owner, this)
        overlayView = view
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        try {
            wm.addView(view, params)
            view.setContent { content() }
            view.requestFocus()
            assistiveBall?.raiseAboveAppOverlays()
        } catch (error: Exception) {
            overlayView = null
            runCatching { wm.removeView(view) }
            // Never launch Vigil's main Activity over the app being blocked. If Android
            // rejects the overlay window, return to Home and report the permission/service issue.
            performGlobalAction(GLOBAL_ACTION_HOME)
            Toast.makeText(this, "Vigil could not display its floating blocker. Check Accessibility permission and restart the service.", Toast.LENGTH_LONG).show()
        }
    }

    private fun removeBlockerOverlay() {
        overlaySpeech?.cancel()
        overlaySpeech?.destroy()
        overlaySpeech = null
        overlayTimer?.let { handler.removeCallbacks(it) }
        overlayTimer = null
        overlayView?.let { view ->
            runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(view) }
        }
        overlayView = null
        overlayTarget = ""
        overlayTier = 0
        overlayCooldown = false
        gateShowing = false
    }

    private fun overlayDp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun beginScreenSelection() {
        val current = FocusTimerStore.snapshot(this)
        assistiveBall?.refresh(current.active, "select", kotlin.math.abs(FocusTimerStore.displaySeconds(current)))
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Screen selection requires Android 11 or newer.", Toast.LENGTH_LONG).show()
            return
        }
        if (!VigilUserSession.isTracked(this)) {
            Toast.makeText(this, "Select Yash at unlock before using screen-to-AI.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY, mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        val hardware = runCatching { Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace) }.getOrNull()
                        result.hardwareBuffer.close()
                        val bitmap = hardware?.copy(Bitmap.Config.ARGB_8888, false)
                        hardware?.recycle()
                        if (bitmap == null) {
                            Toast.makeText(this@SiteGuardService, "Could not prepare the screenshot.", Toast.LENGTH_SHORT).show()
                            return
                        }
                        runCatching {
                            selectionWindow = ScreenSelectionOverlay.attach(this@SiteGuardService, bitmap,
                                onSelected = { crop ->
                                    removeSelectionOverlay()
                                    bitmap.recycle()
                                    showScreenPromptChoices(crop)
                                },
                                onCancel = {
                                    removeSelectionOverlay()
                                    bitmap.recycle()
                                })
                        }.onFailure {
                            bitmap.recycle()
                            Toast.makeText(this@SiteGuardService, "Could not open the selection overlay.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    override fun onFailure(errorCode: Int) {
                        Toast.makeText(this@SiteGuardService, "Android could not capture this screen (code $errorCode).", Toast.LENGTH_LONG).show()
                    }
                })
        } catch (error: Exception) {
            Toast.makeText(this, "Screen capture is unavailable: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun removeSelectionOverlay() {
        selectionWindow?.let { (view, wm) -> runCatching { wm.removeView(view) } }
        selectionWindow = null
    }

    private fun showScreenPromptChoices(crop: Bitmap) {
        // The selected crop is represented by two explicit cloned actions:
        // cancel (×) and confirm (✓). A normal confirm uses Explain; holding
        // confirm for three seconds opens the full prompt selector.
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(overlayDp(12), overlayDp(10), overlayDp(12), overlayDp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(17, 23, 37))
                cornerRadius = overlayDp(24).toFloat()
                setStroke(overlayDp(2), Color.rgb(129, 140, 248))
            }
        }
        fun action(label: String, tint: Int, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
            val button = TextView(this).apply {
                text = label
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(tint)
                setPadding(overlayDp(18), overlayDp(12), overlayDp(18), overlayDp(12))
                if (onLongClick == null) {
                    setOnClickListener { onClick() }
                } else {
                    var fired = false
                    val hold = Runnable { fired = true; onLongClick() }
                    setOnTouchListener { _, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> { fired = false; handler.postDelayed(hold, 3_000L); true }
                            MotionEvent.ACTION_UP -> { handler.removeCallbacks(hold); if (!fired) onClick(); true }
                            MotionEvent.ACTION_CANCEL -> { handler.removeCallbacks(hold); true }
                            else -> true
                        }
                    }
                }
                contentDescription = if (label == "✓") "Confirm selected area. Hold for three seconds to choose a prompt." else "Cancel selected area"
            }
            root.addView(button, LinearLayout.LayoutParams(overlayDp(68), overlayDp(58)).apply {
                marginStart = overlayDp(5); marginEnd = overlayDp(5)
            })
        }
        action("×", Color.rgb(248, 113, 113), {
            removePromptChoices()
            crop.recycle()
            assistiveBall?.refresh(FocusTimerStore.snapshot(this).active, FocusTimerStore.snapshot(this).phase)
        })
        action("✓", Color.rgb(74, 222, 128), {
            removePromptChoices()
            shareScreenCrop(crop, "Explain the selected part clearly and step by step.")
        }, {
            showPromptMenu(crop)
        })
        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        runCatching {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(root, params)
            promptWindow = root
        }.onFailure { crop.recycle() }
    }

    private fun showPromptMenu(crop: Bitmap) {
        removePromptChoices()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(overlayDp(14), overlayDp(10), overlayDp(14), overlayDp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(17, 23, 37)); cornerRadius = overlayDp(18).toFloat()
                setStroke(overlayDp(2), Color.rgb(129, 140, 248))
            }
        }
        fun add(label: String, prompt: String?) {
            val button = TextView(this).apply {
                text = label; textSize = 14f; setTextColor(Color.WHITE)
                setPadding(overlayDp(14), overlayDp(12), overlayDp(14), overlayDp(12))
                setOnClickListener {
                    removePromptChoices()
                    if (prompt == null) crop.recycle() else shareScreenCrop(crop, prompt)
                }
            }
            root.addView(button, LinearLayout.LayoutParams(overlayDp(230), ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        add("Explain it", "Explain the selected part clearly and step by step.")
        add("Solve it", "Solve the selected question or problem step by step. Show the reasoning.")
        add("Answer only", "Give only the final answer. Do not include an explanation.")
        add("×  Cancel", null)
        val params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        runCatching {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(root, params)
            promptWindow = root
        }.onFailure { crop.recycle() }
    }

    private fun removePromptChoices() {
        promptWindow?.let { runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } }
        promptWindow = null
    }

    private fun shareScreenCrop(crop: Bitmap, prompt: String) {
        runCatching {
            val directory = File(cacheDir, "assistive_captures").apply { mkdirs() }
            val file = File(directory, "screen_question_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
            crop.recycle()
            val uri = FileProvider.getUriForFile(this, "com.devyash.studyapp.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, prompt)
                clipData = android.content.ClipData.newUri(contentResolver, "Selected screen region", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                send.setPackage("com.google.android.googlequicksearchbox")
                startActivity(send)
            } catch (_: Exception) {
                startActivity(Intent.createChooser(send, "Open selected image with Google Search")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            handler.postDelayed({ runCatching { file.delete() } }, 30 * 60_000L)
        }.onFailure {
            runCatching { crop.recycle() }
            Toast.makeText(this, "Could not share the selected image: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun handleAssistiveTimerAction(action: String) {
        val state = FocusTimerStore.snapshot(this)
        when (action) {
            "start" -> {
                if (!state.active) FocusTimerStore.configure(this, mode = "breakcap")
                FocusTimerStore.start(this)
            }
            "toggle_pause" -> if (state.paused) FocusTimerStore.resume(this) else FocusTimerStore.pause(this)
            "break" -> FocusTimerStore.takeBreak(this)
            "unexpected" -> FocusTimerStore.startUnexpected(this)
            "end_unexpected" -> FocusTimerStore.endUnexpected(this, "Unexpected break ended from assistive ball")
            "resume_study" -> FocusTimerStore.resumeStudy(this)
            "finish" -> FocusTimerStore.finish(this, "finish")
            "open_pw" -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.pw.live/"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        syncTimerOverlay()
    }

    private fun syncTimerOverlay() {
        val state = runCatching { FocusTimerStore.snapshot(this) }.getOrNull() ?: return
        if (assistiveBall == null && android.provider.Settings.canDrawOverlays(this)) {
            assistiveBall = AssistiveBallController(
                this,
                onScreenSelect = ::beginScreenSelection,
                onOpenVigil = { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) },
                onOpenStudyBrowser = { startActivity(Intent(this, BrowserActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                onTimerAction = ::handleAssistiveTimerAction
            )
            assistiveBall?.show()
        }
        assistiveBall?.refresh(state.active, if (state.active && state.paused) "paused" else if (state.active) state.phase else "idle",
            kotlin.math.abs(FocusTimerStore.displaySeconds(state)))
        removeTimerFloatingOverlay()
    }

    private fun removeTimerFloatingOverlay() {
        timerOverlayView?.let { view ->
            runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(view) }
        }
        timerOverlayView = null
        timerOverlayClock = null
        timerOverlayPhase = null
    }

    private fun loadBlockerLayers(): List<GateUiLayer> = runCatching {
        val json = org.json.JSONObject(assets.open("gate_layers.json").bufferedReader().use { it.readText() })
        val array = json.getJSONArray("layers")
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            val options = item.optJSONArray("options")
            val choices = if (options == null) emptyList() else (0 until options.length()).map { j ->
                val option = options.getJSONObject(j)
                GateUiOption(option.getString("label"), option.optInt("addSeconds", 0))
            }
            GateUiLayer(item.getString("type"), item.getString("text"), choices)
        }
    }.getOrDefault(emptyList())

    private fun verifyBlockerText(spoken: String) {
        val target = overlayLayers.getOrNull(overlayLayerIndex)?.text.orEmpty()
            .lowercase().split(Regex("\\W+")).filter { it.isNotBlank() }
        val words = spoken.lowercase().split(Regex("\\W+")).filter { it.isNotBlank() }.toMutableList()
        var matched = 0
        target.forEach { word ->
            val at = words.indexOf(word)
            if (at >= 0) { matched++; words.removeAt(at) }
        }
        val percent = if (target.isEmpty()) 0 else matched * 100 / target.size
        overlayStatus = "Match: $percent% (70% required)"
        if (percent >= 70 && !overlaySpeechVerified) {
            overlaySpeechVerified = true
            if (overlayLayers.getOrNull(overlayLayerIndex)?.type == "statement") startBlockerPause()
            else overlayStatus = "Question read. Now select your honest answer."
        }
    }


    private fun listenBlockerPrompt() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            overlayStatus = "Microphone permission is not enabled. Use the text fallback."
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            overlayStatus = "Speech recognition unavailable. Use the text fallback."
            return
        }
        overlaySpeech?.destroy()
        overlaySpeech = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    verifyBlockerText(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
                }
                override fun onError(error: Int) { overlayStatus = "Speech check unavailable. Use the text fallback." }
                override fun onReadyForSpeech(params: Bundle?) { overlayStatus = "Listening…" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag()))
        }
    }

    private fun startBlockerPause() {
        overlayTimer?.let { handler.removeCallbacks(it) }
        overlayCanContinue = false
        val endAt = System.currentTimeMillis() + overlayPauseSeconds * 1000L
        val tick = object : Runnable {
            override fun run() {
                val left = ((endAt - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt()
                overlayPauseLabel = if (left > 0) "Reflection pause: " + left + "s" else "Pause complete."
                if (left > 0) handler.postDelayed(this, 250L) else overlayCanContinue = true
            }
        }
        overlayTimer = tick
        handler.post(tick)
    }

    private fun advanceBlockerLayer() {
        if (overlayTier != 2 || !overlayCanContinue) return
        if (overlayLayerIndex < overlayLayers.lastIndex) {
            overlayLayerIndex++
            overlayTyped = ""
            overlaySpeechVerified = false
            overlayCanContinue = false
            overlayChoiceSelected = false
            overlayPauseLabel = ""
            overlayStatus = "Read the text aloud (70% word match required)."
        } else {
            TierSessionManager.markGateCompleted(this, overlayTarget, overlayTier)
            Toast.makeText(this, "Gate completed. Ten-minute access granted.", Toast.LENGTH_LONG).show()
            removeBlockerOverlay()
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(periodicAudit)
        removeBlockerOverlay()
        removeSelectionOverlay()
        removePromptChoices()
        removeTimerFloatingOverlay()
        assistiveBall?.hide()
        assistiveBall = null
        removeUserChooser()
        UsageTracker.closeAppSession(this)
        UsageTracker.closeSiteSession(this)
        VigilUserSession.clear(this)
        serviceLifecycle.currentState = Lifecycle.State.DESTROYED
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        UsageTracker.closeAppSession(this)
        UsageTracker.closeSiteSession(this)
        super.onDestroy()
    }
}
