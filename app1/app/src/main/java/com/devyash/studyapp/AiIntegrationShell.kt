package com.devyash.studyapp

/**
 * Provider boundary for a future opt-in AI integration.
 * Implementations must receive only the prompt/context explicitly approved by the user.
 * Stage 2 intentionally ships with no network provider and no automatic data upload.
 */
interface VigilAiProvider {
    val displayName: String
    fun generate(prompt: String): String
}

object AiIntegrationShell {
    fun plannerPrompt(tasks: List<StudyTask>): String = buildString {
        appendLine("You are a study-planning assistant. Suggest a realistic plan; do not claim tasks are complete.")
        appendLine("Return planner JSON using version 1 and the schema in AI_BACKLOG_SCHEMA.md.")
        appendLine("Current backlog:")
        tasks.forEach {
            appendLine("- ${it.title} | ${it.subject} | ${it.category} | ${it.plannedDate} | ${it.plannedMinutes} min | ${it.status}")
        }
    }

    fun localUsagePrompt(summary: String): String = buildString {
        appendLine("Summarise this user-selected device-usage summary constructively.")
        appendLine("Do not infer personal traits or invent activity. Highlight only visible patterns.")
        appendLine(summary)
    }
}


enum class AiWorkload {
    PLANNING,
    COMPLEX_REASONING,
    SHORT_TASK,
    SUMMARY,
    NOTIFICATION
}

/** Central routing policy: expensive reasoning is isolated from routine generation. */
object AiProviderRouting {
    fun providerTypeFor(workload: AiWorkload): Int = when (workload) {
        AiWorkload.PLANNING, AiWorkload.COMPLEX_REASONING -> 1
        AiWorkload.SHORT_TASK, AiWorkload.SUMMARY -> 2
        AiWorkload.NOTIFICATION -> 3
    }

    fun configured(context: android.content.Context, workload: AiWorkload): Boolean {
        val type = providerTypeFor(workload)
        return VigilSettingsStore.providerKeys(context, type).isNotEmpty() &&
            VigilSettingsStore.providerModel(context, type).isNotBlank()
    }

    /** Keys are returned in the exact order in which the request executor should try them. */
    fun apiKeysInFallbackOrder(context: android.content.Context, workload: AiWorkload): List<String> =
        VigilSettingsStore.providerKeys(context, providerTypeFor(workload))

    /**
     * Shared retry policy for a connected provider executor. Only confirmed quota/rate-limit
     * failures should be wrapped in ProviderLimitException; authentication and request errors
     * must be surfaced instead of silently consuming every saved key.
     */
    fun <T> withApiKeyFallback(keys: List<String>, request: (String) -> T): T {
        require(keys.isNotEmpty()) { "No API keys are configured for this provider type." }
        var lastLimit: ProviderLimitException? = null
        for (key in keys) {
            try {
                return request(key)
            } catch (error: ProviderLimitException) {
                lastLimit = error
            }
        }
        throw lastLimit ?: ProviderLimitException("All configured API keys reached their limits.")
    }
}

class ProviderLimitException(message: String) : Exception(message)
