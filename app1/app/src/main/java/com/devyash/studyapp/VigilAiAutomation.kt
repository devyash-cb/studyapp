package com.devyash.studyapp

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Persistent, local-first scheduler, queue, report archive and compact AI Coach notes. */
object VigilAiAutomation {
    private const val PREFS="vigil_ai_automation"
    private const val QUEUE="queue"
    private const val HISTORY="history"
    private const val NOTES="coach_notes"
    private const val NOTEBOOKS="coach_notebooks"
    private const val CHAT_NOTE_LIMIT=70000
    private const val AUTOMATION_NOTE_LIMIT=40000
    private fun prefs(c:Context)=c.getSharedPreferences(PREFS,0)
    private fun read(c:Context,k:String)=runCatching{JSONArray(prefs(c).getString(k,"[]"))}.getOrDefault(JSONArray())
    private fun write(c:Context,k:String,a:JSONArray){prefs(c).edit().putString(k,a.toString()).apply()}
    private val validNotebookIds=listOf("daily","next_day_plan","weekly","monthly","general_chat")
    private fun limitFor(id:String)=if(id=="general_chat") CHAT_NOTE_LIMIT else AUTOMATION_NOTE_LIMIT
    private fun readNotebooks(c:Context):JSONObject {
        val p=prefs(c)
        val stored=p.getString(NOTEBOOKS,null)
        if(stored!=null)return runCatching{JSONObject(stored)}.getOrDefault(JSONObject())
        val migrated=p.getString(NOTES,"").orEmpty().take(CHAT_NOTE_LIMIT)
        val initial=JSONObject().put("general_chat",migrated)
        p.edit().putString(NOTEBOOKS,initial.toString()).apply()
        return initial
    }
    fun notes(c:Context)=notes(c,"general_chat")
    fun notes(c:Context,notebookId:String)=readNotebooks(c).optString(notebookId).take(limitFor(notebookId))
    fun saveNotes(c:Context,value:String)=saveNotes(c,"general_chat",value)
    fun saveNotes(c:Context,notebookId:String,value:String) {
        require(notebookId in validNotebookIds){"Unknown AI Coach notebook."}
        val all=readNotebooks(c).put(notebookId,value.take(limitFor(notebookId)))
        prefs(c).edit().putString(NOTEBOOKS,all.toString()).putString(NOTES,all.optString("general_chat")).apply()
    }
    fun notebookIds()=validNotebookIds
    fun notebookLimit(notebookId:String)=limitFor(notebookId)
    fun saveAutomationConfig(c:Context,id:String,value:String) {
        require(id in listOf("daily","next_day_plan","weekly","monthly"))
        prefs(c).edit().putString("automation_config_"+id,value.take(2000)).apply()
    }
    fun automationConfig(c:Context,id:String)=prefs(c).getString("automation_config_"+id,"").orEmpty()

    /** Build the exact next scheduled prompt for the selected workflow, including current local data. */
    fun scheduledPromptPreview(c:Context,period:String):String {
        require(period in listOf("daily","next_day_plan","weekly","monthly")) { "Unknown scheduled automation." }
        val nextTriggerAt=when(period) {
            "daily","next_day_plan" -> nextDaily(c)
            "weekly" -> nextWeekly(c)
            else -> nextMonthly(c)
        }
        val triggerDate=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT)
            .format(java.util.Date(nextTriggerAt))
        val key=if(period=="next_day_plan") triggerDate else shiftLogicalDate(triggerDate,-1)
        return buildScheduledPrompt(c,period,key)
    }
    /** Apply the model explicit note-update block by asking High-tier AI to rewrite one bounded notebook. */
    fun applyNoteUpdate(c:Context,response:String,notebookId:String="general_chat"):String {
        val modern = Regex(
            """<ai\s+note\s+update(?:\s+notebook=["']([^"']+)["'])?\s*>(.*?)</ai\s+note\s+update>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(response)
        val start="<Ai coach in app notes - update/add - start>"
        val end="<Ai coach in app notes - update/add - end>"
        val legacyStart=response.indexOf(start)
        val legacyEnd=if(legacyStart>=0) response.indexOf(end,legacyStart+start.length) else -1
        val targetId=modern?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: notebookId
        require(targetId in validNotebookIds) { "AI note update referenced an unknown notebook." }
        val a=modern?.range?.first ?: legacyStart
        val b=modern?.range?.last?.plus(1) ?: if(legacyEnd>=0) legacyEnd+end.length else -1
        if(a<0 || b<=a) return response
        val addition=modern?.groupValues?.getOrNull(2)?.trim()
            ?: response.substring(legacyStart+start.length,legacyEnd).trim()
        require(addition.isNotBlank()){"AI note update block was empty."}
        val limit=limitFor(targetId)
        val old=notes(c,targetId).ifBlank{"(No existing notes.)"}
        val prompt="""Rewrite the complete local AI Coach notes. Incorporate the new information, preserve useful current facts, merge duplicates, remove stale/conflicting notes where appropriate, and keep the result concise. Do not add assumptions. Return ONLY the replacement notes, no markdown fences or explanation. Hard limit: $limit characters.
CURRENT NOTES:
$old
NEW INFORMATION:
$addition"""
        val compacted=AiRequestExecutor.generate(c,AiWorkload.COMPLEX_REASONING,prompt).trim()
        require(compacted.isNotBlank()&&compacted.length<=limit){"The rewritten notes were empty or exceeded the storage limit."}
        saveNotes(c,targetId,compacted)
        return (response.substring(0,a)+response.substring(b)).trim()
    }
    fun queue(c:Context):List<JSONObject> {
        val a=read(c,QUEUE)
        return (0 until a.length()).mapNotNull{a.optJSONObject(it)}
    }

    /** Stop future automatic attempts for one queued/failed job without touching other jobs. */
    @Synchronized fun cancelAutomaticRetry(c:Context,id:String):Boolean {
        val a=read(c,QUEUE)
        var changed=false
        for(i in 0 until a.length()) {
            val job=a.optJSONObject(i)?:continue
            if(job.optString("id")==id && job.optString("status") in listOf("queued","failed")) {
                job.put("status","cancelled").put("nextRunAt",0L).put("error","Automatic retry stopped by user.")
                changed=true
            }
        }
        if(changed) write(c,QUEUE,a)
        return changed
    }
    fun history(c:Context,period:String?=null,limit:Int=100)= (0 until read(c,HISTORY).length()).mapNotNull{read(c,HISTORY).optJSONObject(it)}
        .filter{period==null||it.optString("period")==period}.sortedByDescending{it.optLong("createdAt")}.take(limit)

    @Synchronized fun enqueue(c:Context,period:String,key:String):String {
        val a=read(c,QUEUE);val id=period+":"+key
        if((0 until a.length()).any{a.optJSONObject(it)?.let{o->o.optString("id")==id&&o.optString("status") in listOf("queued","running")}==true})return id
        a.put(JSONObject().put("id",id).put("period",period).put("periodKey",key).put("createdAt",System.currentTimeMillis()).put("status","queued").put("attempts",0))
        write(c,QUEUE,a);return id
    }
    private fun update(c:Context,id:String,status:String,error:String=""){
        val a=read(c,QUEUE);for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;if(o.optString("id")==id){o.put("status",status).put("error",error);if(status=="running")o.put("attempts",o.optInt("attempts")+1)}}
        write(c,QUEUE,a)
    }
    private fun archive(c:Context,o:JSONObject){
        val old=history(c,null,199).filterNot{it.optString("id")==o.optString("id")}.reversed();val a=JSONArray()
        (old+o).takeLast(200).forEach{a.put(it)};write(c,HISTORY,a)
    }
    /** Manual external-file Coach mode: cancel legacy alarms and clear queued API work. */
    @Synchronized fun scheduleAll(c:Context){
        val am=c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf("daily","weekly","monthly").forEach { kind ->
            val intent=Intent(c,VigilAutomationReceiver::class.java).setAction("com.devyash.vigil.AI_"+kind.uppercase())
            val pending=PendingIntent.getBroadcast(c,kind.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.cancel(pending);pending.cancel()
        }
        val queueIntent=Intent(c,VigilAutomationReceiver::class.java).setAction(QUEUE_ACTION)
        val queuePending=PendingIntent.getBroadcast(c,7001,queueIntent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(queuePending);queuePending.cancel()
        write(c,QUEUE,JSONArray())
        prefs(c).edit().remove("queue_next_allowed_at").putBoolean("external_file_coach_mode",true).apply()
    }
    private fun schedule(c:Context,am:AlarmManager,kind:String,at:Long){
        val i=Intent(c,VigilAutomationReceiver::class.java).setAction("com.devyash.vigil.AI_"+kind.uppercase())
        val p=PendingIntent.getBroadcast(c,kind.hashCode(),i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if(Build.VERSION.SDK_INT>=23)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,p) else am.set(AlarmManager.RTC_WAKEUP,at,p)
    }
    private fun boundary(c:Context,cal:Calendar){val m=VigilSettingsStore.dayConcludeMinute(c);cal.set(Calendar.HOUR_OF_DAY,m/60);cal.set(Calendar.MINUTE,m%60);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0)}
    private fun nextDaily(c:Context):Long{val n=System.currentTimeMillis();val x=Calendar.getInstance();boundary(c,x);if(x.timeInMillis<=n)x.add(Calendar.DATE,1);return x.timeInMillis}
    private fun nextWeekly(c:Context):Long{
        val n=System.currentTimeMillis();val x=Calendar.getInstance();val minute=VigilSettingsStore.dayConcludeMinute(c);boundary(c,x)
        // A logical Sunday ending before 06:00 concludes on calendar Monday.
        val targetDay=if(minute<=360)Calendar.MONDAY else Calendar.SUNDAY
        x.add(Calendar.DATE,(targetDay-x.get(Calendar.DAY_OF_WEEK)+7)%7)
        if(x.timeInMillis<=n)x.add(Calendar.DATE,7)
        return x.timeInMillis
    }
    private fun nextMonthly(c:Context):Long{
        val n=System.currentTimeMillis();val x=Calendar.getInstance();val minute=VigilSettingsStore.dayConcludeMinute(c);boundary(c,x)
        // A logical month's final day concludes on the first calendar day of the next month
        // when the configured boundary is in the 00:00–06:00 previous-day window.
        if(minute<=360){x.add(Calendar.MONTH,1);x.set(Calendar.DAY_OF_MONTH,1)}
        else x.set(Calendar.DAY_OF_MONTH,x.getActualMaximum(Calendar.DAY_OF_MONTH))
        if(x.timeInMillis<=n){x.add(Calendar.MONTH,1);if(minute<=360)x.set(Calendar.DAY_OF_MONTH,1) else x.set(Calendar.DAY_OF_MONTH,x.getActualMaximum(Calendar.DAY_OF_MONTH))}
        return x.timeInMillis
    }
    private fun shiftLogicalDate(value:String,days:Int):String {
        val parser=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).apply{isLenient=false}
        val parsed=parser.parse(value)?:error("Invalid logical date: $value")
        val calendar=Calendar.getInstance().apply{time=parsed;add(Calendar.DAY_OF_YEAR,days)}
        return parser.format(calendar.time)
    }
    /** Scheduled model calls are disabled; manual Coach exports are user initiated. */
    fun trigger(c:Context,kind:String) { scheduleAll(c) }
    private fun online(c:Context):Boolean{val cm=c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager;val n=cm.activeNetwork?:return false;val cap=cm.getNetworkCapabilities(n)?:return false;return cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)}
    const val QUEUE_ACTION="com.devyash.vigil.AI_QUEUE_STEP"
    private const val SPACING_MS=10L*60L*1000L
    private const val RETRY_CYCLE_MS=3L*60L*60L*1000L
    @Synchronized private fun scheduleQueueStep(c:Context,at:Long){
        val am=c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent=Intent(c,VigilAutomationReceiver::class.java).setAction(QUEUE_ACTION)
        val pending=PendingIntent.getBroadcast(c,7001,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if(Build.VERSION.SDK_INT>=23)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pending) else am.set(AlarmManager.RTC_WAKEUP,at,pending)
    }
    @Synchronized private fun updateJob(c:Context,id:String,mutate:(JSONObject)->Unit){
        val a=read(c,QUEUE)
        for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;if(o.optString("id")==id)mutate(o)}
        write(c,QUEUE,a)
    }
    @Synchronized private fun updateStatus(c:Context,id:String,status:String,error:String="",nextRunAt:Long=0L){
        updateJob(c,id){o->o.put("status",status).put("error",error).put("nextRunAt",nextRunAt)}
    }
    @Volatile private var queueWorkerRunning=false
    fun processQueue(c:Context) {
        // Intentionally disabled: no background queue may send study data to an AI provider.
        scheduleAll(c)
        return
    }
    private fun legacyProcessQueueDisabled(c:Context){
        if(!online(c)){scheduleQueueStep(c,System.currentTimeMillis()+SPACING_MS);return}
        val now=System.currentTimeMillis()
        val gate=prefs(c).getLong("queue_next_allowed_at",0L)
        if(gate>now){scheduleQueueStep(c,gate);return}
        synchronized(this){if(queueWorkerRunning)return;queueWorkerRunning=true}
        Thread {
            try {
                val now=System.currentTimeMillis()
                val due=queue(c).filter{it.optString("status") in listOf("queued","failed") && it.optLong("nextRunAt",0L)<=now}
                    .minByOrNull{it.optLong("createdAt",0L)}
                if(due==null){
                    val next=queue(c).filter{it.optString("status") in listOf("queued","failed")}
                        .map{it.optLong("nextRunAt",0L)}.filter{it>0L}.minOrNull()
                    if(next!=null)scheduleQueueStep(c,next)
                    return@Thread
                }
                val id=due.optString("id");val period=due.optString("period");val key=due.optString("periodKey")
                val attempt=due.optInt("attempts",0)+1
                updateJob(c,id){it.put("status","running").put("attempts",attempt).put("lastAttemptAt",now)}
                val result=runCatching{runJob(c,period,key)}
                result.onSuccess{rawBody->
                    val noted=runCatching{applyNoteUpdate(c,rawBody,period)}.getOrDefault(rawBody)
                    val body=prepareAutomationBody(c,period,noted)
                    updateStatus(c,id,"completed")
                    archive(c,JSONObject().put("id",id).put("period",period).put("periodKey",key).put("createdAt",now).put("status","completed").put("body",body).put("tier","High").put("attempts",attempt))
                    AiChatStore.add(c,"assistant",body,"Automation · "+period.replace('_',' ').uppercase(),"automation:"+id)
                    AiReportHistory.save(c,"Automation · "+period.replace('_',' ').uppercase(),body)
                    notify(c,period.replace('_',' ').uppercase()+" ready","Your Vigil AI analysis is ready in AI Coach.")
                }.onFailure{e->
                    val exhausted=attempt>=3
                    val retryAt=now+(if(exhausted)RETRY_CYCLE_MS else SPACING_MS)
                    updateJob(c,id){o->o.put("status","failed").put("error",e.message?:e.javaClass.simpleName)
                        .put("attempts",if(exhausted)0 else attempt).put("nextRunAt",retryAt)}
                    archive(c,JSONObject().put("id",id).put("period",period).put("periodKey",key).put("createdAt",now)
                        .put("status","failed").put("error",e.message?:e.javaClass.simpleName).put("attemptsInCycle",attempt)
                        .put("retryAt",retryAt).put("tier","High"))
                    if(exhausted)notify(c,"Automation needs attention",period.replace('_',' ').uppercase()+" failed three times. Vigil will retry in 3 hours.")
                }
            } finally {
                synchronized(this){queueWorkerRunning=false}
                val now=System.currentTimeMillis()
                val pending=queue(c).filter{it.optString("status") in listOf("queued","failed")}
                if(pending.isNotEmpty()){
                    val due=pending.filter{it.optLong("nextRunAt",0L)<=now}
                    val next=if(due.isNotEmpty())now+SPACING_MS else pending.map{it.optLong("nextRunAt",now+SPACING_MS)}.minOrNull()?:now+SPACING_MS
                    prefs(c).edit().putLong("queue_next_allowed_at",next).apply()
                    scheduleQueueStep(c,next)
                } else {
                    prefs(c).edit().remove("queue_next_allowed_at").apply()
                }
            }
        }.start()
    }
    private fun prepareAutomationBody(c:Context,period:String,raw:String):String {
        if(period!="next_day_plan")return raw
        val plannerBlock=Regex(
            """<planner\s+draft(?:\s+name=["'][^"']*["'])?\s*>([\s\S]*?)</planner\s+draft>""",
            RegexOption.IGNORE_CASE
        )
        val fence=96.toChar().toString().repeat(3)
        val fenced=Regex(Regex.escape(fence)+"(?:json)?\\s*([\\s\\S]*?)"+Regex.escape(fence),RegexOption.IGNORE_CASE).find(raw)
        val candidate=if(plannerBlock.containsMatchIn(raw))raw else fenced?.groupValues?.get(1)?.trim()?:raw.trim()
        val parsed=runCatching{AiOutputValidator.parseTaskDraft(candidate,c,requireSlots=StudyPlanningStore.availability(c).isNotEmpty())}.getOrNull()
        if(parsed==null) {
            return if(plannerBlock.containsMatchIn(raw)||fenced!=null) {
                plannerBlock.replace(raw,"").trim()+
                    "\n\n## Planner draft needs correction\n\nThe automated plan was generated but did not pass local task validation. No tasks were imported. Open AI Coach and request the next-day plan again after checking your schedule and planner data."
            } else raw
        }
        AiDraftApproval.save(c,parsed)
        val visible=plannerBlock.replace(raw,"").replace(Regex(Regex.escape(fence)+"(?:json)?[\\s\\S]*?"+Regex.escape(fence),RegexOption.IGNORE_CASE),"").trim()
        val rows=parsed.joinToString("\n") { "- **"+it.title+"** · "+it.subject+" · "+it.chapter+" · "+it.plannedDate.ifBlank { "Unscheduled" }+" · "+it.plannedMinutes+" min" }
        return visible+"\n\n## Proposed next-day tasks\n\n"+rows+
            "\n\n**Review required:** these tasks are staged in the AI approval queue. They will not enter your planner until you approve them."
    }

    private fun buildScheduledPrompt(c:Context,period:String,key:String):String {
        val data=AiContextBuilder.buildAutomation(c,period,key)
        val latest=history(c,period,10).firstOrNull()?.optString("body").orEmpty()
        val instruction=AiKnowledgeBase.automationPrompt(c,period)
            .replace("{{PERIOD_KEY}}",if(period=="monthly")key.take(7) else key)
        val accountability="You are Vigil's firm but respectful academic accountability coach. Be direct and evidence-led. Compare planned work with recorded work, identify recurring missed commitments, repeated rollovers, time-of-day patterns and app/site switching only when the supplied records support them. Distinguish facts from interpretations and correlation from cause. Call out inconsistencies plainly without shaming, insults, threats or guilt. Acknowledge genuine constraints and end with a concrete next action. Never invent marks, mastery or availability."
        val prompt=accountability+"\n"+instruction+
            "\nLOCAL AI COACH NOTES (compact persistent context):\n"+notes(c,period).ifBlank{"(none)"}+
            "\nPREVIOUS REPORT FOR TREND CONTINUITY:\n"+latest.take(5000)+
            "\nLOCAL SOURCE DATA JSON:\n"+data.toString()
        val configured=automationConfig(c,period)
        return prompt+
            "\n\nAUTOMATION-SPECIFIC USER CONFIGURATION:\n"+
            configured.ifBlank{"(default instructions)"}+
            "\nIf useful, append an update block exactly as <Ai coach in app notes - update/add - start> ... <Ai coach in app notes - update/add - end>. Only include genuinely new durable facts."
    }
    private fun runJob(c:Context,period:String,key:String):String =
        AiRequestExecutor.generate(c,AiWorkload.WEEKLY_COACH,buildScheduledPrompt(c,period,key))
    private fun notify(c:Context,title:String,msg:String){
        val nm=c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("vigil_ai_automation","Vigil AI reports",NotificationManager.IMPORTANCE_DEFAULT))
        val b=if(Build.VERSION.SDK_INT>=26)android.app.Notification.Builder(c,"vigil_ai_automation") else @Suppress("DEPRECATION") android.app.Notification.Builder(c)
        nm.notify((System.currentTimeMillis()%Int.MAX_VALUE).toInt(),b.setSmallIcon(R.drawable.vigil_notification).setContentTitle(title).setContentText(msg).build())
    }
}
class VigilAutomationReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){VigilAiAutomation.scheduleAll(c)}}
class VigilNetworkReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){VigilAiAutomation.scheduleAll(c)}}
