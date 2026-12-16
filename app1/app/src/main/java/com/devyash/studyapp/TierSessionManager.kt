package com.devyash.studyapp

import android.content.Context
import android.os.SystemClock
import kotlin.math.min

/**
 * Per-app usage allowance. While an app is foregrounded its allowance is consumed
 * at real monotonic time; while it is closed the allowance refills at 4x speed.
 * This makes a full 10-minute session require 2.5 minutes away for a full refill.
 */
object TierSessionManager {
    private const val PREFS = "tier_session_budget"
    private const val ACTIVE_PACKAGE = "active_package"
    private const val REFILL_RATE = 4L

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun durationMinutes(context: Context, tier: Int): Int =
        prefs(context).getInt("duration_tier_$tier", 10).coerceIn(5, 60)

    fun setDurationMinutes(context: Context, tier: Int, minutes: Int) {
        if (tier !in 1..2 || minutes !in listOf(5, 10, 30, 60)) return
        val p = prefs(context)
        p.edit().putInt("duration_tier_$tier", minutes).apply()
        val cap = minutes * 60_000L
        AppPolicy.installed(context).filter { it.tier == tier }.forEach { app ->
            p.edit().putLong("remaining_${app.pkg}", cap)
                .putLong("closed_${app.pkg}", 0L).apply()
        }
    }

    fun gateCompleted(context: Context, packageName: String, tier: Int): Boolean {
        val p = prefs(context)
        return p.getInt("gate_tier_$packageName", 0) == tier &&
            p.getBoolean("gate_passed_$packageName", false)
    }

    fun markGateCompleted(context: Context, packageName: String, tier: Int) {
        if (packageName.isBlank() || tier !in 1..2) return
        prefs(context).edit()
            .putInt("gate_tier_$packageName", tier)
            .putBoolean("gate_passed_$packageName", true)
            .apply()
    }

    fun allowanceMs(context: Context, packageName: String, tier: Int): Long {
        val p = prefs(context)
        val cap = durationMinutes(context, tier) * 60_000L
        return p.getLong("remaining_$packageName", cap).coerceIn(0L, cap)
    }

    fun remainingMs(context: Context, packageName: String, tier: Int, now: Long = SystemClock.elapsedRealtime()): Long {
        val p = prefs(context)
        val cap = durationMinutes(context, tier) * 60_000L
        val remaining = p.getLong("remaining_$packageName", cap).coerceIn(0L, cap)
        val closedAt = p.getLong("closed_$packageName", 0L)
        if (closedAt <= 0L) return remaining
        val refill = ((now - closedAt).coerceAtLeast(0L) * REFILL_RATE)
        return min(cap, remaining + refill)
    }

    /** Call for every foreground transition/audit. Returns true when the app has no allowance. */
    fun onForeground(context: Context, packageName: String, tier: Int, now: Long = SystemClock.elapsedRealtime()): Boolean {
        val p = prefs(context)
        val old = p.getString(ACTIVE_PACKAGE, "").orEmpty()
        if (old.isNotBlank() && old != packageName) close(context, old, now)
        if (tier !in 1..2) {
            if (old.isNotBlank()) close(context, old, now)
            p.edit().remove(ACTIVE_PACKAGE).apply()
            return false
        }

        val cap = durationMinutes(context, tier) * 60_000L
        val remainingKey = "remaining_$packageName"
        val closedAt = p.getLong("closed_$packageName", 0L)
        var remaining = p.getLong(remainingKey, cap).coerceIn(0L, cap)
        if (old != packageName && closedAt > 0L) {
            remaining = min(cap, remaining + (now - closedAt).coerceAtLeast(0L) * REFILL_RATE)
        }
        if (old == packageName) {
            val last = p.getLong("last_elapsed_$packageName", now)
            remaining = (remaining - (now - last).coerceAtLeast(0L)).coerceAtLeast(0L)
        }
        p.edit()
            .putLong(remainingKey, remaining)
            .putLong("last_elapsed_$packageName", now)
            .putLong("closed_$packageName", 0L)
            .putInt("tier_$packageName", tier)
            .putString(ACTIVE_PACKAGE, packageName)
            .apply()
        return remaining <= 0L
    }

    fun leaveForeground(context: Context, now: Long = SystemClock.elapsedRealtime()) {
        val p = prefs(context)
        val active = p.getString(ACTIVE_PACKAGE, "").orEmpty()
        if (active.isNotBlank()) close(context, active, now)
        p.edit().remove(ACTIVE_PACKAGE).apply()
    }

    private fun close(context: Context, packageName: String, now: Long) {
        val p = prefs(context)
        val last = p.getLong("last_elapsed_$packageName", now)
        val remaining = p.getLong("remaining_$packageName", 0L)
        val consumed = (now - last).coerceAtLeast(0L)
        p.edit()
            .putLong("remaining_$packageName", (remaining - consumed).coerceAtLeast(0L))
            .putLong("closed_$packageName", now)
            .putLong("last_elapsed_$packageName", now)
            .apply()
    }

    fun resetPackage(context: Context, packageName: String, tier: Int) {
        val cap = durationMinutes(context, tier) * 60_000L
        prefs(context).edit()
            .putLong("remaining_$packageName", cap)
            .putLong("closed_$packageName", 0L)
            .apply()
    }
}
