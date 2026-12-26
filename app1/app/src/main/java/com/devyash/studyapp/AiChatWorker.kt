package com.devyash.studyapp

import android.content.Context
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import org.json.JSONObject
import java.util.UUID

/** Durable local queue for user-triggered AI Coach requests. The prompt and attachment URI stay on-device. */
object AiChatBackgroundJobs {
    private const val PREFS = "vigil_ai_chat_jobs"
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, 0)

    fun enqueue(
        context: Context,
        conversationId: String,
        prompt: String,
        workload: AiWorkload,
        tierOverride: Int?,
        attachmentUri: String?,
        mimeType: String
    ): String {
        val id = UUID.randomUUID().toString()
        val payload = JSONObject()
            .put("conversationId", conversationId)
            .put("prompt", prompt)
            .put("workload", workload.name)
            .put("tierOverride", tierOverride ?: JSONObject.NULL)
            .put("attachmentUri", attachmentUri ?: JSONObject.NULL)
            .put("mimeType", mimeType)
        prefs(context).edit()
            .putString("payload_$id", payload.toString())
            .putString("active_$conversationId", id)
            .putString("state_$id", "queued")
            .apply()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val work = OneTimeWorkRequest.Builder(AiChatWorker::class.java)
            .setInputData(workDataOf("job_id" to id))
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("vigil-ai-chat-$id", ExistingWorkPolicy.KEEP, work)
        return id
    }

    internal fun payload(context: Context, id: String): JSONObject? =
        runCatching { prefs(context).getString("payload_$id", null)?.let(::JSONObject) }.getOrNull()

    internal fun setState(context: Context, id: String, state: String) {
        prefs(context).edit().putString("state_$id", state).apply()
    }

    fun isPending(context: Context, conversationId: String): Boolean {
        val id = prefs(context).getString("active_$conversationId", null) ?: return false
        return prefs(context).getString("state_$id", "") in setOf("queued", "running")
    }

    internal fun finish(context: Context, id: String, conversationId: String, state: String) {
        prefs(context).edit()
            .putString("state_$id", state)
            .remove("payload_$id")
            .remove("active_$conversationId")
            .apply()
    }
}

class AiChatWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val id = inputData.getString("job_id") ?: return Result.failure()
        val payload = AiChatBackgroundJobs.payload(applicationContext, id) ?: return Result.failure()
        val conversationId = payload.optString("conversationId", "main")
        AiChatBackgroundJobs.setState(applicationContext, id, "running")
        return try {
            val prompt = payload.optString("prompt")
            val workload = runCatching { AiWorkload.valueOf(payload.optString("workload")) }
                .getOrElse { AiWorkload.SHORT_TASK }
            val tier = if (payload.isNull("tierOverride")) null else payload.optInt("tierOverride")
            val uri = if (payload.isNull("attachmentUri")) null else Uri.parse(payload.optString("attachmentUri"))
            val mime = payload.optString("mimeType")
            val raw = when {
                uri != null && mime.equals("application/pdf", true) -> {
                    val bytes = applicationContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Vigil could not reopen the selected PDF after the app moved to the background.")
                    AiRequestExecutor.analyzeTestPdf(applicationContext, prompt, bytes)
                }
                uri != null && mime.startsWith("image/", true) -> {
                    val bytes = applicationContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Vigil could not reopen the selected image after the app moved to the background.")
                    AiRequestExecutor.analyzeImage(applicationContext, prompt, bytes, mime)
                }
                else -> AiRequestExecutor.generate(applicationContext, workload, prompt, tier)
            }
            val hasMemoryUpdate = raw.contains("<Ai coach in app notes - update/add - start>", true) ||
                raw.contains("<ai note update", true)
            val updated = runCatching {
                VigilAiAutomation.applyNoteUpdate(applicationContext, raw, "general_chat")
            }.getOrDefault(raw)
            val structured = runCatching {
                AiStudyStructureDraftStore.capture(applicationContext, updated)
            }.getOrElse { failure ->
                updated + "\\n\\n## Study update needs correction\\n\\nThe proposed syllabus/backlog change set was not staged: ${failure.message ?: failure.javaClass.simpleName}. No changes were applied."
            }
            val parsedDraft = runCatching { AiOutputValidator.parseTaskDraft(structured, applicationContext) }.getOrNull()
            val plannerBlock = Regex(
                """<planner\\s+draft(?:\\s+name=["'][^"']*["'])?\\s*>[\\s\\S]*?</planner\\s+draft>""",
                RegexOption.IGNORE_CASE
            )
            val visibleBase = plannerBlock.replace(structured, "").trim()
            val visibleBody = if (parsedDraft != null) {
                AiDraftApproval.save(applicationContext, parsedDraft)
                visibleBase + "\\n\\n## Proposed planner tasks\\n\\n" +
                    parsedDraft.joinToString("\\n") { "- **${it.title}** · ${it.subject} · ${it.chapter} · ${it.plannedMinutes} min" } +
                    "\\n\\n**Review required:** approve or reject these tasks in the planner approval card."
            } else visibleBase
            val body = (if (hasMemoryUpdate) "✦ Memory updated\\n\\n" else "") + visibleBody
            AiChatStore.add(applicationContext, "assistant", body, "Coach", conversationId)
            AiReportHistory.save(applicationContext, "Coach conversation", body)
            AiChatBackgroundJobs.finish(applicationContext, id, conversationId, "completed")
            notifyFinished("Vigil AI Coach is ready", "Your response has been saved in the AI Coach conversation.", id.hashCode())
            Result.success()
        } catch (error: Throwable) {
            val details = error.message?.trim()?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
            val safeDetails = details.replace("\n", " ").take(900)
            val fallback = if (payload.optString("mimeType").equals("application/pdf", true)) {
                "\n\n**PDF fallback:** PDF analysis currently needs a configured Gemini High-tier model. If that is unavailable, attach clear page screenshots as images or configure Gemini in Settings."
            } else if (payload.optString("mimeType").startsWith("image/", true)) {
                "\n\n**Image fallback:** check that the selected image is readable and that a Gemini High-tier model is configured."
            } else ""
            val message = "## Request failed\n\n" +
                "**What happened**\n`$safeDetails`\n\n" +
                "**Status**\nNo changes were applied to your planner, syllabus or backlog. Your message is saved; you can retry after fixing the issue." +
                fallback
            AiChatStore.add(applicationContext, "assistant", message, "Coach · Error", conversationId)
            AiChatBackgroundJobs.finish(applicationContext, id, conversationId, "failed")
            notifyFinished("Vigil AI request failed", "Open AI Coach to view the formatted error and retry.", id.hashCode())
            Result.success()
        }
    }

    private fun notifyFinished(title: String, body: String, notificationId: Int) {
        runCatching {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(
                    android.app.NotificationChannel("vigil_ai_coach", "AI Coach", android.app.NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val notification = NotificationCompat.Builder(applicationContext, "vigil_ai_coach")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        }
    }
}
