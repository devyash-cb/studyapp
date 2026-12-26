package com.devyash.studyapp

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

/** Model-agnostic retrieval: Tier 1 is bundled; Tier 2 is fetched only on an allowlisted text request. */
object AiKnowledgeBase {
    private const val PREFS = "vigil_ai_knowledge"
    private const val MAX_FILE_BYTES = 180 * 1024
    private const val PUBLIC_REPOSITORY = "https://huggingface.co/datasets/devyash-cb/vigil"
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L
    private val tierOneFiles = listOf(
        "ai_knowledge/tier1/00_CORE.md", "ai_knowledge/tier1/01_RETRIEVAL_PROTOCOL.md",
        "ai_knowledge/tier1/02_DATA_POLICY.md", "ai_knowledge/tier1/03_OUTPUT_AND_APPROVAL.md",
        "ai_knowledge/tier1/04_FILE_CATALOGUE.md"
    )
    private val tierTwoFiles = mapOf(
        "chapter_catalogue" to "chapter_catalogue.md",
        "planner_task_schema" to "planner_task_schema.md",
        "syllabus_progress_schema" to "syllabus_progress_schema.md",
        "study_data_dictionary" to "study_data_dictionary.md",
        "test_analysis_reference" to "test_analysis_reference.md",
        "scheduling_rules" to "scheduling_rules.md",
        "backlog_mastery_reference" to "backlog_mastery_reference.md",
        "study_structure_change_schema" to "study_structure_change_schema.md",
        "report_metrics_reference" to "report_metrics_reference.md"
    )
    private val requestPattern = Regex("""<vigil_fetch\s+id=["']([a-z0-9_]+)["']\s*/?>""", RegexOption.IGNORE_CASE)

    fun repositoryUrl(context: Context): String = PUBLIC_REPOSITORY

    fun setRepositoryUrl(context: Context, value: String) {
        require(value.trim().trimEnd('/') == PUBLIC_REPOSITORY) { "The Vigil knowledge repository is fixed by the app." }
    }

    private fun isValidRepositoryUrl(value: String): Boolean = runCatching {
        val url = URL(value)
        val parts = url.path.trim('/').split('/').filter { it.isNotBlank() }
        url.protocol == "https" && url.host.equals("huggingface.co", true) &&
            (parts.size == 2 || (parts.size == 3 && parts[0] == "datasets")) &&
            parts.all { it.matches(Regex("[A-Za-z0-9_.-]+")) }
    }.getOrDefault(false)

    private fun tierOne(context: Context): String = tierOneFiles.mapNotNull { path ->
        runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }.getOrNull()
    }.joinToString("\n\n")

    fun addTierOne(context: Context, prompt: String): String {
        if (prompt.contains("VIGIL TIER 1 KNOWLEDGE (always available):")) return prompt
        return "VIGIL TIER 1 KNOWLEDGE (always available):\n${tierOne(context)}\n\n$prompt"
    }

    fun execute(context: Context, userPrompt: String, send: (String) -> String): String {
        val base = addTierOne(context, "USER REQUEST AND APP CONTEXT:\n$userPrompt")
        var response = send(base)
        repeat(2) {
            val requested = requestPattern.findAll(response).map { it.groupValues[1].lowercase() }
                .distinct().take(3).toList()
            if (requested.isEmpty()) return response
            val docs = requested.mapNotNull { id ->
                val filename = tierTwoFiles[id] ?: return@mapNotNull null
                runCatching { id to fetchTierTwo(context, id, filename) }.getOrNull()
            }
            val previous = requestPattern.replace(response, "").trim()
            if (docs.isEmpty()) {
                return previous + "\n\n[The requested Tier 2 reference could not be retrieved from the built-in Vigil knowledge repository. Check that the file exists under ai_knowledge/tier2/ and that the dataset is public.]"
            }
            val references = docs.joinToString("\n\n") { (id, body) ->
                "BEGIN TIER 2 FILE: $id\n$body\nEND TIER 2 FILE: $id"
            }
            response = send("$base\n\nPREVIOUS MODEL RESPONSE:\n$previous\n\nRETRIEVED TIER 2 REFERENCES:\n$references\n\nContinue the original task using these references. Do not request the same file again.")
        }
        return requestPattern.replace(response, "").trim()
    }

    private fun fetchTierTwo(context: Context, id: String, filename: String): String {
        val repo = repositoryUrl(context)
        require(repo.isNotBlank()) { "Tier 2 Hugging Face repository is not configured." }
        val prefs = context.getSharedPreferences(PREFS, 0)
        val cachedRepo = prefs.getString("cache_repository", "")
        val cachedAt = prefs.getLong("cache_time_$id", 0L)
        val cached = prefs.getString("cache_$id", "")
        if (cachedRepo == repo && cachedAt > 0L && System.currentTimeMillis() - cachedAt < CACHE_TTL_MS && !cached.isNullOrBlank()) return cached
        try {
            val url = URL("$repo/resolve/main/ai_knowledge/tier2/$filename")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15_000; readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "text/plain")
                setRequestProperty("User-Agent", "Vigil-Android/1.0")
            }
            try {
                val status = connection.responseCode
                require(status in 200..299) { "Hugging Face returned HTTP $status for $id." }
                val bytes = connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192); var total = 0
                    while (true) {
                        val count = input.read(buffer); if (count < 0) break
                        total += count
                        require(total <= MAX_FILE_BYTES) { "Tier 2 file $id exceeds the 180 KB limit." }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                val body = bytes.toString(Charsets.UTF_8)
                require(body.isNotBlank() && body.indexOf('\u0000') < 0) { "Tier 2 file $id is empty or invalid text." }
                prefs.edit().putString("cache_repository", repo).putString("cache_$id", body)
                    .putLong("cache_time_$id", System.currentTimeMillis()).apply()
                return body
            } finally { connection.disconnect() }
        } catch (error: Exception) {
            if (id == "study_structure_change_schema") {
                return context.assets.open("ai_knowledge/tier2/$filename").bufferedReader().use { it.readText() }
            }
            throw error
        }
    }
}
