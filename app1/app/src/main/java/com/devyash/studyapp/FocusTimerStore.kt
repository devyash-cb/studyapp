package com.devyash.studyapp

import android.content.Context
import android.os.SystemClock

object FocusTimerStore {
    private const val PREFS = "vigil_focus_timer"
    private fun p(context: Context) = context.getSharedPreferences(PREFS, 0)

    fun mode(context: Context) = p(context).getString("mode", "focus").orEmpty()
    fun sessions(context: Context) = p(context).getInt("focus_sessions", 0)
    fun isRunning(context: Context) = p(context).getLong("end_elapsed", 0L) > 0L
    fun isPaused(context: Context) = !isRunning(context) && p(context).getLong("paused_remaining", 0L) > 0L
    fun remainingMs(context: Context): Long {
        val end = p(context).getLong("end_elapsed", 0L)
        return if (end > 0L) (end - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        else p(context).getLong("paused_remaining", 0L).coerceAtLeast(0L)
    }

    fun durationMinutes(context: Context, phase: String): Int {
        val key = when (phase) {
            "short_break" -> "short_minutes"
            "long_break" -> "long_minutes"
            else -> "focus_minutes"
        }
        val fallback = when (phase) { "short_break" -> 5; "long_break" -> 15; else -> 25 }
        return p(context).getInt(key, fallback).coerceIn(1, 180)
    }

    fun setDurations(context: Context, focus: Int, short: Int, long: Int) {
        p(context).edit()
            .putInt("focus_minutes", focus.coerceIn(1, 180))
            .putInt("short_minutes", short.coerceIn(1, 60))
            .putInt("long_minutes", long.coerceIn(1, 90))
            .apply()
    }

    fun start(context: Context, phase: String = mode(context)) {
        val minutes = durationMinutes(context, phase)
        p(context).edit()
            .putString("mode", phase)
            .putLong("end_elapsed", SystemClock.elapsedRealtime() + minutes * 60_000L)
            .apply()
    }

    fun pause(context: Context) {
        val remaining = remainingMs(context)
        p(context).edit().putLong("paused_remaining", remaining)
            .putLong("end_elapsed", 0L).apply()
    }

    fun resume(context: Context) {
        val remaining = p(context).getLong("paused_remaining", 0L)
        if (remaining > 0L) p(context).edit()
            .putLong("end_elapsed", SystemClock.elapsedRealtime() + remaining)
            .putLong("paused_remaining", 0L).apply()
    }

    fun stop(context: Context) {
        p(context).edit().putString("mode", "focus")
            .putLong("end_elapsed", 0L).putLong("paused_remaining", 0L).apply()
    }

    /** Advance automatically to the next Pomodoro phase after a countdown finishes. */
    fun completePhase(context: Context): String {
        val current = mode(context)
        val next = if (current == "focus") {
            val count = sessions(context) + 1
            p(context).edit().putInt("focus_sessions", count).apply()
            if (count % 4 == 0) "long_break" else "short_break"
        } else "focus"
        start(context, next)
        return next
    }
}
