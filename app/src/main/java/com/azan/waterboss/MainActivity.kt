package com.azan.waterboss

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import java.util.Calendar

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("waterboss", Context.MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var timeLabel: TextView
    private var hour = 10
    private var minute = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createChannel()
        askPermissions()
        hour = prefs.getInt("hour", 10)
        minute = prefs.getInt("minute", 0)
        buildUi()
        updateStatus()
    }

    private fun buildUi() {
        val bg = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 34, 28, 24)
            setBackgroundColor(Color.rgb(239, 248, 255))
        }
        val title = TextView(this).apply {
            text = "💧 Water Boss"
            textSize = 32f
            setTextColor(Color.rgb(14, 89, 150))
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "Your friendly water reminder"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.rgb(20, 75, 110))
            gravity = Gravity.CENTER
            setPadding(12, 28, 12, 24)
        }
        timeLabel = TextView(this).apply {
            textSize = 25f
            setTextColor(Color.rgb(14, 89, 150))
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 18)
        }
        val pick = Button(this).apply {
            text = "Choose first reminder time"
            setOnClickListener {
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    hour = h; minute = m
                    prefs.edit().putInt("hour", h).putInt("minute", m).apply()
                    updateStatus()
                }, hour, minute, false).show()
            }
        }
        val intervalLabel = TextView(this).apply {
            text = "Repeat every"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(0, 16, 0, 6)
        }
        val intervals = listOf("30 minutes", "45 minutes", "1 hour", "1.5 hours", "2 hours")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, intervals)
        spinner.setSelection(prefs.getInt("intervalIndex", 2).coerceIn(0, 4))
        val save = Button(this).apply {
            text = "Start reminders"
            setOnClickListener {
                val idx = spinner.selectedItemPosition
                prefs.edit().putInt("intervalIndex", idx).putBoolean("enabled", true).apply()
                ReminderScheduler.scheduleNext(this@MainActivity)
                updateStatus()
                Toast.makeText(this@MainActivity, "Water reminders started!", Toast.LENGTH_SHORT).show()
            }
        }
        val stop = Button(this).apply {
            text = "Stop reminders"
            setOnClickListener {
                prefs.edit().putBoolean("enabled", false).apply()
                ReminderScheduler.cancel(this@MainActivity)
                updateStatus()
            }
        }
        val voice = Button(this).apply {
            text = "Test female Hindi voice"
            setOnClickListener {
                startService(Intent(this@MainActivity, VoiceService::class.java).putExtra("test", true))
            }
        }
        val note = TextView(this).apply {
            text = "Voice: Hindi female voice if available on your phone's Text-to-Speech engine. You can install Hindi voices in your phone's Text-to-Speech settings."
            textSize = 13f
            setTextColor(Color.GRAY)
            setPadding(4, 22, 4, 0)
        }
        listOf(title, sub, status, timeLabel, pick, intervalLabel, spinner, save, stop, voice, note).forEach {
            bg.addView(it, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = 8
            })
        }
        setContentView(bg)
    }

    private fun updateStatus() {
        val h12 = if (hour % 12 == 0) 12 else hour % 12
        val ampm = if (hour < 12) "AM" else "PM"
        timeLabel.text = "First reminder: %02d:%02d %s".format(h12, minute, ampm)
        status.text = if (prefs.getBoolean("enabled", false)) "✅ Reminders are ON" else "⏸ Reminders are OFF"
    }

    private fun askPermissions() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 11)
        if (Build.VERSION.SDK_INT >= 31 && !getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            try { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) } catch (_: Exception) {}
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("waterboss_reminders", "Water reminders", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "Water drinking reminders"
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
