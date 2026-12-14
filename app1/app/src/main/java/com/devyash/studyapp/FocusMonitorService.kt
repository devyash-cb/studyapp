package com.devyash.studyapp

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat

class FocusMonitorService:Service(){
 private val h=Handler(Looper.getMainLooper());private var last="";private var previousGrantValid=false
 private val task=object:Runnable{override fun run(){
  val pkg=foreground();val now=System.currentTimeMillis()
  if(pkg==packageName||pkg.isBlank()){last="";previousGrantValid=false}
  else{
   val tier=AppPolicy.tier(this@FocusMonitorService,pkg)
   val until=getSharedPreferences("sessions",0).getLong("grant_until_$pkg",0L)
   val valid=until>now
   if(tier==3&&AppPolicy.active(this@FocusMonitorService)&&last!=pkg)gate(3,pkg)
   else if((tier==1||tier==2)&&!valid&&(last!=pkg||previousGrantValid))gate(tier,pkg)
   previousGrantValid=valid
   last=pkg
  }
  h.postDelayed(this,1000)
 }}
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("focus","Focus monitoring",NotificationManager.IMPORTANCE_LOW));val n=NotificationCompat.Builder(this,"focus").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("StudyApp focus monitor").setContentText("App-tier monitoring is active.").setOngoing(true).build();startForeground(1,n);h.post(task)}
 private fun foreground():String{val u=getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager;val e=u.queryEvents(System.currentTimeMillis()-5000,System.currentTimeMillis());val x=UsageEvents.Event();var name="";var ts=0L;while(e.hasNextEvent()){e.getNextEvent(x);if((x.eventType==UsageEvents.Event.MOVE_TO_FOREGROUND||x.eventType==UsageEvents.Event.ACTIVITY_RESUMED)&&x.timeStamp>=ts){name=x.packageName?: "";ts=x.timeStamp}};return name}
 private fun gate(t:Int,pkg:String){startActivity(Intent(this,GateActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("tier",t).putExtra("target_package",pkg))}
 override fun onDestroy(){h.removeCallbacks(task);super.onDestroy()};override fun onBind(i:Intent?)=null
}
