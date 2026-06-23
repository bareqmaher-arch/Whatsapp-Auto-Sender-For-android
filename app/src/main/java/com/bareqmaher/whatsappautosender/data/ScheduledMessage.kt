package com.bareqmaher.whatsappautosender.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TargetType { CONTACT, GROUP }
enum class MediaType { NONE, IMAGE, VIDEO }
enum class RepeatMode { NONE, DAILY, WEEKLY }
enum class SendStatus { PENDING, SENT, FAILED, CANCELLED }

@Entity(tableName = "scheduled_messages")
data class ScheduledMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetName: String,
    val targetType: TargetType = TargetType.CONTACT,
    val phoneNumber: String? = null,
    val messageText: String = "",
    val mediaUri: String? = null,
    val mediaType: MediaType = MediaType.NONE,
    /** Which WhatsApp executes this send: a concrete package, WhatsAppApps.MODE_CHOOSER, or null = auto. */
    val whatsAppPackage: String? = null,
    /** Display label of the chosen app (used to pick the right tile when a chooser is shown). */
    val whatsAppLabel: String? = null,
    val scheduledTime: Long,
    val repeatMode: RepeatMode = RepeatMode.NONE,
    val status: SendStatus = SendStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)
