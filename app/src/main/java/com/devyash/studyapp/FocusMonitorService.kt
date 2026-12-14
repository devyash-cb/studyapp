package com.devyash.studyapp

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat

class FocusMonitorService:Service(){
 private val h=Handler(Looper.getMainLooper());private var last="";private var gated=""
 private val task=object:Runnable{override fun run(){val pkg=foreground();if(pkg==packageName){last="";gated=""}else if(pkg.isNotBlank()&&pkg!=last){last=pkg;val t=AppPolicy.tier(this@FocusMonitorService,pkg);val grant=getSharedPreferences("sessions",0).getLong("grant_until",0L);if(t==3&&AppPolicy.active(this@FocusMonitorService))gate(3) else if((t==1||t==2)&&grant<System.currentTimeMillis())gate(t)};h.postDelayed(this,1500)}}
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("focus", "Focus monitoring",NotificationManager.IMPORTANCE_LOW));val n=NotificationCompat.Builder(this,"focus").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("StudyApp focus monitor").setContentText("Your app tiers are being monitored.").setOngoing(true).build();startForeground(1,n);h.post(task)}
 private fun foreground():String{val u=getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager;val e=u.queryEvents(System.currentTimeMillis()-8000,System.currentTimeMillis());val x=UsageEvents.Event();var name="";var ts=0L;while(e.hasNextEvent()){e.getNextEvent(x);if((x.eventType==UsageEvents.Event.MOVE_TO_FOREGROUND||x.eventType==UsageEvents.Event.ACTIVITY_RESUMED)&&x.timeStamp>=ts){name=x.packageName?:"";ts=x.timeStamp}};return name}
 private fun gate(t:Int){if(gated==last)return;gated=last;startActivity(Intent(this,GateActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("tier",t))}
 override fun onDestroy(){h.removeCallbacks(task);super.onDestroy()};override fun onBind(i:Intent?)=null
}
