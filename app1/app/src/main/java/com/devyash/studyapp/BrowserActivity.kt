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
          const deny = /gaming|gameplay|bgmi|free fire|minecraft|gta ?[v5]|pubg|fortnite|valorant|reaction|roast|prank|funny moments|comedy|challenge video|daily vlog|meme|music video|dance video|trolling|stream highlights|speedrun|celebrity gossip|unboxing|car review|celebrity|fan edit/i;
          const allow = /class ?(9|10|11|12)|jee|neet|ncert|physics wallah|jee wallah|neet wallah|pw vidyapeeth|alakh pandey|physics|chemistry|mathematics|maths|biology|lecture|chapter|concept|pyq|previous year question|question practice|solution|derivation|formula|revision|mock test|board exam|cbse|tutorial|course|study|school|engineering|medical entrance/i;
          const shortSelectors = [
            "ytd-reel-shelf-renderer","ytd-rich-shelf-renderer[is-shorts]",
            "ytd-guide-entry-renderer:has(a[href^='/shorts'])",
            "ytd-mini-guide-entry-renderer:has(a[href^='/shorts'])",
            "ytd-pivot-bar-item-renderer:has(a[href^='/shorts'])",
            "ytd-guide-entry-renderer a[title='Shorts']",
            "ytd-mini-guide-entry-renderer a[aria-label='Shorts']",
            "a[href^='/shorts']"
          ];
          const hide = el => { if (el && el.style) el.style.setProperty("display","none","important"); };
          const isShortsLink = el => {
            const a = el?.closest?.("a[href]") || el;
            const href = a?.getAttribute?.("href") || "";
            const label = ((a?.getAttribute?.("aria-label") || a?.getAttribute?.("title") || a?.innerText || "")).trim().toLowerCase();
            return href.startsWith("/shorts") || label === "shorts";
          };
          const hideShortsNav = () => {
            shortSelectors.forEach(s => { try { document.querySelectorAll(s).forEach(hide); } catch (_) {} });
            document.querySelectorAll("a[href],button,[role='tab']").forEach(el => {
              if (!isShortsLink(el)) return;
              hide(el.closest("ytd-mini-guide-entry-renderer,ytd-guide-entry-renderer,ytd-pivot-bar-item-renderer,tp-yt-paper-tab,yt-tab-shape") || el);
            });
          };
          const inspect = card => {
            if (!card) return;
            const titleNode = card.querySelector("#video-title, a#video-title-link, h3 a, yt-formatted-string#video-title");
            const title = (titleNode?.textContent || titleNode?.getAttribute("aria-label") || card.getAttribute("aria-label") || "").trim().slice(0, 500);
            if (!title) return;
            const channel = (card.querySelector("#channel-name, ytd-channel-name, .ytd-channel-name")?.textContent || "").trim().slice(0, 180);
            const text = title + " " + channel;
            const allowedChannel = /physics wallah|jee wallah|neet wallah|pw vidyapeeth|alakh pandey/i.test(channel);
            if (deny.test(title) || (!allowedChannel && !allow.test(title))) hide(card);
            else { card.style.removeProperty("display"); card.style.removeProperty("visibility"); }
          };
          const prune = () => {
            hideShortsNav();
            document.querySelectorAll("ytd-video-renderer,ytd-rich-item-renderer,ytd-compact-video-renderer,ytd-grid-video-renderer,ytd-playlist-renderer,ytd-rich-grid-media,ytd-playlist-panel-video-renderer,ytd-reel-item-renderer").forEach(inspect);
            const path = location.pathname;
            if (path.startsWith("/shorts/")) {
              history.replaceState(null,"","/");
              document.querySelector("ytd-app")?.scrollTo(0,0);
            }
            const title = document.querySelector("h1.ytd-watch-metadata")?.innerText?.trim() || "";
            const channel = (document.querySelector("#owner #channel-name, ytd-watch-metadata ytd-channel-name")?.textContent || "").trim();
            const player = document.querySelector("#player");
            const blocked = !!title && (deny.test(title) || (!/physics wallah|jee wallah|neet wallah|pw vidyapeeth|alakh pandey/i.test(channel) && !allow.test(title)));
            if (player) { player.style.visibility = blocked ? "hidden" : ""; player.style.pointerEvents = blocked ? "none" : ""; }
            document.getElementById("vigil-study-block")?.remove();
            if (path.startsWith("/watch") && blocked) {
              let notice = document.createElement("div");
              notice.id = "vigil-study-block";
              notice.textContent = "This video does not match the educational viewing rules.";
              notice.style.cssText = "position:fixed;z-index:999999;inset:18% 8%;display:grid;place-items:center;background:#111827;color:white;border:2px solid #818cf8;border-radius:22px;padding:28px;text-align:center;font:600 18px sans-serif";
              document.body.appendChild(notice);
            }
          };
          document.addEventListener("click", event => {
            const target = event.target?.closest?.("a[href],button,[role='tab']");
            if (isShortsLink(target)) {
              event.preventDefault(); event.stopPropagation(); event.stopImmediatePropagation();
              history.replaceState(null,"","/");
              schedule();
            }
          }, true);
          let scheduled = false;
          const schedule = () => { if (scheduled) return; scheduled = true; setTimeout(() => { scheduled = false; prune(); }, 160); };
          prune();
          new MutationObserver(schedule).observe(document.documentElement,{childList:true,subtree:true,characterData:true,attributes:true,attributeFilter:["href","aria-label","title"]});
          window.addEventListener("yt-navigate-start",schedule);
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
