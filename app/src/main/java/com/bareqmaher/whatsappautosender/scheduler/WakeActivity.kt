package com.bareqmaher.whatsappautosender.scheduler

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager

/**
 * Invisible, transparent activity launched at send time. Its only job is to make the device
 * usable so the accessibility service can drive WhatsApp:
 *   1. Turn the screen ON (even from deep sleep).
 *   2. Show over the lock screen.
 *   3. Dismiss a non-secure keyguard (swipe lock). A secure lock (PIN/pattern/fingerprint)
 *      cannot be bypassed by any app — that is an OS security boundary.
 *   4. Then launch the real WhatsApp send intent and finish itself.
 */
class WakeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { km?.requestDismissKeyguard(this, null) }
        }

        val waIntent = extractIntent()

        // Small delay lets the screen wake and the keyguard dismissal animate before WhatsApp opens.
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { waIntent?.let { startActivity(it) } }
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }, 800)
    }

    private fun extractIntent(): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_WA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_WA_INTENT)
        }

    companion object {
        const val EXTRA_WA_INTENT = "wa_intent"
    }
}
