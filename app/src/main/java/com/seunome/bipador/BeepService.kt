package com.seunome.bipador

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class BeepService : Service() {

    companion object {
        const val ACTION_START = "action_start"
        const val ACTION_STOP = "action_stop"
        const val EXTRA_INTERVAL_MINUTES = "extra_interval_minutes"
        const val CHANNEL_ID = "beep_channel"
        const val NOTIFICATION_ID = 1

        var isRunning = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var intervalMs: Long = 30 * 60 * 1000L

    private val beepRunnable = object : Runnable {
        override fun run() {
            playBeep()
            handler.postDelayed(this, intervalMs)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_INTERVAL_MINUTES, 30)
                intervalMs = minutes * 60L * 1000L
                startForeground(NOTIFICATION_ID, buildNotification(minutes))
                startBeeping()
                isRunning = true
            }
            ACTION_STOP -> {
                stopBeeping()
                isRunning = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startBeeping() {
        toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        playBeep()
        handler.postDelayed(beepRunnable, intervalMs)

        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Bipador::BeepWakeLock"
        ).apply { setReferenceCounted(false); acquire() }
    }

    private fun stopBeeping() {
        handler.removeCallbacks(beepRunnable)
        toneGenerator?.release()
        toneGenerator = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun playBeep() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
        handler.postDelayed({
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
        }, 300)
        handler.postDelayed({
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 400)
        }, 700)
    }

    override fun onDestroy() {
        stopBeeping()
        isRunning = false
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bipador ativo",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantém o bipador rodando"
                setSound(null, null)
                enableVibration(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(minutes: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val label = if (minutes < 60) "$minutes min"
                    else "${minutes / 60}h${if (minutes % 60 > 0) " ${minutes % 60}min" else ""}"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Bipador ativo")
            .setContentText("Bipando a cada $label")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
