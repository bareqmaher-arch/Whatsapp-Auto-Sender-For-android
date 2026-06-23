package com.bareqmaher.whatsappautosender.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun fromTargetType(v: TargetType): String = v.name
    @TypeConverter fun toTargetType(v: String): TargetType = TargetType.valueOf(v)

    @TypeConverter fun fromMediaType(v: MediaType): String = v.name
    @TypeConverter fun toMediaType(v: String): MediaType = MediaType.valueOf(v)

    @TypeConverter fun fromRepeatMode(v: RepeatMode): String = v.name
    @TypeConverter fun toRepeatMode(v: String): RepeatMode = RepeatMode.valueOf(v)

    @TypeConverter fun fromSendStatus(v: SendStatus): String = v.name
    @TypeConverter fun toSendStatus(v: String): SendStatus = SendStatus.valueOf(v)
}
