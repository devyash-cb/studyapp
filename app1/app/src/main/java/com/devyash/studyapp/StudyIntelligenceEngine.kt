package com.devyash.studyapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class ChapterMetric(val subject:String,val chapter:String,val testCount:Int,val averagePercent:Double,val completed:Int,val open:Int,val correct:Int,val incorrect:Int,val skipped:Int,val durationMinutes:Int,val questionTests:Int)
data class WeeklyStudyReport(val planned:Int,val completed:Int,val overdue:Int,val completionPercent:Double,val rollovers:Int,val subjectMinutes:Map<String,Int>)
data class ScheduledSuggestion(val taskId:String,val title:String,val date:String,val startMinute:Int,val durationMinutes:Int,val reason:String)

/** Local deterministic analytics and draft generation. Nothing is uploaded or auto-completed. */
object StudyIntelligenceEngine {
    private const val PREFS="vigil_study_intelligence"
    fun subtopics(c:Context):List<JSONObject> = runCatching {
        val a=JSONArray(c.getSharedPreferences(PREFS,0).getString("subtopics","[]"))
        (0 until a.length()).mapNotNull{a.optJSONObject(it)}
    }.getOrDefault(emptyList())

    fun addSubtopic(c:Context,subject:String,chapter:String,topic:String) {
        require(subject.isNotBlank()&&chapter.isNotBlank()&&topic.isNotBlank())
        val old=subtopics(c).filterNot{it.optString("subject").equals(subject.trim(),true)&&it.optString("chapter").equals(chapter.trim(),true)&&it.optString("topic").equals(topic.trim(),true)}
        val a=JSONArray();old.forEach{a.put(it)}
        a.put(JSONObject().put("id",UUID.randomUUID().toString()).put("subject",subject.trim().take(60)).put("chapter",chapter.trim().take(100)).put("topic",topic.trim().take(120)).put("status","Not started"))
        c.getSharedPreferences(PREFS,0).edit().putString("subtopics",a.toString()).apply()
    }

    fun setSubtopicStatus(c:Context,id:String,status:String) {
        require(status in listOf("Not started","Learning","Revision","Mastered"))
        val a=JSONArray()
        var changed: JSONObject? = null
        subtopics(c).forEach { item ->
            if (item.optString("id") == id) {
                val previous = item.optString("status", "Not started")
                if (previous != status) {
                    item.put("status", status)
                    changed = JSONObject().put("topicId", id).put("subject", item.optString("subject"))
                        .put("chapter", item.optString("chapter")).put("topic", item.optString("topic"))
                        .put("from", previous).put("to", status)
                }
            }
            a.put(item)
        }
        c.getSharedPreferences(PREFS,0).edit().putString("subtopics",a.toString()).apply()
        changed?.let { StudyEventLedger.record(c, "syllabus_topic_status_changed", it) }
    }

    fun chapterMetrics(c:Context):List<ChapterMetric> = PlannerStore.all(c)
        .filter{it.subject.isNotBlank()&&it.chapter.isNotBlank()}
        .groupBy{it.subject.trim() to it.chapter.trim()}.map{(key,items)->
            val tests=items.filter{it.testScore!=null&&it.testMaximum!=null&&it.testMaximum!!>0}
            val questionTests=tests.filter{it.correctAnswers!=null&&it.incorrectAnswers!=null&&it.skippedQuestions!=null}
            ChapterMetric(key.first,key.second,tests.size,if(tests.isEmpty())0.0 else tests.map{it.testScore!!/it.testMaximum!!*100.0}.average(),items.count{it.status=="completed"},items.count{it.status!="completed"},questionTests.sumOf{it.correctAnswers?:0},questionTests.sumOf{it.incorrectAnswers?:0},questionTests.sumOf{it.skippedQuestions?:0},questionTests.sumOf{it.testDurationMinutes?:0},questionTests.size)
        }.sortedWith(compareBy<ChapterMetric>{if(it.testCount==0)-1.0 else it.averagePercent}.thenByDescending{it.open})

    fun weeklyReport(c:Context):WeeklyStudyReport {
        val f=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT)
        val cal=Calendar.getInstance().apply{add(Calendar.DAY_OF_YEAR,-6)}
        val start=f.format(cal.time);val today=StudyPlanningStore.today()
        val tasks=PlannerStore.all(c).filter{it.plannedDate in start..today}
        val done=tasks.count{it.status=="completed"}
        val minutes=tasks.filter{it.status=="completed"}.groupBy{it.subject.ifBlank{"Uncategorised"}}.mapValues{it.value.sumOf{t->t.plannedMinutes}}
        val overdue=PlannerStore.all(c).count{it.status!="completed"&&it.plannedDate.isNotBlank()&&it.plannedDate<today}
        val moves=StudyPlanningStore.rollovers(c).count{it.toDate in start..today}
        return WeeklyStudyReport(tasks.size,done,overdue,if(tasks.isEmpty())0.0 else done*100.0/tasks.size,moves,minutes)
    }

    /** Produces a conflict-free suggestion list; does not modify planner records. */
    fun adaptiveDraft(c:Context,days:Int=7,limitMinutes:Int=240):List<ScheduledSuggestion> {
        require(days in 1..14&&limitMinutes in 30..600)
        val blocks=StudyPlanningStore.availability(c)
        require(blocks.isNotEmpty()){"Add weekly availability blocks first."}
        val tasks=PlannerStore.all(c).filter{it.status!="completed"}
        val f=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);val now=Calendar.getInstance()
        val used=mutableMapOf<String,MutableList<IntRange>>();val out=mutableListOf<ScheduledSuggestion>()
        val scheduledTaskIds=mutableSetOf<String>()
        for(offset in 0 until days){
            val day=Calendar.getInstance().apply{timeInMillis=now.timeInMillis;add(Calendar.DAY_OF_YEAR,offset)}
            val date=f.format(day.time);val weekday=if(day.get(Calendar.DAY_OF_WEEK)==Calendar.SUNDAY)7 else day.get(Calendar.DAY_OF_WEEK)-1
            var remaining=limitMinutes
            if(StudyScheduleSettings.coachingPlanEnabled(c) && weekday in StudyScheduleSettings.coachingDays(c)) {
                val coachingStart=StudyScheduleSettings.coachingStart(c)
                val coachingEnd=StudyScheduleSettings.coachingEnd(c)
                if(coachingEnd>coachingStart) {
                    used.getOrPut(date){mutableListOf()}.add(coachingStart until coachingEnd)
                    out.add(ScheduledSuggestion("", "Coaching", date, coachingStart, coachingEnd-coachingStart, "Fixed coaching session"))
                }
            }
            for(t in tasks.filter{it.id !in scheduledTaskIds}.sortedWith(compareByDescending<StudyTask>{it.priority}.thenBy{it.plannedDate})){
                if(remaining<15)break
                val duration=t.plannedMinutes.coerceIn(15,90).coerceAtMost(remaining)
                var chosen:Pair<AvailabilityBlock,Int>?=null
                for(b in blocks.filter{it.day==weekday}){
                    var start=b.start
                    while(start+duration<=b.end){
                        val end=start+duration-1
                        val overlap=used[date].orEmpty().any{start<=it.last&&end>=it.first}
                        if(!overlap&&!StudyScheduleSettings.isProtectedInterval(c,start,duration,false)){chosen=b to start;break}
                        start+=15
                    }
                    if(chosen!=null)break
                }
                val pair=chosen?:continue
                used.getOrPut(date){mutableListOf()}.add(pair.second..(pair.second+duration-1))
                out.add(ScheduledSuggestion(t.id,t.title,date,pair.second,duration,"Priority "+t.priority+" · "+pair.first.label))
                scheduledTaskIds.add(t.id)
                remaining-=duration
            }
        }
        return out
    }

    fun exportBackup(c:Context):String {
        val p=c.getSharedPreferences("vigil_study_planning_plus",0)
        val s=c.getSharedPreferences("vigil_study_schedule",0)
        val root=JSONObject().put("format","vigil-study-backup").put("version",2).put("planner",JSONObject(PlannerStore.exportJson(c)))
        listOf("chapters","exams","availability","rollovers").forEach{k->root.put(k,JSONArray(p.getString(k,"[]")))}
        root.put("subtopics",JSONArray().also{a->subtopics(c).forEach{a.put(it)}})
        root.put("chapterTopics",JSONArray(StudyTopicStore.exportJson(c)))
        root.put("backlog", JSONArray(StudyBacklogStore.exportJson(c)))
        root.put("lastRollover",p.getString("last_rollover",""))
        root.put("schedule",JSONObject().put("sleepStart",s.getInt("sleep_start",1320)).put("sleepEnd",s.getInt("sleep_end",360))
            .put("restSlots",s.getString("rest_slots","[]")).put("coachingPlan",s.getBoolean("coaching_plan",false))
            .put("coachingDays",s.getString("coaching_days","")).put("coachingStart",s.getInt("coaching_start",960))
            .put("coachingEnd",s.getInt("coaching_end",1080)))
        return root.toString(2)
    }

    /** Versioned local backup. API keys are deliberately excluded. */
    fun importBackup(c:Context,raw:String):Int {
        val root=JSONObject(raw)
        require(root.optString("format")=="vigil-study-backup"&&root.optInt("version")==2){"Unsupported study backup."}
        val planner=root.getJSONObject("planner")
        require(planner.optInt("version")==PlannerStore.FILE_VERSION){"Unsupported planner version."}
        val plannerTasks=planner.optJSONArray("tasks")?:error("Backup tasks are missing.")
        require(plannerTasks.length()<=500){"Backup contains more than 500 planner tasks; split the export before restoring."}
        val schedule=root.optJSONObject("schedule")?:JSONObject()
        val start=schedule.optInt("sleepStart",1320);val end=schedule.optInt("sleepEnd",360)
        require(start in 0..1439&&end in 0..1439&&start!=end){"Invalid sleep interval."}
        val coachingDaysRaw = schedule.optString("coachingDays", "")
        val coachingDayTokens = coachingDaysRaw.split(',').filter { it.isNotBlank() }
        require(coachingDaysRaw.isBlank() || coachingDayTokens.all { token -> token.toIntOrNull()?.let { it in 1..7 } == true }) { "Invalid coaching days." }
        val coachingStart = schedule.optInt("coachingStart", 960)
        val coachingEnd = schedule.optInt("coachingEnd", 1080)
        require(coachingDaysRaw.isBlank() || coachingStart in 0..1439 && coachingEnd in 1..1440 && coachingStart < coachingEnd) { "Invalid coaching time range." }
        val keys=listOf("chapters","exams","availability","rollovers","subtopics")
        val validated=keys.associateWith{k->root.optJSONArray(k)?:JSONArray()}
        val backlog = root.optJSONArray("backlog") ?: JSONArray()
        val chapterTopics = root.optJSONArray("chapterTopics") ?: JSONArray()
        require(chapterTopics.length() <= 10000) { "Backup contains too many chapter topics." }
        require(validated.values.sumOf{it.length()} + backlog.length() <= 13000){"Backup is too large."}
        require(backlog.length() <= 1000){"Backup contains more than 1,000 backlog items."}
        val restRaw=schedule.optString("restSlots","[]")
        JSONArray(restRaw)
        // PlannerStore performs the full task-field validation before any Study Setup
        // collections are replaced. Existing planner records are retained and merged.
        val imported=if(plannerTasks.length()==0)0 else PlannerStore.importJson(c,planner.toString())
        val prefs=c.getSharedPreferences("vigil_study_planning_plus",0).edit()
        keys.forEach{k->prefs.putString(k,validated.getValue(k).toString())}
        prefs.putString("last_rollover",root.optString("lastRollover","")).apply()
        StudyBacklogStore.importJson(c, backlog.toString())
        StudyTopicStore.importJson(c, chapterTopics.toString())
        c.getSharedPreferences("vigil_study_schedule",0).edit()
            .putInt("sleep_start",start).putInt("sleep_end",end)
            .putString("rest_slots",restRaw)
            .putBoolean("coaching_plan",schedule.optBoolean("coachingPlan",false))
            .putString("coaching_days",schedule.optString("coachingDays",""))
            .putInt("coaching_start",schedule.optInt("coachingStart",960))
            .putInt("coaching_end",schedule.optInt("coachingEnd",1080)).apply()
        return imported
    }
}
