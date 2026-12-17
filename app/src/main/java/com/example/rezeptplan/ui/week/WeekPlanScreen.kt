package com.example.rezeptplan.ui.week

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.rezeptplan.domain.model.WeeklyPlan
import com.example.rezeptplan.ui.MainUiState
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Ziel im Detailbereich, als String gespeichert (übersteht Rotation/Prozesstod). */
object DetailTarget {
    const val SHOPPING_LIST = "shopping"
    private const val DAY_PREFIX = "day:"

    fun day(index: Int) = "$DAY_PREFIX$index"

    fun dayIndexOf(target: String?): Int? =
        target?.takeIf { it.startsWith(DAY_PREFIX) }?.removePrefix(DAY_PREFIX)?.toIntOrNull()
}

/**
 * Tablet-Hauptlayout mit [ListDetailPaneScaffold]:
 * links (35 %) die Wochenübersicht, rechts (65 %) der gewählte Tag oder die Einkaufsliste.
 * Auf schmalen Bildschirmen wird automatisch zwischen Liste und Detail navigiert.
 *
 * @param shoppingListContent Inhalt der Einkaufsliste im Detailbereich.
 * @param onStartCookingMode öffnet den 18:00-Uhr-Kochmodus für den Tag (Index 0 = Montag).
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun WeekPlanScreen(
    state: MainUiState,
    onGenerateWeek: (preferences: String?) -> Unit,
    onGenerateMissingImages: () -> Unit,
    onCancelGeneration: () -> Unit,
    onDismissMessage: () -> Unit,
    onRetry: () -> Unit,
    onStartCookingMode: (dayIndex: Int) -> Unit,
    shoppingListContent: @Composable (plan: WeeklyPlan, showBackButton: Boolean, onBack: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()
    val plan = state.plan

    val listVisible = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded
    val detailVisible = navigator.scaffoldValue[ListDetailPaneScaffoldRole.Detail] == PaneAdaptedValue.Expanded
    val currentTarget = navigator.currentDestination?.contentKey
    // Im zweispaltigen Layout ohne explizite Auswahl: heutigen Wochentag zeigen.
    val effectiveTarget = currentTarget ?: if (listVisible && detailVisible && plan != null) {
        DetailTarget.day(todayIndex(plan))
    } else {
        null
    }

    BackHandler(enabled = navigator.canNavigateBack()) {
        scope.launch { navigator.navigateBack() }
    }

    // Ein neuer Plan mit weniger Tagen darf keine ungültige Auswahl hinterlassen.
    LaunchedEffect(plan?.weekId) {
        val index = DetailTarget.dayIndexOf(currentTarget)
        if (plan == null || (index != null && index >= plan.days.size)) {
            if (navigator.canNavigateBack()) navigator.navigateBack()
        }
    }

    fun navigate(target: String) {
        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, target) }
    }

    val onBack: () -> Unit = { scope.launch { navigator.navigateBack() } }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        ListDetailPaneScaffold(
            directive = navigator.scaffoldDirective,
            value = navigator.scaffoldValue,
            listPane = {
                AnimatedPane(modifier = Modifier.preferredWidth(LIST_PANE_FRACTION)) {
                    WeekOverviewPane(
                        state = state,
                        selectedDayIndex = DetailTarget.dayIndexOf(effectiveTarget).takeIf { detailVisible },
                        onDaySelected = { navigate(DetailTarget.day(it)) },
                        onOpenShoppingList = { navigate(DetailTarget.SHOPPING_LIST) },
                        onGenerateWeek = onGenerateWeek,
                        onGenerateMissingImages = onGenerateMissingImages,
                        onCancelGeneration = onCancelGeneration,
                        onDismissMessage = onDismissMessage,
                        onRetry = onRetry,
                    )
                }
            },
            detailPane = {
                AnimatedPane {
                    val showBack = !listVisible
                    val dayIndex = DetailTarget.dayIndexOf(effectiveTarget)
                    when {
                        plan == null -> NoPlanDetail()
                        effectiveTarget == DetailTarget.SHOPPING_LIST ->
                            shoppingListContent(plan, showBack, onBack)
                        dayIndex != null && dayIndex in plan.days.indices -> DayDetailPane(
                            day = plan.days[dayIndex],
                            showBackButton = showBack,
                            onBack = onBack,
                            onStartCookingMode = { onStartCookingMode(dayIndex) },
                        )
                        else -> NoPlanDetail()
                    }
                }
            },
        )
    }
}

@Composable
private fun NoPlanDetail() {
    Box(Modifier.fillMaxSize().padding(48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Wähle links einen Tag oder erstelle einen neuen Wochenplan.",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

/** Heutiger Wochentag als Index (0 = Montag), begrenzt auf die vorhandenen Tage. */
private fun todayIndex(plan: WeeklyPlan): Int =
    (LocalDate.now().dayOfWeek.value - 1).coerceIn(0, (plan.days.size - 1).coerceAtLeast(0))

/** Anteil der Wochenübersicht an der Breite im zweispaltigen Layout. */
private const val LIST_PANE_FRACTION = 0.35f
