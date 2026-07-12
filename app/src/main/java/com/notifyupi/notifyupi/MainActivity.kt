package com.notifyupi.notifyupi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.NotificationManagerCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.lifecycle.lifecycleScope
import com.notifyupi.notifyupi.service.NotificationPayload
import com.notifyupi.notifyupi.service.NotifyListenerService
import com.notifyupi.notifyupi.ui.MainScreen
import com.notifyupi.notifyupi.ui.MainViewModel
import com.notifyupi.notifyupi.ui.theme.NotifyUPITheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            try {
                val payload = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(NotifyListenerService.EXTRA_NOTIFICATION_PAYLOAD, NotificationPayload::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(NotifyListenerService.EXTRA_NOTIFICATION_PAYLOAD)
                }
                payload?.let {
                    viewModel.addNotification(it)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing notification", e)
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
        Log.d(TAG, "MainActivity onCreate called")
        
        // Load preferences into ViewModel
        viewModel.loadPreferences()
        viewModel.permissionGranted.value = isNotificationAccessGranted()

        setContent {
            NotifyUPITheme {
                MainScreen(
                    notifications = viewModel.notifications,
                    activeState = viewModel.activeState.value,
                    permissionGranted = viewModel.permissionGranted.value,
                    ttsLanguage = viewModel.ttsLanguage.value,
                    speechRate = viewModel.speechRate.value,
                    allowedPackages = viewModel.allowedPackages.value,
                    showFilterDialog = viewModel.showFilterDialog.value,
                    onToggle = { viewModel.updateServiceEnabled(it) },
                    onOpenPermissionSettings = { openNotificationAccessSettings() },
                    onTestSound = { NotifyListenerService.enqueueTtsTest(this@MainActivity, viewModel.ttsLanguage.value, viewModel.speechRate.value) },
                    onStatusRefresh = { refreshNotificationAccessStatus() },
                    onLanguageChange = { viewModel.updateTtsLanguage(it) },
                    onSpeechRateChange = { viewModel.updateSpeechRate(it) },
                    onTogglePackageFilter = { viewModel.toggleAllowedPackage(it) },
                    onShowFilterDialog = { viewModel.showFilterDialog.value = it },
                    onContinueFromSetup = { if (viewModel.permissionGranted.value) viewModel.showFilterDialog.value = false }
                )
            }
        }

        lifecycleScope.launch {
            try {
                startForegroundService(
                    Intent(this@MainActivity, NotifyListenerService::class.java).apply {
                        action = NotifyListenerService.ACTION_START_FOREGROUND
                    }
                )
                Log.d(TAG, "Foreground service started")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start foreground service", e)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            LocalBroadcastManager.getInstance(this).registerReceiver(
                notificationReceiver,
                IntentFilter(NotifyListenerService.BROADCAST_NOTIFICATION)
            )
            Log.d(TAG, "Broadcast receiver registered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register broadcast receiver", e)
        }
    }

    override fun onStop() {
        try {
            LocalBroadcastManager.getInstance(this).unregisterReceiver(notificationReceiver)
            Log.d(TAG, "Broadcast receiver unregistered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister broadcast receiver", e)
        }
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
        viewModel.permissionGranted.value = isNotificationAccessGranted()
    }

    private fun isNotificationAccessGranted(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}