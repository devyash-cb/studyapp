package com.devyash.studyapp

import android.app.Activity
import android.os.Bundle
import android.webkit.*
import android.widget.*
import android.graphics.Bitmap
import android.content.Intent
import android.net.Uri

class BrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0B1020.toInt())
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        address = EditText(this).apply {
            hint = "Study website address"
            setSingleLine(true)
            setTextColor(-1)
            setHintTextColor(0xFF9AA4B2.toInt())
        }
        bar.addView(address, LinearLayout.LayoutParams(0, 52, 1f))
        bar.addView(Button(this).apply {
            text = "Go"
            setOnClickListener { navigate(address.text.toString()) }
        })
        root.addView(bar)

        val sites = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            "MathonGo" to "https://www.mathongo.com",
            "Quizrr" to "https://quizrr.in",
            "PW" to "https://www.pw.live",
            "Allen" to "https://www.allen.in",
            "Unacademy" to "https://unacademy.com"
        ).forEach { (name, url) ->
            sites.addView(Button(this).apply {
                text = name
                textSize = 10f
                setOnClickListener { navigate(url) }
            })
        }
        root.addView(sites)

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean = !checkUrl(request?.url?.toString().orEmpty())

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                address.setText(url.orEmpty())
                val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty() }.getOrDefault("")
                if (host.isNotBlank()) UsageTracker.website(this@BrowserActivity, host, packageName)
            }
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        navigate("https://www.mathongo.com")
    }

    private fun navigate(raw: String) {
        var url = raw.trim()
        if (!url.contains("://")) url = "https://$url"
        if (!checkUrl(url)) return
        address.setText(url)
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

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
