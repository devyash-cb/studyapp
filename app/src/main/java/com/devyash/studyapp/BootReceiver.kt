package com.devyash.studyapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){if(i.action!=Intent.ACTION_BOOT_COMPLETED)return;val p=c.getSharedPreferences("boot",0);val now=System.currentTimeMillis();val last=p.getLong("last",0);val count=if(now-last<=30*60_000L)p.getInt("count",0)+1 else 1;p.edit().putLong("last",now).putInt("count",count).apply();if(count>=3){p.edit().putBoolean("emergency_pause",true).apply();val nm=c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager;if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("emergency_pause","Emergency pause",NotificationManager.IMPORTANCE_HIGH));val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(c,"emergency_pause") else @Suppress("DEPRECATION") Notification.Builder(c);nm.notify(73,n.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("StudyApp emergency pause").setContentText("Monitoring paused after three restarts in 30 minutes. Open StudyApp to resume.").build());return};if(!p.getBoolean("emergency_pause",false)){val s=Intent(c,FocusMonitorService::class.java);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s) else c.startService(s)}}}
