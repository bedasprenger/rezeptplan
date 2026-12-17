package com.example.rezeptplan.ui.week

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.Recipe
import com.example.rezeptplan.ui.components.Badge
import com.example.rezeptplan.ui.components.NutritionBadges
import com.example.rezeptplan.ui.components.RecipeImage
import com.example.rezeptplan.ui.format.Formatters

/**
 * Rechter Bereich: Detailansicht eines Tages mit Vorspeise, Hauptgang und Dessert –
 * jeweils Bild, Nährwert-Badges, Zutaten für 2 Personen und Schritt-für-Schritt-Anleitung.
 */
@Composable
fun DayDetailPane(
    day: DayMenu,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onStartCookingMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            DayHeader(day, showBackButton, onBack, onStartCookingMode)
        }
        day.breakfast?.let { breakfast ->
            item(key = "breakfast-label") { SectionLabel("Frühstück") }
            item(key = breakfast.id) { CourseCard(breakfast) }
            item(key = "dinner-label") { SectionLabel("Abendessen, 18:00 Uhr") }
        }
        items(
            items = listOf(day.starter, day.mainCourse, day.dessert),
            key = { it.id },
        ) { recipe ->
            CourseCard(recipe)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun DayHeader(
    day: DayMenu,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onStartCookingMode: () -> Unit,
) {
    val perPerson = Formatters.dayPerPerson(day)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück zur Wochenübersicht")
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (day.breakfast != null) day.dayOfWeek else "${day.dayOfWeek}, 18:00 Uhr",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(text = day.mainCourse.title, style = MaterialTheme.typography.headlineMedium)
            }
        }
        // FlowRow: auf schmalen Handys rutscht der Kochmodus-Knopf in eine eigene Zeile.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Badge(
                text = "Gesamt ${Formatters.minutes(day.totalPrepTimeMinutes)}",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Badge(
                text = "Abendessen ${Formatters.kcal(perPerson.caloriesKcal)} p. P.",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            if (day.breakfast != null) {
                val fullDay = Formatters.fullDayPerPerson(day)
                Badge(
                    text = "Tag ${Formatters.kcal(fullDay.caloriesKcal)} · " +
                        "Protein ${Formatters.grams(fullDay.proteinGrams)} · " +
                        "Ballaststoffe ${Formatters.grams(fullDay.fiberGrams)} p. P.",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Button(onClick = onStartCookingMode) {
                Icon(Icons.Outlined.Restaurant, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Kochmodus starten")
            }
        }
    }
}

@Composable
private fun CourseCard(recipe: Recipe) {
    Card(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints {
            // Breiter Detailbereich (Tablet quer): Bild neben Text, Zutaten neben Schritten.
            val wide = maxWidth > 720.dp
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        RecipeImage(
                            imagePath = recipe.localImagePath,
                            contentDescription = recipe.title,
                            modifier = Modifier.weight(0.42f).aspectRatio(4f / 3f),
                        )
                        CourseSummary(recipe, Modifier.weight(0.58f))
                    }
                } else {
                    RecipeImage(
                        imagePath = recipe.localImagePath,
                        contentDescription = recipe.title,
                        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                    )
                    CourseSummary(recipe)
                }
                HorizontalDivider()
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        IngredientList(recipe, Modifier.weight(0.42f))
                        StepList(recipe, Modifier.weight(0.58f))
                    }
                } else {
                    IngredientList(recipe)
                    StepList(recipe)
                }
            }
        }
    }
}

@Composable
private fun CourseSummary(recipe: Recipe, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Formatters.courseLabel(recipe.courseType).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Badge(
                text = Formatters.minutes(recipe.prepTimeMinutes),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(text = recipe.title, style = MaterialTheme.typography.titleLarge)
        if (recipe.description.isNotBlank()) {
            Text(
                text = recipe.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NutritionBadges(nutritionPerPerson = Formatters.perPerson(recipe.nutrition))
    }
}

@Composable
private fun IngredientList(recipe: Recipe, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Zutaten für 2 Personen", style = MaterialTheme.typography.titleMedium)
        recipe.ingredients.forEach { ingredient ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = Formatters.amount(ingredient.amount, ingredient.unit),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(min = 88.dp),
                )
                Text(text = ingredient.name, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun StepList(recipe: Recipe, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Zubereitung", style = MaterialTheme.typography.titleMedium)
        recipe.steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${index + 1}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(min = 24.dp),
                )
                Text(text = step, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
