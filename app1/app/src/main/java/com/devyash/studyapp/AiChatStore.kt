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
    val createdAt: Long
)

/** Local AI Coach inbox. Automation findings and direct chat replies share one chronological thread. */
object AiChatStore {
    private const val PREFS = "vigil_ai_chat"
    private const val KEY_MESSAGES = "messages"

    fun recent(context: Context, limit: Int = 80): List<AiChatMessage> = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString(KEY_MESSAGES, "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            AiChatMessage(item.optString("id"), item.optString("role"), item.optString("body"),
                item.optString("source", "Coach"), item.optLong("createdAt"))
        }.sortedBy { it.createdAt }.takeLast(limit)
    }.getOrDefault(emptyList())

    fun add(context: Context, role: String, body: String, source: String = "Coach") {
        if (body.isBlank()) return
        val items = (recent(context, 200) + AiChatMessage(UUID.randomUUID().toString(),
            role.take(20), body.take(12000), source.take(40), System.currentTimeMillis())).takeLast(200)
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("role", item.role)
                .put("body", item.body).put("source", item.source).put("createdAt", item.createdAt))
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_MESSAGES, array.toString()).apply()
    }

    fun exportJson(context: Context): JSONArray = JSONArray().also { array ->
        recent(context, 200).forEach { item ->
            array.put(JSONObject().put("id", item.id).put("role", item.role)
                .put("body", item.body).put("source", item.source).put("createdAt", item.createdAt))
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
                body, item.optString("source", "Coach").take(40), item.optLong("createdAt", System.currentTimeMillis()))
        }
        val merged = (recent(context, 200) + imported).distinctBy { it.id }.sortedBy { it.createdAt }.takeLast(200)
        val array = JSONArray()
        merged.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("role", item.role).put("body", item.body)
                .put("source", item.source).put("createdAt", item.createdAt))
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_MESSAGES, array.toString()).apply()
        return imported.size
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, 0).edit().remove(KEY_MESSAGES).apply()
    }
}