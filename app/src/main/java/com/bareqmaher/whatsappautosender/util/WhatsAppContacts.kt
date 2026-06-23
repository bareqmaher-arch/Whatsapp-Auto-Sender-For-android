package com.bareqmaher.whatsappautosender.util

import android.content.Context
import android.provider.ContactsContract

/** A device contact that has a WhatsApp account (read from ContactsContract). */
data class WaContact(
    val name: String,
    val phone: String
)

object WhatsAppContacts {

    // WhatsApp writes a profile data row per contact with these custom mimetypes.
    private const val MIME_REGULAR = "vnd.android.cursor.item/vnd.com.whatsapp.profile"
    private const val MIME_BUSINESS = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile"

    /**
     * Returns all contacts that have the selected WhatsApp app. If [packageName] is null/auto,
     * regular WhatsApp is tried first, then Business as a fallback.
     * Requires READ_CONTACTS permission (caller must ensure it is granted).
     */
    fun load(context: Context, packageName: String?): List<WaContact> {
        val mimes = when (packageName) {
            WhatsAppApps.PKG_BUSINESS -> listOf(MIME_BUSINESS, MIME_REGULAR)
            WhatsAppApps.PKG_REGULAR -> listOf(MIME_REGULAR, MIME_BUSINESS)
            else -> listOf(MIME_REGULAR, MIME_BUSINESS)
        }
        for (mime in mimes) {
            val list = queryByMime(context, mime)
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    private fun queryByMime(context: Context, mime: String): List<WaContact> {
        val projection = arrayOf(
            ContactsContract.Data.DISPLAY_NAME_PRIMARY,
            ContactsContract.Data.DATA1
        )
        val selection = "${ContactsContract.Data.MIMETYPE} = ?"
        val args = arrayOf(mime)
        val sort = "${ContactsContract.Data.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"

        val out = LinkedHashMap<String, WaContact>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI, projection, selection, args, sort
            )?.use { c ->
                val nameIdx = c.getColumnIndex(ContactsContract.Data.DISPLAY_NAME_PRIMARY)
                val dataIdx = c.getColumnIndex(ContactsContract.Data.DATA1)
                while (c.moveToNext()) {
                    val name = (if (nameIdx >= 0) c.getString(nameIdx) else null)?.trim().orEmpty()
                    val raw = (if (dataIdx >= 0) c.getString(dataIdx) else null).orEmpty()
                    val phone = raw.filter { it.isDigit() || it == '+' }
                    if (name.isEmpty() && phone.isEmpty()) continue
                    val key = phone.ifBlank { name }.lowercase()
                    if (!out.containsKey(key)) {
                        out[key] = WaContact(name.ifEmpty { phone }, phone)
                    }
                }
            }
        }
        return out.values.toList()
    }
}
