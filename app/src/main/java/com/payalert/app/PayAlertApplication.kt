package com.payalert.app

import android.app.Application
import com.payalert.app.service.NotificationHelper

class PayAlertApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialize notification channels with high importance and alert tones
        NotificationHelper.createNotificationChannels(this)
    }
}