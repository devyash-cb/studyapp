package com.devyash.studyapp

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Deterministic, local-only report calculations shared by Reports and AI Coach. */
data class ReportDayMetric(
    val date: String,
    val label: String,
    val studySeconds: Long,
    val breakSeconds: Long,
    val unexpectedSeconds: Long,
    val sessionCount: Int
)

data class ReportRangeMetric(
    val studySeconds: Long,
    val breakSeconds: Long,
    val unexpectedSeconds: Long,
    val sessions: Int,
    val activeDays: Int
)

object ReportAnalyticsEngine {
    private val dateFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    private val dayFormat get() = SimpleDateFormat("EEE", Locale.getDefault())

    fun days(sessions: List<FocusSessionRecord>, endDate: String, count: Int = 28): List<ReportDayMetric> {
        val end = runCatching { dateFormat.parse(endDate) }.getOrNull() ?: return emptyList()
        return (count.coerceIn(7, 90) - 1 downTo 0).map { offset ->
            val day = Calendar.getInstance().apply { time = end; add(Calendar.DAY_OF_YEAR, -offset) }
            val key = dateFormat.format(day.time)
            val rows = sessions.filter { it.date == key }
            ReportDayMetric(key, dayFormat.format(day.time),
                rows.sumOf { it.rawStudySeconds }, rows.sumOf { it.rawBreakSeconds },
                rows.sumOf { it.rawUnexpectedSeconds }, rows.size)
        }
    }

    fun range(sessions: List<FocusSessionRecord>, start: String, endExclusive: String): ReportRangeMetric {
        val rows = sessions.filter { it.date >= start && it.date < endExclusive }
        return ReportRangeMetric(rows.sumOf { it.rawStudySeconds }, rows.sumOf { it.rawBreakSeconds },
            rows.sumOf { it.rawUnexpectedSeconds }, rows.size, rows.filter { it.rawStudySeconds > 0 }.map { it.date }.distinct().size)
    }

    fun currentStreak(days: List<ReportDayMetric>): Int {
        var streak = 0
        val reverse = days.asReversed().toMutableList()
        // Today may still be in progress; an empty current day does not break yesterday's streak.
        if (reverse.firstOrNull()?.studySeconds == 0L) reverse.removeAt(0)
        for (day in reverse) {
            if (day.studySeconds <= 0L) break
            streak++
        }
        return streak
    }

    fun longestStreak(days: List<ReportDayMetric>): Int {
        var best = 0
        var current = 0
        days.forEach { if (it.studySeconds > 0L) { current++; best = maxOf(best, current) } else current = 0 }
        return best
    }

    fun personalRecords(sessions: List<FocusSessionRecord>): Pair<FocusSessionRecord?, FocusSessionRecord?> =
        sessions.maxByOrNull { it.rawStudySeconds } to sessions.maxByOrNull { it.focusScore }

    /** Compact measured facts for the AI Weekly Coach; no inferred learning claims. */
    fun coachSummary(sessions: List<FocusSessionRecord>, tasks: List<StudyTask>, endDate: String): String {
        val end = runCatching { dateFormat.parse(endDate) }.getOrNull() ?: return "Report analytics unavailable."
        val startCal = Calendar.getInstance().apply { time = end; add(Calendar.DAY_OF_YEAR, -6) }
        val start = dateFormat.format(startCal.time)
        val current = range(sessions, start, endDate + "z")
        val completed = tasks.count { it.status == "completed" && it.plannedDate in start..endDate }
        val planned = tasks.count { it.plannedDate in start..endDate }
        val dayRows = days(sessions, endDate, 7)
        return buildString {
            appendLine("MEASURED REPORT ANALYTICS (local timer and planner records):")
            appendLine("Study: ${current.studySeconds / 3600}h ${(current.studySeconds % 3600) / 60}m across ${current.sessions} sessions and ${current.activeDays} active days.")
            appendLine("Plan execution: $completed of $planned tasks completed.")
            appendLine("Current consecutive study-day streak: ${currentStreak(dayRows)} days.")
            appendLine("Daily study seconds: " + dayRows.joinToString { "${it.date}=${it.studySeconds}" })
            appendLine("These measurements do not prove learning or attention.")
        }
    }
}
