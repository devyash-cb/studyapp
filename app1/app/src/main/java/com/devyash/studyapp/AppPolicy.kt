package com.devyash.studyapp

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import org.json.JSONArray
import org.json.JSONObject

object AppPolicy {
    data class Entry(val pkg: String, val label: String, val tier: Int)

    private const val PREFS = "policy"
    private const val KEY_APPS = "apps"
    private val tierFiles = listOf(
        "tiers/free.json" to 0,
        "tiers/tier_1.json" to 1,
        "tiers/tier_2.json" to 2,
        "tiers/tier_3.json" to 3
    )

    private fun readStored(context: Context): List<Entry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_APPS, null)
        if (raw != null) {
            return runCatching {
                val array = JSONArray(raw)
                (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    Entry(item.getString("pkg"), item.getString("label"), item.getInt("tier"))
                }
            }.getOrDefault(emptyList())
        }

        val seeded = mutableListOf<Entry>()
        tierFiles.forEach { (path, tier) ->
            runCatching {
                val json = context.assets.open(path).bufferedReader().use { it.readText() }
                val packages = JSONArray(json)
                for (i in 0 until packages.length()) {
                    val pkg = packages.getString(i)
                    val label = runCatching {
                        context.packageManager.getApplicationLabel(
                            context.packageManager.getApplicationInfo(pkg, 0)
                        ).toString()
                    }.getOrDefault(pkg)
                    seeded += Entry(pkg, label, tier)
                }
            }
        }
        save(context, seeded)
        return seeded
    }

    private fun isLaunchable(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return false
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        return intent != null && intent.component != null
    }

    /** Defaults remain stored if an app is temporarily absent; only installed launchable apps are shown. */
    fun all(context: Context): List<Entry> {
        val installed = installedPackages(context)
        return readStored(context).filter { it.pkg in installed }
            .sortedBy { it.label.lowercase() }
    }

    fun save(context: Context, entries: List<Entry>) {
        val array = JSONArray()
        entries.distinctBy { it.pkg }.forEach {
            array.put(JSONObject().put("pkg", it.pkg).put("label", it.label).put("tier", it.tier.coerceIn(0, 3)))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_APPS, array.toString()).apply()
    }

    fun tier(context: Context, packageName: String): Int =
        readStored(context).firstOrNull { it.pkg == packageName }?.tier ?: 0

    fun put(context: Context, entry: Entry) {
        save(context, readStored(context).filterNot { it.pkg == entry.pkg } + entry)
    }

    fun end(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getLong("end", 0L)

    fun setEnd(context: Context, value: Long) {
        val old = end(context)
        if (old == 0L || value >= old) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong("end", value).apply()
        }
    }

    fun active(context: Context) = end(context) > System.currentTimeMillis()

    @Suppress("DEPRECATION")
    private fun installedPackages(context: Context): Set<String> {
        val pm = context.packageManager
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .map { it.packageName }
            .filter { isLaunchable(context, it) }
            .toSet()
    }

    @Suppress("DEPRECATION")
    fun installed(context: Context): List<Entry> {
        val pm = context.packageManager
        val configured = readStored(context).associateBy { it.pkg }
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .filter { isLaunchable(context, it.packageName) }
            .map { app ->
                val pkg = app.packageName
                val existing = configured[pkg]
                Entry(
                    pkg = pkg,
                    label = pm.getApplicationLabel(app).toString(),
                    tier = existing?.tier ?: 0
                )
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
