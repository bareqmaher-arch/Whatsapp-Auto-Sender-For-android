package com.bareqmaher.whatsappautosender.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Fired by AlarmManager at the scheduled time. Hands off to the foreground sender service. */
class SendReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(AlarmScheduler.EXTRA_MESSAGE_ID, -1L)
        if (messageId == -1L) return
        val serviceIntent = Intent(context, SenderService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_MESSAGE_ID, messageId)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
