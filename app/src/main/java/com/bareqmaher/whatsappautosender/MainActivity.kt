package com.bareqmaher.whatsappautosender

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.bareqmaher.whatsappautosender.prefs.SettingsStore
import com.bareqmaher.whatsappautosender.ui.AppRoot
import com.bareqmaher.whatsappautosender.ui.theme.AppTheme
import com.bareqmaher.whatsappautosender.util.LocaleHelper
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var appliedLanguage: String = "ar"

    override fun attachBaseContext(newBase: Context) {
        val lang = SettingsStore.get(newBase).language
        appliedLanguage = lang
        super.attachBaseContext(LocaleHelper.wrap(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val settings = SettingsStore.get(this)

        // Recreate the activity when the language changes so the new locale takes effect.
        lifecycleScope.launch {
            settings.state.drop(1).collect { s ->
                if (s.language != appliedLanguage) recreate()
            }
        }

        setContent {
            val state by settings.state.collectAsState()
            AppTheme(themeMode = state.themeMode) {
                AppRoot(settings = settings)
            }
        }
    }
}
