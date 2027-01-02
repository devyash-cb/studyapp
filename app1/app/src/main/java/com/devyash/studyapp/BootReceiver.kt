package com.devyash.studyapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
        UsageTracker.closeAppSession(context)
        UsageTracker.closeSiteSession(context)
        VigilUserSession.clear(context)
        VigilAiAutomation.scheduleAll(context)
        VigilAiAutomation.processQueue(context)
        if (action == Intent.ACTION_MY_PACKAGE_REPLACED) return
        val prefs = context.getSharedPreferences("boot", 0)
        val now = System.currentTimeMillis()
        val last = prefs.getLong("last", 0L)
        val count = if (now - last <= 30 * 60_000L) prefs.getInt("count", 0) + 1 else 1
        prefs.edit().putLong("last", now).putInt("count", count).apply()

        if (count >= 3) {
            prefs.edit().putBoolean("emergency_pause", true).apply()
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(
                    NotificationChannel("emergency_pause", "Emergency pause", NotificationManager.IMPORTANCE_HIGH)
                )
            }
            val builder = if (Build.VERSION.SDK_INT >= 26) {
                Notification.Builder(context, "emergency_pause")
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            manager.notify(
                73,
                builder.setSmallIcon(R.drawable.vigil_notification)
                    .setContentTitle("Vigil emergency pause")
                    .setContentText("Blocking paused after three restarts in 30 minutes. Open Vigil to resume.")
                    .build()
            )
        }
    }
}
