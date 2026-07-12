package com.notifyupi.notifyupi.ui

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import com.notifyupi.notifyupi.data.AppPreferences
import com.notifyupi.notifyupi.service.NotificationPayload

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val notifications = mutableStateListOf<NotificationPayload>()
    val activeState = mutableStateOf(false)
    val permissionGranted = mutableStateOf(false)
    val ttsLanguage = mutableStateOf("en-US")
    val speechRate = mutableStateOf(1.0f)
    val allowedPackages = mutableStateOf(setOf<String>())
    val showFilterDialog = mutableStateOf(false)

    fun loadPreferences() {
        val context = getApplication<Application>()
        permissionGranted.value = false // Will be updated by MainActivity
        activeState.value = AppPreferences.isServiceEnabled(context)
        ttsLanguage.value = AppPreferences.getTtsLanguage(context)
        speechRate.value = AppPreferences.getTtsRate(context)
        allowedPackages.value = AppPreferences.getAllowedApps(context)
    }

    fun addNotification(payload: NotificationPayload) {
        notifications.add(0, payload)
        if (notifications.size > 20) {
            notifications.removeLast()
        }
    }

    fun updateServiceEnabled(enabled: Boolean) {
        AppPreferences.setServiceEnabled(getApplication(), enabled)
        activeState.value = enabled
    }

    fun updateTtsLanguage(language: String) {
        AppPreferences.setTtsLanguage(getApplication(), language)
        ttsLanguage.value = language
    }

    fun updateSpeechRate(rate: Float) {
        AppPreferences.setTtsRate(getApplication(), rate)
        speechRate.value = rate
    }

    fun toggleAllowedPackage(packageName: String) {
        val current = allowedPackages.value.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        AppPreferences.setAllowedApps(getApplication(), current)
        allowedPackages.value = current
    }
}