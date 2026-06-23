package com.bareqmaher.whatsappautosender.scheduler

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.bareqmaher.whatsappautosender.R
import com.bareqmaher.whatsappautosender.data.AppDatabase
import com.bareqmaher.whatsappautosender.data.MediaType
import com.bareqmaher.whatsappautosender.data.RepeatMode
import com.bareqmaher.whatsappautosender.data.ScheduledMessage
import com.bareqmaher.whatsappautosender.data.SendStatus
import com.bareqmaher.whatsappautosender.data.TargetType
import com.bareqmaher.whatsappautosender.prefs.SettingsStore
import com.bareqmaher.whatsappautosender.service.PendingSend
import com.bareqmaher.whatsappautosender.util.MediaUtils
import com.bareqmaher.whatsappautosender.util.WhatsAppApps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder

class SenderService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val messageId = intent?.getLongExtra(AlarmScheduler.EXTRA_MESSAGE_ID, -1L) ?: -1L
        startForeground(NOTIF_ID, buildNotification(getString(R.string.app_name)))
        acquireWakeLock()

        if (messageId == -1L) {
            stopSelf()
            return START_NOT_STICKY
        }

        scope.launch {
            val repo = AppDatabase.getInstance(applicationContext).messageDao()
            val msg = repo.getById(messageId)
            if (msg == null) {
                stopSafely(); return@launch
            }

            updateForeground(getString(R.string.notif_sending_text, msg.targetName))

            if (WhatsAppApps.installed(applicationContext).isEmpty()) {
                repo.updateStatus(msg.id, SendStatus.FAILED)
                stopSafely(); return@launch
            }

            val launched = launchWhatsApp(msg)

            if (!launched) {
                repo.updateStatus(msg.id, SendStatus.FAILED)
                stopSafely(); return@launch
            }

            // Wait for the accessibility service to actually pick the chat and tap "Send".
            var waited = 0L
            while (waited < MAX_WAIT_MS && !PendingSend.done) {
                delay(500L); waited += 500L
            }
            val sentOk = PendingSend.success

            // Report the real outcome / handle repetition.
            when (msg.repeatMode) {
                RepeatMode.NONE ->
                    repo.updateStatus(msg.id, if (sentOk) SendStatus.SENT else SendStatus.FAILED)
                RepeatMode.DAILY -> rescheduleRepeat(repo, msg, 1)
                RepeatMode.WEEKLY -> rescheduleRepeat(repo, msg, 7)
            }

            PendingSend.clear()
            stopSafely()
        }
        return START_NOT_STICKY
    }

    private suspend fun rescheduleRepeat(
        repo: com.bareqmaher.whatsappautosender.data.MessageDao,
        msg: ScheduledMessage,
        days: Int
    ) {
        val next = AlarmScheduler.nextOccurrence(msg.scheduledTime, days)
        repo.reschedule(msg.id, next)
        repo.getById(msg.id)?.let { AlarmScheduler.schedule(applicationContext, it) }
    }

    private fun launchWhatsApp(msg: ScheduledMessage): Boolean = runCatching {
        val settings = SettingsStore.get(applicationContext).state.value
        // Per-message choice wins; otherwise the global default; otherwise automatic.
        val selection = msg.whatsAppPackage ?: settings.defaultWhatsAppPackage
        val useChooser = selection == WhatsAppApps.MODE_CHOOSER
        val concretePkg: String? = when {
            useChooser -> null
            !selection.isNullOrBlank() && WhatsAppApps.isInstalled(applicationContext, selection) -> selection
            else -> WhatsAppApps.primary(applicationContext)
        }
        if (!useChooser && concretePkg == null) return@runCatching false

        val isGroup = msg.targetType == TargetType.GROUP
        val hasMedia = msg.mediaType != MediaType.NONE && !msg.mediaUri.isNullOrBlank()
        // wa.me direct chat only works when targeting one concrete package (no chooser involved).
        val canDirectChat = !useChooser && !isGroup && !hasMedia && !msg.phoneNumber.isNullOrBlank()

        val baseIntent: Intent = when {
            canDirectChat -> {
                val phone = msg.phoneNumber!!.filter { it.isDigit() }
                val text = URLEncoder.encode(msg.messageText, "UTF-8")
                Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("https://api.whatsapp.com/send?phone=$phone&text=$text")
                }
            }
            hasMedia -> {
                Intent(Intent.ACTION_SEND).apply {
                    type = MediaUtils.mimeFor(msg.mediaType)
                    val contentUri = MediaUtils.shareUri(applicationContext, msg.mediaUri!!)
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    if (msg.messageText.isNotBlank()) putExtra(Intent.EXTRA_TEXT, msg.messageText)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            else -> {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, msg.messageText)
                }
            }
        }

        val launchIntent: Intent = if (useChooser) {
            // No package restriction → the system chooser appears, covering cloned / dual apps.
            Intent.createChooser(baseIntent, getString(R.string.send_via))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            baseIntent.apply {
                setPackage(concretePkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        PendingSend.begin(
            targetName = msg.targetName,
            isGroup = isGroup,
            hasMedia = hasMedia,
            directChat = canDirectChat,
            useChooser = useChooser,
            appLabel = WhatsAppApps.stripCloneMarker(msg.whatsAppLabel),
            appIsClone = WhatsAppApps.isCloneLabel(msg.whatsAppLabel)
        )

        // Go through WakeActivity so the screen is on / unlocked before WhatsApp opens.
        val wakeIntent = Intent(this, WakeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            putExtra(WakeActivity.EXTRA_WA_INTENT, launchIntent)
        }
        startActivity(wakeIntent)
        true
    }.getOrDefault(false)

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "wasender:send"
            ).apply {
                setReferenceCounted(false)
                acquire(35_000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    private fun stopSafely() {
        releaseWakeLock()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION") stopForeground(true)
        }
        stopSelf()
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.notif_sending_title))
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    private fun updateForeground(text: String) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onDestroy() {
        super.onDestroy()
        releaseWakeLock()
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
    }

    companion object {
        const val CHANNEL_ID = "scheduled_sending"
        const val NOTIF_ID = 1001
        private const val MAX_WAIT_MS = 25_000L

        fun ensureChannel(nm: NotificationManager, name: String, desc: String) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW)
                channel.description = desc
                nm.createNotificationChannel(channel)
            }
        }
    }
}
