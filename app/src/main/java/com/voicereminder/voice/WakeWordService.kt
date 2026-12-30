package com.voicereminder.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Foreground service — exists ONLY to:
 *  1. Show the persistent "Listening…" notification
 *  2. Declare microphone foreground use to Android 14+ (required or OS kills mic access)
 *
 * Crash-hardened for Android 12–15: always calls startForeground() promptly before stopping
 * if microphone FGS type is denied, preventing ForegroundServiceDidNotStartInTimeException.
 */
class WakeWordService : Service() {

    companion object {
        const val CHANNEL_ID      = "WakeWordServiceChannel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_WAKE_WORD_DETECTED = "com.voicereminder.WAKE_WORD_DETECTED"
        const val ACTION_START  = "com.voicereminder.START"
        const val ACTION_PAUSE  = "com.voicereminder.PAUSE"
        const val ACTION_RESUME = "com.voicereminder.RESUME"

        fun pauseIntent(context: Context)  = Intent(context, WakeWordService::class.java).apply { action = ACTION_PAUSE }
        fun resumeIntent(context: Context) = Intent(context, WakeWordService::class.java).apply { action = ACTION_RESUME }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = buildNotification()
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        var started = false
        if (hasMic) {
            try {
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
                started = true
            } catch (e: Exception) {
                Log.e("WakeWordService", "Mic FGS rejected; falling back before stop", e)
            }
        }
        if (!started) {
            // Satisfy Android's startForegroundService() contract briefly so the OS never throws
            // ForegroundServiceDidNotStartInTimeException, then stop immediately.
            runCatching {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0)
            }
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("RHIVII")
            .setContentText("Say 'Hey RHIVII' or tap the floating pill…")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Voice Assistant", NotificationManager.IMPORTANCE_LOW)
                .apply { setSound(null, null) }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
    }
}
