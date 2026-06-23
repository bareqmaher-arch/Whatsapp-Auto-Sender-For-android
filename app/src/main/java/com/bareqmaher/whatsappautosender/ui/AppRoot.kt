package com.bareqmaher.whatsappautosender.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bareqmaher.whatsappautosender.prefs.SettingsStore
import com.bareqmaher.whatsappautosender.ui.screens.AddEditScreen
import com.bareqmaher.whatsappautosender.ui.screens.HomeScreen
import com.bareqmaher.whatsappautosender.ui.screens.SettingsScreen
import com.bareqmaher.whatsappautosender.ui.screens.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val EDIT = "edit"
    const val SETTINGS = "settings"
}

@Composable
fun AppRoot(settings: SettingsStore) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                nav.navigate(Routes.HOME) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }

        composable(Routes.HOME) {
            HomeScreen(
                onAddMessage = { nav.navigate("${Routes.EDIT}/0") },
                onEditMessage = { id -> nav.navigate("${Routes.EDIT}/$id") },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = "${Routes.EDIT}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            AddEditScreen(messageId = id, onBack = { nav.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(settings = settings, onBack = { nav.popBackStack() })
        }
    }
}
