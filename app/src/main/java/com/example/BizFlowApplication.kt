package com.example

import android.app.Application
import com.example.notifications.NotificationHelper

class BizFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
    }
}
