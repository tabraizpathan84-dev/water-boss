package com.azan.waterboss

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {
    fun scheduleNext(context: Context) {
        val prefs = context.getSharedPreferences("waterboss", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) return
        val index = prefs.getInt("intervalIndex", 2)
        val minutes = listOf(30, 45, 60, 90, 120)[index.coerceIn(0, 4)]
        val h = prefs.getInt("hour", 10)
        val m = prefs.getInt("minute", 0)
        val now = Calendar.getInstance()
        val first = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        val next = if (prefs.getBoolean("firstScheduled", false)) {
            Calendar.getInstance().apply { timeInMillis = now.timeInMillis + minutes * 60_000L }
        } else first
        prefs.edit().putBoolean("firstScheduled", true).apply()
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= 23) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
        else alarm.setExact(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
    }

    fun cancel(context: Context) {
        val pi = PendingIntent.getBroadcast(context, 1001, Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi)
        context.getSharedPreferences("waterboss", Context.MODE_PRIVATE).edit().putBoolean("firstScheduled", false).apply()
    }
}
