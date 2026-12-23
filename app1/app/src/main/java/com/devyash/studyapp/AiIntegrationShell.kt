package com.devyash.studyapp

/**
 * Prompt-building helpers retained for manual copy workflows.
 * Live provider requests are handled by AiRequestExecutor and receive only the
 * exact prompt the user reviewed and explicitly approved. No background upload runs.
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

    fun revisionPrioritiesPrompt(tasks: List<StudyTask>): String = buildString {
        appendLine("Rank revision priorities using only supplied chapters, task status and entered test marks.")
        appendLine("For each priority give evidence, next action and suggested time. Separate missing data from known gaps.")
        appendLine("Do not invent marks, mastery, completed work or syllabus coverage.")
        tasks.forEach { task ->
            appendLine("- " + task.subject + " | " + task.chapter + " | " + task.title + " | " + task.category + " | " + task.status + " | " + task.plannedMinutes + "m | " + (task.testScore?.toString() ?: "no score") + "/" + (task.testMaximum?.toString() ?: "no max"))
        }
    }

    fun followUpPracticePrompt(tasks: List<StudyTask>): String = buildString {
        appendLine("Create a realistic follow-up practice plan from the supplied planner and test records.")
        appendLine("Include warm-up, focused questions, error review and spaced revision. Return suggested planner JSON v1.")
        appendLine("Never mark tasks completed. Label assumptions and keep workload realistic.")
        tasks.forEach { task ->
            appendLine("- " + task.subject + " | " + task.chapter + " | " + task.title + " | " + task.category + " | " + task.status + " | " + task.plannedMinutes + "m | " + (task.testScore?.toString() ?: "n/a") + "/" + (task.testMaximum?.toString() ?: "n/a"))
        }
    }

    fun weeklyCoachPrompt(tasks: List<StudyTask>, usageSummary: String, analyticsSummary: String = ""): String = buildString {
        appendLine("You are Vigil's weekly study coach. Review last-seven-days activity and planner records.")
        appendLine("Review progress, app-switching patterns, planned versus recorded activity, and next week's realistic improvements.")
        appendLine("Recommend revision priorities, follow-up practice, buffer time and a fallback plan.")
        appendLine("Separate measured facts, cautious interpretations and recommendations. App-open time is not proof of learning.")
        appendLine("Never invent missing data, marks, task completion or study hours.")
        appendLine("PLANNER RECORDS:")
        tasks.forEach { task ->
            appendLine("- " + task.title + " | " + task.subject + " | " + task.chapter + " | " + task.category + " | " + task.plannedDate + " | " + task.plannedMinutes + "m | " + task.status + " | " + (task.testScore?.toString() ?: "n/a") + "/" + (task.testMaximum?.toString() ?: "n/a"))
        }
        appendLine("LAST-SEVEN-DAYS DEVICE SUMMARY:")
        appendLine(usageSummary)
        if (analyticsSummary.isNotBlank()) {
            appendLine("DETERMINISTIC REPORT ANALYTICS:")
            appendLine(analyticsSummary)
        }
    }
}


enum class AiWorkload {
    PLANNING,
    COMPLEX_REASONING,
    REVISION_PRIORITIES,
    FOLLOW_UP_PRACTICE,
    WEEKLY_COACH,
    SHORT_TASK,
    SUMMARY,
    NOTIFICATION
}

/** Central routing policy: expensive reasoning is isolated from routine generation. */
object AiProviderRouting {
    /**
     * Provider tier IDs are stable storage IDs:
     * 1 = High capability, 2 = Low cost.
     * Legacy Type 3 notification accounts are read as additional Low-tier fallbacks.
     */
    fun providerTypeFor(workload: AiWorkload): Int = when (workload) {
        AiWorkload.PLANNING,
        AiWorkload.COMPLEX_REASONING,
        AiWorkload.REVISION_PRIORITIES,
        AiWorkload.FOLLOW_UP_PRACTICE,
        AiWorkload.WEEKLY_COACH -> 1
        AiWorkload.SHORT_TASK,
        AiWorkload.SUMMARY,
        AiWorkload.NOTIFICATION -> 2
    }

    fun tierLabel(workload: AiWorkload): String =
        if (providerTypeFor(workload) == 1) "High" else "Low"

    fun tierDescription(workload: AiWorkload): String =
        if (providerTypeFor(workload) == 1) "High-capability AI" else "Low-cost AI"

    fun configured(context: android.content.Context, workload: AiWorkload): Boolean =
        providerAccountsInFallbackOrder(context, workload).isNotEmpty()

    /** Each entry carries its own provider endpoint, model ID and encrypted-at-rest API key. */
    fun providerAccountsInFallbackOrder(context: android.content.Context, workload: AiWorkload): List<ProviderAccount> =
        VigilSettingsStore.providerAccounts(context, providerTypeFor(workload))
            .filter { it.endpoint.isNotBlank() && it.model.isNotBlank() && it.apiKey.isNotBlank() }

    /** Backward-compatible key-only view. New executors should use providerAccountsInFallbackOrder. */
    fun apiKeysInFallbackOrder(context: android.content.Context, workload: AiWorkload): List<String> =
        providerAccountsInFallbackOrder(context, workload).map { it.apiKey }

    /**
     * Shared retry policy for a connected provider executor. Only confirmed quota/rate-limit
     * failures should be wrapped in ProviderLimitException; authentication and request errors
     * must be surfaced instead of silently consuming every saved key.
     */
    fun <T> withProviderFallback(
        accounts: List<ProviderAccount>,
        request: (ProviderAccount) -> T
    ): T {
        require(accounts.isNotEmpty()) { "No complete provider configurations are available for this type." }
        var lastLimit: ProviderLimitException? = null
        for (account in accounts) {
            try {
                return request(account)
            } catch (error: ProviderLimitException) {
                lastLimit = error
            }
        }
        throw lastLimit ?: ProviderLimitException("All configured providers reached their limits.")
    }

    /** Legacy helper retained for older call sites. */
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
