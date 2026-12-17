package com.example.rezeptplan.ui.week

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.WeeklyPlan
import com.example.rezeptplan.ui.MainUiState
import com.example.rezeptplan.ui.components.GenerationProgressCard
import com.example.rezeptplan.ui.components.MessageCard
import com.example.rezeptplan.ui.components.RecipeImage
import com.example.rezeptplan.ui.format.Formatters

/**
 * Linker Bereich: Wochenübersicht Mo–So mit Vorschaubild, Menütitel, Zeit und Kalorien
 * sowie dem Einstieg zur Wochen-Einkaufsliste.
 */
@Composable
fun WeekOverviewPane(
    state: MainUiState,
    selectedDayIndex: Int?,
    onDaySelected: (Int) -> Unit,
    onOpenShoppingList: () -> Unit,
    onGenerateWeek: (preferences: String?) -> Unit,
    onGenerateMissingImages: () -> Unit,
    onCancelGeneration: () -> Unit,
    onDismissMessage: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGenerateDialog by rememberSaveable { mutableStateOf(false) }
    val plan = state.plan

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            WeekHeader(plan = plan)
        }

        state.message?.let { message ->
            item(key = "message-${message.id}") {
                MessageCard(
                    message = message,
                    onDismiss = onDismissMessage,
                    onRetry = message.retry?.let { { onRetry() } },
                )
            }
        }

        if (state.isBusy) {
            item(key = "progress") {
                GenerationProgressCard(status = state.generation, onCancel = onCancelGeneration)
            }
        }

        when {
            state.isLoadingPlan -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            plan == null -> item(key = "empty") {
                EmptyWeek(
                    isBusy = state.isBusy,
                    isApiKeyConfigured = state.isApiKeyConfigured,
                    onGenerate = { showGenerateDialog = true },
                )
            }

            else -> {
                item(key = "shopping") {
                    ShoppingListEntry(plan = plan, onClick = onOpenShoppingList)
                }
                itemsIndexed(plan.days, key = { index, _ -> "day-$index" }) { index, day ->
                    DayCard(
                        day = day,
                        selected = index == selectedDayIndex,
                        onClick = { onDaySelected(index) },
                    )
                }
                item(key = "actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.missingImageCount > 0 && !state.isBusy) {
                            OutlinedButton(
                                onClick = onGenerateMissingImages,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("${state.missingImageCount} fehlende Bilder erzeugen")
                            }
                        }
                        OutlinedButton(
                            onClick = { showGenerateDialog = true },
                            enabled = !state.isBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Neue Woche planen")
                        }
                    }
                }
            }
        }
    }

    if (showGenerateDialog) {
        GenerateWeekDialog(
            replacesExistingPlan = plan != null,
            onConfirm = { preferences ->
                showGenerateDialog = false
                onGenerateWeek(preferences)
            },
            onDismiss = { showGenerateDialog = false },
        )
    }
}

@Composable
private fun WeekHeader(plan: WeeklyPlan?) {
    Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
        Text(
            text = "Abendessen um 18:00",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = plan?.title ?: "Rezeptplan",
            style = MaterialTheme.typography.headlineMedium,
        )
        if (plan != null) {
            Text(
                text = "Woche ${plan.weekId.substringAfter("-W")} · für 2 Personen",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ShoppingListEntry(plan: WeeklyPlan, onClick: () -> Unit) {
    val items = plan.shoppingList.flatMap { it.items }
    val open = items.count { !it.isChecked }
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        Icon(Icons.AutoMirrored.Outlined.ListAlt, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Wochen-Einkaufsliste", style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (open == 0) "Alles eingekauft" else "$open von ${items.size} Artikeln offen",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DayCard(day: DayMenu, selected: Boolean, onClick: () -> Unit) {
    // Mit Brunch zeigt die Karte die Tagesbilanz, bei älteren Plänen nur das Abendessen.
    val perPerson = if (day.breakfast != null) Formatters.fullDayPerPerson(day) else Formatters.dayPerPerson(day)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = if (selected) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RecipeImage(
                imagePath = day.mainCourse.localImagePath,
                contentDescription = day.mainCourse.title,
                modifier = Modifier.size(88.dp).aspectRatio(1f),
                iconSize = 28.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = day.dayOfWeek,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = day.mainCourse.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                day.breakfast?.let { breakfast ->
                    Text(
                        text = "Brunch: ${breakfast.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${day.starter.title} · ${day.dessert.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${Formatters.minutes(day.totalPrepTimeMinutes)} · ${if (day.breakfast != null) "Tag " else ""}${Formatters.kcal(perPerson.caloriesKcal)} p. P.",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWeek(isBusy: Boolean, isApiKeyConfigured: Boolean, onGenerate: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Noch kein Wochenplan",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Gemini plant 7 ausgewogene 3-Gänge-Abendessen für 2 Personen, " +
                "je höchstens 45 Minuten, inklusive Bildern und Einkaufsliste.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!isApiKeyConfigured) {
            Text(
                text = "Hinweis: In diesem Build ist kein GEMINI_API_KEY hinterlegt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        FilledTonalButton(onClick = onGenerate, enabled = !isBusy) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Wochenplan erstellen")
        }
    }
}

@Composable
private fun GenerateWeekDialog(
    replacesExistingPlan: Boolean,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var preferences by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
        title = { Text("Neue Woche planen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (replacesExistingPlan) {
                    Text("Der neue Plan ersetzt den aktuellen Plan dieser Woche inklusive Häkchen der Einkaufsliste.")
                }
                OutlinedTextField(
                    value = preferences,
                    onValueChange = { preferences = it },
                    label = { Text("Wünsche (optional)") },
                    placeholder = { Text("z. B. 2× vegetarisch, kein Koriander") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(preferences.trim().ifBlank { null }) }) { Text("Planen") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        },
    )
}
