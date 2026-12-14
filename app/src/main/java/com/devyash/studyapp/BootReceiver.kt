package com.devyash.studyapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){if(i.action!=Intent.ACTION_BOOT_COMPLETED)return;val p=c.getSharedPreferences("boot",0);val now=System.currentTimeMillis();val last=p.getLong("last",0);val count=if(now-last<=30*60_000L)p.getInt("count",0)+1 else 1;p.edit().putLong("last",now).putInt("count",count).apply();if(count>=3){p.edit().putBoolean("emergency_pause",true).apply();return};if(!p.getBoolean("emergency_pause",false)){val s=Intent(c,FocusMonitorService::class.java);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s) else c.startService(s)}}}
