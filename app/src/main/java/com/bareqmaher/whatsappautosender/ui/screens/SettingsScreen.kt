package com.bareqmaher.whatsappautosender.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bareqmaher.whatsappautosender.R
import com.bareqmaher.whatsappautosender.prefs.AppSettings
import com.bareqmaher.whatsappautosender.prefs.SettingsStore
import com.bareqmaher.whatsappautosender.prefs.ThemeMode
import com.bareqmaher.whatsappautosender.ui.collectAsStateSafe
import com.bareqmaher.whatsappautosender.ui.components.CreditFooter
import com.bareqmaher.whatsappautosender.ui.rememberOnResume
import com.bareqmaher.whatsappautosender.ui.theme.SuccessGreen
import com.bareqmaher.whatsappautosender.util.PermissionsHelper
import com.bareqmaher.whatsappautosender.util.WhatsAppApps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: SettingsStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val state: AppSettings by settings.state.collectAsStateSafe()

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* status refreshes on resume */ }

    val accessibilityOk = rememberOnResume { PermissionsHelper.isAccessibilityEnabled(context) }
    val overlayOk = rememberOnResume { PermissionsHelper.canDrawOverlays(context) }
    val alarmOk = rememberOnResume { PermissionsHelper.canScheduleExactAlarms(context) }
    val notifOk = rememberOnResume { PermissionsHelper.hasNotificationsPermission(context) }

    val concreteWaApps = remember { WhatsAppApps.installed(context).filter { !it.isClone } }

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrDefault("1.0")
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Language
            GroupCard(stringResource(R.string.settings_language)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoicePill(Modifier.weight(1f), state.language == "ar", stringResource(R.string.lang_arabic)) {
                        settings.setLanguage("ar")
                    }
                    ChoicePill(Modifier.weight(1f), state.language == "en", stringResource(R.string.lang_english)) {
                        settings.setLanguage("en")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Appearance
            GroupCard(stringResource(R.string.settings_theme)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChoicePill(Modifier.weight(1f), state.themeMode == ThemeMode.SYSTEM, stringResource(R.string.theme_system)) {
                        settings.setThemeMode(ThemeMode.SYSTEM)
                    }
                    ChoicePill(Modifier.weight(1f), state.themeMode == ThemeMode.LIGHT, stringResource(R.string.theme_light)) {
                        settings.setThemeMode(ThemeMode.LIGHT)
                    }
                    ChoicePill(Modifier.weight(1f), state.themeMode == ThemeMode.DARK, stringResource(R.string.theme_dark)) {
                        settings.setThemeMode(ThemeMode.DARK)
                    }
                }
            }

            // Default WhatsApp app (only when more than one variant is installed)
            if (concreteWaApps.size > 1) {
                Spacer(Modifier.height(16.dp))
                GroupCard(stringResource(R.string.default_whatsapp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DefaultAppRow(
                            selected = state.defaultWhatsAppPackage == null,
                            label = stringResource(R.string.app_auto)
                        ) { settings.setDefaultWhatsAppPackage(null) }
                        concreteWaApps.forEach { app ->
                            DefaultAppRow(
                                selected = state.defaultWhatsAppPackage == app.packageName,
                                label = app.label
                            ) { settings.setDefaultWhatsAppPackage(app.packageName) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Permissions
            GroupCard(stringResource(R.string.settings_permissions)) {
                PermissionRow(
                    icon = Icons.Filled.Accessibility,
                    title = stringResource(R.string.perm_accessibility),
                    desc = stringResource(R.string.perm_accessibility_desc),
                    granted = accessibilityOk,
                    onEnable = { context.startActivity(PermissionsHelper.accessibilityIntent()) }
                )
                PermissionRow(
                    icon = Icons.Filled.Layers,
                    title = stringResource(R.string.perm_overlay),
                    desc = stringResource(R.string.perm_overlay_desc),
                    granted = overlayOk,
                    onEnable = { context.startActivity(PermissionsHelper.overlayIntent(context)) }
                )
                PermissionRow(
                    icon = Icons.Filled.Alarm,
                    title = stringResource(R.string.perm_alarm),
                    desc = stringResource(R.string.perm_alarm_desc),
                    granted = alarmOk,
                    onEnable = { context.startActivity(PermissionsHelper.exactAlarmIntent(context)) }
                )
                PermissionRow(
                    icon = Icons.Filled.Notifications,
                    title = stringResource(R.string.perm_notifications),
                    desc = stringResource(R.string.perm_notifications_desc),
                    granted = notifOk,
                    onEnable = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(PermissionsHelper.appDetailsIntent(context))
                        }
                    },
                    isLast = true
                )
            }

            Spacer(Modifier.height(16.dp))

            // About
            GroupCard(stringResource(R.string.settings_about)) {
                Text(
                    stringResource(R.string.version_label, version ?: "1.0"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                CreditFooter()
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GroupCard(title: String, content: @Composable () -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun ChoicePill(modifier: Modifier, selected: Boolean, label: String, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(50)
    ) {
        Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun DefaultAppRow(selected: Boolean, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Smartphone, null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                "  $label",
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle, null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    onEnable: () -> Unit,
    isLast: Boolean = false
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
            Text(
                desc,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                Text(
                    "  " + stringResource(R.string.perm_granted),
                    color = SuccessGreen,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            TextButton(onClick = onEnable) {
                Text(stringResource(R.string.perm_enable), fontWeight = FontWeight.Bold)
            }
        }
    }
    if (!isLast) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .padding(horizontal = 0.dp)
        )
    }
}
