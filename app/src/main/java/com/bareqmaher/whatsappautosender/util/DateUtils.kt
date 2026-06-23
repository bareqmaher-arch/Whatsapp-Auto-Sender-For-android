package com.bareqmaher.whatsappautosender.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    fun formatDate(millis: Long): String =
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date(millis))

    fun formatTime(millis: Long): String =
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))

    fun formatDateTime(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(millis))
}
