package com.amr.floosy.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import com.amr.floosy.presentation.screens.home.HomeScreen
import com.amr.floosy.presentation.screens.home.TileIcons
import com.amr.floosy.presentation.screens.iconpage.IconPageScreen
import com.amr.floosy.presentation.screens.bankahli.BankAhliScreen
import com.amr.floosy.presentation.screens.banktemplate.BankTemplateScreen
import com.amr.floosy.presentation.screens.bankcards.BankCardsScreen
import com.amr.floosy.presentation.screens.bankcards.CardDetailScreen
import com.amr.floosy.presentation.screens.bankcards.CardEditorScreen
import com.amr.floosy.presentation.screens.visacards.VisaCardsScreen
import com.amr.floosy.presentation.screens.visacards.VisaCardEditorScreen
import com.amr.floosy.presentation.screens.visacards.VisaMonthsScreen
import com.amr.floosy.presentation.screens.installments.InstallmentsScreen
import com.amr.floosy.presentation.screens.salary.SalaryScreen
import com.amr.floosy.presentation.screens.central.CentralCardEditorScreen
import com.amr.floosy.presentation.screens.central.CentralScreen
import com.amr.floosy.presentation.screens.requests.RequestsScreen
import com.amr.floosy.presentation.screens.requests.RequestSettingsScreen
import com.amr.floosy.presentation.screens.settings.BackupScreen
import com.amr.floosy.presentation.screens.settings.PageColorsScreen
import com.amr.floosy.presentation.screens.settings.SmsClassifyScreen
import com.amr.floosy.presentation.screens.pagesettings.PageSettingsScreen
import com.amr.floosy.presentation.screens.splash.SplashScreen
import com.amr.floosy.presentation.screens.settings.SettingsScreen
import com.amr.floosy.presentation.screens.sms.BalanceAlertsScreen
import com.amr.floosy.presentation.screens.sms.NearMissScreen
import com.amr.floosy.presentation.screens.sms.SmsIgnoreScreen
import com.amr.floosy.presentation.screens.sms.SmsRulesScreen

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val BANK_CARDS = "bank_cards"
    const val BANK_AHLI = "bank_ahli"
    const val VISA_CARDS = "visa_cards"
    const val INSTALLMENTS = "installments?cardId={cardId}"
    const val SALARY = "salary"
    const val CENTRAL = "central"
    const val CENTRAL_EDITOR = "central_editor/{cardId}"
    const val REQUESTS = "requests"
    const val REQUEST_SETTINGS = "request_settings"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val PAGE_COLORS = "page_colors"
    const val BALANCE_ALERTS = "balance_alerts"
    const val NEAR_MISS = "near_miss"
    const val SMS_CLASSIFY = "sms_classify"
    const val VISA_MONTHS = "visa_months/{cardId}"
    const val SMS_IGNORE = "sms_ignore"
    const val SMS_RULES = "sms_rules/{cardId}"
    const val CARD_DETAIL = "card_detail/{cardId}"
    const val CARD_EDITOR = "card_editor/{cardId}"
    const val VISA_CARD_EDITOR = "visa_card_editor/{cardId}"
    const val ICON_PAGE = "icon_page/{iconKey}"
    const val BANK_TEMPLATE = "bank_template/{bankId}"
    const val PAGE_SETTINGS = "page_settings/{pageKey}"
}

@Composable
fun FloosyNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                navController.navigate(Routes.HOME) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }
        composable(Routes.HOME) {
            HomeScreen(onNavigate = { route -> navController.navigate(route) })
        }
        composable(Routes.BANK_AHLI) {
            BankAhliScreen(
                onBack = { navController.popBackStack() },
                onCardClick = { id -> navController.navigate("card_detail/$id") },
                onNavigate = { route -> navController.navigate(route) },
            )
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
                onMonths = { id -> navController.navigate("visa_months/$id") },
            )
        }
        composable(
            route = Routes.INSTALLMENTS,
            arguments = listOf(
                navArgument("cardId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId")?.takeIf { it.isNotBlank() }
            InstallmentsScreen(
                onBack = { navController.popBackStack() },
                cardId = cardId,
            )
        }
        composable(Routes.SALARY) {
            SalaryScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CENTRAL) {
            CentralScreen(
                onBack = { navController.popBackStack() },
                onEditCard = { id -> navController.navigate("central_editor/$id") },
            )
        }
        composable(
            route = Routes.CENTRAL_EDITOR,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId")
            CentralCardEditorScreen(cardId = cardId, onBack = { navController.popBackStack() })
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
        composable(Routes.PAGE_COLORS) {
            PageColorsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.BALANCE_ALERTS) {
            BalanceAlertsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.NEAR_MISS) {
            NearMissScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SMS_IGNORE) {
            SmsIgnoreScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SMS_CLASSIFY) {
            SmsClassifyScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.VISA_MONTHS,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId").orEmpty()
            VisaMonthsScreen(cardId = cardId, onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.SMS_RULES,
            arguments = listOf(navArgument("cardId") { type = NavType.StringType }),
        ) { backStack ->
            val cardId = backStack.arguments?.getString("cardId").orEmpty()
            SmsRulesScreen(
                cardId = cardId,
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) },
            )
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
                onNavigate = { route -> navController.navigate(route) },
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

        composable(
            route = Routes.ICON_PAGE,
            arguments = listOf(navArgument("iconKey") { type = NavType.StringType }),
        ) { backStack ->
            val iconKey = backStack.arguments?.getString("iconKey").orEmpty()
            IconPageScreen(
                title = TileIcons.labelFor(iconKey),
                iconRes = TileIcons.resFor(iconKey),
                onBack = { navController.popBackStack() },
                onSettings = {
                    navController.navigate("page_settings/${iconPageKey(iconKey)}")
                },
            )
        }

        composable(
            route = Routes.BANK_TEMPLATE,
            arguments = listOf(navArgument("bankId") { type = NavType.StringType }),
        ) { backStack ->
            val bankId = backStack.arguments?.getString("bankId").orEmpty()
            BankTemplateScreen(
                bankId = bankId,
                onBack = { navController.popBackStack() },
                onCardClick = { id -> navController.navigate("card_detail/$id") },
                onNavigate = { route -> navController.navigate(route) },
            )
        }
        composable(
            route = Routes.PAGE_SETTINGS,
            arguments = listOf(navArgument("pageKey") { type = NavType.StringType }),
        ) { backStack ->
            val pageKey = backStack.arguments?.getString("pageKey").orEmpty()
            PageSettingsScreen(
                pageKey = pageKey,
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) },
            )
        }
    }
}

/**
 * مفتاح صفحة الأيقونة لإعدادات الصفحة (نظير PageSettingsActivity.open(a, setName, ...)):
 * القديم كان يفتح الإعدادات باسم الصفحة؛ وPageSettingsScreen تتوقع مفتاح الصفحة (we/etisalat/vodafone/ahli).
 * أي أيقونة تانية ترجع بمفتاحها كما هي.
 */
private fun iconPageKey(iconKey: String): String = when (iconKey.trim()) {
    "ic_new_we" -> com.amr.floosy.presentation.theme.PageColors.WE
    "ic_new_etisalat" -> com.amr.floosy.presentation.theme.PageColors.ETISALAT
    "ic_new_vodafone" -> com.amr.floosy.presentation.theme.PageColors.VODAFONE
    "ic_new_alahli" -> com.amr.floosy.presentation.theme.PageColors.AHLI
    "ic_new_central" -> com.amr.floosy.presentation.theme.PageColors.CENTRAL
    else -> iconKey
}
