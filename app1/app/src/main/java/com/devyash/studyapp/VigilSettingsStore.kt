package com.devyash.studyapp

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class ProviderAccount(
    val name: String = "",
    val endpoint: String = "",
    val model: String = "",
    val apiKey: String = ""
)

/** Local profile and provider configuration. API keys are encrypted with an Android Keystore AES key. */
object VigilSettingsStore {
    private const val PREFS = "vigil_settings"
    private const val KEY_ALIAS = "vigil.provider.keys.v1"
    private const val VERSION = 1

    fun profileName(context: Context): String =
        context.getSharedPreferences(PREFS, 0).getString("profile_name", "").orEmpty()

    fun frictionLayers(context: Context): Int =
        context.getSharedPreferences(PREFS, 0).getInt("friction_layers", 3).coerceIn(1, 30)

    fun frictionPauseSeconds(context: Context): Int =
        context.getSharedPreferences(PREFS, 0).getInt("friction_pause_seconds", 10).coerceIn(1, 60)

    fun setFrictionGate(context: Context, layers: Int, pauseSeconds: Int) {
        require(layers in 1..30 && pauseSeconds in 1..60)
        context.getSharedPreferences(PREFS, 0).edit()
            .putInt("friction_layers", layers)
            .putInt("friction_pause_seconds", pauseSeconds)
            .apply()
    }

    fun dayConcludeMinute(context: Context): Int =
        context.getSharedPreferences(PREFS, 0).getInt("day_conclude_minute", 22 * 60 + 30).coerceIn(0, 1439)

    fun setDayConcludeMinute(context: Context, minute: Int) {
        require(minute in 0..1439)
        context.getSharedPreferences(PREFS, 0).edit().putInt("day_conclude_minute", minute).apply()
    }

    fun setProfileName(context: Context, value: String) {
        context.getSharedPreferences(PREFS, 0).edit()
            .putString("profile_name", value.trim().take(60)).apply()
    }

    fun providerModel(context: Context, type: Int): String =
        context.getSharedPreferences(PREFS, 0).getString("provider_model_$type", "").orEmpty()

    fun setProviderModel(context: Context, type: Int, model: String) {
        if (type !in 1..3) return
        context.getSharedPreferences(PREFS, 0).edit()
            .putString("provider_model_$type", model.trim().take(120)).apply()
    }

    fun providerEndpoint(context: Context, type: Int): String =
        context.getSharedPreferences(PREFS, 0).getString("provider_endpoint_$type", defaultEndpoint(type)).orEmpty()

    fun setProviderEndpoint(context: Context, type: Int, endpoint: String) {
        if (type !in 1..3) return
        context.getSharedPreferences(PREFS, 0).edit()
            .putString("provider_endpoint_$type", endpoint.trim().take(300)).apply()
    }

    fun providerKeys(context: Context, type: Int): List<String> {
        if (type !in 1..3) return emptyList()
        val prefs = context.getSharedPreferences(PREFS, 0)
        val packedList = prefs.getString("provider_keys_$type", null)
        if (packedList != null) {
            return runCatching {
                val array = JSONArray(packedList)
                (0 until array.length()).mapNotNull { index ->
                    decryptProviderKey(array.optString(index)).takeIf { it.isNotBlank() }
                }
            }.getOrDefault(emptyList())
        }
        val legacy = prefs.getString("provider_key_$type", null) ?: return emptyList()
        return decryptProviderKey(legacy).takeIf { it.isNotBlank() }?.let(::listOf) ?: emptyList()
    }

    private fun readProviderAccounts(context: Context, type: Int): List<ProviderAccount> {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val packed = prefs.getString("provider_accounts_$type", null)
        if (packed != null) {
            return runCatching {
                val array = JSONArray(packed)
                (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    ProviderAccount(
                        name = item.optString("name"),
                        endpoint = item.optString("endpoint"),
                        model = item.optString("model"),
                        apiKey = decryptProviderKey(item.optString("key"))
                    )
                }
            }.getOrDefault(emptyList())
        }
        val oldKeys = providerKeys(context, type)
        if (oldKeys.isEmpty()) return emptyList()
        val endpoint = providerEndpoint(context, type)
        val model = providerModel(context, type)
        return oldKeys.mapIndexed { index, key ->
            ProviderAccount(
                name = if (index == 0) "Legacy provider" else "Legacy provider ${index + 1}",
                endpoint = endpoint, model = model, apiKey = key
            )
        }
    }

    fun providerAccounts(context: Context, type: Int): List<ProviderAccount> {
        if (type !in 1..2) return emptyList()
        val primary = readProviderAccounts(context, type)
        if (type != 2 || primary.size >= 10) return primary.take(10)
        val migrated = context.getSharedPreferences(PREFS, 0)
            .getBoolean("legacy_type3_migrated", false)
        if (migrated) return primary.take(10)

        // Type 3 was the old economical/notification tier. Keep its encrypted entries
        // intact and expose them as Low-tier fallback slots until the user saves Low settings.
        val legacyLow = readProviderAccounts(context, 3)
        return (primary + legacyLow).take(10)
    }

    fun setProviderAccounts(context: Context, type: Int, accounts: List<ProviderAccount>) {
        if (type !in 1..2) return
        val cleaned = accounts.take(10).filter {
            it.name.isNotBlank() || it.endpoint.isNotBlank() || it.model.isNotBlank() || it.apiKey.isNotBlank()
        }
        val packed = JSONArray()
        cleaned.forEach { account ->
            packed.put(JSONObject()
                .put("name", account.name.trim().take(80))
                .put("endpoint", account.endpoint.trim().take(300))
                .put("model", account.model.trim().take(120))
                .put("key", if (account.apiKey.isBlank()) "" else encryptProviderKey(account.apiKey.trim())))
        }
        val editor = context.getSharedPreferences(PREFS, 0).edit()
            .putString("provider_accounts_$type", packed.toString())
            .remove("provider_keys_$type")
            .remove("provider_key_$type")
        if (type == 2) editor.putBoolean("legacy_type3_migrated", true)
        editor.apply()
    }

    fun providerKey(context: Context, type: Int): String =
        providerAccounts(context, type).firstOrNull { it.apiKey.isNotBlank() }?.apiKey
            ?: providerKeys(context, type).firstOrNull().orEmpty()

    fun setProviderKey(context: Context, type: Int, key: String) {
        setProviderKeys(context, type, listOf(key))
    }

    fun setProviderKeys(context: Context, type: Int, keys: List<String>) {
        if (type !in 1..2) return
        val cleaned = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
        val packed = JSONArray()
        cleaned.forEach { key -> packed.put(encryptProviderKey(key)) }
        val editor = context.getSharedPreferences(PREFS, 0).edit()
            .putString("provider_keys_$type", packed.toString())
            .remove("provider_key_$type")
        if (type == 2) editor.putBoolean("legacy_type3_migrated", true)
        editor.apply()
    }

    private fun encryptProviderKey(key: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(key.toByteArray(Charsets.UTF_8))
        val packed = byteArrayOf(cipher.iv.size.toByte()) + cipher.iv + encrypted
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun decryptProviderKey(packed: String): String = runCatching {
        val bytes = Base64.decode(packed, Base64.NO_WRAP)
        val ivSize = bytes[0].toInt()
        val iv = bytes.copyOfRange(1, 1 + ivSize)
        val encrypted = bytes.copyOfRange(1 + ivSize, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrDefault("")

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    fun defaultEndpoint(type: Int): String = when (type) {
        1 -> "https://generativelanguage.googleapis.com/v1beta"
        2 -> "https://api.groq.com/openai/v1"
        else -> "https://provider.example/v1"
    }

    /** Export excludes API keys by design. */
    fun exportJson(context: Context): String {
        val providers = JSONArray()
        for (type in 1..2) {
            val accounts = JSONArray()
            providerAccounts(context, type).forEach { account ->
                accounts.put(JSONObject()
                    .put("name", account.name)
                    .put("endpoint", account.endpoint)
                    .put("model", account.model))
            }
            providers.put(JSONObject().put("type", type).put("accounts", accounts))
        }
        val tierWindows = JSONObject()
            .put("tier1Minutes", TierSessionManager.durationMinutes(context, 1))
            .put("tier2Minutes", TierSessionManager.durationMinutes(context, 2))
        val focusTimer = JSONObject()
            .put("focusMinutes", FocusTimerStore.durationMinutes(context, "focus"))
            .put("shortBreakMinutes", FocusTimerStore.durationMinutes(context, "short_break"))
            .put("longBreakMinutes", FocusTimerStore.durationMinutes(context, "long_break"))
        val appTiers = JSONArray()
        AppPolicy.installed(context).forEach { app ->
            appTiers.put(JSONObject().put("package", app.pkg).put("label", app.label).put("tier", app.tier))
        }
        return JSONObject()
            .put("version", VERSION)
            .put("profile", JSONObject().put("name", profileName(context)))
            .put("providers", providers)
            .put("tierWindows", tierWindows)
            .put("focusTimer", focusTimer)
            .put("appTiers", appTiers)
            .put("frictionGate", JSONObject()
                .put("layers", frictionLayers(context))
                .put("pauseSeconds", frictionPauseSeconds(context)))
            .put("dayConcludeMinute", dayConcludeMinute(context))
            .put("theme", context.getSharedPreferences("vigil_appearance", 0)
                .getString("theme", if (context.getSharedPreferences("vigil_appearance", 0).getBoolean("espresso", false)) "obsidian" else "paper"))
            .toString(2)
    }

    fun importJson(context: Context, raw: String) {
        val root = JSONObject(raw)
        require(root.optInt("version", -1) == VERSION) { "Unsupported settings JSON version." }
        val profile = root.optJSONObject("profile")
        profile?.optString("name")?.takeIf { it.isNotBlank() }?.let { setProfileName(context, it) }
        val providers = root.optJSONArray("providers")
        if (providers != null) {
            // Accept legacy three-tier exports. Old Type 3 entries become Low-tier
            // fallbacks, while the combined active Low tier remains capped at 10.
            require(providers.length() <= 3) { "The providers array is invalid." }
            val imported = mutableMapOf(1 to mutableListOf<ProviderAccount>(), 2 to mutableListOf<ProviderAccount>())
            for (i in 0 until providers.length()) {
                val item = providers.getJSONObject(i)
                val oldType = item.optInt("type")
                require(oldType in 1..3) { "Provider type must be 1, 2 or legacy 3." }
                val targetType = if (oldType == 3) 2 else oldType
                val accounts = item.optJSONArray("accounts")
                if (accounts != null) {
                    for (index in 0 until accounts.length()) {
                        if (imported.getValue(targetType).size >= 10) break
                        val account = accounts.getJSONObject(index)
                        imported.getValue(targetType).add(ProviderAccount(
                            name = account.optString("name"),
                            endpoint = account.optString("endpoint"),
                            model = account.optString("model"),
                            apiKey = ""
                        ))
                    }
                } else if (imported.getValue(targetType).size < 10) {
                    imported.getValue(targetType).add(ProviderAccount(
                        name = item.optString("name", "Imported provider"),
                        endpoint = item.optString("endpoint", defaultEndpoint(targetType)),
                        model = item.optString("model"),
                        apiKey = ""
                    ))
                }
            }
            setProviderAccounts(context, 1, imported.getValue(1))
            setProviderAccounts(context, 2, imported.getValue(2))
        }
        val appTiers = root.optJSONArray("appTiers")
        if (appTiers != null) {
            require(appTiers.length() <= 500) { "The appTiers array is too large." }
            for (i in 0 until appTiers.length()) {
                val item = appTiers.getJSONObject(i)
                val pkg = item.optString("package").trim()
                val tier = item.optInt("tier", -1)
                require(pkg.isNotBlank() && tier in 0..3) { "Invalid app tier entry at row ${i + 1}." }
                require(pkg != "com.google.android.youtube" || tier == 3) { "YouTube must remain in Tier 3." }
                AppPolicy.put(context, AppPolicy.Entry(pkg, item.optString("label", pkg), tier))
            }
        }
        root.optJSONObject("tierWindows")?.let { windows ->
            val tier1 = windows.optInt("tier1Minutes", 10)
            val tier2 = windows.optInt("tier2Minutes", 10)
            require(tier1 in listOf(5, 10, 30, 60) && tier2 in listOf(5, 10, 30, 60)) {
                "Tier access windows must be 5, 10, 30 or 60 minutes."
            }
            TierSessionManager.setDurationMinutes(context, 1, tier1)
            TierSessionManager.setDurationMinutes(context, 2, tier2)
        }
        root.optJSONObject("focusTimer")?.let { timer ->
            val focus = timer.optInt("focusMinutes", 25)
            val short = timer.optInt("shortBreakMinutes", 5)
            val long = timer.optInt("longBreakMinutes", 15)
            require(focus in 1..180 && short in 1..60 && long in 1..90) {
                "Invalid Pomodoro durations."
            }
            FocusTimerStore.setDurations(context, focus, short, long)
        }
        root.optJSONObject("frictionGate")?.let { gate ->
            val layers = gate.optInt("layers", frictionLayers(context))
            val pause = gate.optInt("pauseSeconds", frictionPauseSeconds(context))
            setFrictionGate(context, layers, pause)
        }
        if (root.has("dayConcludeMinute")) {
            setDayConcludeMinute(context, root.optInt("dayConcludeMinute", dayConcludeMinute(context)))
        }
        val theme = root.optString("theme")
        if (theme in setOf("obsidian", "paper", "nordic", "matcha", "eink", "espresso")) {
            val normalized = if (theme == "espresso") "obsidian" else theme
            context.getSharedPreferences("vigil_appearance", 0).edit()
                .putString("theme", normalized)
                .putBoolean("espresso", normalized == "obsidian" || normalized == "matcha").apply()
        }
    }
}
