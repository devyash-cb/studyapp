package com.devyash.studyapp

import android.content.Context

/**
 * The unlock-time identity is intentionally session-only. Screen-off clears it,
 * so the next unlock always asks who is using the device.
 */
object VigilUserSession {
    private const val PREFS = "vigil_user_session"
    private const val KEY_PROFILE = "active_profile"
    private val allowed = setOf("YASH", "LAKSHYA", "GUEST")

    fun activeProfile(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PROFILE, "").orEmpty()

    fun isTracked(context: Context): Boolean = activeProfile(context) == "YASH"

    fun select(context: Context, profile: String) {
        require(profile in allowed) { "Choose Yash, Lakshya or Guest." }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PROFILE, profile)
            .putLong("selected_at", System.currentTimeMillis())
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_PROFILE)
            .remove("selected_at")
            .apply()
    }
}
