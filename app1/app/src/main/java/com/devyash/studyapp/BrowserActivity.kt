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
    private val address = mutableStateOf("https://www.youtube.com/")
    private val loading = mutableStateOf(true)
    private var darkTheme = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UsageTracker.closeSiteSession(this)
        darkTheme = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
        applySystemBars()
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loading.value = newProgress < 100
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
                    !checkUrl(request?.url?.toString().orEmpty())

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    address.value = url.orEmpty()
                    loading.value = true
                    val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty() }.getOrDefault("")
                    if (host.isNotBlank()) UsageTracker.website(this@BrowserActivity, host, packageName)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    loading.value = false
                    view?.evaluateJavascript(YOUTUBE_EDUCATION_FILTER, null)
                }
            }
        }
        setContent {
            VigilAtelierTheme(darkTheme) {
                StudyBrowserScreen(
                    web = web,
                    initialUrl = address.value,
                    isLoading = loading.value,
                    onAddressChange = { address.value = it },
                    onRefresh = { web.reload() },
                    onBack = { finish() }
                )
            }
        }
        navigate("https://www.youtube.com/")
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
        val host = uri.host.orEmpty().lowercase()
        val youtube = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" || host.endsWith(".youtu.be")
        if (!youtube) {
            Toast.makeText(this, "Vigil's study browser is for YouTube only. Use Chrome for other study websites.", Toast.LENGTH_SHORT).show()
            return false
        }
        if (uri.path.orEmpty().startsWith("/shorts")) {
            Toast.makeText(this, "YouTube Shorts are hidden in the study browser.", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private val YOUTUBE_EDUCATION_FILTER = """
        (function() {
          const deny = /gaming|gameplay|bgmi|free fire|minecraft|gta 5|gta v|pubg|fortnite|valorant|reaction|roast|prank|funny moments|comedy|challenge video|daily vlog|meme compilation|music video|dance video|trolling|stream highlights|speedrun/i;
          const allow = /class 10|class 11|class 12|jee|neet|ncert|physics wallah|jee wallah|neet wallah|pw vidyapeeth|alakh pandey|physics|chemistry|mathematics|maths|biology|lecture|chapter|concept|pyq|previous year question|question practice|solutions|derivation|formula|revision|mock test|board exam|cbse|tutorial|course|study|school|engineering|medical entrance/i;
          const prune = () => {
            document.querySelectorAll('a[href*="/shorts/"], ytd-reel-shelf-renderer, ytd-rich-shelf-renderer[is-shorts]').forEach(e => e.remove());
            document.querySelectorAll('ytd-video-renderer, ytd-rich-item-renderer, ytd-compact-video-renderer').forEach(card => {
              const title = (card.innerText || '').slice(0, 1200);
              if (deny.test(title) || !allow.test(title)) card.style.display = 'none';
            });
            const title = document.querySelector('h1.ytd-watch-metadata')?.innerText || '';
            if (deny.test(title) || !allow.test(title)) {
              document.body.innerHTML = '<main style="font:16px sans-serif;padding:28px;text-align:center">This video does not match the educational viewing rules. Return to your study browser.</main>';
            }
          };
          prune();
          if (!window.__vigilEducationObserver) {
            window.__vigilEducationObserver = new MutationObserver(prune);
            window.__vigilEducationObserver.observe(document.documentElement, {childList:true,subtree:true});
          }
        })();
    """.trimIndent()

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
