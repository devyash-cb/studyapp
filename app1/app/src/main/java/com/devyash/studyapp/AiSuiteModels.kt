package com.devyash.studyapp

/**
 * Domain contracts for Vigil AI Suite. These are deliberately independent of UI
 * and provider SDKs so every feature can share the same validated data boundary.
 */
enum class ProtectedTimeKind { SLEEP, REST, COACHING }

data class TimeWindow(
    val id: String,
    val kind: ProtectedTimeKind,
    val label: String,
    val startMinute: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int> = (1..7).toSet(),
    val enabled: Boolean = true,
    val planDuringCoaching: Boolean = false
) {
    init {
        require(id.isNotBlank())
        require(label.length <= 60)
        require(startMinute in 0..1439 && endMinute in 0..1439)
        require(startMinute != endMinute) { "A time window cannot cover 24 hours." }
        require(daysOfWeek.all { it in 1..7 })
        require(kind == ProtectedTimeKind.COACHING || !planDuringCoaching) {
            "Only coaching windows can opt into planning."
        }
    }

    fun blocksPlanning(dayOfWeek: Int): Boolean =
        enabled && dayOfWeek in daysOfWeek &&
            !(kind == ProtectedTimeKind.COACHING && planDuringCoaching)
}

data class AvailabilityProfile(
    val sleepWindows: List<TimeWindow> = emptyList(),
    val restWindows: List<TimeWindow> = emptyList(),
    val coachingWindows: List<TimeWindow> = emptyList(),
    val dailyStudyLimitMinutes: Int = 360,
    val reserveBufferPercent: Int = 20,
    val allowRestDayPlanning: Boolean = false
) {
    init {
        require(dailyStudyLimitMinutes in 30..960)
        require(reserveBufferPercent in 0..50)
        require(sleepWindows.all { it.kind == ProtectedTimeKind.SLEEP })
        require(restWindows.all { it.kind == ProtectedTimeKind.REST })
        require(coachingWindows.all { it.kind == ProtectedTimeKind.COACHING })
    }

    fun protectedWindows(): List<TimeWindow> =
        sleepWindows + restWindows + coachingWindows.filterNot { it.planDuringCoaching }
}

data class AiContextRequest(
    val userId: String,
    val featureType: String,
    val startDate: String,
    val endDate: String
)

data class AiDraftChange(
    val entityType: String,
    val entityId: String?,
    val operation: String,
    val payload: Map<String, String>,
    val reason: String
)

data class AiDraft(
    val id: String,
    val featureType: String,
    val createdAtEpochMs: Long,
    val changes: List<AiDraftChange>,
    val warnings: List<String>,
    val requiresExplicitApproval: Boolean = true
)

data class AiValidationResult(
    val valid: Boolean,
    val errors: List<String>,
    val warnings: List<String>
)

/** Interval helper supports windows that cross midnight. Minutes are local wall-clock minutes. */
object AvailabilityRules {
    fun overlaps(
        candidateStart: Int,
        candidateEnd: Int,
        windowStart: Int,
        windowEnd: Int
    ): Boolean {
        require(candidateStart in 0..1439 && candidateEnd in 0..1439)
        require(windowStart in 0..1439 && windowEnd in 0..1439)
        val candidate = expand(candidateStart, candidateEnd)
        val window = expand(windowStart, windowEnd)
        return candidate.any { a -> window.any { b -> a.first < b.second && b.first < a.second } }
    }

    private fun expand(start: Int, end: Int): List<Pair<Int, Int>> =
        if (end > start) listOf(start to end)
        else listOf(start to 1440, 0 to end)
}
