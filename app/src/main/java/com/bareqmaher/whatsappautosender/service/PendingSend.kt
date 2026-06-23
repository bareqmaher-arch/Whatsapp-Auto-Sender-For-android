package com.bareqmaher.whatsappautosender.service

/**
 * Cross-component state read by [WhatsAppAccessibilityService]. The sender service
 * fills this in right before launching WhatsApp; the accessibility service uses it
 * to find the target chat and tap "Send", then reports back success.
 */
object PendingSend {
    @Volatile var active: Boolean = false
    @Volatile var targetName: String? = null
    @Volatile var isGroup: Boolean = false
    @Volatile var hasMedia: Boolean = false
    /** true when WhatsApp was opened directly on a chat (wa.me) — no contact picker. */
    @Volatile var directChat: Boolean = false
    @Volatile var contactSelected: Boolean = false

    // App selection (for multiple / cloned WhatsApp apps)
    /** true when the system app-chooser must be navigated (used for cloned/dual apps). */
    @Volatile var useChooser: Boolean = false
    /** Base label of the app to pick in the chooser, e.g. "WhatsApp" / "WhatsApp Business". */
    @Volatile var appLabel: String? = null
    @Volatile var appIsClone: Boolean = false
    /** becomes true once the right app tile has been picked in the chooser (or no chooser needed). */
    @Volatile var appChosen: Boolean = false

    /** Set by the accessibility service when the message was actually sent. */
    @Volatile var success: Boolean = false
    /** Set when the automation has finished (success or give-up) so it stops tapping. */
    @Volatile var done: Boolean = false

    @Volatile var startedAt: Long = 0L

    fun begin(
        targetName: String,
        isGroup: Boolean,
        hasMedia: Boolean,
        directChat: Boolean,
        useChooser: Boolean,
        appLabel: String?,
        appIsClone: Boolean
    ) {
        this.targetName = targetName
        this.isGroup = isGroup
        this.hasMedia = hasMedia
        this.directChat = directChat
        this.contactSelected = directChat
        this.useChooser = useChooser
        this.appLabel = appLabel
        this.appIsClone = appIsClone
        this.appChosen = !useChooser
        this.success = false
        this.done = false
        this.startedAt = System.currentTimeMillis()
        this.active = true
    }

    fun clear() {
        active = false
        targetName = null
        isGroup = false
        hasMedia = false
        directChat = false
        contactSelected = false
        useChooser = false
        appLabel = null
        appIsClone = false
        appChosen = false
        success = false
        done = false
        startedAt = 0L
    }

    /** Auto-expire so a stuck send doesn't keep clicking forever. */
    fun isExpired(): Boolean = active && System.currentTimeMillis() - startedAt > 40_000L
}
