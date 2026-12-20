package com.devyash.studyapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun StudyIntelligenceScreen(activity:MainActivity, externalRevision:Int) {
    var revision by remember{mutableIntStateOf(0)}
    var subject by remember{mutableStateOf("")}
    var chapter by remember{mutableStateOf("")}
    var topic by remember{mutableStateOf("")}
    var draft by remember{mutableStateOf<List<ScheduledSuggestion>>(emptyList())}
    var message by remember{mutableStateOf("")}
    val report=StudyIntelligenceEngine.weeklyReport(activity)
    val metrics=StudyIntelligenceEngine.chapterMetrics(activity)
    val topics=StudyIntelligenceEngine.subtopics(activity)
    val ink=Color(0xFFF3EDE2);val muted=Color(0xFFAA9E8E);val card=Color(0xFF241D17);val line=Color(0xFF493D31);val accent=Color(0xFFE46B50)
    Column(Modifier.fillMaxWidth().padding(top=((revision + externalRevision) % 1).dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Column(Modifier.fillMaxWidth().background(card,RoundedCornerShape(14.dp)).border(1.dp,line,RoundedCornerShape(14.dp)).padding(14.dp)){
            SIHeading("WEEKLY INTELLIGENCE")
            androidx.compose.foundation.text.BasicText(report.completed.toString()+" / "+report.planned+" planned tasks completed · "+String.format("%.1f",report.completionPercent)+"%",style=TextStyle(color=ink,fontSize=13.sp))
            androidx.compose.foundation.text.BasicText(report.overdue.toString()+" overdue tasks · "+report.rollovers+" rollovers this week",style=TextStyle(color=muted,fontSize=11.sp))
            report.subjectMinutes.forEach{(name,minutes)->androidx.compose.foundation.text.BasicText(name+" · "+minutes+" planned minutes completed",style=TextStyle(color=muted,fontSize=11.sp))}
        }
        Column(Modifier.fillMaxWidth().background(card,RoundedCornerShape(14.dp)).border(1.dp,line,RoundedCornerShape(14.dp)).padding(14.dp)){
            SIHeading("CHAPTER PERFORMANCE")
            androidx.compose.foundation.text.BasicText("Only manually entered test marks are analysed. Missing marks are shown as unmeasured.",style=TextStyle(color=muted,fontSize=10.sp))
            metrics.forEach{m->
                androidx.compose.foundation.text.BasicText(m.subject+" · "+m.chapter,style=TextStyle(color=ink,fontSize=12.sp))
                androidx.compose.foundation.text.BasicText(if(m.testCount==0)"No test marks · "+m.open+" open tasks" else String.format("%.1f",m.averagePercent)+"% marks average · "+m.testCount+" tests · "+m.open+" open tasks",style=TextStyle(color=muted,fontSize=10.sp))
                if(m.questionTests>0){
                    val attempted=m.correct+m.incorrect
                    val accuracy=if(attempted==0)0.0 else m.correct*100.0/attempted
                    val questions=m.correct+m.incorrect+m.skipped
                    val secondsPerQuestion=if(questions==0)0.0 else m.durationMinutes*60.0/questions
                    androidx.compose.foundation.text.BasicText(String.format(Locale.getDefault(),"Accuracy %.1f%% · %d correct · %d incorrect · %d skipped",accuracy,m.correct,m.incorrect,m.skipped),style=TextStyle(color=ink,fontSize=10.sp))
                    androidx.compose.foundation.text.BasicText(if(m.durationMinutes>0)String.format(Locale.getDefault(),"Average %.1f sec/question across %d recorded tests",secondsPerQuestion,m.questionTests) else "Question counts recorded · add test duration for time analysis",style=TextStyle(color=muted,fontSize=9.sp))
                } else androidx.compose.foundation.text.BasicText("Question-level analysis not entered yet.",style=TextStyle(color=muted,fontSize=9.sp))
            }
            if(metrics.isEmpty())androidx.compose.foundation.text.BasicText("Add subject and chapter fields to planner tasks to see analytics.",style=TextStyle(color=muted,fontSize=11.sp))
        }
        Column(Modifier.fillMaxWidth().background(card,RoundedCornerShape(14.dp)).border(1.dp,line,RoundedCornerShape(14.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            SIHeading("SYLLABUS SUBTOPICS")
            SIField(subject,{subject=it},"Subject");SIField(chapter,{chapter=it},"Chapter");SIField(topic,{topic=it},"Topic / subtopic")
            SIAction("Add subtopic"){
                runCatching{StudyIntelligenceEngine.addSubtopic(activity,subject,chapter,topic)}
                    .onSuccess{subject="";chapter="";topic="";revision++;message="Subtopic saved."}
                    .onFailure{message=it.message?:"Could not save."}
            }
            topics.forEach{t->androidx.compose.foundation.text.BasicText(t.optString("subject")+" · "+t.optString("chapter")+" · "+t.optString("topic")+" ["+t.optString("status")+"]",Modifier.clickable{val next=when(t.optString("status")){"Not started"->"Learning";"Learning"->"Revision";"Revision"->"Mastered";else->"Not started"};StudyIntelligenceEngine.setSubtopicStatus(activity,t.optString("id"),next);revision++},style=TextStyle(color=ink,fontSize=10.sp))}
        }
        Column(Modifier.fillMaxWidth().background(card,RoundedCornerShape(14.dp)).border(1.dp,line,RoundedCornerShape(14.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            SIHeading("ADAPTIVE TIMETABLE DRAFT")
            androidx.compose.foundation.text.BasicText("Uses your saved weekly availability, task priorities and protected sleep/rest windows. It does not save or mark tasks complete.",style=TextStyle(color=muted,fontSize=10.sp))
            SIAction("Generate 7-day draft"){runCatching{StudyIntelligenceEngine.adaptiveDraft(activity)}.onSuccess{draft=it;message="Draft generated. Review before using."}.onFailure{message=it.message?:"Could not generate draft."}}
            draft.forEach{d->androidx.compose.foundation.text.BasicText(d.date+" · "+RestSlot.format(d.startMinute)+" · "+d.durationMinutes+" min · "+d.title,style=TextStyle(color=ink,fontSize=10.sp))}
            if(draft.isNotEmpty())SIAction("Clear draft"){draft=emptyList()}
        }
        Column(Modifier.fillMaxWidth().background(card,RoundedCornerShape(14.dp)).border(1.dp,line,RoundedCornerShape(14.dp)).padding(14.dp)){
            SIHeading("BACKUP & RESTORE")
            androidx.compose.foundation.text.BasicText("A versioned study backup includes planner tasks, syllabus chapters, subtopics, exams, availability, rollover history and sleep/rest settings. API keys are excluded.",style=TextStyle(color=muted,fontSize=10.sp))
            SIAction("Copy full study backup"){activity.copyText("Vigil study backup",StudyIntelligenceEngine.exportBackup(activity))}
            SIAction("Restore study backup"){activity.importStudyBackup()}
        }
        if(message.isNotBlank())androidx.compose.foundation.text.BasicText(message,style=TextStyle(color=accent,fontSize=11.sp))
    }
}

@Composable
private fun SIHeading(value:String) {
    androidx.compose.foundation.text.BasicText(value,style=TextStyle(color=Color(0xFFF3EDE2),fontSize=17.sp))
}
@Composable
private fun SIField(value:String,onValue:(String)->Unit,hint:String) {
    BasicTextField(value,onValue,Modifier.fillMaxWidth().background(Color(0xFF241D17),RoundedCornerShape(9.dp)).border(1.dp,Color(0xFF493D31),RoundedCornerShape(9.dp)).padding(10.dp),textStyle=TextStyle(color=Color(0xFFF3EDE2),fontSize=12.sp),decorationBox={inner->Box{if(value.isEmpty())androidx.compose.foundation.text.BasicText(hint,style=TextStyle(color=Color(0xFFAA9E8E),fontSize=12.sp));inner()}})
}
@Composable
private fun SIAction(label:String,onClick:()->Unit) {
    androidx.compose.foundation.text.BasicText(label,Modifier.background(Color(0xFFE46B50),RoundedCornerShape(8.dp)).clickable{onClick()}.padding(horizontal=12.dp,vertical=9.dp),style=TextStyle(color=Color.White,fontSize=11.sp))
}
