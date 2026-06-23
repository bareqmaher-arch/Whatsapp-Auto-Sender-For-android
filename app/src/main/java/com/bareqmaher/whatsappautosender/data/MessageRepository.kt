package com.bareqmaher.whatsappautosender.data

import kotlinx.coroutines.flow.Flow

class MessageRepository(private val dao: MessageDao) {

    fun observeAll(): Flow<List<ScheduledMessage>> = dao.observeAll()

    suspend fun getById(id: Long): ScheduledMessage? = dao.getById(id)

    suspend fun getPending(): List<ScheduledMessage> = dao.getPending()

    suspend fun upsert(message: ScheduledMessage): Long =
        if (message.id == 0L) dao.insert(message) else { dao.update(message); message.id }

    suspend fun delete(message: ScheduledMessage) = dao.delete(message)

    suspend fun updateStatus(id: Long, status: SendStatus) = dao.updateStatus(id, status)

    suspend fun reschedule(id: Long, time: Long) = dao.reschedule(id, time)
}
