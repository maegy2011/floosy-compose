package com.amr.floosy.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import com.amr.floosy.presentation.screens.home.HomeScreen
import com.amr.floosy.presentation.screens.bankcards.BankCardsScreen
import com.amr.floosy.presentation.screens.bankcards.CardDetailScreen
import com.amr.floosy.presentation.screens.bankcards.CardEditorScreen
import com.amr.floosy.presentation.screens.visacards.VisaCardsScreen
import com.amr.floosy.presentation.screens.visacards.VisaCardEditorScreen
import com.amr.floosy.presentation.screens.installments.InstallmentsScreen
import com.amr.floosy.presentation.screens.salary.SalaryScreen
import com.amr.floosy.presentation.screens.central.CentralScreen
import com.amr.floosy.presentation.screens.requests.RequestsScreen
import com.amr.floosy.presentation.screens.requests.RequestSettingsScreen
import com.amr.floosy.presentation.screens.settings.BackupScreen
import com.amr.floosy.presentation.screens.settings.SettingsScreen
import com.amr.floosy.presentation.screens.sms.BalanceAlertsScreen
import com.amr.floosy.presentation.screens.sms.SmsRulesScreen

object Routes {
    const val HOME = "home"
    const val BANK_CARDS = "bank_cards"
    const val VISA_CARDS = "visa_cards"
    const val INSTALLMENTS = "installments"
    const val SALARY = "salary"
    const val CENTRAL = "central"
    const val REQUESTS = "requests"
    const val REQUEST_SETTINGS = "request_settings"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val BALANCE_ALERTS = "balance_alerts"
    const val SMS_RULES = "sms_rules/{cardId}"
    const val CARD_DETAIL = "card_detail/{cardId}"
    const val CARD_EDITOR = "card_editor/{cardId}"
    const val VISA_CARD_EDITOR = "visa_card_editor/{cardId}"
}

@Composable
fun FloosyNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(onNavigate = { route -> navController.navigate(route) })
        }
        composable(Routes.BANK_CARDS) {
            BankCardsScreen(
                onBack = { navController.popBackStack() },
                onCardClick = { id -> navController.navigate("card_detail/$id") },
                onAddCard = { navController.navigate("card_editor/null") },
            )
        }
        composable(Routes.VISA_CARDS) {
            VisaCardsScreen(
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate("visa_card_editor/null") },
                onEdit = { id -> navController.navigate("visa_card_editor/$id") },
            )
        }
        composable(Routes.INSTALLMENTS) {
            InstallmentsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SALARY) {
            SalaryScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CENTRAL) {
            CentralScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.REQUESTS) {
            RequestsScreen(
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Routes.REQUEST_SETTINGS) },
            )
        }
        composable(Routes.REQUEST_SETTINGS) {
            RequestSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) },
            )
        }
        composable(Routes.BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.BALANCE_ALERTS) {
            BalanceAlertsScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.SMS_RULES,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId").orEmpty()
            SmsRulesScreen(cardId = cardId, onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.CARD_DETAIL,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId").orEmpty()
            CardDetailScreen(
                cardId = cardId,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate("card_editor/$id") },
            )
        }
        composable(
            route = Routes.CARD_EDITOR,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId")
            CardEditorScreen(cardId = cardId, onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.VISA_CARD_EDITOR,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId")
            VisaCardEditorScreen(cardId = cardId, onBack = { navController.popBackStack() })
        }
    }
}
