package com.bareqmaher.whatsappautosender.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bareqmaher.whatsappautosender.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Re-registers all pending alarms after the device reboots or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(appContext).messageDao()
                dao.getPending().forEach { msg ->
                    if (msg.scheduledTime > System.currentTimeMillis()) {
                        AlarmScheduler.schedule(appContext, msg)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
