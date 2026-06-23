package com.bareqmaher.whatsappautosender

import android.app.Application
import android.app.NotificationManager
import com.bareqmaher.whatsappautosender.scheduler.SenderService

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        SenderService.ensureChannel(
            nm,
            getString(R.string.notif_channel_name),
            getString(R.string.notif_channel_desc)
        )
    }
}
