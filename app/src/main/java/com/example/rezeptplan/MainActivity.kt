package com.example.rezeptplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.rezeptplan.ui.MainViewModel
import com.example.rezeptplan.ui.cooking.CookingModeScreen
import com.example.rezeptplan.ui.shopping.ShoppingListPane
import com.example.rezeptplan.ui.theme.RezeptplanTheme
import com.example.rezeptplan.ui.week.WeekPlanScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RezeptplanApp).container
        setContent {
            RezeptplanTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        RezeptplanNavHost(viewModel(factory = MainViewModel.factory(container)))
                    }
                }
            }
        }
    }
}

private object Routes {
    const val WEEK = "week"
    const val COOKING = "cooking/{dayIndex}"
    const val ARG_DAY_INDEX = "dayIndex"

    fun cooking(dayIndex: Int) = "cooking/$dayIndex"
}

@Composable
private fun RezeptplanNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = Routes.WEEK) {
        composable(Routes.WEEK) {
            WeekPlanScreen(
                state = state,
                onGenerateWeek = viewModel::generateWeek,
                onGenerateMissingImages = viewModel::generateMissingImages,
                onCancelGeneration = viewModel::cancelGeneration,
                onDismissMessage = viewModel::dismissMessage,
                onRetry = { state.message?.retry?.let(viewModel::retry) },
                onStartCookingMode = { dayIndex ->
                    navController.navigate(Routes.cooking(dayIndex)) { launchSingleTop = true }
                },
                shoppingListContent = { plan, showBack, onBack ->
                    ShoppingListPane(
                        plan = plan,
                        showBackButton = showBack,
                        onBack = onBack,
                        onItemCheckedChange = viewModel::setShoppingItemChecked,
                        onReset = viewModel::resetShoppingList,
                    )
                },
            )
        }
        composable(
            route = Routes.COOKING,
            arguments = listOf(navArgument(Routes.ARG_DAY_INDEX) { type = NavType.IntType }),
        ) { entry ->
            val dayIndex = entry.arguments?.getInt(Routes.ARG_DAY_INDEX) ?: 0
            val day = state.plan?.days?.getOrNull(dayIndex)
            if (day == null) {
                // Plan wurde inzwischen ersetzt/gelöscht: zurück zur Wochenansicht.
                LaunchedEffect(Unit) { navController.popBackStack(Routes.WEEK, inclusive = false) }
            } else {
                CookingModeScreen(day = day, onClose = { navController.popBackStack() })
            }
        }
    }
}
