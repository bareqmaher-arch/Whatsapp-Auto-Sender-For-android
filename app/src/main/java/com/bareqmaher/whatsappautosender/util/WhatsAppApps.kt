package com.bareqmaher.whatsappautosender.util

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process

/**
 * One installed WhatsApp variant the user can send through.
 *
 * - Regular WhatsApp and WhatsApp Business have distinct package names → targetable via setPackage.
 * - A "clone" (MIUI Dual Apps / cloned profile) shares the SAME package name but lives in another
 *   Android user profile, so it can only be reached through the system app-chooser. We flag it so the
 *   sender uses the chooser route and the accessibility service taps the right tile.
 */
data class WaApp(
    val packageName: String,
    val label: String,
    val isBusiness: Boolean,
    val isClone: Boolean
) {
    /** Stored on the message: a concrete package for direct targeting, or CHOOSER for clones. */
    val selectionKey: String get() = if (isClone) WhatsAppApps.MODE_CHOOSER else packageName
}

object WhatsAppApps {
    const val PKG_REGULAR = "com.whatsapp"
    const val PKG_BUSINESS = "com.whatsapp.w4b"
    const val MODE_CHOOSER = "__CHOOSER__"

    private val known = listOf(PKG_REGULAR, PKG_BUSINESS)

    /** All WhatsApp variants installed on the device, including clones in other profiles. */
    fun installed(context: Context): List<WaApp> {
        val pm = context.packageManager
        val result = mutableListOf<WaApp>()

        // Main profile (regular + business)
        for (pkg in known) {
            val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrDefault(defaultLabel(pkg))
            result += WaApp(pkg, label, pkg == PKG_BUSINESS, isClone = false)
        }

        // Cloned / dual apps living in other user profiles
        runCatching {
            val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val me = Process.myUserHandle()
            for (profile in la.profiles) {
                if (profile == me) continue
                for (pkg in known) {
                    val acts = runCatching { la.getActivityList(pkg, profile) }.getOrNull()
                    if (!acts.isNullOrEmpty()) {
                        result += WaApp(
                            packageName = pkg,
                            label = defaultLabel(pkg) + " (مزدوج)",
                            isBusiness = pkg == PKG_BUSINESS,
                            isClone = true
                        )
                    }
                }
            }
        }
        return result
    }

    fun isInstalled(context: Context, pkg: String): Boolean =
        runCatching { context.packageManager.getApplicationInfo(pkg, 0); true }.getOrDefault(false)

    /** First available concrete package (regular preferred), used as the automatic default. */
    fun primary(context: Context): String? = known.firstOrNull { isInstalled(context, it) }

    fun defaultLabel(pkg: String): String =
        if (pkg == PKG_BUSINESS) "WhatsApp Business" else "WhatsApp"

    fun isCloneLabel(label: String?): Boolean {
        val l = label?.lowercase() ?: return false
        return listOf("مزدوج", "المزدوج", "dual", "clone", "克隆", "2").any { l.contains(it) }
    }

    fun stripCloneMarker(label: String?): String =
        (label ?: "").substringBefore(" (").trim().ifEmpty { "WhatsApp" }
}
