package com.yami.ai.live

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.yami.ai.MainActivity
import com.yami.ai.data.SecureStore

// Keeps the Gemini Live session and the microphone alive while the app is in the background.
class LiveService : Service() {

    override fun onCreate() {
        super.onCreate()
        createChannel()
        voice.onIdle = {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            voice.stop()
            return START_NOT_STICKY
        }
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        )
        if (!voice.active) {
            val key = SecureStore(applicationContext).getGeminiKey()
            voice.start(key, VoiceController.DEFAULT_VOICE, VoiceController.SYSTEM_PROMPT)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        voice.onIdle = null
        voice.stop()
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "YAMI Live", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, LiveService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("YAMI AI")
            .setContentText("YAMI শুনছে। বন্ধ করতে নিচের বাটন চাপুন।")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(0, "বন্ধ করুন", stop)
            .build()
    }

    companion object {
        val voice = VoiceController()
        private const val ACTION_START = "com.yami.ai.START"
        private const val ACTION_STOP = "com.yami.ai.STOP"
        private const val CHANNEL_ID = "yami_live"
        private const val NOTIF_ID = 1

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context, Intent(context, LiveService::class.java).setAction(ACTION_START)
            )
        }

        fun stop(context: Context) {
            context.startService(Intent(context, LiveService::class.java).setAction(ACTION_STOP))
        }
    }
}
