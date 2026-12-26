package com.devyash.studyapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

data class SyllabusChapter(val id:String,val subject:String,val chapter:String,val status:String,val weightage:Double?,val classLevel:Int=0)
data class StudyExam(val id:String,val title:String,val date:String,val note:String)
data class AvailabilityBlock(val id:String,val day:Int,val start:Int,val end:Int,val label:String)
data class BacklogMove(val title:String,val fromDate:String,val toDate:String,val movedAt:Long)

object StudyPlanningStore {
    private const val PREF = "vigil_study_planning_plus"
    private fun p(c:Context)=c.getSharedPreferences(PREF,0)
    private fun read(c:Context,key:String):JSONArray=runCatching { JSONArray(p(c).getString(key,"[]")) }.getOrDefault(JSONArray())
    private fun write(c:Context,key:String,a:JSONArray)=p(c).edit().putString(key,a.toString()).apply()
    private fun shiftDate(value:String,days:Int):String {
        val parsed=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).apply{isLenient=false}.parse(value) ?: Date()
        val cal=Calendar.getInstance().apply{time=parsed;add(Calendar.DAY_OF_MONTH,days)}
        return SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(cal.time)
    }
    fun today(c:Context):String {
        val cal=Calendar.getInstance()
        val minute=cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE)
        val boundary=VigilSettingsStore.dayConcludeMinute(c)
        val raw=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(cal.time)
        return when {
            boundary<=6*60 && minute<boundary -> shiftDate(raw,-1)
            boundary>6*60 && minute>=boundary -> shiftDate(raw,1)
            else -> raw
        }
    }
    fun today()=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(Date())
    private fun validDate(s:String)=runCatching { SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).apply{isLenient=false}.parse(s)!=null }.getOrDefault(false) && s.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
    private val chaptersLock = Any()
    private var cachedChapters: List<SyllabusChapter>? = null
    private var cachedChaptersRaw: String? = null
    private fun writeChapters(c:Context,list:List<SyllabusChapter>) = synchronized(chaptersLock) {
        val a=JSONArray()
        list.forEach { item ->
            a.put(JSONObject().put("id",item.id).put("subject",item.subject)
                .put("chapter",item.chapter).put("status",item.status)
                .put("weightage",item.weightage?:JSONObject.NULL).put("classLevel",item.classLevel))
        }
        val raw=a.toString()
        p(c).edit().putString("chapters",raw).apply()
        cachedChapters=list
        cachedChaptersRaw=raw
    }
    fun chapters(c:Context):List<SyllabusChapter> = synchronized(chaptersLock) {
        val raw=p(c).getString("chapters","[]")?:"[]"
        val hit=cachedChapters
        if(hit!=null && raw==cachedChaptersRaw) return hit
        val a=runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val parsed=(0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { o ->
                SyllabusChapter(o.optString("id"),o.optString("subject"),o.optString("chapter"),
                    o.optString("status","Not started"),if(o.isNull("weightage"))null else o.optDouble("weightage"),o.optInt("classLevel",0))
            }
        }
        cachedChapters=parsed
        cachedChaptersRaw=raw
        parsed
    }
    fun replaceChapters(c:Context,items:List<SyllabusChapter>) = writeChapters(c,items)

    fun saveChapter(c:Context,s:String,ch:String,w:Double?,classLevel:Int=0) {
        require(s.isNotBlank()&&ch.isNotBlank())
        require(w==null||w in 0.0..100.0)
        val old=chapters(c)
        val found=old.firstOrNull{it.subject.equals(s.trim(),true)&&it.chapter.equals(ch.trim(),true)}
        val item=SyllabusChapter(found?.id?:UUID.randomUUID().toString(),s.trim(),ch.trim(),found?.status?:"Not started",w,classLevel.takeIf{it in 11..12}?:found?.classLevel?:0)
        writeChapters(c,old.filterNot{it.id==item.id}+item)
    }
    fun updateChapter(c:Context,id:String,subject:String,chapter:String,weightage:Double?,classLevel:Int) {
        require(subject.isNotBlank()&&chapter.isNotBlank()) { "Enter a subject and chapter name." }
        require(weightage==null||weightage in 0.0..100.0) { "Weightage must be between 0 and 100." }
        val all=chapters(c)
        val target=all.firstOrNull{it.id==id}?:return
        require(all.none{it.id!=id&&it.subject.equals(subject.trim(),true)&&it.chapter.equals(chapter.trim(),true)}) { "A chapter with this name already exists in the subject." }
        val updated=target.copy(subject=subject.trim(),chapter=chapter.trim(),weightage=weightage,classLevel=classLevel.takeIf{it in 11..12}?:target.classLevel)
        writeChapters(c,all.map{if(it.id==id)updated else it})
        val topics=StudyTopicStore.all(c).map{if(it.chapterId==id)it.copy(subject=updated.subject,chapter=updated.chapter) else it}
        StudyTopicStore.replaceAll(c,topics)
    }
    fun cycleChapter(c:Context,id:String) {
        val states=listOf("Not started","Learning","Revision","Mastered")
        writeChapters(c,chapters(c).map{
            if(it.id==id) it.copy(status=states[(states.indexOf(it.status).coerceAtLeast(0)+1)%states.size]) else it
        })
    }
    fun removeChapter(c:Context,id:String) {
        writeChapters(c,chapters(c).filterNot{it.id==id})
    }
    fun setChapterStatus(c:Context,id:String,status:String) {
        require(status in listOf("Not started","Learning","Revision","Mastered"))
        val all=chapters(c)
        val target=all.firstOrNull{it.id==id}?:return
        if(target.status==status)return
        writeChapters(c,all.map{if(it.id==id)it.copy(status=status) else it})
    }

    fun exams(c:Context):List<StudyExam>{val a=read(c,"exams");return (0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{o->StudyExam(o.optString("id"),o.optString("title"),o.optString("date"),o.optString("note"))}}.sortedBy{it.date}}
    fun addExam(c:Context,t:String,d:String,n:String){require(t.isNotBlank()&&validDate(d)){"Enter an exam name and valid YYYY-MM-DD date."};val a=read(c,"exams");a.put(JSONObject().put("id",UUID.randomUUID().toString()).put("title",t.trim()).put("date",d).put("note",n.trim()));write(c,"exams",a)}
    fun saveExam(c:Context,id:String?,t:String,d:String,n:String){require(t.isNotBlank()&&validDate(d)){"Enter an exam name and valid YYYY-MM-DD date."};val a=JSONArray();var found=false;exams(c).forEach{item->if(item.id==id){a.put(JSONObject().put("id",item.id).put("title",t.trim()).put("date",d).put("note",n.trim()));found=true}else a.put(JSONObject().put("id",item.id).put("title",item.title).put("date",item.date).put("note",item.note))};if(!found)a.put(JSONObject().put("id",UUID.randomUUID().toString()).put("title",t.trim()).put("date",d).put("note",n.trim()));write(c,"exams",a)}
    fun removeExam(c:Context,id:String){val a=JSONArray();exams(c).filterNot{it.id==id}.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("date",it.date).put("note",it.note))};write(c,"exams",a)}
    fun removeAvailability(c:Context,id:String){val a=JSONArray();availability(c).filterNot{it.id==id}.forEach{a.put(JSONObject().put("id",it.id).put("day",it.day).put("start",it.start).put("end",it.end).put("label",it.label))};write(c,"availability",a)}

    fun availability(c:Context):List<AvailabilityBlock>{val a=read(c,"availability");return (0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{o->AvailabilityBlock(o.optString("id"),o.optInt("day"),o.optInt("start"),o.optInt("end"),o.optString("label"))}}.sortedWith(compareBy<AvailabilityBlock>{it.day}.thenBy{it.start})}
    fun addAvailability(c:Context,d:Int,s:Int,e:Int,l:String){require(d in 1..7&&s in 0..1439&&e in 1..1440&&s<e){"Invalid day or time range."};require(availability(c).none{it.day==d&&s<it.end&&e>it.start}){"These availability blocks overlap."};val a=read(c,"availability");a.put(JSONObject().put("id",UUID.randomUUID().toString()).put("day",d).put("start",s).put("end",e).put("label",l));write(c,"availability",a)}
    fun fitsAvailability(c:Context,date:String,start:Int,duration:Int):Boolean {
        val blocks=availability(c)
        if(blocks.isEmpty()) return true
        if(!validDate(date)||start !in 0..1439||duration !in 1..1440) return false
        val parsed=runCatching{SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).parse(date)}.getOrNull()?:return false
        val calendar=Calendar.getInstance().apply{time=parsed}
        val day=if(calendar.get(Calendar.DAY_OF_WEEK)==Calendar.SUNDAY)7 else calendar.get(Calendar.DAY_OF_WEEK)-1
        return blocks.any{it.day==day&&start>=it.start&&start+duration<=it.end}
    }
    fun rollovers(c:Context):List<BacklogMove>{val a=read(c,"rollovers");return (0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{o->BacklogMove(o.optString("title"),o.optString("from"),o.optString("to"),o.optLong("at"))}}.sortedByDescending{it.movedAt}}
    fun rollover(c:Context) {
        // today(c) already applies dayConcludeMinute:
        //   - boundary <= 06:00 (e.g. 03:00): Dec 3 concludes at Dec 4 03:00
        //   - boundary > 06:00  (e.g. 23:00): Dec 3 concludes at Dec 3 23:00
        // Any unfinished task with plannedDate < logicalToday belongs to a concluded logical day.
        val targetDate=today(c)
        val state=p(c)
        val tasks=PlannerStore.all(c)
        val processed=runCatching { JSONArray(state.getString("rolled_task_ids","[]")) }.getOrDefault(JSONArray())
        val processedIds=(0 until processed.length()).mapNotNull{processed.optString(it).takeIf(String::isNotBlank)}.toMutableSet()
        val due=tasks.filter {
            it.status!="completed" && it.plannedDate.isNotBlank() && it.plannedDate<targetDate && it.id !in processedIds
        }
        if(due.isNotEmpty()) {
            StudyEventLedger.record(c,"backlog_rollover",JSONObject().put("count",due.size).put("targetDate",targetDate))
            val history=JSONArray()
            (rollovers(c).take(400).reversed()+due.map{BacklogMove(it.title,it.plannedDate,targetDate,System.currentTimeMillis())})
                .forEach{history.put(JSONObject().put("title",it.title).put("from",it.fromDate).put("to",it.toDate).put("at",it.movedAt))}
            write(c,"rollovers",history)
            val now=System.currentTimeMillis()
            val pairs=due.map { orig ->
                val copy=orig.copy(
                    id=UUID.randomUUID().toString(),
                    plannedDate=targetDate,
                    plannedStartMinute=null,
                    status="pending",
                    completedAt=null,
                    loggedMinutes=0,
                    createdAt=now
                )
                orig to copy
            }
            // Retain originals in Past history and append copies for the new logical day
            PlannerStore.save(c,tasks+pairs.map{it.second})
            pairs.forEach { (orig,copy) -> StudyBacklogStore.addFromRollover(c,orig,copy) }
            processedIds.addAll(due.map{it.id})
            val packed=JSONArray();processedIds.toList().takeLast(2000).forEach{packed.put(it)}
            state.edit().putString("rolled_task_ids",packed.toString()).putString("last_rollover_target",targetDate).apply()
        }
    }
    fun reminders(c:Context)=p(c).getBoolean("reminders",false)
    fun setReminders(c:Context,v:Boolean)=p(c).edit().putBoolean("reminders",v).apply()
}

object SmartFocusNotifications {
    private const val CHANNEL="vigil_study_reminders"
    fun evaluate(c:Context,force:Boolean=false) {
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return
        val state=c.getSharedPreferences("vigil_smart_notification_state",0)
        val now=System.currentTimeMillis()
        if(!force && now-state.getLong("last_check",0L)<55_000L)return
        state.edit().putLong("last_check",now).apply()
        val tasks=PlannerStore.all(c)
        val manager=c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel(CHANNEL,"Study reminders",NotificationManager.IMPORTANCE_DEFAULT))

        // 1. Test result time reached — prompt user to record marks & subject-wise breakdown
        val sentResults=state.getStringSet("notified_test_results",emptySet())?.toMutableSet()?:mutableSetOf()
        var sentChanged=false
        tasks.filter { (it.category=="test"||it.taskType=="test") && it.testResultAt!=null && now>=it.testResultAt && it.testScore==null }
            .forEach { testTask ->
                val resultKey="${testTask.id}:${testTask.testResultAt}"
                if(resultKey !in sentResults) {
                    val reqCode=772 + ((testTask.id.hashCode() and 0x7FFFFFFF) % 200)
                    val intent=Intent(c,MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra("open_page","Planner")
                        .putExtra("open_marks_task_id",testTask.id)
                    val pending=PendingIntent.getActivity(c,reqCode,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    @Suppress("DEPRECATION") val builder=if(Build.VERSION.SDK_INT>=26)android.app.Notification.Builder(c,CHANNEL) else android.app.Notification.Builder(c)
                    manager.notify(
                        reqCode,
                        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                            .setContentTitle("Vigil · Test result out")
                            .setContentText("Record marks & subject-wise data for ${testTask.title}")
                            .setContentIntent(pending)
                            .setAutoCancel(true)
                            .build()
                    )
                    sentResults.add(resultKey)
                    sentChanged=true
                }
            }
        if(sentChanged) state.edit().putStringSet("notified_test_results",sentResults.toList().takeLast(200).toSet()).apply()

        // 2. Study block start reminder (opt-in)
        if(!StudyPlanningStore.reminders(c))return
        val cal=Calendar.getInstance();val today=StudyPlanningStore.today(c);val minute=cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE)
        val task=tasks.firstOrNull{it.status!="completed"&&it.plannedDate==today&&it.plannedStartMinute!=null&&minute>=it.plannedStartMinute&&minute<it.plannedStartMinute+10}?:return
        val key=today+":"+task.id;if(state.getString("last_task","")==key)return
        val intent=Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending=PendingIntent.getActivity(c,771,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        @Suppress("DEPRECATION") val builder=if(Build.VERSION.SDK_INT>=26)android.app.Notification.Builder(c,CHANNEL) else android.app.Notification.Builder(c)
        manager.notify(771,builder.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Vigil · Study block").setContentText(task.title).setContentIntent(pending).setAutoCancel(true).build())
        state.edit().putString("last_task",key).apply()
    }
}

private val SP_BG=Color(0xFF17120F);private val SP_CARD=Color(0xFF241D17);private val SP_TEXT=Color(0xFFF3EDE2);private val SP_MUTED=Color(0xFFAA9E8E);private val SP_LINE=Color(0xFF493D31);private val SP_ACCENT=Color(0xFFE46B50)
@Composable private fun SPText(s:String,size:Int=12,color:Color=SP_TEXT,bold:Boolean=false,m:Modifier=Modifier){androidx.compose.foundation.text.BasicText(s,m,TextStyle(color=color,fontSize=size.sp,fontWeight=if(bold)FontWeight.SemiBold else FontWeight.Normal,lineHeight=(size*1.4f).sp))}
@Composable private fun SPField(v:String,on:(String)->Unit,hint:String,m:Modifier=Modifier){BasicTextField(v,on,m.background(SP_CARD,RoundedCornerShape(10.dp)).border(1.dp,SP_LINE,RoundedCornerShape(10.dp)).padding(11.dp),textStyle=TextStyle(color=SP_TEXT,fontSize=13.sp),singleLine=true,decorationBox={inner->Box{if(v.isEmpty())SPText(hint,11,SP_MUTED);inner()}})}
@Composable private fun SPButton(s:String,on:()->Unit){Box(Modifier.clip(RoundedCornerShape(9.dp)).background(SP_ACCENT).clickable{on()}.padding(horizontal=12.dp,vertical=9.dp)){SPText(s,10,Color.White,true)}}
@Composable private fun SPCard(content:@Composable ColumnScope.()->Unit){Column(Modifier.fillMaxWidth().padding(bottom=11.dp).clip(RoundedCornerShape(15.dp)).background(SP_CARD).border(1.dp,SP_LINE,RoundedCornerShape(15.dp)).padding(13.dp),content=content)}

@Composable
fun StudyPlanningPlusScreen(activity:MainActivity, externalRevision:Int){
 var rev by remember{mutableIntStateOf(0)};var subject by remember{mutableStateOf("")};var chapter by remember{mutableStateOf("")};var weight by remember{mutableStateOf("")};var exam by remember{mutableStateOf("")};var examDate by remember{mutableStateOf("")};var examNote by remember{mutableStateOf("")};var editingExamId by remember{mutableStateOf<String?>(null)};var day by remember{mutableStateOf("1")};var from by remember{mutableStateOf("16:00")};var until by remember{mutableStateOf("18:00")};var label by remember{mutableStateOf("Study")};var error by remember{mutableStateOf("")}
 val chapters=StudyPlanningStore.chapters(activity);val exams=StudyPlanningStore.exams(activity);val availability=StudyPlanningStore.availability(activity);val tasks=PlannerStore.all(activity);val tests=tasks.filter{it.category=="test"&&it.testScore!=null&&(it.testMaximum?:0.0)>0}.sortedBy{it.plannedDate};val complete=chapters.count{it.status=="Mastered"}
 fun refresh(){rev++;error=""};fun parseTime(s:String):Int?{val a=s.split(":");if(a.size!=2)return null;val h=a[0].toIntOrNull()?:return null;val m=a[1].toIntOrNull()?:return null;return if(h in 0..23&&m in 0..59)h*60+m else null}
 Column(Modifier.fillMaxWidth().padding(top=((rev + externalRevision) % 1).dp)){
 SPCard{SPText("STUDY STRUCTURE",10,SP_MUTED,true);SPText("Syllabus progress",22,SP_TEXT,true);SPText(if(chapters.isEmpty())"Add your own chapters. Coverage is never guessed." else complete.toString()+" of "+chapters.size+" chapters mastered",11,SP_MUTED)
 Spacer(Modifier.height(8.dp));SPField(subject,{subject=it},"Subject",Modifier.fillMaxWidth());Spacer(Modifier.height(6.dp));SPField(chapter,{chapter=it},"Chapter",Modifier.fillMaxWidth());Spacer(Modifier.height(6.dp));SPField(weight,{weight=it},"Optional weightage %",Modifier.fillMaxWidth());Spacer(Modifier.height(8.dp))
 SPButton("Add / update chapter"){val parsedWeight=if(weight.isBlank())null else weight.toDoubleOrNull();if(weight.isNotBlank()&&parsedWeight==null)error="Weightage must be a number from 0 to 100." else runCatching{StudyPlanningStore.saveChapter(activity,subject,chapter,parsedWeight)}.onSuccess{subject="";chapter="";weight="";refresh()}.onFailure{error=it.message?:"Could not save."}}
 chapters.forEach{item->Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){SPText(item.subject+" · "+item.chapter,11,SP_TEXT,true);SPText(item.weightage?.toString()?.plus("%")?:"Weightage not entered",9,SP_MUTED)};SPButton(item.status){StudyPlanningStore.cycleChapter(activity,item.id);refresh()}}}
 }
 SPCard{SPText("EXAM CALENDAR",10,SP_MUTED,true);SPText("Upcoming exams",22,SP_TEXT,true);SPField(exam,{exam=it},"Exam name",Modifier.fillMaxWidth());Spacer(Modifier.height(6.dp));SPField(examDate,{examDate=it},"YYYY-MM-DD",Modifier.fillMaxWidth());Spacer(Modifier.height(6.dp));SPField(examNote,{examNote=it},"Optional note",Modifier.fillMaxWidth());Spacer(Modifier.height(8.dp));SPButton(if(editingExamId==null)"Save exam" else "Update exam"){runCatching{StudyPlanningStore.saveExam(activity,editingExamId,exam,examDate,examNote)}.onSuccess{exam="";examDate="";examNote="";editingExamId=null;refresh()}.onFailure{error=it.message?:"Invalid exam."}};exams.forEach{item->Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically){SPText(item.date+" · "+item.title+" · "+item.note,10,SP_TEXT,m=Modifier.weight(1f));SPButton("Edit"){editingExamId=item.id;exam=item.title;examDate=item.date;examNote=item.note};SPButton("Remove"){StudyPlanningStore.removeExam(activity,item.id);if(editingExamId==item.id)editingExamId=null;refresh()}}}}
 SPCard{SPText("WEEKLY AVAILABILITY",10,SP_MUTED,true);SPText("Study time windows",22,SP_TEXT,true);SPText("Day: 1 Monday · 7 Sunday",10,SP_MUTED);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){SPField(day,{day=it.filter(Char::isDigit).take(1)},"1–7",Modifier.weight(.5f));AtelierTimeField(from,{from=it},"Start HH:mm",Modifier.weight(1f));AtelierTimeField(until,{until=it},"End HH:mm",Modifier.weight(1f))};Spacer(Modifier.height(6.dp));SPField(label,{label=it},"School / coaching / study",Modifier.fillMaxWidth());Spacer(Modifier.height(8.dp));SPButton("Add availability"){runCatching{StudyPlanningStore.addAvailability(activity,day.toIntOrNull()?:0,parseTime(from)?:-1,parseTime(until)?:-1,label)}.onSuccess{refresh()}.onFailure{error=it.message?:"Invalid time block."}};availability.forEach{item->Row(Modifier.fillMaxWidth().padding(top=7.dp),verticalAlignment=Alignment.CenterVertically){SPText("Day "+item.day+" · "+RestSlot.format(item.start)+"–"+RestSlot.format(item.end)+" · "+item.label,10,SP_TEXT,m=Modifier.weight(1f));SPButton("Remove"){StudyPlanningStore.removeAvailability(activity,item.id);refresh()}}}}
 SPCard{SPText("TEST PERFORMANCE",10,SP_MUTED,true);SPText("Score trend",22,SP_TEXT,true);if(tests.isEmpty())SPText("Record marks on Test tasks in Planner to see trends.",11,SP_MUTED)else{val avg=tests.map{it.testScore!!/it.testMaximum!!*100}.average();SPText("Average "+String.format(Locale.getDefault(),"%.1f",avg)+"% · "+tests.size+" tests",11,SP_ACCENT,true);Canvas(Modifier.fillMaxWidth().height(100.dp).padding(top=8.dp)){val pts=tests.mapIndexed{i,t->Offset(if(tests.size==1)size.width/2 else i.toFloat()/(tests.size-1)*size.width,size.height*(1-(t.testScore!!/t.testMaximum!!).toFloat().coerceIn(0f,1f)))};for(i in 0 until pts.lastIndex)drawLine(SP_ACCENT,pts[i],pts[i+1],3.dp.toPx());pts.forEach{drawCircle(Color(0xFF58A881),4.dp.toPx(),it)}};tests.takeLast(10).forEach{SPText(it.plannedDate+" · "+it.subject+" · "+it.testScore+"/"+it.testMaximum,10,SP_MUTED)}}}
 SPCard{SPText("BACKLOG ROLLOVER HISTORY",10,SP_MUTED,true);SPText("Moved overdue tasks",22,SP_TEXT,true);val history=StudyPlanningStore.rollovers(activity).take(20);if(history.isEmpty())SPText("No rollover history yet. Pending overdue tasks are moved to today when Vigil opens.",11,SP_MUTED);history.forEach{SPText(it.title+" · "+it.fromDate+" → "+it.toDate,10,SP_TEXT)}}
 SPCard{SPText("SMART FOCUS NOTIFICATIONS",10,SP_MUTED,true);SPText("Deterministic local reminders",22,SP_TEXT,true);SPText("One reminder when a task with a planned start time becomes due. Checked locally about once per minute; no AI trigger decisions.",11,SP_MUTED);Spacer(Modifier.height(8.dp));SPButton(if(StudyPlanningStore.reminders(activity))"Disable reminders" else "Enable reminders"){val on=!StudyPlanningStore.reminders(activity);StudyPlanningStore.setReminders(activity,on);if(on)activity.requestNotificationPermission();refresh()}}
 if(error.isNotBlank())SPText(error,11,Color(0xFFFF8A80));Spacer(Modifier.height(18.dp))
 }
}

data class StudyTopic(
    val id:String,val chapterId:String,val subject:String,val chapter:String,val title:String,val status:String,val note:String,
    val lectureDone:Boolean=false,
    val lectureStatus:String="not_started",val notesStatus:String="not_started",val practiceStatus:String="not_started",
    val chapterTestStatus:String="not_started",val revisionStatus:String="not_started",val masteryStatus:String="not_started",
    val backlogParts:Set<String> = emptySet()
)

object StudyTopicStore {
    private const val PREF="vigil_chapter_topics"
    private val lock = Any()
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var cached: List<StudyTopic>? = null
    private var lastDiskRaw: String? = null
    private var writeSeq: Long = 0L
    private var persistedSeq: Long = 0L
    private fun p(c:Context)=c.getSharedPreferences(PREF,0)
    private fun parseTopics(raw:String):List<StudyTopic> = runCatching {
        val a=JSONArray(raw)
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { o ->
            val bp=o.optJSONArray("backlogParts")
            StudyTopic(o.optString("id"),o.optString("chapterId"),o.optString("subject"),o.optString("chapter"),
                o.optString("title"),o.optString("status","Not started"),o.optString("note"),o.optBoolean("lectureDone"),
                o.optString("lectureStatus",if(o.optBoolean("lectureDone"))"done" else "not_started"),
                o.optString("notesStatus","not_started"),o.optString("practiceStatus","not_started"),
                o.optString("chapterTestStatus","not_started"),o.optString("revisionStatus","not_started"),
                o.optString("masteryStatus",o.optString("status","not_started").lowercase().replace(" ","_")),
                if(bp==null) emptySet() else (0 until bp.length()).mapNotNull{j->bp.optString(j)}.toSet())
        }}.filter { it.title.isNotBlank() }
    }.getOrDefault(emptyList())
    private fun serializeTopics(items:List<StudyTopic>):String {
        val a=JSONArray()
        items.forEach { t -> a.put(JSONObject().put("id",t.id).put("chapterId",t.chapterId)
            .put("subject",t.subject).put("chapter",t.chapter).put("title",t.title).put("status",t.status).put("note",t.note).put("lectureDone",t.lectureDone)
            .put("lectureStatus",t.lectureStatus).put("notesStatus",t.notesStatus).put("practiceStatus",t.practiceStatus)
            .put("chapterTestStatus",t.chapterTestStatus).put("revisionStatus",t.revisionStatus).put("masteryStatus",t.masteryStatus)
            .put("backlogParts",JSONArray(t.backlogParts.toList()))) }
        return a.toString()
    }
    fun all(c:Context):List<StudyTopic> = synchronized(lock) {
        val currentRaw=p(c).getString("topics","[]")?:"[]"
        val hit=cached
        if(hit!=null && (writeSeq>persistedSeq || currentRaw==lastDiskRaw)) return hit
        val parsed=parseTopics(currentRaw)
        cached=parsed
        lastDiskRaw=currentRaw
        parsed
    }
    private fun save(c:Context,items:List<StudyTopic>) {
        val appCtx=c.applicationContext
        val deduped=items.distinctBy { it.id }
        val seq:Long
        synchronized(lock) {
            cached=deduped
            writeSeq++
            seq=writeSeq
        }
        ioExecutor.execute {
            val snapshot=synchronized(lock) {
                if(seq<writeSeq) return@execute
                cached ?: deduped
            }
            val json=serializeTopics(snapshot)
            p(appCtx).edit().putString("topics",json).apply()
            synchronized(lock) {
                if(seq>persistedSeq) {
                    persistedSeq=seq
                    if(seq==writeSeq) lastDiskRaw=json
                }
            }
        }
    }
    fun replaceAll(c:Context,items:List<StudyTopic>)=save(c,items)
    fun rename(c:Context,id:String,title:String) {
        val clean=title.trim()
        require(clean.isNotBlank()&&clean.length<=120) { "Enter a topic title up to 120 characters." }
        val before=all(c)
        val target=before.firstOrNull{it.id==id}?:return
        require(before.none{it.chapterId==target.chapterId&&it.id!=id&&it.title.equals(clean,true)}) { "This topic name already exists in the chapter." }
        save(c,before.map{if(it.id==id)it.copy(title=clean) else it})
    }
    fun setStage(c:Context,id:String,stage:String) {
        val stages=listOf("Not started","Lecture completed","Notes completed","Practice completed","Revision done","Backlog")
        require(stage in stages)
        val rank=if(stage=="Backlog") -1 else stages.indexOf(stage)
        val before=all(c)
        val topic=before.firstOrNull{it.id==id}?:return
        val backlog=if(stage=="Backlog")topic.backlogParts+"stage" else topic.backlogParts-"stage"
        val updated=topic.copy(
            status=if(rank>=4)"Revision" else if(rank>=2)"Learning" else "Not started",
            lectureDone=rank>=1,lectureStatus=if(rank>=1)"done" else "not_started",
            notesStatus=if(rank>=2)"done" else "not_started",
            practiceStatus=if(rank>=3)"done" else "not_started",
            revisionStatus=if(rank>=4)"done" else "not_started",
            masteryStatus="not_started",backlogParts=backlog
        )
        save(c,before.map{if(it.id==id)updated else it})
        if(StudyPlanningStore.chapters(c).firstOrNull{it.id==topic.chapterId}?.status=="Mastered")
            StudyPlanningStore.setChapterStatus(c,topic.chapterId,"Learning")
    }
    fun setChapterStage(c:Context,chapterId:String,stage:String) {
        val before=all(c)
        val isMastery=stage=="Mastery completed"
        val mapped=if(stage=="Revision completed")"Revision done" else stage
        val stages=listOf("Not started","Lecture completed","Notes completed","Practice completed","Revision done","Backlog")
        if(!isMastery) require(mapped in stages)
        val rank=if(mapped=="Backlog") -1 else stages.indexOf(mapped)
        var changed=false
        val updated=before.map { topic ->
            if(topic.chapterId!=chapterId) topic else {
                changed=true
                if(isMastery) {
                    topic.copy(
                        status="Mastered",
                        lectureDone=true,lectureStatus="done",notesStatus="done",
                        practiceStatus="done",revisionStatus="done",masteryStatus="done",
                        backlogParts=topic.backlogParts-"mastery"-"stage"
                    )
                } else {
                    val backlog=if(mapped=="Backlog")topic.backlogParts+"stage" else topic.backlogParts-"stage"
                    topic.copy(
                        status=if(rank>=4)"Revision" else if(rank>=2)"Learning" else "Not started",
                        lectureDone=rank>=1,lectureStatus=if(rank>=1)"done" else "not_started",
                        notesStatus=if(rank>=2)"done" else "not_started",
                        practiceStatus=if(rank>=3)"done" else "not_started",
                        revisionStatus=if(rank>=4)"done" else "not_started",
                        masteryStatus="not_started",backlogParts=backlog
                    )
                }
            }
        }
        if(!changed) return
        save(c,updated)
        if(isMastery) {
            StudyPlanningStore.setChapterStatus(c,chapterId,"Mastered")
        } else if(StudyPlanningStore.chapters(c).firstOrNull{it.id==chapterId}?.status=="Mastered") {
            StudyPlanningStore.setChapterStatus(c,chapterId,"Learning")
        }
    }
    fun stage(t:StudyTopic):String {
        if("stage" in t.backlogParts)return "Backlog"
        if(t.masteryStatus=="done"||t.status=="Mastered")return "Mastery completed"
        return when {
            t.revisionStatus=="done"->"Revision done"
            t.practiceStatus=="done"->"Practice completed"
            t.notesStatus=="done"->"Notes completed"
            t.lectureStatus=="done"||t.lectureDone->"Lecture completed"
            else->"Not started"
        }
    }
    fun stage(c:Context,t:StudyTopic):String = stage(t)
    fun chapterStage(items:List<StudyTopic>):String {
        if(items.isEmpty())return "Not started"
        if(items.all{it.masteryStatus=="done"||it.status=="Mastered"})return "Mastery completed"
        val rank=items.minOf{t->
            when(stage(t)){
                "Backlog"->-1
                "Not started"->0
                "Lecture completed"->1
                "Notes completed"->2
                "Practice completed"->3
                "Revision done"->4
                "Mastery completed"->5
                else->0
            }
        }
        return when(rank){
            -1->"Backlog"
            0->"Not started"
            1->"Lecture completed"
            2->"Notes completed"
            3->"Practice completed"
            else->"Revision completed"
        }
    }
    fun chapterStage(c:Context,chapterId:String):String =
        chapterStage(all(c).filter{it.chapterId==chapterId})
    fun add(c:Context,ch:SyllabusChapter,title:String,note:String) {
        val clean=title.trim()
        require(clean.isNotEmpty() && clean.length<=120) { "Enter a topic title up to 120 characters." }
        require(all(c).none { it.chapterId==ch.id && it.title.equals(clean,true) }) { "This topic already exists." }
        save(c,all(c)+StudyTopic(UUID.randomUUID().toString(),ch.id,ch.subject,ch.chapter,clean,"Not started",note.trim().take(300),false))
        if(ch.status=="Mastered")StudyPlanningStore.setChapterStatus(c,ch.id,"Learning")
    }
    fun cycle(c:Context,id:String) {
        val states=listOf("Not started","Learning","Practised","Mastered")
        val before=all(c)
        val target=before.firstOrNull{it.id==id}?:return
        val updated=before.map { t -> if(t.id==id)t.copy(status=states[(states.indexOf(t.status).coerceAtLeast(0)+1)%states.size]) else t }
        save(c,updated)
        val chapterTopics=updated.filter{it.chapterId==target.chapterId}
        if(chapterTopics.isNotEmpty()&&chapterTopics.all{it.status=="Mastered"})
            StudyPlanningStore.setChapterStatus(c,target.chapterId,"Mastered")
        else if(StudyPlanningStore.chapters(c).firstOrNull{it.id==target.chapterId}?.status=="Mastered")
            StudyPlanningStore.setChapterStatus(c,target.chapterId,"Learning")
    }
    fun setStatus(c:Context,id:String,status:String,lectureDone:Boolean?=null) {
        require(status in listOf("Not started","Learning","Practised","Mastered"))
        save(c,all(c).map { t ->
            if(t.id!=id)t else t.copy(status=status,lectureDone=lectureDone?:t.lectureDone,
                masteryStatus=if(status=="Mastered")"done" else if(status=="Not started")"not_started" else t.masteryStatus,
                backlogParts=if(status=="Mastered"||status=="Not started")t.backlogParts-"mastery" else t.backlogParts)
        })
    }
    fun setProgress(c:Context,id:String,part:String,status:String) {
        if(part=="stage") {
            setStage(c,id,if(status=="done")"Revision done" else if(status=="backlog")"Backlog" else "Not started")
            return
        }
        require(part in listOf("lecture","notes","practice","chapter_test","revision","mastery"))
        require(status in listOf("not_started","done","backlog"))
        val updated=all(c).map { topic ->
            if(topic.id!=id) topic else {
                val backlog=topic.backlogParts.toMutableSet().apply {
                    if(status=="backlog")add(part) else remove(part)
                    if(part=="mastery"&&status=="done")remove("stage")
                }
                when(part) {
                    "lecture"->topic.copy(lectureStatus=status,lectureDone=status=="done",backlogParts=backlog)
                    "notes"->topic.copy(notesStatus=status,backlogParts=backlog)
                    "practice"->topic.copy(practiceStatus=status,backlogParts=backlog)
                    "chapter_test"->topic.copy(chapterTestStatus=status,backlogParts=backlog)
                    "revision"->topic.copy(revisionStatus=status,backlogParts=backlog)
                    else->topic.copy(masteryStatus=status,backlogParts=backlog,status=if(status=="done")"Mastered" else if(topic.status=="Mastered")"Learning" else topic.status)
                }
            }
        }
        save(c,updated)
        val changed=updated.firstOrNull{it.id==id}
        if(part=="mastery" && changed!=null) {
            val chapterTopics=updated.filter{it.chapterId==changed.chapterId}
            if(status=="done" && chapterTopics.isNotEmpty() && chapterTopics.all{it.masteryStatus=="done"})
                StudyPlanningStore.setChapterStatus(c,changed.chapterId,"Mastered")
            else if(StudyPlanningStore.chapters(c).firstOrNull{it.id==changed.chapterId}?.status=="Mastered")
                StudyPlanningStore.setChapterStatus(c,changed.chapterId,"Learning")
        }
    }
    fun previewCoachProgressJson(raw:String):Int {
        val root=JSONObject(raw)
        require(root.optString("schema")=="vigil.syllabus-progress.v1") { "Unsupported syllabus progress schema." }
        val chapters=root.optJSONArray("chapters")?:JSONArray()
        val topics=root.optJSONArray("topics")?:JSONArray()
        require(chapters.length()<=300 && topics.length()<=5000) { "Progress update is too large." }
        val chapterStates=setOf("not_started","learning","revision","mastered")
        val parts=setOf("lecture","notes","practice","chapter_test","revision","mastery")
        val values=setOf("not_started","done","backlog")
        for(i in 0 until chapters.length()) {
            val row=chapters.getJSONObject(i)
            require(row.optString("subject").isNotBlank()&&row.optString("chapter").isNotBlank()) { "Chapter row ${i+1} needs subject and chapter." }
            require(row.optString("status","learning").lowercase().replace(" ","_") in chapterStates) { "Invalid chapter status at row ${i+1}." }
        }
        for(i in 0 until topics.length()) {
            val row=topics.getJSONObject(i);val progress=row.optJSONObject("progress")?:JSONObject()
            require(row.optString("subject").isNotBlank()&&row.optString("chapter").isNotBlank()&&row.optString("topic").isNotBlank()) { "Topic row ${i+1} needs subject, chapter and topic." }
            for(part in parts) require(progress.optString(part,"not_started").lowercase() in values) { "Invalid $part status at topic row ${i+1}." }
        }
        return chapters.length()+topics.length()
    }
    fun applyCoachProgressJson(c:Context,raw:String):Int {
        val root=JSONObject(raw)
        require(root.optString("schema")=="vigil.syllabus-progress.v1") { "Unsupported syllabus progress schema." }
        val chapterRows=root.optJSONArray("chapters")?:JSONArray()
        val topicRows=root.optJSONArray("topics")?:JSONArray()
        require(chapterRows.length()<=300 && topicRows.length()<=5000) { "Progress update is too large." }
        val validStates=setOf("not_started","learning","revision","mastered")
        val validParts=setOf("lecture","notes","practice","chapter_test","revision","mastery")
        val validProgress=setOf("not_started","done","backlog")
        var chapterList=StudyPlanningStore.chapters(c)
        var topicList=all(c)
        for(i in 0 until chapterRows.length()) {
            val row=chapterRows.getJSONObject(i)
            val subject=row.optString("subject").trim().take(60)
            val name=row.optString("chapter").trim().take(120)
            val status=row.optString("status","learning").lowercase().replace(" ","_")
            require(subject.isNotBlank()&&name.isNotBlank()&&status in validStates) { "Invalid chapter update at row ${i+1}." }
            val existing=chapterList.firstOrNull{it.subject.equals(subject,true)&&it.chapter.equals(name,true)}
            if(existing==null) {
                StudyPlanningStore.saveChapter(c,subject,name,null,0)
                chapterList=StudyPlanningStore.chapters(c)
            }
            val target=chapterList.first{it.subject.equals(subject,true)&&it.chapter.equals(name,true)}
            StudyPlanningStore.setChapterStatus(c,target.id,status.replace("_"," ").replaceFirstChar{it.uppercase()})
            chapterList=StudyPlanningStore.chapters(c)
        }
        for(i in 0 until topicRows.length()) {
            val row=topicRows.getJSONObject(i)
            val subject=row.optString("subject").trim().take(60)
            val chapterName=row.optString("chapter").trim().take(120)
            val title=row.optString("topic").trim().take(120)
            require(subject.isNotBlank()&&chapterName.isNotBlank()&&title.isNotBlank()) { "Invalid topic update at row ${i+1}." }
            var chapter=StudyPlanningStore.chapters(c).firstOrNull{it.subject.equals(subject,true)&&it.chapter.equals(chapterName,true)}
            if(chapter==null) {
                StudyPlanningStore.saveChapter(c,subject,chapterName,null,0)
                chapter=StudyPlanningStore.chapters(c).first{it.subject.equals(subject,true)&&it.chapter.equals(chapterName,true)}
            }
            var topic=all(c).firstOrNull{it.chapterId==chapter.id&&it.title.equals(title,true)}
            if(topic==null) {
                add(c,chapter,title,"")
                topic=all(c).first{it.chapterId==chapter.id&&it.title.equals(title,true)}
            }
            val progress=row.optJSONObject("progress")?:JSONObject()
            for(part in validParts) {
                val value=progress.optString(part,"not_started").lowercase()
                require(value in validProgress) { "Invalid ${part} progress for ${title}." }
                if(progress.has(part)) setProgress(c,topic.id,part,value)
            }
            topicList=all(c)
        }
        return chapterRows.length()+topicRows.length()
    }
    private const val TASK_SNAPS="task_sync_snapshots"
    private fun readTaskSnapshots(c:Context):JSONObject =
        runCatching { JSONObject(p(c).getString(TASK_SNAPS,"{}")) }.getOrDefault(JSONObject())
    private fun writeTaskSnapshots(c:Context,obj:JSONObject) {
        p(c).edit().putString(TASK_SNAPS,obj.toString()).apply()
    }
    fun syncedTopicIds(c:Context):Set<String> {
        val snaps=readTaskSnapshots(c)
        val out=mutableSetOf<String>()
        val keys=snaps.keys()
        while(keys.hasNext()) {
            val entry=snaps.optJSONObject(keys.next()) ?: continue
            val arr=entry.optJSONArray("topics") ?: continue
            for(i in 0 until arr.length()) {
                val tid=arr.optJSONObject(i)?.optString("id").orEmpty()
                if(tid.isNotBlank()) out.add(tid)
            }
        }
        return out
    }
    private fun resolveTaskTargets(c:Context,task:StudyTask):Pair<SyllabusChapter,List<StudyTopic>>? {
        val type=task.taskType.ifBlank{task.category}
        if(type=="general") return null
        val chapter=StudyPlanningStore.chapters(c).firstOrNull{!task.chapterId.isNullOrBlank() && it.id==task.chapterId}
            ?:StudyPlanningStore.chapters(c).firstOrNull{task.subject.isNotBlank() && task.chapter.isNotBlank() && it.subject.equals(task.subject,true) && it.chapter.equals(task.chapter,true)}
            ?:return null
        val linked=all(c).filter{it.chapterId==chapter.id}
        if(linked.isEmpty()) return null
        val targets=when {
            type=="chapter_mastery" || type=="test" -> linked
            !task.topicId.isNullOrBlank() -> linked.filter{it.id==task.topicId}
            else -> linked
        }
        return if(targets.isEmpty()) null else chapter to targets
    }
    private fun applyTypeToTopic(topic:StudyTopic,taskType:String):StudyTopic {
        val normalized=taskType.ifBlank{"practice"}
        return when(normalized) {
            "lecture" -> topic.copy(
                lectureDone=true,
                lectureStatus="done",
                backlogParts=topic.backlogParts-"stage"-"lecture"
            )
            "notes","short_notes" -> topic.copy(
                status=if(topic.status=="Not started")"Learning" else topic.status,
                lectureDone=true,
                lectureStatus="done",
                notesStatus="done",
                backlogParts=topic.backlogParts-"stage"-"lecture"-"notes"
            )
            "practice","question_practice" -> topic.copy(
                status=if(topic.status=="Not started")"Learning" else topic.status,
                lectureDone=true,
                lectureStatus="done",
                notesStatus="done",
                practiceStatus="done",
                backlogParts=topic.backlogParts-"stage"-"lecture"-"notes"-"practice"
            )
            "revision" -> topic.copy(
                status=if(topic.status=="Mastered")"Mastered" else "Revision",
                lectureDone=true,
                lectureStatus="done",
                notesStatus="done",
                practiceStatus="done",
                revisionStatus="done",
                backlogParts=topic.backlogParts-"stage"-"lecture"-"notes"-"practice"-"revision"
            )
            "chapter_mastery" -> topic.copy(
                status="Mastered",
                lectureDone=true,
                lectureStatus="done",
                notesStatus="done",
                practiceStatus="done",
                revisionStatus="done",
                masteryStatus="done",
                backlogParts=topic.backlogParts-"stage"-"lecture"-"notes"-"practice"-"revision"-"mastery"
            )
            "test" -> topic.copy(
                chapterTestStatus="done",
                backlogParts=topic.backlogParts-"chapter_test"
            )
            else -> topic
        }
    }
    fun applyTaskCompletion(c:Context,task:StudyTask) {
        val resolved=resolveTaskTargets(c,task) ?: return
        val (chapter,targets)=resolved
        val targetIds=targets.map{it.id}.toSet()
        val type=task.taskType.ifBlank{task.category}
        val snaps=readTaskSnapshots(c)
        if(!snaps.has(task.id)) {
            val snapArr=JSONArray()
            targets.forEach { t ->
                snapArr.put(
                    JSONObject()
                        .put("id",t.id)
                        .put("status",t.status)
                        .put("lectureDone",t.lectureDone)
                        .put("lectureStatus",t.lectureStatus)
                        .put("notesStatus",t.notesStatus)
                        .put("practiceStatus",t.practiceStatus)
                        .put("chapterTestStatus",t.chapterTestStatus)
                        .put("revisionStatus",t.revisionStatus)
                        .put("masteryStatus",t.masteryStatus)
                        .put("backlogParts",JSONArray(t.backlogParts.toList()))
                )
            }
            snaps.put(task.id,JSONObject().put("chapterId",chapter.id).put("chapterStatus",chapter.status).put("topics",snapArr))
            writeTaskSnapshots(c,snaps)
        }
        val updated=all(c).map { t -> if(t.id in targetIds) applyTypeToTopic(t,type) else t }
        save(c,updated)
        val chTopics=updated.filter{it.chapterId==chapter.id}
        if(type=="chapter_mastery" || (chTopics.isNotEmpty() && chTopics.all{it.masteryStatus=="done"||it.status=="Mastered"})) {
            StudyPlanningStore.setChapterStatus(c,chapter.id,"Mastered")
        }
    }
    fun revertTaskCompletion(c:Context,task:StudyTask) {
        val snaps=readTaskSnapshots(c)
        val entry=snaps.optJSONObject(task.id) ?: return
        val snapTopics=entry.optJSONArray("topics") ?: JSONArray()
        val restoreMap=mutableMapOf<String,JSONObject>()
        for(i in 0 until snapTopics.length()) {
            val o=snapTopics.optJSONObject(i) ?: continue
            val tid=o.optString("id")
            if(tid.isNotBlank()) restoreMap[tid]=o
        }
        val chapterId=entry.optString("chapterId")
        val prevChapterStatus=entry.optString("chapterStatus","Not started")
        snaps.remove(task.id)
        writeTaskSnapshots(c,snaps)

        var updated=all(c).map { t ->
            val prev=restoreMap[t.id] ?: return@map t
            val bp=prev.optJSONArray("backlogParts")
            t.copy(
                status=prev.optString("status","Not started"),
                lectureDone=prev.optBoolean("lectureDone",false),
                lectureStatus=prev.optString("lectureStatus","not_started"),
                notesStatus=prev.optString("notesStatus","not_started"),
                practiceStatus=prev.optString("practiceStatus","not_started"),
                chapterTestStatus=prev.optString("chapterTestStatus","not_started"),
                revisionStatus=prev.optString("revisionStatus","not_started"),
                masteryStatus=prev.optString("masteryStatus","not_started"),
                backlogParts=if(bp==null) emptySet() else (0 until bp.length()).mapNotNull{j->bp.optString(j)}.toSet()
            )
        }

        // Re-apply any other still-completed tasks targeting the restored topics so credit is never lost
        val restoredIds=restoreMap.keys
        val remainingCompleted=PlannerStore.all(c).filter{it.id!=task.id && it.status=="completed"}
        remainingCompleted.forEach { other ->
            val otherTargets=resolveTaskTargets(c,other)?.second?.map{it.id}?.toSet().orEmpty()
            val overlap=otherTargets.intersect(restoredIds)
            if(overlap.isNotEmpty()) {
                val otherType=other.taskType.ifBlank{other.category}
                updated=updated.map{t->if(t.id in overlap) applyTypeToTopic(t,otherType) else t}
            }
        }
        save(c,updated)
        if(chapterId.isNotBlank()) {
            val chTopics=updated.filter{it.chapterId==chapterId}
            val nextChStatus=when {
                chTopics.isNotEmpty() && chTopics.all{it.masteryStatus=="done"||it.status=="Mastered"} -> "Mastered"
                prevChapterStatus in listOf("Not started","Learning","Revision","Mastered") -> prevChapterStatus
                else -> "Learning"
            }
            StudyPlanningStore.setChapterStatus(c,chapterId,nextChStatus)
        }
    }
    fun syncTaskChange(c:Context,previous:StudyTask?,current:StudyTask?) {
        val wasDone=previous?.status=="completed"
        val isDone=current?.status=="completed"
        when {
            wasDone && !isDone && previous!=null -> revertTaskCompletion(c,previous)
            wasDone && isDone && previous!=null && current!=null -> {
                val linkChanged=previous.chapterId!=current.chapterId ||
                    previous.topicId!=current.topicId ||
                    previous.taskType!=current.taskType ||
                    !previous.subject.equals(current.subject,true) ||
                    !previous.chapter.equals(current.chapter,true)
                if(linkChanged) {
                    revertTaskCompletion(c,previous)
                    applyTaskCompletion(c,current)
                }
            }
            !wasDone && isDone && current!=null -> applyTaskCompletion(c,current)
        }
        if(isDone && current!=null) {
            StudyBacklogStore.clearMatchingBacklogs(c,current)
        }
    }
    fun remove(c:Context,id:String) {
        val target=all(c).firstOrNull{it.id==id}?:return
        val updated=all(c).filterNot{it.id==id}
        save(c,updated)
        val left=updated.filter{it.chapterId==target.chapterId}
        if(left.isNotEmpty()&&left.all{it.status=="Mastered"})StudyPlanningStore.setChapterStatus(c,target.chapterId,"Mastered")
        else if(StudyPlanningStore.chapters(c).firstOrNull{it.id==target.chapterId}?.status=="Mastered")
            StudyPlanningStore.setChapterStatus(c,target.chapterId,"Learning")
    }
    fun removeChapter(c:Context,id:String)=save(c,all(c).filterNot { it.chapterId==id })
    fun exportJson(c:Context):String = JSONArray().also { a ->
        all(c).forEach { t -> a.put(JSONObject().put("id",t.id).put("chapterId",t.chapterId)
            .put("subject",t.subject).put("chapter",t.chapter).put("title",t.title)
            .put("status",t.status).put("note",t.note).put("lectureDone",t.lectureDone)
            .put("lectureStatus",t.lectureStatus).put("notesStatus",t.notesStatus).put("practiceStatus",t.practiceStatus)
            .put("chapterTestStatus",t.chapterTestStatus).put("revisionStatus",t.revisionStatus).put("masteryStatus",t.masteryStatus)
            .put("backlogParts",JSONArray(t.backlogParts.toList()))) }
    }.toString()
    fun importJson(c:Context,raw:String) {
        val a=JSONArray(raw)
        require(a.length()<=10000) { "Backup contains too many topics." }
        val parsed=(0 until a.length()).map { i ->
            val o=a.getJSONObject(i); val title=o.optString("title").trim()
            val status=o.optString("status","Not started")
            require(title.isNotBlank() && title.length<=120 && status in listOf("Not started","Learning","Practised","Mastered")) {
                "Invalid topic at row "+(i+1)+"."
            }
            StudyTopic(o.optString("id").ifBlank{UUID.randomUUID().toString()},o.optString("chapterId"),
                o.optString("subject").take(60),o.optString("chapter").take(100),title,status,o.optString("note").take(300),o.optBoolean("lectureDone"),
                o.optString("lectureStatus",if(o.optBoolean("lectureDone"))"done" else "not_started"),o.optString("notesStatus","not_started"),
                o.optString("practiceStatus","not_started"),o.optString("chapterTestStatus","not_started"),o.optString("revisionStatus","not_started"),
                o.optString("masteryStatus","not_started"),
                (0 until (o.optJSONArray("backlogParts")?.length()?:0)).mapNotNull{j->o.optJSONArray("backlogParts")?.optString(j)}.toSet())
        }
        save(c,parsed)
    }
}
