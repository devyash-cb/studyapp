package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class AiChatMessage(
    val id: String,
    val role: String,
    val body: String,
    val source: String,
    val createdAt: Long,
    val conversationId: String = "main"
)

data class AiConversation(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messageCount: Int,
    val source: String
)

/** Local AI Coach conversations. Older messages remain available in the legacy "main" thread. */
object AiChatStore {
    private const val PREFS = "vigil_ai_chat"
    private const val KEY_MESSAGES = "messages"
    private const val KEY_ACTIVE = "active_conversation"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, 0)

    fun activeConversationId(context: Context): String =
        prefs(context).getString(KEY_ACTIVE, "main")?.ifBlank { "main" } ?: "main"

    fun selectConversation(context: Context, id: String) {
        prefs(context).edit().putString(KEY_ACTIVE, id.ifBlank { "main" }).apply()
    }

    fun startConversation(context: Context): String {
        val id = UUID.randomUUID().toString()
        selectConversation(context, id)
        return id
    }

    fun recent(context: Context, limit: Int = 80): List<AiChatMessage> = runCatching {
        val array = JSONArray(prefs(context).getString(KEY_MESSAGES, "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            AiChatMessage(item.optString("id"), item.optString("role"), item.optString("body"),
                item.optString("source", "Coach"), item.optLong("createdAt"),
                item.optString("conversationId", "main").ifBlank { "main" })
        }.sortedBy { it.createdAt }.takeLast(limit)
    }.getOrDefault(emptyList())

    fun messages(context: Context, conversationId: String, limit: Int = 200): List<AiChatMessage> =
        recent(context, 200).filter { it.conversationId == conversationId }.takeLast(limit)

    fun conversations(context: Context): List<AiConversation> =
        recent(context, 200).groupBy { it.conversationId }.map { (id, items) ->
            val firstUser = items.firstOrNull { it.role == "user" }?.body.orEmpty()
            val source = items.firstOrNull { it.source.startsWith("Automation") }?.source
                ?: items.lastOrNull()?.source.orEmpty()
            AiConversation(
                id = id,
                title = firstUser.replace("\n", " ").replace("\r", " ").trim().take(52).ifBlank {
                    source.removePrefix("Automation · ").ifBlank { "Study conversation" }
                },
                updatedAt = items.maxOfOrNull { it.createdAt } ?: 0L,
                messageCount = items.size,
                source = source
            )
        }.sortedByDescending { it.updatedAt }

    fun add(
        context: Context,
        role: String,
        body: String,
        source: String = "Coach",
        conversationId: String = activeConversationId(context)
    ) {
        if (body.isBlank()) return
        val items = (recent(context, 200) + AiChatMessage(
            UUID.randomUUID().toString(), role.take(20), body.take(12000),
            source.take(40), System.currentTimeMillis(), conversationId
        )).takeLast(200)
        write(context, items)
    }

    private fun write(context: Context, items: List<AiChatMessage>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("role", item.role)
                .put("body", item.body).put("source", item.source)
                .put("createdAt", item.createdAt).put("conversationId", item.conversationId))
        }
        prefs(context).edit().putString(KEY_MESSAGES, array.toString()).apply()
    }

    fun exportJson(context: Context): JSONArray = JSONArray().also { array ->
        recent(context, 200).forEach { item ->
            array.put(JSONObject().put("id", item.id).put("role", item.role)
                .put("body", item.body).put("source", item.source)
                .put("createdAt", item.createdAt).put("conversationId", item.conversationId))
        }
    }

    fun importJson(context: Context, input: JSONArray): Int {
        require(input.length() <= 200) { "A backup may contain at most 200 AI Coach messages." }
        val imported = (0 until input.length()).map { index ->
            val item = input.optJSONObject(index) ?: error("AI message " + (index + 1) + " is invalid.")
            val role = item.optString("role")
            val body = item.optString("body").trim()
            require(role in setOf("user", "assistant") && body.isNotBlank() && body.length <= 12000) {
                "AI message " + (index + 1) + " has invalid fields."
            }
            AiChatMessage(item.optString("id").ifBlank { UUID.randomUUID().toString() }, role,
                body, item.optString("source", "Coach").take(40),
                item.optLong("createdAt", System.currentTimeMillis()),
                item.optString("conversationId", "main").ifBlank { "main" })
        }
        val merged = (recent(context, 200) + imported).distinctBy { it.id }
            .sortedBy { it.createdAt }.takeLast(200)
        write(context, merged)
        return imported.size
    }

    fun clearConversation(context: Context, conversationId: String) {
        write(context, recent(context, 200).filterNot { it.conversationId == conversationId })
        if (activeConversationId(context) == conversationId) selectConversation(context, "main")
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_MESSAGES).putString(KEY_ACTIVE, "main").apply()
    }
}
