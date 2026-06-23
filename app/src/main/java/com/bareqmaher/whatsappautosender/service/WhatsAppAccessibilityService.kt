package com.bareqmaher.whatsappautosender.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Watches WhatsApp screens and automatically:
 *  1. Selects the target contact/group in the "Send to…" share / contact-picker list
 *     (scrolling the list if necessary).
 *  2. Taps the "Send" button so the scheduled message goes out without manual interaction.
 *
 * WhatsApp view-ids change between versions, so we match on several signals
 * (view-id suffix, content description, localized "send" words) and fall back to a
 * gesture tap on the node's screen bounds for maximum reliability.
 */
class WhatsAppAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    private val sendIdSuffixes = listOf("/send", "/send_btn", "/btn_send", "/fab")
    private val sendDescriptions = listOf("send", "إرسال", "ارسال", "ارسل", "send message")
    private val confirmIdSuffixes = listOf("/ok_btn", "/button1")

    private val ticker = object : Runnable {
        override fun run() {
            if (PendingSend.active && !PendingSend.done) {
                runCatching { process() }
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, TICK_MS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!PendingSend.active || PendingSend.done) return
        // We may need to act on the system chooser too, so don't restrict by package here.
        handler.postDelayed({ runCatching { process() } }, 250)
    }

    private fun process() {
        if (!PendingSend.active || PendingSend.done) return
        if (PendingSend.isExpired()) { finish(false); return }

        val root = rootInActiveWindow ?: return
        val target = PendingSend.targetName?.trim().orEmpty()

        // Step 0: when a chooser is required (cloned / dual apps), pick the right app tile first.
        if (PendingSend.useChooser && !PendingSend.appChosen) {
            if (clickChooserApp(root)) {
                PendingSend.appChosen = true
                handler.postDelayed({ runCatching { process() } }, 700)
            }
            return
        }

        // Step 1: select the contact/group in the picker (share flow only).
        if (!PendingSend.contactSelected) {
            val node = findContactNode(root, target)
            if (node != null) {
                if (tapNode(node)) {
                    PendingSend.contactSelected = true
                    handler.postDelayed({ runCatching { process() } }, 600)
                }
            } else {
                // Target not on screen yet — scroll the list and try again next tick.
                scrollForward(root)
            }
            return
        }

        // Step 2: tap the send button.
        if (clickSend(root)) {
            handler.postDelayed({
                rootInActiveWindow?.let { clickConfirm(it) }
                finish(true)
            }, 500)
            return
        }

        // We thought a contact was selected but there's no send button and the target
        // is still visible → the previous tap didn't navigate. Retry selection.
        if (target.isNotEmpty() && findContactNode(root, target) != null) {
            PendingSend.contactSelected = false
        }
    }

    private fun finish(success: Boolean) {
        PendingSend.success = success
        PendingSend.done = true
    }

    // --- app chooser (for multiple / cloned WhatsApp apps) ---

    private fun clickChooserApp(root: AccessibilityNodeInfo): Boolean {
        val label = PendingSend.appLabel?.trim().orEmpty()
        if (label.isEmpty()) return false
        val normalizedLabel = normalize(label)

        val matches = mutableListOf<AccessibilityNodeInfo>()
        collect(root) { node ->
            if (!node.isVisibleToUser) return@collect false
            val text = normalize(node.text?.toString() ?: node.contentDescription?.toString() ?: "")
            text == normalizedLabel
        }.let { matches.addAll(it) }

        if (matches.isEmpty()) {
            // Fallback: any tile that starts with the label (e.g. "WhatsApp" matching a longer title).
            collect(root) { node ->
                if (!node.isVisibleToUser) return@collect false
                val text = normalize(node.text?.toString() ?: node.contentDescription?.toString() ?: "")
                text.isNotEmpty() && text.startsWith(normalizedLabel)
            }.let { matches.addAll(it) }
        }
        if (matches.isEmpty()) return false

        // For a clone, the duplicate tile is usually the later/last entry; otherwise take the first.
        val chosen = if (PendingSend.appIsClone) matches.last() else matches.first()
        return tapNode(chosen)
    }

    // --- contact selection ---

    private fun findContactNode(root: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        if (target.isEmpty()) return null
        val normalizedTarget = normalize(target)

        // Fast path: WhatsApp exposes contact rows as text nodes.
        root.findAccessibilityNodeInfosByText(target)?.let { matches ->
            matches.firstOrNull { it.isVisibleToUser && normalize(it.text?.toString() ?: "") == normalizedTarget }
                ?.let { return it }
            matches.firstOrNull { it.isVisibleToUser && normalize(it.text?.toString() ?: "").contains(normalizedTarget) }
                ?.let { return it }
        }

        // Full traversal fallback (handles names split across nodes / partial matches).
        return traverse(root) { node ->
            if (!node.isVisibleToUser) return@traverse false
            val text = normalize(node.text?.toString() ?: node.contentDescription?.toString() ?: "")
            text.isNotEmpty() && (text == normalizedTarget ||
                text.contains(normalizedTarget) ||
                (normalizedTarget.length >= 3 && normalizedTarget.contains(text) && text.length >= 3))
        }
    }

    private fun scrollForward(root: AccessibilityNodeInfo) {
        val scrollable = traverse(root) { it.isScrollable && it.isVisibleToUser } ?: return
        scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    }

    // --- send / confirm ---

    private fun clickSend(root: AccessibilityNodeInfo): Boolean {
        for (suffix in sendIdSuffixes) {
            val byId = findByIdSuffix(root, suffix)
            if (byId != null && tapNode(byId)) return true
        }
        val byDesc = findByDescription(root, sendDescriptions)
        if (byDesc != null && tapNode(byDesc)) return true
        return false
    }

    private fun clickConfirm(root: AccessibilityNodeInfo): Boolean {
        for (suffix in confirmIdSuffixes) {
            val byId = findByIdSuffix(root, suffix)
            if (byId != null && tapNode(byId)) return true
        }
        return false
    }

    // --- tapping ---

    /** Tries ACTION_CLICK on the node or a clickable ancestor; falls back to a gesture tap. */
    private fun tapNode(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable && current.isEnabled) {
                if (current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
            current = current.parent
            depth++
        }
        return gestureTap(node)
    }

    private fun gestureTap(node: AccessibilityNodeInfo): Boolean {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.width() <= 0 || rect.height() <= 0) return false
        val path = Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 60))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    // --- node helpers ---

    private fun findByIdSuffix(root: AccessibilityNodeInfo, suffix: String): AccessibilityNodeInfo? {
        val pkg = root.packageName?.toString() ?: "com.whatsapp"
        val full = "$pkg:id$suffix"
        root.findAccessibilityNodeInfosByViewId(full)?.firstOrNull { it.isVisibleToUser }
            ?.let { return it }
        return traverse(root) { node ->
            node.isVisibleToUser && node.viewIdResourceName?.endsWith(suffix) == true
        }
    }

    private fun findByDescription(
        root: AccessibilityNodeInfo,
        descriptions: List<String>
    ): AccessibilityNodeInfo? = traverse(root) { node ->
        val desc = node.contentDescription?.toString()?.lowercase()?.trim()
        node.isVisibleToUser && desc != null &&
            descriptions.any { desc == it.lowercase() || desc.startsWith(it.lowercase()) }
    }

    private fun traverse(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(root)) return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val result = traverse(child, predicate)
            if (result != null) return result
        }
        return null
    }

    private fun collect(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): List<AccessibilityNodeInfo> {
        val out = mutableListOf<AccessibilityNodeInfo>()
        fun walk(node: AccessibilityNodeInfo) {
            if (predicate(node)) out.add(node)
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { walk(it) }
            }
        }
        walk(root)
        return out
    }

    private fun normalize(s: String): String =
        s.trim().replace(Regex("\\s+"), " ").lowercase()

    override fun onInterrupt() { /* no-op */ }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(ticker)
    }

    companion object {
        private const val TICK_MS = 600L
    }
}
