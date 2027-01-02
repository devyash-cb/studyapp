package com.devyash.studyapp

import android.content.Context
import java.util.Locale

/** Local, name/title-based YouTube policy. It does not call YouTube APIs or send page text remotely. */
object YouTubeContentPolicy {
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    private const val PREFS = "youtube_content_policy"
    private const val ALLOW_KEY = "custom_allowed_channels"
    private const val BLOCK_KEY = "custom_blocked_channels"

    private val allowedDefaults = setOf(
        "Physics Wallah", "JEE Wallah", "NEET Wallah", "PW Foundation",
        "PW Vidyapeeth", "PW Skills", "PW English", "PW Hindi", "PW Bangla",
        "PW Bengali", "PW Marathi", "PW Gujarati", "PW Kannada", "PW Telugu",
        "PW Odisha", "PW Bihar", "PW UPSC", "UPSC Wallah", "PW Defence",
        "Defence Wallah", "PW Commerce", "Commerce Wallah", "PW CUET",
        "CUET Wallah", "PW GATE", "GATE Wallah", "PW SSC", "SSC Wallah",
        "PW Railway", "Railway Wallah", "PW Nursing", "Nursing Wallah",
        "PW IIT JAM", "IIT JAM Wallah", "NCERT Wallah", "School Wallah",
        "Alakh Pandey"
    )

    private val blockedDefaults = setOf(
        "Total Gaming", "Techno Gamerz", "Desi Gamers", "Gyan Gaming",
        "Lokesh Gamer", "Mythpat", "Mortal", "Scout", "Dynamo Gaming",
        "Jonathan Gaming", "Payal Gaming", "GamerFleet", "BeastBoyShub",
        "Live Insaan", "CarryisLive", "A_S Gaming", "Two Side Gamers",
        "Kronten Gaming", "Regaltos", "Snax Gaming", "Rachitroo"
    )

    private val educationCues = setOf(
        "class 10", "class 11", "class 12", "jee", "neet", "ncert",
        "physics", "chemistry", "mathematics", "maths", "biology",
        "lecture", "chapter", "concept", "pyq", "previous year question",
        "question practice", "question solving", "solutions", "derivation",
        "formula", "revision", "mock test", "board exam", "cbse", "tutorial",
        "course", "study", "school", "university", "engineering",
        "medical entrance", "upsc", "gate", "ssc", "history", "geography",
        "economics", "computer science", "programming tutorial", "coding tutorial",
        "grammar lesson", "spoken english", "current affairs", "reasoning questions"
    )

    private val entertainmentCues = setOf(
        "gameplay", "gaming", "bgmi", "free fire", "minecraft", "gta 5",
        "gta v", "pubg", "fortnite", "valorant", "reaction", "roast",
        "prank", "funny moments", "comedy", "challenge video",
        "24 hours challenge", "daily vlog", "vlog", "meme compilation",
        "memes", "music video", "official song", "dance video", "trolling",
        "troll", "best moments", "stream highlights", "speedrun",
        "horror gameplay", "unboxing", "vs battle", "celebrity gossip",
        "movie review", "web series"
    )

    fun defaultAllowedChannels(): Set<String> = allowedDefaults
    fun defaultBlockedChannels(): Set<String> = blockedDefaults

    fun customAllowedChannels(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(ALLOW_KEY, emptySet())?.toSet() ?: emptySet()

    fun customBlockedChannels(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(BLOCK_KEY, emptySet())?.toSet() ?: emptySet()

    fun setCustomAllowedChannels(context: Context, channels: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(ALLOW_KEY, channels.map { it.trim() }.filter { it.isNotBlank() }.toSet())
            .apply()
    }

    fun setCustomBlockedChannels(context: Context, channels: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(BLOCK_KEY, channels.map { it.trim() }.filter { it.isNotBlank() }.toSet())
            .apply()
    }

    fun blockReason(context: Context, accessibleText: String): String? {
        if (accessibleText.isBlank()) return null
        val text = accessibleText.lowercase(Locale.ROOT)
        if (isClearlyShorts(text)) return "Shorts are blocked"

        // Explicit deny rules always win, including over an allowlisted channel.
        val blockedChannel = (blockedDefaults + customBlockedChannels(context))
            .firstOrNull { containsPhrase(text, it) }
        if (blockedChannel != null) return "Blocked channel: $blockedChannel"

        // The allowlist is an actual policy rule, not merely a settings list.
        // Visible search-result text is evaluated through this same function.
        val allowedChannel = (allowedDefaults + customAllowedChannels(context))
            .firstOrNull { containsPhrase(text, it) }
        if (allowedChannel != null) return null

        val educational = educationCues.any { containsPhrase(text, it) }
        val entertainment = entertainmentCues.any { containsPhrase(text, it) }
        return when {
            entertainment && !educational -> "Entertainment content is blocked"
            !educational -> "Only educational videos are allowed"
            else -> null
        }
    }

    private fun isClearlyShorts(text: String): Boolean {
        if (text.contains("/shorts/") || text.contains("#shorts") ||
            listOf("reel_watch", "shorts_player", "video_reel", "shorts_video_container").any { text.contains(it) }
        ) return true
        if (Regex("""shorts.{0,70}(views|likes|comments|subscribe)""").containsMatchIn(text)) return true
        if (Regex("""(views|likes|comments|subscribe).{0,70}shorts""").containsMatchIn(text)) return true
        return false
    }

    private fun containsPhrase(text: String, phrase: String): Boolean {
        val normalized = phrase.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank()) return false
        val pattern = Regex("(^|[^a-z0-9])" + Regex.escape(normalized) + "([^a-z0-9]|$)")
        return pattern.containsMatchIn(text)
    }
}
