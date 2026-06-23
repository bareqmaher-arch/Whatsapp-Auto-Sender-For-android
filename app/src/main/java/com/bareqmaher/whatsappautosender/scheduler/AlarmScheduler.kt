package com.bareqmaher.whatsappautosender.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.bareqmaher.whatsappautosender.data.ScheduledMessage
import java.util.Calendar

object AlarmScheduler {

    const val EXTRA_MESSAGE_ID = "message_id"

    fun schedule(context: Context, message: ScheduledMessage) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, message.id)
        val triggerAt = message.scheduledTime
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel(context: Context, messageId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context, messageId))
    }

    /** Computes the next trigger time for a repeating message after [from]. */
    fun nextOccurrence(currentTime: Long, repeatDays: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentTime }
        cal.add(Calendar.DAY_OF_YEAR, repeatDays)
        // keep moving forward until in the future (covers missed alarms)
        while (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, repeatDays)
        }
        return cal.timeInMillis
    }

    private fun pendingIntent(context: Context, messageId: Long): PendingIntent {
        val intent = Intent(context, SendReceiver::class.java).apply {
            action = "com.bareqmaher.whatsappautosender.SEND_$messageId"
            putExtra(EXTRA_MESSAGE_ID, messageId)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, messageId.toInt(), intent, flags)
    }
}
