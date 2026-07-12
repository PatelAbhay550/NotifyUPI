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
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.notifyupi.notifyupi.MainActivity
import com.notifyupi.notifyupi.NotificationConstants
import com.notifyupi.notifyupi.R
import com.notifyupi.notifyupi.data.AppPreferences
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class NotifyListenerService : NotificationListenerService(), TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "NotifyListenerService"
        private const val TTS_RETRY_MAX_ATTEMPTS = 3
        private const val TTS_RETRY_DELAY_MS = 500L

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
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue TTS test", e)
            }
        }
    }

    private var tts: TextToSpeech? = null
    private var ttsInitialized = false
    private var ttsInitializationAttempts = AtomicInteger(0)
    private val handlerThread = HandlerThread("NotifyTtsThread").apply { start() }
    private val handler = Handler(handlerThread.looper)
    private val ignoredPackages = setOf("com.android.systemui")

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service onCreate called")
        initializeTextToSpeech()
    }

    private fun initializeTextToSpeech() {
        try {
            tts = TextToSpeech(this, this)
            Log.d(TAG, "TextToSpeech initialization started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
            ttsInitialized = false
        }
    }

    override fun onDestroy() {
        Log.d(TAG, "Service onDestroy called")
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (e: Exception) {
            Log.e(TAG, "Error shutting down TextToSpeech", e)
        }

        try {
            handlerThread.quitSafely()
        } catch (e: Exception) {
            Log.e(TAG, "Error quitting handler thread", e)
        }
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            when (intent?.action) {
                ACTION_START_FOREGROUND -> {
                    Log.d(TAG, "Starting foreground service")
                    startForegroundServiceNotification()
                }
                ACTION_TTS_TEST -> {
                    Log.d(TAG, "Handling TTS test request")
                    val language = intent.getStringExtra(EXTRA_TTS_LANGUAGE) ?: AppPreferences.getTtsLanguage(this)
                    val rate = intent.getFloatExtra(EXTRA_TTS_RATE, AppPreferences.getTtsRate(this))
                    speakMessage(getString(R.string.tts_test_message), language, rate, maxRetries = 2)
                }
            }
            Service.START_STICKY
        } catch (e: Exception) {
            Log.e(TAG, "Error in onStartCommand", e)
            Service.START_STICKY
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            if (ignoredPackages.contains(sbn.packageName)) {
                Log.d(TAG, "Ignoring notification from ${sbn.packageName}")
                return
            }
            if (!AppPreferences.isServiceEnabled(this)) {
                Log.d(TAG, "Service disabled, ignoring notification")
                return
            }
            if (!AppPreferences.getAllowedApps(this).contains(sbn.packageName)) {
                Log.d(TAG, "App ${sbn.packageName} not in allowed list")
                return
            }

            val notification = sbn.notification
            val extras = notification.extras
            val title = extras.getString(Notification.EXTRA_TITLE) ?: getString(R.string.default_notification_title)
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: getString(R.string.default_notification_text)

            val payload = NotificationPayload(
                packageName = sbn.packageName,
                title = title,
                text = text,
                timestamp = sbn.postTime
            )

            handler.post {
                speakMessage(text, AppPreferences.getTtsLanguage(this@NotifyListenerService), AppPreferences.getTtsRate(this@NotifyListenerService))
                broadcastNotification(payload)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing notification", e)
        }
    }

    override fun onInit(status: Int) {
        try {
            if (status == TextToSpeech.SUCCESS) {
                Log.d(TAG, "TextToSpeech initialized successfully")
                tts?.apply {
                    language = Locale.getDefault()
                    setSpeechRate(AppPreferences.getTtsRate(this@NotifyListenerService))
                    setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            Log.d(TAG, "Speech started: $utteranceId")
                        }

                        override fun onDone(utteranceId: String?) {
                            Log.d(TAG, "Speech completed: $utteranceId")
                        }

                        override fun onError(utteranceId: String?) {
                            Log.e(TAG, "Speech error: $utteranceId")
                        }
                    })
                }
                ttsInitialized = true
                ttsInitializationAttempts.set(0)
            } else {
                Log.e(TAG, "TextToSpeech initialization failed with status: $status")
                ttsInitialized = false
                // Retry initialization if attempts haven't exceeded limit
                if (ttsInitializationAttempts.incrementAndGet() < TTS_RETRY_MAX_ATTEMPTS) {
                    handler.postDelayed({
                        Log.d(TAG, "Retrying TTS initialization (attempt ${ttsInitializationAttempts.get()})")
                        initializeTextToSpeech()
                    }, TTS_RETRY_DELAY_MS)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in onInit", e)
            ttsInitialized = false
        }
    }

    private fun speakMessage(message: String, languageTag: String, rate: Float, maxRetries: Int = 0) {
        if (!ttsInitialized) {
            Log.w(TAG, "TTS not initialized, cannot speak message")
            return
        }

        try {
            if (tts == null) {
                Log.e(TAG, "TextToSpeech instance is null")
                return
            }

            val locale = Locale.forLanguageTag(languageTag).takeIf { it.language.isNotBlank() } ?: Locale.getDefault()
            
            tts?.apply {
                if (language != locale) {
                    language = locale
                }
                setSpeechRate(rate)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    speak(message, TextToSpeech.QUEUE_FLUSH, null, "notifyupi_utterance")
                } else {
                    @Suppress("DEPRECATION")
                    speak(message, TextToSpeech.QUEUE_FLUSH, null)
                }
                Log.d(TAG, "Speaking message in locale: $locale with rate: $rate")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error speaking message, attempts remaining: $maxRetries", e)
            if (maxRetries > 0) {
                handler.postDelayed({
                    speakMessage(message, languageTag, rate, maxRetries - 1)
                }, TTS_RETRY_DELAY_MS)
            }
        }
    }

    private fun broadcastNotification(payload: NotificationPayload) {
        try {
            val intent = Intent(BROADCAST_NOTIFICATION).apply {
                putExtra(EXTRA_NOTIFICATION_PAYLOAD, payload)
            }
            LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
            Log.d(TAG, "Broadcast sent for notification from ${payload.packageName}")
        } catch (e: Exception) {
            Log.e(TAG, "Error broadcasting notification", e)
        }
    }

    private fun startForegroundServiceNotification() {
        try {
            val activityIntent = Intent(this, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                activityIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(this, NotificationConstants.FOREGROUND_CHANNEL_ID)
                .setContentTitle(getString(R.string.service_running_title))
                .setContentText(getString(R.string.service_running_description))
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()

            startForeground(NotificationConstants.FOREGROUND_NOTIFICATION_ID, notification)
            Log.d(TAG, "Foreground notification started")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting foreground notification", e)
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        Log.d(TAG, "Service bound")
        return super.onBind(intent)
    }
}