package com.devyash.studyapp

import android.content.Context

/** Model-agnostic retrieval from Markdown files bundled in the APK. */
object AiKnowledgeBase {
    private const val MAX_FILE_BYTES = 180 * 1024
    private val tierOneFiles = listOf(
        "ai_knowledge/tier1/00_CORE.md",
        "ai_knowledge/tier1/01_RETRIEVAL_PROTOCOL.md",
        "ai_knowledge/tier1/02_DATA_POLICY.md",
        "ai_knowledge/tier1/03_OUTPUT_AND_APPROVAL.md",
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
    private val automationFiles = mapOf(
        "daily" to "daily_report.md",
        "next_day_plan" to "next_day_plan.md",
        "weekly" to "weekly_report.md",
        "monthly" to "monthly_report.md"
    )
    private val requestPattern = Regex("<vigil_fetch\\s+id=[\"']([a-z0-9_]+)[\"']\\s*/?>", RegexOption.IGNORE_CASE)

    private fun readAsset(context: Context, path: String): String {
        val bytes = context.assets.open(path).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_FILE_BYTES) { "Bundled AI knowledge file exceeds the size limit: $path" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        val body = bytes.toString(Charsets.UTF_8)
        require(body.isNotBlank() && body.none { it.code == 0 }) { "Bundled AI knowledge file is empty or invalid: $path" }
        return body
    }

    private fun tierOne(context: Context): String =
        tierOneFiles.joinToString("\n\n") { readAsset(context, it) }

    fun addTierOne(context: Context, prompt: String): String {
        if (prompt.contains("VIGIL TIER 1 KNOWLEDGE (always available):")) return prompt
        return "VIGIL TIER 1 KNOWLEDGE (always available):\n${tierOne(context)}\n\n$prompt"
    }

    fun automationPrompt(context: Context, period: String): String {
        val filename = automationFiles[period] ?: error("Unknown Vigil automation type: $period")
        return readAsset(context, "ai_knowledge/automations/$filename")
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
                runCatching { id to readAsset(context, "ai_knowledge/tier2/$filename") }.getOrNull()
            }
            val previous = requestPattern.replace(response, "").trim()
            if (docs.isEmpty()) {
                return previous + "\n\n[The requested Tier 2 reference is missing from this app build. Check bundled ai_knowledge/tier2 assets.]"
            }
            val references = docs.joinToString("\n\n") { (id, body) ->
                "BEGIN TIER 2 FILE: $id\n$body\nEND TIER 2 FILE: $id"
            }
            response = send("$base\n\nPREVIOUS MODEL RESPONSE:\n$previous\n\nRETRIEVED TIER 2 REFERENCES:\n$references\n\nContinue the original task using these references. Do not request the same file again.")
        }
        return requestPattern.replace(response, "").trim()
    }
}