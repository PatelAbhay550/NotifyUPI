package com.notifyupi.notifyupi.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.notifyupi.notifyupi.MainActivity
import com.notifyupi.notifyupi.NotificationConstants
import com.notifyupi.notifyupi.data.AppPreferences
import java.util.Locale

class NotifyListenerService : NotificationListenerService(), TextToSpeech.OnInitListener {

    companion object {
        const val ACTION_START_FOREGROUND = "com.notifyupi.notifyupi.action.START_FOREGROUND"
        const val ACTION_TTS_TEST = "com.notifyupi.notifyupi.action.TTS_TEST"
        const val EXTRA_TTS_LANGUAGE = "extra_tts_language"
        const val EXTRA_TTS_RATE = "extra_tts_rate"
        const val BROADCAST_NOTIFICATION = "com.notifyupi.notifyupi.NOTIFICATION_EVENT"
        const val EXTRA_NOTIFICATION_PAYLOAD = "extra_notification_payload"

        fun enqueueTtsTest(context: Context, language: String, rate: Float) {
            val intent = Intent(context, NotifyListenerService::class.java).apply {
                action = ACTION_TTS_TEST
                putExtra(EXTRA_TTS_LANGUAGE, language)
                putExtra(EXTRA_TTS_RATE, rate)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private var tts: TextToSpeech? = null
    private val handlerThread = HandlerThread("NotifyTtsThread").apply { start() }
    private val handler = Handler(handlerThread.looper)
    private val ignoredPackages = setOf("com.android.systemui")

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        handlerThread.quitSafely()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START_FOREGROUND) {
            startForegroundServiceNotification()
        } else if (intent?.action == ACTION_TTS_TEST) {
            val language = intent.getStringExtra(EXTRA_TTS_LANGUAGE) ?: AppPreferences.getTtsLanguage(this)
            val rate = intent.getFloatExtra(EXTRA_TTS_RATE, AppPreferences.getTtsRate(this))
            speakMessage("NotifyUPI is ready. This is a test sound.", language, rate)
        }
        return Service.START_STICKY
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (ignoredPackages.contains(sbn.packageName)) return
        if (!AppPreferences.isServiceEnabled(this)) return
        if (!AppPreferences.getAllowedApps(this).contains(sbn.packageName)) return

        val notification = sbn.notification
        val extras = notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: "New alert"
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: "You have a notification."

        val payload = NotificationPayload(
            packageName = sbn.packageName,
            title = title,
            text = text,
            timestamp = sbn.postTime
        )

        handler.post {
            speakMessage(text, AppPreferences.getTtsLanguage(this), AppPreferences.getTtsRate(this))
            broadcastNotification(payload)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            tts?.setSpeechRate(AppPreferences.getTtsRate(this))
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {}
                override fun onError(utteranceId: String?) {}
            })
        }
    }

    private fun speakMessage(message: String, languageTag: String, rate: Float) {
        val locale = Locale.forLanguageTag(languageTag).takeIf { it.language.isNotBlank() } ?: Locale.getDefault()
        tts?.apply {
            if (language != locale) language = locale
            setSpeechRate(rate)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                speak(message, TextToSpeech.QUEUE_FLUSH, null, "notifyupi_utterance")
            } else {
                @Suppress("DEPRECATION")
                speak(message, TextToSpeech.QUEUE_FLUSH, null)
            }
        }
    }

    private fun broadcastNotification(payload: NotificationPayload) {
        val intent = Intent(BROADCAST_NOTIFICATION).apply {
            putExtra(EXTRA_NOTIFICATION_PAYLOAD, payload)
        }
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
    }

    private fun startForegroundServiceNotification() {
        val activityIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, NotificationConstants.FOREGROUND_CHANNEL_ID)
            .setContentTitle("NotifyUPI running")
            .setContentText("Listening to payment alerts and reading them aloud.")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(NotificationConstants.FOREGROUND_NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? {
        return super.onBind(intent)
    }
}
