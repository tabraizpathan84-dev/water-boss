package com.azan.waterboss

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceService : Service(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var testOnly = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        testOnly = intent?.getBooleanExtra("test", false) ?: false
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("waterboss_voice", "Water Boss voice", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            val n = Notification.Builder(this, "waterboss_voice").setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Water Boss").setContentText("Preparing your water reminder…").build()
            startForeground(3001, n)
        }
        tts = TextToSpeech(this, this)
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("hi"))
            }
            // Android uses the device's installed Hindi TTS voice; voice gender/quality depends on the engine.
            tts?.setSpeechRate(0.92f)
            tts?.setPitch(1.08f)
            val line = if (testOnly) "Namaste boss! Main Water Boss hoon. Paani peene ka time ho gaya hai." else
                "Boss! Paani peene ka time ho gaya hai. Chaliye, ek glass paani pee lijiye. Apni sehat ka khayal rakhiye."
            if (Build.VERSION.SDK_INT >= 21) tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "waterboss_reminder")
            else @Suppress("DEPRECATION") tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null)
        }
        Thread {
            try { Thread.sleep(6500) } catch (_: Exception) {}
            stopSelf()
        }.start()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
