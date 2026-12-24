package com.devyash.studyapp

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class FocusTimerConfig(
    val pomoWork:Int=25, val pomoBreak:Int=5, val pomoCycles:Int=4,
    val deepMins:Int=50, val oneGoStyle:String="stopwatch",
    val breakCapAllowed:Int=2, val breakCapBreakMins:Int=5, val breakCapTargetMins:Int=60
)

data class FocusPhaseLog(val kind:String,val label:String,val durationSec:Long,val endedAt:Long)
data class FocusSessionRecord(
    val id:String,val date:String,val endedAt:Long,val mode:String,val taskId:String?,
    val taskTitle:String,val subject:String,val chapter:String,val topic:String,
    val studyMinutes:Int,val rawStudySeconds:Long,val estimatedMinutes:Int,
    val breakMinutes:Int,val plannedBreakMinutes:Int,val unexpectedMinutes:Int,
    val extendedShieldLock:Boolean,val endedReason:String,val focusScore:Int,val efficiency:Int,
    val phases:List<FocusPhaseLog>,val appsUsedDuringSession:List<String> = emptyList(),
    val displayName:String=taskTitle,val specification:String="",val taskIds:List<String> = listOfNotNull(taskId),
    val rawBreakSeconds:Long=breakMinutes*60L,val rawUnexpectedSeconds:Long=unexpectedMinutes*60L
)
data class FocusTimerState(
    val active:Boolean=false,val paused:Boolean=false,val fullscreen:Boolean=false,val mode:String="pomodoro",
    val extendedShieldLock:Boolean=false,val boundTaskId:String?=null,
    val phase:String="study",val phaseIndex:Int=1,val phaseElapsedSec:Long=0L,
    val phaseTargetSec:Long=1500L,val totalStudySec:Long=0L,val totalBreakSec:Long=0L,
    val plannedBreakSec:Long=0L,val totalUnexpectedSec:Long=0L,val breaksUsed:Int=0,
    val overtimeNotified:Boolean=false,val breakEndNotified:Boolean=false,
    val lastTickWallMs:Long=0L,val pausedAtWallMs:Long=0L,val config:FocusTimerConfig=FocusTimerConfig(),
    val phaseLogs:List<FocusPhaseLog> = emptyList(),val sessionAppsUsed:List<String> = emptyList()
)

object FocusTimerStore {
    private const val PREFS="vigil_focus_timer"
    private const val STATE="timer_state_v2"
    private const val SESSIONS="timer_sessions_v2"
    private const val MAX_SEC=24L*60L*60L
    private fun p(c:Context)=c.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
    private fun today(context:Context)=StudyPlanningStore.today(context)

    private fun readConfig(o:JSONObject)=FocusTimerConfig(
        o.optInt("pomoWork",25).coerceIn(5,120),o.optInt("pomoBreak",5).coerceIn(1,30),
        o.optInt("pomoCycles",4).coerceIn(1,12),o.optInt("deepMins",50).coerceIn(15,240),
        o.optString("oneGoStyle","stopwatch").takeIf{it=="est"}?:"stopwatch",
        o.optInt("breakCapAllowed",2).coerceIn(1,5),o.optInt("breakCapBreakMins",5).coerceIn(1,30),
        o.optInt("breakCapTargetMins",60).coerceIn(15,240)
    )
    private fun configJson(c:FocusTimerConfig)=JSONObject().put("pomoWork",c.pomoWork)
        .put("pomoBreak",c.pomoBreak).put("pomoCycles",c.pomoCycles).put("deepMins",c.deepMins)
        .put("oneGoStyle",c.oneGoStyle).put("breakCapAllowed",c.breakCapAllowed)
        .put("breakCapBreakMins",c.breakCapBreakMins).put("breakCapTargetMins",c.breakCapTargetMins)
    private fun readPhases(a: JSONArray): List<FocusPhaseLog> =
        (0 until a.length()).mapNotNull { index ->
            a.optJSONObject(index)?.let { item ->
                FocusPhaseLog(
                    item.optString("kind"),
                    item.optString("label"),
                    item.optLong("durationSec").coerceAtLeast(0L),
                    item.optLong("endedAt")
                )
            }
        }
    private fun readStrings(a:JSONArray)=(0 until a.length()).mapNotNull{a.optString(it).takeIf{v->v.isNotBlank()}}.distinct()
    private fun stringsJson(items:List<String>)=JSONArray().also{a->items.forEach{a.put(it)}}
    private fun phasesJson(items:List<FocusPhaseLog>)=JSONArray().also{a->items.forEach{a.put(
        JSONObject().put("kind",it.kind).put("label",it.label).put("durationSec",it.durationSec).put("endedAt",it.endedAt))}}
    private fun parseState(c:Context):FocusTimerState {
        val o=runCatching{JSONObject(p(c).getString(STATE,"{}"))}.getOrDefault(JSONObject())
        val cfg=readConfig(o.optJSONObject("config")?:JSONObject())
        return FocusTimerState(
            active=o.optBoolean("active"),paused=o.optBoolean("paused"),fullscreen=o.optBoolean("fullscreen"),mode=o.optString("mode","pomodoro"),
            extendedShieldLock=o.optBoolean("extendedShieldLock"),boundTaskId=o.optString("boundTaskId").takeIf{it.isNotBlank()},
            phase=o.optString("phase","study"),phaseIndex=o.optInt("phaseIndex",1).coerceAtLeast(1),
            phaseElapsedSec=o.optLong("phaseElapsedSec").coerceIn(0,MAX_SEC),
            phaseTargetSec=o.optLong("phaseTargetSec",cfg.pomoWork*60L).coerceIn(0,MAX_SEC),
            totalStudySec=o.optLong("totalStudySec").coerceIn(0,MAX_SEC),totalBreakSec=o.optLong("totalBreakSec").coerceIn(0,MAX_SEC),
            plannedBreakSec=o.optLong("plannedBreakSec").coerceIn(0,MAX_SEC),totalUnexpectedSec=o.optLong("totalUnexpectedSec").coerceIn(0,MAX_SEC),
            breaksUsed=o.optInt("breaksUsed").coerceAtLeast(0),overtimeNotified=o.optBoolean("overtimeNotified"),
            breakEndNotified=o.optBoolean("breakEndNotified"),lastTickWallMs=o.optLong("lastTickWallMs"),pausedAtWallMs=o.optLong("pausedAtWallMs"),
            config=cfg,phaseLogs=readPhases(o.optJSONArray("phaseLogs")?:JSONArray()),sessionAppsUsed=readStrings(o.optJSONArray("sessionAppsUsed")?:JSONArray())
        )
    }
    private fun save(c:Context,s:FocusTimerState) {
        p(c).edit().putString(STATE,JSONObject().put("active",s.active).put("paused",s.paused).put("fullscreen",s.fullscreen)
            .put("mode",s.mode).put("extendedShieldLock",s.extendedShieldLock)
            .put("boundTaskId",s.boundTaskId?:JSONObject.NULL).put("phase",s.phase).put("phaseIndex",s.phaseIndex)
            .put("phaseElapsedSec",s.phaseElapsedSec).put("phaseTargetSec",s.phaseTargetSec)
            .put("totalStudySec",s.totalStudySec).put("totalBreakSec",s.totalBreakSec)
            .put("plannedBreakSec",s.plannedBreakSec).put("totalUnexpectedSec",s.totalUnexpectedSec)
            .put("breaksUsed",s.breaksUsed).put("overtimeNotified",s.overtimeNotified)
            .put("breakEndNotified",s.breakEndNotified).put("lastTickWallMs",s.lastTickWallMs).put("pausedAtWallMs",s.pausedAtWallMs)
            .put("config",configJson(s.config)).put("phaseLogs",phasesJson(s.phaseLogs)).put("sessionAppsUsed",stringsJson(s.sessionAppsUsed)).toString()).apply()
    }
    private fun appendPhase(s:FocusTimerState,kind:String=s.phase,label:String?=null):FocusTimerState {
        if(s.phaseElapsedSec<=0)return s
        val phaseLabel=label?:when(kind) {
            "break"->"Break ${s.breaksUsed.coerceAtLeast(1)}"
            "unexpected"->"Unexpected Task"
            "overtime"->"Study ${s.phaseIndex} (Overtime)"
            else->"Study ${s.phaseIndex}"
        }
        return s.copy(phaseLogs=s.phaseLogs+FocusPhaseLog(kind,phaseLabel,s.phaseElapsedSec,System.currentTimeMillis()))
    }
    private fun targetFor(s:FocusTimerState,context:Context?=null):Long=when(s.mode){
        "pomodoro"->s.config.pomoWork*60L
        "deep"->s.config.deepMins*60L
        "onego"->if(s.config.oneGoStyle=="est") ((context?.let{PlannerStore.all(it).firstOrNull{t->t.id==s.boundTaskId}?.plannedMinutes}?:45)*60L) else 0L
        "breakcap"->max(60L,s.config.breakCapTargetMins*60L-s.totalStudySec)
        else->s.config.pomoWork*60L
    }
    private fun tickState(input:FocusTimerState,now:Long):FocusTimerState {
        if(!input.active||input.paused||input.lastTickWallMs<=0)return input
        val delta=((now-input.lastTickWallMs)/1000L).coerceIn(0,MAX_SEC)
        if(delta<=0)return input
        val nextTick=input.lastTickWallMs+delta*1000L
        var s=input.copy(lastTickWallMs=nextTick,phaseElapsedSec=input.phaseElapsedSec+delta)
        when(s.phase){
            "break"->s=s.copy(totalBreakSec=s.totalBreakSec+delta,
                breakEndNotified=s.breakEndNotified||(s.phaseTargetSec>0&&s.phaseElapsedSec>=s.phaseTargetSec))
            "unexpected"->s=s.copy(totalUnexpectedSec=s.totalUnexpectedSec+delta)
            else->{
                s=s.copy(totalStudySec=s.totalStudySec+delta)
                if(s.mode=="pomodoro"&&s.phase=="study"&&s.phaseTargetSec>0&&s.phaseElapsedSec>=s.phaseTargetSec)
                    s=s.copy(phase="overtime",overtimeNotified=true)
            }
        }
        return s
    }
    fun snapshot(context:Context):FocusTimerState {
        val old=parseState(context);val next=tickState(old,System.currentTimeMillis())
        if(next!=old)save(context,next)
        return next
    }
    fun configure(context:Context,mode:String?=null,config:FocusTimerConfig?=null):FocusTimerState {
        val old=snapshot(context);if(old.active)return old
        val next=old.copy(mode=mode?.takeIf{it in listOf("pomodoro","deep","onego","breakcap")}?:old.mode,
            config=config?:old.config)
        save(context,next);return next
    }
    fun setExtendedShield(context:Context,enabled:Boolean){val s=snapshot(context);save(context,s.copy(extendedShieldLock=enabled))}
    fun bindTask(context:Context,id:String?){val s=snapshot(context);save(context,s.copy(boundTaskId=id))}
    fun recordUsage(context:Context,label:String) {
        val clean=label.trim().take(180)
        if(clean.isBlank())return
        val s=snapshot(context)
        if(!s.active||clean in s.sessionAppsUsed)return
        save(context,s.copy(sessionAppsUsed=(s.sessionAppsUsed+clean).takeLast(100)))
    }
    fun start(context:Context,phase:String=mode(context)):FocusTimerState {
        var s=snapshot(context)
        if(s.active){if(s.phase=="unexpected")return s;return if(s.paused)resume(context) else pause(context)}
        if(phase=="short_break"||phase=="long_break") {
            s=s.copy(active=true,paused=false,fullscreen=true,phase="break",phaseIndex=1,phaseElapsedSec=0,
                phaseTargetSec=(if(phase=="long_break")p(context).getInt("legacy_long_minutes",15) else s.config.pomoBreak)*60L,
                totalStudySec=0,totalBreakSec=0,plannedBreakSec=0,totalUnexpectedSec=0,breaksUsed=1,
                lastTickWallMs=System.currentTimeMillis(),phaseLogs=listOf(FocusPhaseLog("started","Started timer",0,System.currentTimeMillis())),sessionAppsUsed=emptyList())
            save(context,s);return s
        }
        s=s.copy(active=true,paused=false,fullscreen=true,phase="study",phaseIndex=1,phaseElapsedSec=0,
            phaseTargetSec=targetFor(s,context),totalStudySec=0,totalBreakSec=0,plannedBreakSec=0,
            totalUnexpectedSec=0,breaksUsed=0,overtimeNotified=false,breakEndNotified=false,
            lastTickWallMs=System.currentTimeMillis(),phaseLogs=listOf(FocusPhaseLog("started","Started timer",0,System.currentTimeMillis())))
        save(context,s);StudyEventLedger.record(context,"timer_session_started",JSONObject().put("mode",s.mode)
            .put("boundTaskId",s.boundTaskId?:JSONObject.NULL).put("extendedShieldLock",s.extendedShieldLock))
        return s
    }
    fun pause(context:Context):FocusTimerState {val s=snapshot(context);if(!s.active)return s;return s.copy(paused=true,lastTickWallMs=0,pausedAtWallMs=System.currentTimeMillis()).also{save(context,it);StudyEventLedger.record(context,"timer_paused",JSONObject().put("phase",it.phase))}}
    fun resume(context:Context):FocusTimerState {val s=parseState(context);if(!s.active)return s;val now=System.currentTimeMillis();val paused=((now-s.pausedAtWallMs)/1000L).coerceAtLeast(0);return s.copy(paused=false,lastTickWallMs=now,pausedAtWallMs=0,phaseLogs=if(paused>0)s.phaseLogs+FocusPhaseLog("paused","Paused",paused,now) else s.phaseLogs).also{save(context,it);StudyEventLedger.record(context,"timer_resumed",JSONObject().put("phase",it.phase))}}
    fun takeBreak(context:Context):FocusTimerState {
        var s=snapshot(context);if(!s.active||s.phase=="break"||s.phase=="unexpected")return s
        if(s.mode=="breakcap"&&s.breaksUsed>=s.config.breakCapAllowed)return s
        s=appendPhase(s)
        val mins=if(s.mode=="breakcap")s.config.breakCapBreakMins else s.config.pomoBreak
        s=s.copy(phase="break",paused=false,phaseElapsedSec=0,phaseTargetSec=mins*60L,
            breaksUsed=s.breaksUsed+1,plannedBreakSec=s.plannedBreakSec+mins*60L,
            breakEndNotified=false,lastTickWallMs=System.currentTimeMillis())
        save(context,s);StudyEventLedger.record(context,"timer_break_started",JSONObject().put("breakNumber",s.breaksUsed).put("minutes",mins));return s
    }
    fun resumeStudy(context:Context):FocusTimerState {
        var s=snapshot(context);if(!s.active||s.phase!="break")return s
        s=appendPhase(s)
        s=s.copy(phase="study",phaseIndex=s.phaseIndex+1,paused=false,phaseElapsedSec=0,
            phaseTargetSec=targetFor(s,context),overtimeNotified=false,breakEndNotified=false,lastTickWallMs=System.currentTimeMillis())
        save(context,s);return s
    }
    fun startUnexpected(context:Context):FocusTimerState {
        var s=snapshot(context);if(!s.active||s.phase=="unexpected"||s.phase=="break")return s
        s=appendPhase(s)
        s=s.copy(phase="unexpected",phaseElapsedSec=0,phaseTargetSec=0,paused=false,lastTickWallMs=System.currentTimeMillis())
        save(context,s);StudyEventLedger.record(context,"timer_unexpected_started",JSONObject());return s
    }
    fun endUnexpected(context:Context,note:String):FocusTimerState {
        var s=snapshot(context);if(!s.active||s.phase!="unexpected")return s
        s=appendPhase(s,"unexpected",note.ifBlank{"Unplanned interruption"})
        s=s.copy(phase="study",phaseIndex=s.phaseIndex+1,phaseElapsedSec=0,phaseTargetSec=targetFor(s,context),
            paused=false,lastTickWallMs=System.currentTimeMillis())
        save(context,s);StudyEventLedger.record(context,"timer_unexpected_ended",JSONObject().put("note",note.take(200))
            .put("durationSeconds",s.phaseLogs.lastOrNull()?.durationSec?:0));return s
    }
    fun finish(context:Context,reason:String):FocusSessionRecord? {
        var s=snapshot(context);if(!s.active)return null
        s=appendPhase(s)
        val task=PlannerStore.all(context).firstOrNull{it.id==s.boundTaskId}
        val studyMins=(s.totalStudySec/60.0).roundToInt().coerceAtLeast(if(reason=="finish")1 else 0)
        val breakMins=(s.totalBreakSec/60.0).roundToInt()
        val planned=(s.plannedBreakSec/60.0).roundToInt()
        val unexpected=(s.totalUnexpectedSec/60.0).roundToInt()
        val abandoned=reason=="stop_short"||reason=="dont_record"
        val denom=max(studyMins,10)
        val excess=max(0,breakMins-planned)
        val d=.9*(excess.toDouble()/denom)+.7*(unexpected.toDouble()/denom)+.18*s.sessionAppsUsed.size
        val score=if(abandoned) (100.0/(1+1.15*Math.pow(d+.45,1.6))).roundToInt().coerceIn(5,100)
            else if(d<=0)100 else (100.0/(1+1.15*Math.pow(d,1.6))).roundToInt().coerceIn(5,100)
        val est=task?.plannedMinutes?:when(s.mode){"deep"->s.config.deepMins;"pomodoro"->s.config.pomoWork;else->max(25,s.config.breakCapTargetMins)}
        val ratio=if(studyMins<=0||est<=0)1.0 else studyMins.toDouble()/est
        val efficiency=if(ratio<=1)100 else (100.0/(1+.85*Math.pow(ratio-1,1.8))).roundToInt().coerceIn(10,100)
        val sessionNumber=recentSessions(context,500).count { it.date==today(context) && it.taskId==null }+1
        val defaultName=if(task==null) "Recorded session $sessionNumber "+SimpleDateFormat("dd-MM-yyyy",Locale.ROOT).format(Date()) else task.title
        val record=FocusSessionRecord(UUID.randomUUID().toString(),today(context),System.currentTimeMillis(),s.mode,
            task?.id,task?.title?:"Free Focus Session",task?.subject?:"General",task?.chapter?:"General",StudyTopicStore.all(context).firstOrNull{it.id==task?.topicId}?.title?: "General",
            if(abandoned)0 else studyMins,s.totalStudySec,est,breakMins,planned,unexpected,
            s.extendedShieldLock,reason,score,efficiency,s.phaseLogs,s.sessionAppsUsed,defaultName,"",listOfNotNull(task?.id),s.totalBreakSec,s.totalUnexpectedSec)
        val arr=JSONArray(p(context).getString(SESSIONS,"[]"))
        arr.put(sessionJson(record))
        val keep=JSONArray();for(i in max(0,arr.length()-499) until arr.length())keep.put(arr.get(i))
        p(context).edit().putString(SESSIONS,keep.toString()).apply()
        if(!abandoned&&task!=null){
            val logged=studyMins
            val updatedTask=task.copy(status=if(reason=="finish")"completed" else task.status,
                loggedMinutes=task.loggedMinutes+logged,completedAt=if(reason=="finish")System.currentTimeMillis() else task.completedAt)
            PlannerStore.update(context,updatedTask)
            StudyEventLedger.record(context,"timer_task_time_logged",JSONObject().put("taskId",task.id).put("minutes",logged))
            if(reason=="finish") StudyTopicStore.syncTaskChange(context,task,updatedTask)
        }
        val reset=s.copy(active=false,paused=false,fullscreen=false,phase="study",phaseIndex=1,phaseElapsedSec=0,phaseTargetSec=targetFor(s,context),
            totalStudySec=0,totalBreakSec=0,plannedBreakSec=0,totalUnexpectedSec=0,breaksUsed=0,
            lastTickWallMs=0,phaseLogs=emptyList(),sessionAppsUsed=emptyList())
        save(context,reset)
        StudyEventLedger.record(context,"timer_session_finished",JSONObject().put("reason",reason).put("studyMinutes",record.studyMinutes)
            .put("focusScore",score).put("efficiency",efficiency))
        return record
    }
    private fun sessionJson(r:FocusSessionRecord)=JSONObject().put("id",r.id).put("date",r.date).put("endedAt",r.endedAt)
        .put("mode",r.mode).put("taskId",r.taskId?:JSONObject.NULL).put("taskTitle",r.taskTitle).put("subject",r.subject)
        .put("chapter",r.chapter).put("topic",r.topic).put("studyMinutes",r.studyMinutes).put("rawStudySeconds",r.rawStudySeconds)
        .put("estimatedMinutes",r.estimatedMinutes).put("breakMinutes",r.breakMinutes).put("plannedBreakMinutes",r.plannedBreakMinutes)
        .put("unexpectedMinutes",r.unexpectedMinutes).put("extendedShieldLock",r.extendedShieldLock).put("endedReason",r.endedReason)
        .put("focusScore",r.focusScore).put("efficiency",r.efficiency).put("phases",phasesJson(r.phases)).put("appsUsedDuringSession",stringsJson(r.appsUsedDuringSession))
        .put("displayName",r.displayName).put("specification",r.specification).put("taskIds",stringsJson(r.taskIds))
        .put("rawBreakSeconds",r.rawBreakSeconds).put("rawUnexpectedSeconds",r.rawUnexpectedSeconds)
    private fun parseSession(o:JSONObject)=FocusSessionRecord(o.optString("id"),o.optString("date"),o.optLong("endedAt"),
        o.optString("mode"),o.optString("taskId").takeIf{it.isNotBlank()&&it!="null"},o.optString("taskTitle"),
        o.optString("subject"),o.optString("chapter"),o.optString("topic"),o.optInt("studyMinutes"),
        o.optLong("rawStudySeconds"),o.optInt("estimatedMinutes"),o.optInt("breakMinutes"),o.optInt("plannedBreakMinutes"),
        o.optInt("unexpectedMinutes"),o.optBoolean("extendedShieldLock"),o.optString("endedReason"),o.optInt("focusScore"),
        o.optInt("efficiency"),readPhases(o.optJSONArray("phases")?:JSONArray()),readStrings(o.optJSONArray("appsUsedDuringSession")?:JSONArray()),
        o.optString("displayName",o.optString("taskTitle")),o.optString("specification"),
        readStrings(o.optJSONArray("taskIds")?:JSONArray()).ifEmpty { listOfNotNull(o.optString("taskId").takeIf{it.isNotBlank()&&it!="null"}) },
        o.optLong("rawBreakSeconds",o.optInt("breakMinutes")*60L),o.optLong("rawUnexpectedSeconds",o.optInt("unexpectedMinutes")*60L))
    fun recentSessions(context:Context,limit:Int=20):List<FocusSessionRecord> = runCatching {
        val a=JSONArray(p(context).getString(SESSIONS,"[]"))
        (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let(::parseSession)}.sortedByDescending{it.endedAt}.take(limit)
    }.getOrDefault(emptyList())

    fun importSessions(context:Context, raw:JSONArray):Int {
        require(raw.length() <= 500) { "A backup may contain at most 500 focus sessions." }
        val imported = (0 until raw.length()).map { index ->
            val item = raw.optJSONObject(index) ?: error("Focus session " + (index + 1) + " is invalid.")
            parseSession(item) ?: error("Focus session " + (index + 1) + " could not be read.")
        }
        val merged = (recentSessions(context, 500) + imported).distinctBy { it.id }
            .sortedBy { it.endedAt }.takeLast(500)
        val array = JSONArray()
        merged.forEach { array.put(sessionJson(it)) }
        p(context).edit().putString(SESSIONS, array.toString()).apply()
        return imported.size
    }
    fun updateSessionDetails(context:Context,id:String,name:String,specification:String,subject:String="General",chapter:String="General",topic:String="General"):Boolean {
        val sessions=recentSessions(context,500)
        val target=sessions.firstOrNull{it.id==id} ?: return false
        val updated=target.copy(displayName=name.trim().take(100).ifBlank{target.displayName},specification=specification.trim().take(1200),
            subject=subject.trim().take(60).ifBlank{"General"},chapter=chapter.trim().take(100).ifBlank{"General"},topic=topic.trim().take(120).ifBlank{"General"})
        val array=JSONArray()
        sessions.map{if(it.id==id)updated else it}.sortedBy{it.endedAt}.forEach{array.put(sessionJson(it))}
        p(context).edit().putString(SESSIONS,array.toString()).apply()
        return true
    }
    fun updateSessionTaskBindings(context:Context,id:String,taskIds:List<String>):Boolean {
        val valid=PlannerStore.all(context).filter{it.id in taskIds}.map{it.id}.distinct()
        val sessions=recentSessions(context,500)
        val target=sessions.firstOrNull{it.id==id}?:return false
        val primary=valid.firstOrNull()?.let{taskId->PlannerStore.all(context).firstOrNull{it.id==taskId}}
        val updated=target.copy(taskIds=valid,taskId=valid.firstOrNull(),
            taskTitle=primary?.title?:target.taskTitle,subject=primary?.subject?:target.subject,
            chapter=primary?.chapter?:target.chapter,
            topic=primary?.let{t->StudyTopicStore.all(context).firstOrNull{it.id==t.topicId}?.title}?:target.topic)
        val array=JSONArray()
        sessions.map{if(it.id==id)updated else it}.sortedBy{it.endedAt}.forEach{array.put(sessionJson(it))}
        p(context).edit().putString(SESSIONS,array.toString()).apply()
        return true
    }
    fun sessionsForTask(context:Context,taskId:String):List<FocusSessionRecord> =
        recentSessions(context,500).filter{taskId in it.taskIds || it.taskId==taskId}
    fun todaySessions(context:Context)=recentSessions(context,200).filter{it.date==today(context)}
    fun mode(context:Context)=snapshot(context).mode
    fun sessions(context:Context)=recentSessions(context,500).count{it.endedReason=="record"||it.endedReason=="finish"}
    fun isRunning(context:Context)=snapshot(context).let{it.active&&!it.paused}
    fun isPaused(context:Context)=snapshot(context).let{it.active&&it.paused}
    fun remainingMs(context:Context):Long {val s=snapshot(context);return when(s.phase){
        "overtime","unexpected"->0L
        else->(s.phaseTargetSec-s.phaseElapsedSec).coerceAtLeast(0)*1000L
    }}
    fun displaySeconds(s:FocusTimerState):Long=when {
        s.phase=="overtime" -> (s.phaseElapsedSec-s.phaseTargetSec).coerceAtLeast(0)
        s.phase=="unexpected" -> s.phaseElapsedSec
        s.mode=="onego"&&s.config.oneGoStyle=="stopwatch"&&s.phase=="study" -> s.phaseElapsedSec
        else -> s.phaseTargetSec-s.phaseElapsedSec
    }
    fun phaseLabel(s:FocusTimerState):String {
        if(!s.active)return "Tap Clock to Start"
        if(s.phase=="unexpected")return "Unexpected Task (Paused)"
        if(s.paused)return "Paused"
        return when(s.phase){
            "overtime"->"Study ${s.phaseIndex} · Overtime"
            "break"->"Break ${s.breaksUsed}"
            else->"${s.mode.uppercase()} · Study ${s.phaseIndex}"
        }
    }
    fun durationMinutes(context:Context,phase:String):Int {
        val c=snapshot(context).config
        return when(phase){"short_break"->c.pomoBreak;"long_break"->c.pomoBreak*3;else->c.pomoWork}
    }
    fun setDurations(context:Context,focus:Int,short:Int,long:Int) {
        val s=snapshot(context)
        val cfg=s.config.copy(pomoWork=focus.coerceIn(5,120),pomoBreak=short.coerceIn(1,30))
        save(context,s.copy(config=cfg))
        p(context).edit().putInt("legacy_long_minutes",long.coerceIn(1,90)).apply()
        StudyEventLedger.record(context,"timer_durations_updated",JSONObject().put("focusMinutes",cfg.pomoWork)
            .put("shortBreakMinutes",cfg.pomoBreak).put("longBreakMinutes",long.coerceIn(1,90)))
    }
    fun completePhase(context:Context):String {val s=snapshot(context);return if(s.phase=="break")resumeStudy(context).phase else takeBreak(context).phase}
    fun minimize(context:Context):FocusTimerState { val s=snapshot(context);return s.copy(fullscreen=false).also{save(context,it)} }
    fun expand(context:Context):FocusTimerState { val s=snapshot(context);return s.copy(fullscreen=true).also{save(context,it)} }
    fun stop(context:Context) {val s=snapshot(context);save(context,s.copy(active=false,paused=false,fullscreen=false,phase="study",phaseElapsedSec=0,
        totalStudySec=0,totalBreakSec=0,plannedBreakSec=0,totalUnexpectedSec=0,breaksUsed=0,lastTickWallMs=0,phaseLogs=emptyList()))}
}
