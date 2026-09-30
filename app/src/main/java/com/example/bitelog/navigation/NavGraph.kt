package com.example.bitelog.navigation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.bitelog.data.DatabaseBackup
import com.example.bitelog.data.SettingsStore
import com.example.bitelog.data.repository.BiteLogRepository
import com.example.bitelog.ui.screens.catalog.AddEditProductScreen
import com.example.bitelog.ui.screens.catalog.CatalogScreen
import com.example.bitelog.ui.screens.history.ExportScreen
import com.example.bitelog.ui.screens.history.HistoryScreen
import com.example.bitelog.ui.screens.insights.InsightsScreen
import com.example.bitelog.ui.screens.log.LogAllergyScreen
import com.example.bitelog.ui.screens.log.LogHubScreen
import com.example.bitelog.ui.screens.log.LogMealScreen
import com.example.bitelog.ui.screens.log.LogWellbeingScreen
import com.example.bitelog.ui.screens.nutrition.NutritionScreen
import com.example.bitelog.ui.screens.settings.SettingsScreen
import com.example.bitelog.ui.viewmodels.*

@Composable
fun NavGraph(
    navController: NavHostController,
    repository: BiteLogRepository,
    settings: SettingsStore,
    backup: DatabaseBackup,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val logViewModel: LogViewModel = viewModel(factory = LogViewModel.Factory(repository))

    LaunchedEffect(logViewModel) {
        // collectLatest: a newer save replaces the snackbar of the previous one.
        logViewModel.saveEvents.collectLatest { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undo != null) "Undo" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) event.undo?.invoke()
        }
    }
    val historyViewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(repository))
    val nutritionViewModel: NutritionViewModel = viewModel(factory = NutritionViewModel.Factory(repository))
    val catalogViewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory(repository))
    val exportViewModel: ExportViewModel = viewModel(factory = ExportViewModel.Factory(repository))
    val insightsViewModel: InsightsViewModel = viewModel(factory = InsightsViewModel.Factory(repository))

    NavHost(
        navController = navController,
        startDestination = BottomNavItem.Log.route,
        modifier = modifier
    ) {
        composable(BottomNavItem.Log.route) {
            val goals by settings.goals.collectAsStateWithLifecycle()
            val insights by insightsViewModel.insights.collectAsStateWithLifecycle()
            LogHubScreen(
                historyViewModel = historyViewModel,
                goals = goals,
                insights = insights,
                onLogMeal = { navController.navigate("log_meal") },
                onLogWellbeing = { navController.navigate("log_wellbeing") },
                onLogAllergy = { navController.navigate("log_allergy") },
                onOpenNutrition = { navController.navigate("nutrition") },
                onOpenInsights = { navController.navigateToTab(BottomNavItem.Insights.route) },
                onOpenSettings = { navController.navigate("settings") },
                onEditMeal = { id -> navController.navigate("edit_meal/$id") },
                onEditWellbeing = { id -> navController.navigate("edit_wellbeing/$id") },
                onEditAllergy = { id -> navController.navigate("edit_allergy/$id") }
            )
        }
        composable("log_meal") {
            LogMealScreen(
                logViewModel = logViewModel,
                catalogViewModel = catalogViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("log_wellbeing") {
            LogWellbeingScreen(
                logViewModel = logViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("log_allergy") {
            LogAllergyScreen(
                logViewModel = logViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "edit_meal/{mealId}",
            arguments = listOf(navArgument("mealId") { type = NavType.LongType })
        ) { backStackEntry ->
            LogMealScreen(
                logViewModel = logViewModel,
                catalogViewModel = catalogViewModel,
                mealLogId = backStackEntry.arguments?.getLong("mealId"),
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "edit_wellbeing/{entryId}",
            arguments = listOf(navArgument("entryId") { type = NavType.LongType })
        ) { backStackEntry ->
            LogWellbeingScreen(
                logViewModel = logViewModel,
                wellbeingEntryId = backStackEntry.arguments?.getLong("entryId"),
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "edit_allergy/{episodeId}",
            arguments = listOf(navArgument("episodeId") { type = NavType.LongType })
        ) { backStackEntry ->
            LogAllergyScreen(
                logViewModel = logViewModel,
                episodeId = backStackEntry.arguments?.getLong("episodeId"),
                onBack = { navController.popBackStack() }
            )
        }
        composable(BottomNavItem.History.route) {
            HistoryScreen(
                historyViewModel = historyViewModel,
                onExport = { navController.navigate("export") },
                onEditMeal = { id -> navController.navigate("edit_meal/$id") },
                onEditWellbeing = { id -> navController.navigate("edit_wellbeing/$id") },
                onEditAllergy = { id -> navController.navigate("edit_allergy/$id") }
            )
        }
        composable("export") {
            ExportScreen(
                exportViewModel = exportViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(BottomNavItem.Insights.route) {
            InsightsScreen(
                insightsViewModel = insightsViewModel,
                onEditAllergy = { id -> navController.navigate("edit_allergy/$id") }
            )
        }
        composable("settings") {
            SettingsScreen(
                settings = settings,
                backup = backup,
                onBack = { navController.popBackStack() }
            )
        }
        composable("nutrition") {
            NutritionScreen(
                nutritionViewModel = nutritionViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(BottomNavItem.Catalog.route) {
            CatalogScreen(
                catalogViewModel = catalogViewModel,
                onAddProduct = { navController.navigate("add_product") },
                onEditProduct = { productId -> navController.navigate("edit_product/$productId") }
            )
        }
        composable("add_product") {
            AddEditProductScreen(
                productId = null,
                catalogViewModel = catalogViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "edit_product/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.LongType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getLong("productId")
            AddEditProductScreen(
                productId = productId,
                catalogViewModel = catalogViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
