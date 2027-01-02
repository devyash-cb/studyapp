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
        (() => {
          if (window.__vigilStudyFilterInstalled) return;
          window.__vigilStudyFilterInstalled = true;
          const deny = /gaming|gameplay|bgmi|free fire|minecraft|gta ?[v5]|pubg|fortnite|valorant|reaction|roast|prank|funny moments|comedy|challenge video|daily vlog|meme|music video|dance video|trolling|stream highlights|speedrun|celebrity gossip/i;
          const allow = /class ?(9|10|11|12)|jee|neet|ncert|physics wallah|jee wallah|neet wallah|pw vidyapeeth|alakh pandey|physics|chemistry|mathematics|maths|biology|lecture|chapter|concept|pyq|previous year question|question practice|solution|derivation|formula|revision|mock test|board exam|cbse|tutorial|course|study|school|engineering|medical entrance/i;
          const selectors = ["ytd-reel-shelf-renderer","ytd-rich-shelf-renderer[is-shorts]","ytd-guide-entry-renderer a[title*=Shorts]","a[href^=\"/shorts\"]","ytd-mini-guide-entry-renderer a[aria-label*=Shorts]"];
          const hide = el => { if (el && el.style) el.style.setProperty("display","none","important"); };
          const inspect = card => {
            if (!card || card.dataset.vigilChecked === "1") return;
            const title = (card.innerText || card.getAttribute("aria-label") || "").slice(0, 1600);
            if (!title.trim()) return;
            card.dataset.vigilChecked = "1";
            if (deny.test(title) || !allow.test(title)) hide(card);
          };
          const prune = () => {
            selectors.forEach(s => document.querySelectorAll(s).forEach(hide));
            document.querySelectorAll("ytd-video-renderer,ytd-rich-item-renderer,ytd-compact-video-renderer,ytd-grid-video-renderer,ytd-playlist-renderer").forEach(inspect);
            const path = location.pathname;
            if (path.startsWith("/shorts/")) {
              history.replaceState(null,"","/");
              document.querySelector("ytd-app")?.scrollTo(0,0);
            }
            const title = document.querySelector("h1.ytd-watch-metadata")?.innerText || "";
            const player = document.querySelector("#player");
            if (player) { player.style.visibility = ""; player.style.pointerEvents = ""; }
            document.getElementById("vigil-study-block")?.remove();
            if (path.startsWith("/watch") && title && (deny.test(title) || !allow.test(title))) {
              if (player) { player.style.visibility = "hidden"; player.style.pointerEvents = "none"; }
              let notice = document.getElementById("vigil-study-block");
              if (!notice) { notice = document.createElement("div"); notice.id = "vigil-study-block"; notice.textContent = "This video does not match the educational viewing rules."; notice.style.cssText = "position:fixed;z-index:999999;inset:18% 8%;display:grid;place-items:center;background:#111827;color:white;border:2px solid #818cf8;border-radius:22px;padding:28px;text-align:center;font:600 18px sans-serif"; document.body.appendChild(notice); }
            }
          };
          let scheduled = false;
          const schedule = () => { if (scheduled) return; scheduled = true; setTimeout(() => { scheduled = false; prune(); }, 180); };
          prune();
          new MutationObserver(schedule).observe(document.documentElement,{childList:true,subtree:true});
          window.addEventListener("yt-navigate-finish",schedule);
          window.addEventListener("popstate",schedule);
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
