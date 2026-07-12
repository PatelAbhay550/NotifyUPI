package com.notifyupi.notifyupi

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class NotifyUpiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NotificationConstants.FOREGROUND_CHANNEL_ID,
                "NotifyUPI Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background service channel for NotifyUPI"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }
}
