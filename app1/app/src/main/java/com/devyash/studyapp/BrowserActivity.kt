package com.devyash.studyapp

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf

class BrowserActivity : SingleWindowActivity() {
    private lateinit var web: WebView
    private val address = mutableStateOf("https://www.mathongo.com")
    private var darkTheme = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UsageTracker.closeSiteSession(this)
        darkTheme = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
        applySystemBars()
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
                    !checkUrl(request?.url?.toString().orEmpty())

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    address.value = url.orEmpty()
                    val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty() }.getOrDefault("")
                    if (host.isNotBlank()) UsageTracker.website(this@BrowserActivity, host, packageName)
                }
            }
        }
        setContent {
            VigilAtelierTheme(darkTheme) {
                StudyBrowserScreen(
                    web = web,
                    initialUrl = address.value,
                    onUrlChange = { address.value = it },
                    onNavigate = ::navigate,
                    onBack = { finish() }
                )
            }
        }
        navigate("https://www.mathongo.com")
    }

    private fun applySystemBars() {
        window.statusBarColor = android.graphics.Color.parseColor(if (darkTheme) "#13100D" else "#F4EFE6")
        window.navigationBarColor = android.graphics.Color.parseColor(if (darkTheme) "#13100D" else "#F4EFE6")
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (darkTheme) 0 else
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    private fun navigate(raw: String) {
        var url = raw.trim()
        if (!url.contains("://")) url = "https://$url"
        if (!checkUrl(url)) return
        address.value = url
        web.loadUrl(url)
    }

    private fun checkUrl(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        val host = SitePolicy.normalize(uri.host.orEmpty())
        if (host.isBlank()) return false
        val youtube = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
        if (youtube) {
            val path = uri.path.orEmpty()
            if (path.startsWith("/shorts") || path == "/" || path.startsWith("/feed") ||
                path.startsWith("/results") || path.startsWith("/@") || path.startsWith("/channel/")
            ) {
                Toast.makeText(this, "YouTube Shorts, feeds, search and channel browsing are blocked.", Toast.LENGTH_LONG).show()
                return false
            }
            val source = runCatching { Uri.parse(web.url.orEmpty()).host.orEmpty() }.getOrDefault("")
            val fromStudy = SitePolicy.isStudy(SitePolicy.normalize(source))
            return (path == "/watch" || host == "youtu.be") && fromStudy
        }
        if (SitePolicy.isBlocked(this, host)) {
            Toast.makeText(this, "This distracting site is blocked.", Toast.LENGTH_LONG).show()
            return false
        }
        if (!SitePolicy.isStudy(host)) {
            Toast.makeText(this, "This browser is limited to approved study websites.", Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }

    override fun onPause() {
        UsageTracker.closeSiteSession(this)
        super.onPause()
    }

    @Deprecated("Deprecated by Android; retained for minSdk 26 compatibility")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
