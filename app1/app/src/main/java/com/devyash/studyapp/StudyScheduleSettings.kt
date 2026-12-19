package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class RestSlot(val id: String, val startMinute: Int, val endMinute: Int) {
    fun label() = "${format(startMinute)}–${format(endMinute)}"
    companion object {
        fun format(value: Int) = "%02d:%02d".format(value.coerceIn(0, 1439) / 60, value.coerceIn(0, 1439) % 60)
    }
}

/** Sleep and rest windows are enforced locally, independently of provider output. */
object StudyScheduleSettings {
    private const val PREFS = "vigil_study_schedule"
    fun sleepStart(context: Context) = context.getSharedPreferences(PREFS, 0).getInt("sleep_start", 1380)
    fun sleepEnd(context: Context) = context.getSharedPreferences(PREFS, 0).getInt("sleep_end", 360)
    fun coachingPlanEnabled(context: Context) = context.getSharedPreferences(PREFS, 0).getBoolean("coaching_plan", false)
    fun coachingStart(context: Context) = context.getSharedPreferences(PREFS, 0).getInt("coaching_start", 960)
    fun coachingEnd(context: Context) = context.getSharedPreferences(PREFS, 0).getInt("coaching_end", 1170)
    fun coachingDays(context: Context): Set<Int> = context.getSharedPreferences(PREFS, 0)
        .getString("coaching_days", "1,2,3,4,5,6,7").orEmpty().split(',').mapNotNull { it.toIntOrNull()?.takeIf { day -> day in 1..7 } }.toSet()
    fun setCoachingSchedule(context: Context, days: Set<Int>, start: Int, end: Int) {
        require(days.isNotEmpty() && days.all { it in 1..7 }) { "Choose at least one coaching day (1–7)." }
        require(start in 0..1439 && end in 1..1440 && start < end) { "Coaching must have a valid start and later end time." }
        context.getSharedPreferences(PREFS, 0).edit()
            .putString("coaching_days", days.sorted().joinToString(","))
            .putInt("coaching_start", start).putInt("coaching_end", end).apply()
    }
    fun hasCoachingSchedule(context: Context) = coachingDays(context).isNotEmpty()

    fun setSleep(context: Context, start: Int, end: Int) {
        require(start in 0..1439 && end in 0..1439 && start != end)
        context.getSharedPreferences(PREFS, 0).edit().putInt("sleep_start", start).putInt("sleep_end", end).apply()
    }
    fun setCoachingPlanEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, 0).edit().putBoolean("coaching_plan", enabled).apply()
    }
    fun restSlots(context: Context): List<RestSlot> {
        val raw = context.getSharedPreferences(PREFS, 0).getString("rest_slots", null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val s = o.optInt("start", -1); val e = o.optInt("end", -1)
                if (s !in 0..1439 || e !in 1..1440 || s >= e) null else RestSlot(o.optString("id"), s, e)
            }
        }.getOrDefault(emptyList())
    }
    fun addRestSlot(context: Context, start: Int, end: Int) {
        require(start in 0..1439 && end in 1..1440 && start < end) { "Rest slot must have a valid start and later end." }
        val old = restSlots(context)
        require(old.size < 12) { "Maximum 12 rest slots." }
        require(old.none { start < it.endMinute && end > it.startMinute }) { "Rest slots cannot overlap." }
        saveRest(context, old + RestSlot(UUID.randomUUID().toString(), start, end))
    }
    fun removeRestSlot(context: Context, id: String) = saveRest(context, restSlots(context).filterNot { it.id == id })
    fun isProtectedMinute(context: Context, minute: Int, coachingOverride: Boolean = false): Boolean {
        val m = minute.mod(1440); val s = sleepStart(context); val e = sleepEnd(context)
        val sleeping = if (s < e) m in s until e else m >= s || m < e
        val resting = restSlots(context).any { m >= it.startMinute && m < it.endMinute }
        return sleeping || resting
    }
    fun isProtectedInterval(context: Context, startMinute: Int, durationMinutes: Int, coachingOverride: Boolean): Boolean {
        // Coaching is represented as an explicit fixed block by the timetable engine.
        if (durationMinutes !in 1..1440 || startMinute !in 0..1439) return true
        return (0 until durationMinutes).any { isProtectedMinute(context, (startMinute + it).mod(1440), coachingOverride) }
    }
    fun summary(context: Context): String = buildList {
        add("Sleep ${RestSlot.format(sleepStart(context))}–${RestSlot.format(sleepEnd(context))}")
        restSlots(context).sortedBy { it.startMinute }.forEach { add("Rest ${it.label()}") }
        if (coachingPlanEnabled(context) && hasCoachingSchedule(context)) {
            add("Coaching ${coachingDays(context).sorted().joinToString(",")} ${RestSlot.format(coachingStart(context))}–${RestSlot.format(coachingEnd(context))}")
        }
    }.joinToString("; ")
    private fun saveRest(context: Context, slots: List<RestSlot>) {
        val a = JSONArray()
        slots.forEach { a.put(JSONObject().put("id", it.id).put("start", it.startMinute).put("end", it.endMinute)) }
        context.getSharedPreferences(PREFS, 0).edit().putString("rest_slots", a.toString()).apply()
    }
}
