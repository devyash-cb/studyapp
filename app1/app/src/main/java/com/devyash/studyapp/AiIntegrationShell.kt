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
