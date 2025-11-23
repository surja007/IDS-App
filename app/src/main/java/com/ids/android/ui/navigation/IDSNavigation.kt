package com.ids.android.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ids.android.ui.screens.*

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Home : Screen("home")
    object RealTimeMonitor : Screen("monitor")
    object AttackLogs : Screen("logs")
    object ModelTraining : Screen("training")
    object ThreatReports : Screen("reports")
    object Chatbot : Screen("chatbot")
    object CustomRules : Screen("custom_rules")
    object Settings : Screen("settings")
}

@Composable
fun IDSNavigation() {
    val navController = rememberNavController()
    
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToMonitor = { navController.navigate(Screen.RealTimeMonitor.route) },
                onNavigateToLogs = { navController.navigate(Screen.AttackLogs.route) },
                onNavigateToTraining = { navController.navigate(Screen.ModelTraining.route) },
                onNavigateToReports = { navController.navigate(Screen.ThreatReports.route) },
                onNavigateToChatbot = { navController.navigate(Screen.Chatbot.route) },
                onNavigateToCustomRules = { navController.navigate(Screen.CustomRules.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        
        composable(Screen.RealTimeMonitor.route) {
            RealTimeMonitorScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.AttackLogs.route) {
            AttackLogsScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.ModelTraining.route) {
            ModelTrainingScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.ThreatReports.route) {
            ThreatReportsScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.Chatbot.route) {
            ChatbotScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.CustomRules.route) {
            CustomRulesScreen(onBack = { navController.popBackStack() })
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
