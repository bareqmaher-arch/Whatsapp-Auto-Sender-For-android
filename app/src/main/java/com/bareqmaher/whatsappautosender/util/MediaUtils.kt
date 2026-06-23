package com.bareqmaher.whatsappautosender.util

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.bareqmaher.whatsappautosender.data.MediaType
import java.io.File

object MediaUtils {

    private fun mediaDir(context: Context): File =
        File(context.filesDir, "media").apply { mkdirs() }

    /**
     * Copies a picked content [uri] into the app's internal media folder so it stays
     * available (and shareable to WhatsApp) until the scheduled send time.
     * Returns the absolute file path, or null on failure.
     */
    fun copyToInternal(context: Context, uri: Uri, type: MediaType): String? = runCatching {
        val ext = guessExtension(context, uri, type)
        val file = File(mediaDir(context), "media_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        file.absolutePath
    }.getOrNull()

    /** Builds a FileProvider content Uri usable by other apps (WhatsApp). */
    fun shareUri(context: Context, path: String): Uri {
        val file = File(path)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun deleteIfInternal(context: Context, path: String?) {
        if (path == null) return
        val file = File(path)
        if (file.exists() && file.absolutePath.startsWith(mediaDir(context).absolutePath)) {
            file.delete()
        }
    }

    private fun guessExtension(context: Context, uri: Uri, type: MediaType): String {
        val mime = context.contentResolver.getType(uri)
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank()) return fromMime
        return if (type == MediaType.VIDEO) "mp4" else "jpg"
    }

    fun mimeFor(type: MediaType): String = when (type) {
        MediaType.IMAGE -> "image/*"
        MediaType.VIDEO -> "video/*"
        MediaType.NONE -> "text/plain"
    }
}
