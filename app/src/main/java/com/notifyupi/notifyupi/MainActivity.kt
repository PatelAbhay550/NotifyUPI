package com.notifyupi.notifyupi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationManagerCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.lifecycle.lifecycleScope
import com.notifyupi.notifyupi.data.AppPreferences
import com.notifyupi.notifyupi.service.NotificationPayload
import com.notifyupi.notifyupi.service.NotifyListenerService
import com.notifyupi.notifyupi.ui.MainScreen
import com.notifyupi.notifyupi.ui.theme.NotifyUPITheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notifications = mutableStateListOf<NotificationPayload>()
    private val activeState = mutableStateOf(false)
    private val permissionGranted = mutableStateOf(false)
    private val ttsLanguage = mutableStateOf("en-US")
    private val speechRate = mutableStateOf(1.0f)
    private val allowedPackages = mutableStateOf(setOf<String>())
    private val showFilterDialog = mutableStateOf(false)

    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val payload = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(NotifyListenerService.EXTRA_NOTIFICATION_PAYLOAD, NotificationPayload::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NotifyListenerService.EXTRA_NOTIFICATION_PAYLOAD)
            }
            payload?.let {
                notifications.add(0, it)
                if (notifications.size > 20) {
                    notifications.removeLast()
                }
            }
        }
    }

    private val permissionRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshNotificationAccessStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionGranted.value = isNotificationAccessGranted()
        activeState.value = AppPreferences.isServiceEnabled(this)
        ttsLanguage.value = AppPreferences.getTtsLanguage(this)
        speechRate.value = AppPreferences.getTtsRate(this)
        allowedPackages.value = AppPreferences.getAllowedApps(this)

        setContent {
            NotifyUPITheme {
                MainScreen(
                    notifications = notifications,
                    activeState = activeState.value,
                    permissionGranted = permissionGranted.value,
                    ttsLanguage = ttsLanguage.value,
                    speechRate = speechRate.value,
                    allowedPackages = allowedPackages.value,
                    showFilterDialog = showFilterDialog.value,
                    onToggle = { updateServiceEnabled(it) },
                    onOpenPermissionSettings = { openNotificationAccessSettings() },
                    onTestSound = { NotifyListenerService.enqueueTtsTest(this, ttsLanguage.value, speechRate.value) },
                    onStatusRefresh = { refreshNotificationAccessStatus() },
                    onLanguageChange = { updateTtsLanguage(it) },
                    onSpeechRateChange = { updateSpeechRate(it) },
                    onTogglePackageFilter = { toggleAllowedPackage(it) },
                    onShowFilterDialog = { showFilterDialog.value = it },
                    onContinueFromSetup = { if (permissionGranted.value) showFilterDialog.value = false }
                )
            }
        }

        lifecycleScope.launch {
            startForegroundService(
                Intent(this@MainActivity, NotifyListenerService::class.java).apply {
                    action = NotifyListenerService.ACTION_START_FOREGROUND
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        LocalBroadcastManager.getInstance(this).registerReceiver(
            notificationReceiver,
            IntentFilter(NotifyListenerService.BROADCAST_NOTIFICATION)
        )
    }

    override fun onStop() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(notificationReceiver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationAccessStatus()
    }

    private fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        permissionRequestLauncher.launch(intent)
    }

    private fun refreshNotificationAccessStatus() {
        permissionGranted.value = isNotificationAccessGranted()
    }

    private fun isNotificationAccessGranted(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
    }

    private fun updateServiceEnabled(enabled: Boolean) {
        AppPreferences.setServiceEnabled(this, enabled)
        activeState.value = enabled
    }

    private fun updateTtsLanguage(language: String) {
        AppPreferences.setTtsLanguage(this, language)
        ttsLanguage.value = language
    }

    private fun updateSpeechRate(rate: Float) {
        AppPreferences.setTtsRate(this, rate)
        speechRate.value = rate
    }

    private fun toggleAllowedPackage(packageName: String) {
        val current = allowedPackages.value.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        AppPreferences.setAllowedApps(this, current)
        allowedPackages.value = current
    }
}
