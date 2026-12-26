package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Explicit, user-triggered provider requests. No background scheduling or automatic upload. */
object AiRequestExecutor {

    /** User-selected PDF is processed in memory only; no local copy or extracted content is retained. */
    fun analyzeTestPdf(context: Context, prompt: String, pdfBytes: ByteArray): String {
        require(prompt.isNotBlank()) { "The analysis instructions are missing." }
        require(pdfBytes.isNotEmpty() && pdfBytes.size <= 15 * 1024 * 1024) {
            "Choose a non-empty PDF smaller than 15 MB."
        }
        val accounts = AiProviderRouting.providerAccountsInFallbackOrder(context, AiWorkload.COMPLEX_REASONING)
            .filter { it.endpoint.contains("generativelanguage.googleapis.com", true) }
        require(accounts.isNotEmpty()) {
            "PDF analysis requires a configured Gemini API account in the High-capability provider tier."
        }
        StudyEventLedger.record(context, "test_pdf_analysis_started", JSONObject().put("bytes", pdfBytes.size))
        return try {
            AiKnowledgeBase.execute(context, prompt) { stagedPrompt ->
                AiProviderRouting.withProviderFallback(accounts) { account ->
                    requestGeminiPdf(context, account, stagedPrompt, pdfBytes)
                }
            }.also {
                StudyEventLedger.record(context, "test_pdf_analysis_succeeded", JSONObject().put("bytes", pdfBytes.size))
            }
        } catch (error: Exception) {
            StudyEventLedger.record(context, "test_pdf_analysis_failed", JSONObject().put("errorType", error.javaClass.simpleName))
            throw error
        }
    }

    /** User-selected doubt image is sent to High-tier Gemini in memory only. */
    fun analyzeImage(context: Context, prompt: String, imageBytes: ByteArray, mimeType: String): String {
        require(prompt.isNotBlank()) { "The analysis instructions are missing." }
        require(imageBytes.isNotEmpty() && imageBytes.size <= 15 * 1024 * 1024) {
            "Choose a non-empty image smaller than 15 MB."
        }
        require(mimeType.startsWith("image/")) { "The selected attachment is not an image." }
        val accounts = AiProviderRouting.providerAccountsInFallbackOrder(context, AiWorkload.COMPLEX_REASONING)
            .filter { it.endpoint.contains("generativelanguage.googleapis.com", true) }
        require(accounts.isNotEmpty()) { "Image analysis requires a configured Gemini API account in the High-capability provider tier." }
        return AiKnowledgeBase.execute(context, prompt) { stagedPrompt ->
            AiProviderRouting.withProviderFallback(accounts) { account ->
                requestGeminiImage(context, account, stagedPrompt, imageBytes, mimeType)
            }
        }
    }

    private fun requestGeminiImage(context: Context, account: ProviderAccount, prompt: String, bytes: ByteArray, mimeType: String): String {
        require(account.model.isNotBlank() && account.apiKey.isNotBlank()) { "Gemini provider is missing its model or API key." }
        val endpoint = account.endpoint.trim().trimEnd('/')
        require(endpoint.startsWith("https://", true)) { "Provider endpoints must use HTTPS." }
        val model = account.model.removePrefix("models/")
        val url = if (endpoint.contains("/models/", true) && endpoint.contains(":generateContent", true)) {
            "${endpoint}?key=${URLEncoder.encode(account.apiKey, "UTF-8")}"
        } else "${endpoint}/models/${model}:generateContent?key=${URLEncoder.encode(account.apiKey, "UTF-8")}"
        val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        val parts = JSONArray().put(JSONObject().put("text", prompt))
            .put(JSONObject().put("inline_data", JSONObject().put("mime_type", mimeType).put("data", encoded)))
        val payload = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", JSONObject().put("temperature", 0.1).put("maxOutputTokens", 5000))
        val response = post(url, "", payload.toString(), true)
        AiUsageStore.record(context, account, response.optJSONObject("usageMetadata"), true)
        val outputParts = response.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: error("Gemini returned no image analysis content.")
        val output = (0 until outputParts.length()).mapNotNull { i ->
            outputParts.optJSONObject(i)?.optString("text")?.takeIf { it.isNotBlank() }
        }.joinToString("\n").trim()
        return output.takeIf { it.isNotBlank() } ?: error("Gemini returned an empty image analysis.")
    }

    private fun requestGeminiPdf(context: Context, account: ProviderAccount, prompt: String, pdfBytes: ByteArray): String {
        require(account.model.isNotBlank() && account.apiKey.isNotBlank()) { "Gemini provider is missing its model or API key." }
        val endpoint = account.endpoint.trim().trimEnd('/')
        require(endpoint.startsWith("https://", true)) { "Provider endpoints must use HTTPS." }
        val model = account.model.removePrefix("models/")
        val url = if (endpoint.contains("/models/", true) && endpoint.contains(":generateContent", true)) {
            "${endpoint}?key=${URLEncoder.encode(account.apiKey, "UTF-8")}"
        } else {
            "${endpoint}/models/${model}:generateContent?key=${URLEncoder.encode(account.apiKey, "UTF-8")}"
        }
        val encoded = android.util.Base64.encodeToString(pdfBytes, android.util.Base64.NO_WRAP)
        val parts = JSONArray()
            .put(JSONObject().put("text", prompt))
            .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "application/pdf").put("data", encoded)))
        val payload = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", JSONObject().put("temperature", 0.1).put("maxOutputTokens", 5000))
        val response = post(url, "", payload.toString(), true)
        AiUsageStore.record(context, account, response.optJSONObject("usageMetadata"), true)
        val candidates = response.optJSONArray("candidates") ?: error("Gemini returned no candidates.")
        val content = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: error("Gemini returned no analysis content.")
        val output = (0 until content.length()).mapNotNull { i ->
            content.optJSONObject(i)?.optString("text")?.takeIf { it.isNotBlank() }
        }.joinToString("\n").trim()
        return output.takeIf { it.isNotBlank() } ?: error("Gemini returned an empty analysis.")
    }

    fun generate(context: Context, workload: AiWorkload, prompt: String, tierOverride: Int? = null): String {
        require(prompt.isNotBlank()) { "There is no study data to send." }
        require(tierOverride == null || tierOverride in 1..2) { "Unknown AI model tier override." }
        val accounts = if (tierOverride == null) {
            AiProviderRouting.providerAccountsInFallbackOrder(context, workload)
        } else VigilSettingsStore.providerAccounts(context, tierOverride).filter {
            it.endpoint.isNotBlank() && it.model.isNotBlank() && it.apiKey.isNotBlank()
        }
        val selectedTier = tierOverride ?: AiProviderRouting.providerTypeFor(workload)
        require(accounts.isNotEmpty()) {
            "No complete ${if (selectedTier == 1) "High" else "Low"}-tier provider is configured. Add an HTTPS endpoint, model and API key in Settings."
        }
        StudyEventLedger.record(context, "ai_request_started", org.json.JSONObject()
            .put("workload", workload.name).put("tier", if (selectedTier == 1) "High" else "Low"))
        return try {
            AiKnowledgeBase.execute(context, prompt) { stagedPrompt ->
                AiProviderRouting.withProviderFallback(accounts) { account -> request(context, account, stagedPrompt) }
            }
                .also {
                    StudyEventLedger.record(context, "ai_request_succeeded", org.json.JSONObject()
                        .put("workload", workload.name).put("tier", if (selectedTier == 1) "High" else "Low"))
                }
        } catch (error: Exception) {
            StudyEventLedger.record(context, "ai_request_failed", org.json.JSONObject()
                .put("workload", workload.name).put("tier", if (selectedTier == 1) "High" else "Low")
                .put("errorType", error.javaClass.simpleName))
            throw error
        }
    }

    private fun request(context: Context, account: ProviderAccount, prompt: String): String {
        val endpoint = account.endpoint.trim().trimEnd('/')
        require(endpoint.startsWith("https://", ignoreCase = true)) { "Provider endpoints must use HTTPS." }
        require(account.model.isNotBlank() && account.apiKey.isNotBlank()) {
            "Provider entry is missing its model or API key."
        }
        return when {
            endpoint.contains("generativelanguage.googleapis.com", ignoreCase = true) -> requestGemini(context, endpoint, account, prompt)
            endpoint.contains("api.cohere.com", ignoreCase = true) -> requestCohere(context, endpoint, account, prompt)
            else -> requestOpenAiCompatible(context, endpoint, account, prompt)
        }
    }

    private fun requestOpenAiCompatible(context: Context, endpoint: String, account: ProviderAccount, prompt: String): String {
        val url = if (endpoint.endsWith("/chat/completions", true)) endpoint else "$endpoint/chat/completions"
        val payload = JSONObject()
            .put("model", account.model)
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content",
                    "You are a careful study assistant. Be accurate, distinguish evidence from assumptions, and never invent marks or completed work."))
                .put(JSONObject().put("role", "user").put("content", prompt)))
            .put("temperature", 0.25)
            .put("max_tokens", 2200)
        val response = post(url, account.apiKey, payload.toString(), false)
        AiUsageStore.record(context, account, response.optJSONObject("usage"), false)
        val choices = response.optJSONArray("choices") ?: error("The provider response did not contain choices.")
        val message = choices.optJSONObject(0)?.optJSONObject("message")
            ?: error("The provider response did not contain a message.")
        val content = message.opt("content")
        val output = when (content) {
            is String -> content
            is JSONArray -> (0 until content.length()).mapNotNull { i ->
                content.optJSONObject(i)?.optString("text")?.takeIf { it.isNotBlank() }
            }.joinToString("\n")
            else -> ""
        }.trim()
        return output.takeIf { it.isNotBlank() } ?: error("The provider returned an empty response.")
    }

    private fun requestCohere(context: Context, endpoint: String, account: ProviderAccount, prompt: String): String {
        val url = if (endpoint.endsWith("/v2/chat", true)) endpoint else "${endpoint.trimEnd('/')}/v2/chat"
        val payload = JSONObject().put("model", account.model)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
            .put("temperature", 0.25)
        val response = post(url, account.apiKey, payload.toString(), false)
        val usage = response.optJSONObject("usage") ?: JSONObject()
        val tokens = usage.optJSONObject("tokens") ?: usage.optJSONObject("billed_units") ?: JSONObject()
        val normalizedUsage = JSONObject()
            .put("prompt_tokens", tokens.optLong("input_tokens", -1L))
            .put("completion_tokens", tokens.optLong("output_tokens", -1L))
            .put("total_tokens", tokens.optLong("input_tokens", 0L) + tokens.optLong("output_tokens", 0L))
        AiUsageStore.record(context, account, normalizedUsage, false)
        val content = response.optJSONObject("message")?.optJSONArray("content")
            ?: error("Cohere returned no message content.")
        val output = (0 until content.length()).mapNotNull { i ->
            content.optJSONObject(i)?.takeIf { it.optString("type") == "text" }?.optString("text")?.takeIf { it.isNotBlank() }
        }.joinToString("\n").trim()
        return output.takeIf { it.isNotBlank() } ?: error("Cohere returned an empty response.")
    }

    private fun requestGemini(context: Context, endpoint: String, account: ProviderAccount, prompt: String): String {
        val model = account.model.removePrefix("models/")
        val url = if (endpoint.contains("/models/", true) && endpoint.contains(":generateContent", true)) {
            "$endpoint?key=${URLEncoder.encode(account.apiKey, "UTF-8")}"
        } else {
            "$endpoint/models/$model:generateContent?key=${URLEncoder.encode(account.apiKey, "UTF-8")}"
        }
        val payload = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("temperature", 0.25).put("maxOutputTokens", 2200))
        val response = post(url, "", payload.toString(), true)
        AiUsageStore.record(context, account, response.optJSONObject("usageMetadata"), true)
        val candidates = response.optJSONArray("candidates") ?: error("Gemini returned no candidates.")
        val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: error("Gemini returned no text content.")
        val output = (0 until parts.length()).mapNotNull { i ->
            parts.optJSONObject(i)?.optString("text")?.takeIf { it.isNotBlank() }
        }.joinToString("\n").trim()
        return output.takeIf { it.isNotBlank() } ?: error("Gemini returned an empty response.")
    }

    private fun post(url: String, bearerKey: String, body: String, gemini: Boolean): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 75_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (!gemini) setRequestProperty("Authorization", "Bearer $bearerKey")
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status == 429) throw ProviderLimitException("Provider rate/quota limit reached (HTTP 429).")
            if (status !in 200..299) {
                throw IllegalStateException("Provider request failed (HTTP $status): ${responseText.take(700)}")
            }
            return JSONObject(responseText)
        } finally {
            connection.disconnect()
        }
    }
}


data class AiModelUsage(val model: String, val provider: String, val promptTokens: Long?, val outputTokens: Long?, val totalTokens: Long?, val occurredAt: Long)

object AiUsageStore {
    private const val PREFS = "vigil_ai_usage"
    private const val KEY = "records"
    fun record(context: Context, account: ProviderAccount, usage: JSONObject?, gemini: Boolean) {
        val p = context.getSharedPreferences(PREFS, 0)
        val array = runCatching { JSONArray(p.getString(KEY, "[]")) }.getOrDefault(JSONArray())
        val prompt = usage?.let { if (gemini) it.optLong("promptTokenCount", -1L) else it.optLong("prompt_tokens", -1L) } ?: -1L
        val output = usage?.let { if (gemini) it.optLong("candidatesTokenCount", -1L) else it.optLong("completion_tokens", -1L) } ?: -1L
        val total = usage?.let { if (gemini) it.optLong("totalTokenCount", -1L) else it.optLong("total_tokens", -1L) } ?: -1L
        array.put(JSONObject().put("model", account.model).put("provider", account.name)
            .put("promptTokens", if (prompt >= 0) prompt else JSONObject.NULL)
            .put("outputTokens", if (output >= 0) output else JSONObject.NULL)
            .put("totalTokens", if (total >= 0) total else JSONObject.NULL)
            .put("occurredAt", System.currentTimeMillis()))
        while (array.length() > 500) array.remove(0)
        p.edit().putString(KEY, array.toString()).apply()
    }
    fun records(context: Context): List<AiModelUsage> = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString(KEY, "[]"))
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            AiModelUsage(o.optString("model"), o.optString("provider"),
                if (o.isNull("promptTokens")) null else o.optLong("promptTokens"),
                if (o.isNull("outputTokens")) null else o.optLong("outputTokens"),
                if (o.isNull("totalTokens")) null else o.optLong("totalTokens"), o.optLong("occurredAt"))
        }
    }.getOrDefault(emptyList())
}
