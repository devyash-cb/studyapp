package com.devyash.studyapp

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import org.json.JSONObject

/**
 * Persistent timer state. elapsedRealtime is authoritative during the same boot;
 * a wall-clock deadline is retained only to recover safely after a device reboot.
 */
object FocusTimerStore {
    private const val PREFS = "vigil_focus_timer"
    private const val MAX_TIMER_MS = 180L * 60_000L
    private fun p(context: Context) = context.getSharedPreferences(PREFS, 0)

    private fun bootCount(context: Context): Int =
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1) }
            .getOrDefault(-1)

    fun mode(context: Context) = p(context).getString("mode", "focus").orEmpty()
    fun sessions(context: Context) = p(context).getInt("focus_sessions", 0)
    fun isRunning(context: Context) =
        p(context).getLong("end_elapsed", 0L) > 0L && remainingMs(context) > 0L
    fun isPaused(context: Context) = !isRunning(context) && p(context).getLong("paused_remaining", 0L) > 0L

    fun remainingMs(context: Context): Long {
        val prefs = p(context)
        val endElapsed = prefs.getLong("end_elapsed", 0L)
        if (endElapsed <= 0L) return prefs.getLong("paused_remaining", 0L).coerceIn(0L, MAX_TIMER_MS)

        val nowElapsed = SystemClock.elapsedRealtime()
        val savedBoot = prefs.getInt("boot_count", -1)
        val currentBoot = bootCount(context)
        val sameBoot = savedBoot == currentBoot || (savedBoot == -1 && endElapsed >= nowElapsed)
        if (sameBoot) return (endElapsed - nowElapsed).coerceIn(0L, MAX_TIMER_MS)

        // Device rebooted: recover from the persisted wall-clock deadline, bounded
        // to the maximum timer duration so stale/corrupt values cannot create huge timers.
        val endWall = prefs.getLong("end_wall", 0L)
        return if (endWall > 0L) {
            (endWall - System.currentTimeMillis()).coerceIn(0L, MAX_TIMER_MS)
        } else 0L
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
        StudyEventLedger.record(context, "timer_durations_updated", JSONObject()
            .put("focusMinutes", focus.coerceIn(1, 180))
            .put("shortBreakMinutes", short.coerceIn(1, 60))
            .put("longBreakMinutes", long.coerceIn(1, 90)))
    }

    fun start(context: Context, phase: String = mode(context)) {
        val minutes = durationMinutes(context, phase)
        val duration = minutes * 60_000L
        p(context).edit()
            .putString("mode", phase)
            .putLong("end_elapsed", SystemClock.elapsedRealtime() + duration)
            .putLong("end_wall", System.currentTimeMillis() + duration)
            .putInt("boot_count", bootCount(context))
            .putLong("paused_remaining", 0L)
            .apply()
        StudyEventLedger.record(context, "timer_started", JSONObject()
            .put("phase", phase).put("durationMinutes", minutes))
    }

    fun pause(context: Context) {
        val remaining = remainingMs(context)
        p(context).edit().putLong("paused_remaining", remaining)
            .putLong("end_elapsed", 0L).putLong("end_wall", 0L).apply()
        StudyEventLedger.record(context, "timer_paused", JSONObject()
            .put("phase", mode(context)).put("remainingMs", remaining))
    }

    fun resume(context: Context) {
        val remaining = p(context).getLong("paused_remaining", 0L).coerceIn(0L, MAX_TIMER_MS)
        if (remaining > 0L) {
            p(context).edit()
                .putLong("end_elapsed", SystemClock.elapsedRealtime() + remaining)
                .putLong("end_wall", System.currentTimeMillis() + remaining)
                .putInt("boot_count", bootCount(context))
                .putLong("paused_remaining", 0L)
                .apply()
            StudyEventLedger.record(context, "timer_resumed", JSONObject()
                .put("phase", mode(context)).put("remainingMs", remaining))
        }
    }

    fun stop(context: Context) {
        val previousMode = mode(context)
        val remaining = remainingMs(context)
        p(context).edit().putString("mode", "focus")
            .putLong("end_elapsed", 0L).putLong("end_wall", 0L)
            .putLong("paused_remaining", 0L).apply()
        StudyEventLedger.record(context, "timer_stopped", JSONObject()
            .put("previousPhase", previousMode).put("remainingMs", remaining))
    }

    /** Advance to the next Pomodoro phase after a countdown finishes. */
    fun completePhase(context: Context): String {
        val current = mode(context)
        StudyEventLedger.record(context, "timer_phase_completed", JSONObject().put("phase", current))
        val next = if (current == "focus") {
            val count = sessions(context) + 1
            p(context).edit().putInt("focus_sessions", count).apply()
            if (count % 4 == 0) "long_break" else "short_break"
        } else "focus"
        start(context, next)
        return next
    }
}
