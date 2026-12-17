package com.example.rezeptplan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.rezeptplan.domain.model.NutritionInfo
import com.example.rezeptplan.ui.format.Formatters

/** Nährwert-Badges (kcal, Protein, Kohlenhydrate, Fett, Ballaststoffe, Mikronährstoffe) – Werte pro Person. */
@Composable
fun NutritionBadges(
    nutritionPerPerson: NutritionInfo,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Badge(Formatters.kcal(nutritionPerPerson.caloriesKcal), colors.primaryContainer, colors.onPrimaryContainer)
        Badge("Protein ${Formatters.grams(nutritionPerPerson.proteinGrams)}", colors.secondaryContainer, colors.onSecondaryContainer)
        Badge("KH ${Formatters.grams(nutritionPerPerson.carbsGrams)}", colors.tertiaryContainer, colors.onTertiaryContainer)
        Badge("Fett ${Formatters.grams(nutritionPerPerson.fatGrams)}", colors.surfaceContainerHigh, colors.onSurface)
        if (nutritionPerPerson.fiberGrams > 0.0) {
            Badge(
                "Ballaststoffe ${Formatters.grams(nutritionPerPerson.fiberGrams)}",
                colors.surfaceContainerHigh,
                colors.onSurface,
            )
        }
        nutritionPerPerson.micronutrientHighlights.forEach { highlight ->
            Badge(highlight, colors.secondaryContainer.copy(alpha = 0.6f), colors.onSecondaryContainer)
        }
        Text(
            text = "pro Person",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Kleines, abgerundetes Label (Zeit, Nährwert …). */
@Composable
fun Badge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
