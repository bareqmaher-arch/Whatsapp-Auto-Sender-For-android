package com.bareqmaher.whatsappautosender.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bareqmaher.whatsappautosender.data.AppDatabase
import com.bareqmaher.whatsappautosender.data.MessageRepository
import com.bareqmaher.whatsappautosender.data.ScheduledMessage
import com.bareqmaher.whatsappautosender.data.SendStatus
import com.bareqmaher.whatsappautosender.scheduler.AlarmScheduler
import com.bareqmaher.whatsappautosender.util.MediaUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MessagesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MessageRepository(AppDatabase.getInstance(app).messageDao())

    val messages: StateFlow<List<ScheduledMessage>> =
        repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun load(id: Long): ScheduledMessage? = repo.getById(id)

    fun save(message: ScheduledMessage, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repo.upsert(message)
            val saved = message.copy(id = id)
            // Cancel any previous alarm for this id, then (re)schedule if still pending & future.
            AlarmScheduler.cancel(getApplication(), id)
            if (saved.status == SendStatus.PENDING && saved.scheduledTime > System.currentTimeMillis()) {
                AlarmScheduler.schedule(getApplication(), saved)
            }
            onDone(id)
        }
    }

    fun delete(message: ScheduledMessage) {
        viewModelScope.launch {
            AlarmScheduler.cancel(getApplication(), message.id)
            MediaUtils.deleteIfInternal(getApplication(), message.mediaUri)
            repo.delete(message)
        }
    }

    fun sendNow(message: ScheduledMessage) {
        // Schedule a few seconds out so the foreground service path is used consistently.
        val soon = message.copy(scheduledTime = System.currentTimeMillis() + 1500)
        viewModelScope.launch {
            repo.upsert(soon)
            AlarmScheduler.cancel(getApplication(), soon.id)
            AlarmScheduler.schedule(getApplication(), soon)
        }
    }
}
