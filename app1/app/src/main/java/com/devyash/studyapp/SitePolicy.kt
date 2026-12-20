package com.devyash.studyapp

import android.content.Context
import org.json.JSONObject

object SitePolicy {
    val builtInBlocked = listOf(
        "youtube.com", "youtu.be", "youtube-nocookie.com", "instagram.com", "tiktok.com", "facebook.com",
        "x.com", "twitter.com", "reddit.com", "snapchat.com", "twitch.tv",
        "pinterest.com", "netflix.com", "primevideo.com", "hotstar.com"
    )
    val studyDomains = listOf(
        "mathongo.com", "quizrr.in", "quizrr.com", "pw.live", "physicswallah.live",
        "pwskills.com", "allen.in", "allen.ac.in", "unacademy.com", "ncert.nic.in",
        "nta.ac.in", "jeemain.nta.nic.in", "byjus.com"
    )
    private const val PREFS = "site_policy"
    private const val BROWSER_PREFS = "vigil_browser_sites"

    fun custom(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, 0).getStringSet("custom", emptySet())?.toSet()
            ?: emptySet()

    fun customEntries(context: Context): List<Pair<String, String>> {
        val labels = runCatching {
            JSONObject(context.getSharedPreferences(PREFS, 0).getString("labels", "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        return custom(context).sorted().map { it to labels.optString(it) }
    }

    fun add(context: Context, domain: String) = add(context, domain, "")

    fun add(context: Context, domain: String, displayName: String) {
        val normalized = normalize(domain)
        if (normalized.isBlank() || isBuiltIn(normalized) || isStudy(normalized)) return
        val prefs = context.getSharedPreferences(PREFS, 0)
        val domains = custom(context).toMutableSet().apply { add(normalized) }
        val labels = runCatching { JSONObject(prefs.getString("labels", "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        val label = displayName.trim().take(80)
        if (label.isBlank()) labels.remove(normalized) else labels.put(normalized, label)
        prefs.edit().putStringSet("custom", domains).putString("labels", labels.toString()).apply()
    }

    fun remove(context: Context, domain: String) {
        val normalized = normalize(domain)
        val prefs = context.getSharedPreferences(PREFS, 0)
        val domains = custom(context).toMutableSet().apply { remove(normalized) }
        val labels = runCatching { JSONObject(prefs.getString("labels", "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        labels.remove(normalized)
        prefs.edit().putStringSet("custom", domains).putString("labels", labels.toString()).apply()
    }

    fun normalize(value: String) = value.trim().lowercase()
        .removePrefix("https://").removePrefix("http://").removePrefix("www.")
        .substringBefore('/').substringBefore(':')

    fun customBrowserSites(context: Context): Set<String> =
        context.getSharedPreferences(BROWSER_PREFS, 0).getStringSet("allowed", emptySet())?.toSet() ?: emptySet()

    fun isBrowserAllowed(context: Context, domain: String): Boolean {
        val normalized = normalize(domain)
        return isStudy(normalized) || customBrowserSites(context).any { normalized == it || normalized.endsWith(".$it") }
    }

    fun addBrowserSite(context: Context, value: String): String? {
        val normalized = normalize(value)
        if (normalized.isBlank() || normalized.contains(" ") || isBuiltIn(normalized) || isBlocked(context, normalized)) return null
        val saved = customBrowserSites(context).toMutableSet().apply { add(normalized) }
        context.getSharedPreferences(BROWSER_PREFS, 0).edit().putStringSet("allowed", saved).apply()
        return normalized
    }

    fun removeBrowserSite(context: Context, domain: String) {
        val saved = customBrowserSites(context).toMutableSet().apply { remove(normalize(domain)) }
        context.getSharedPreferences(BROWSER_PREFS, 0).edit().putStringSet("allowed", saved).apply()
    }

    fun isBuiltIn(domain: String) =
        builtInBlocked.any { domain == it || domain.endsWith(".$it") }

    fun isStudy(domain: String) =
        studyDomains.any { domain == it || domain.endsWith(".$it") }

    fun isBlocked(context: Context, domain: String): Boolean {
        val normalized = normalize(domain)
        return isBuiltIn(normalized) ||
            custom(context).any { normalized == it || normalized.endsWith(".$it") }
    }
}
