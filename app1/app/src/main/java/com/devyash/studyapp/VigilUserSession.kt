package com.devyash.studyapp

import android.content.Context

/**
 * The unlock-time identity is intentionally session-only. Screen-off clears it,
 * so the next unlock always asks who is using the device.
 */
object VigilUserSession {
    private const val PREFS = "vigil_user_session"
    private const val KEY_PROFILE = "active_profile"
    private const val KEY_TRACKED_SINCE = "yash_tracking_started_at"
    private val allowed = setOf("YASH", "LAKSHYA", "GUEST")

    fun activeProfile(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PROFILE, "").orEmpty()

    fun isTracked(context: Context): Boolean = activeProfile(context) == "YASH"

    fun trackingStartedAt(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_TRACKED_SINCE, 0L)

    fun setTrackingStartedAt(context: Context, value: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_TRACKED_SINCE, value.coerceAtLeast(0L)).apply()
    }

    fun select(context: Context, profile: String) {
        require(profile in allowed) { "Choose Yash, Lakshya or Guest." }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putString(KEY_PROFILE, profile)
            .putLong("selected_at", System.currentTimeMillis())
        if (profile == "YASH" && prefs.getLong(KEY_TRACKED_SINCE, 0L) == 0L) {
            editor.putLong(KEY_TRACKED_SINCE, System.currentTimeMillis())
        }
        editor.apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_PROFILE)
            .remove("selected_at")
            .apply()
    }
}
