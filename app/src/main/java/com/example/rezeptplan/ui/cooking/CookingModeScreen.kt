package com.example.rezeptplan.ui.cooking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.Recipe
import com.example.rezeptplan.ui.format.Formatters
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Küchentaugliche Schriftgrössen: aus 1–2 m Entfernung auf der Arbeitsplatte lesbar. */
private object KitchenType {
    val title = TextStyle(fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.SemiBold)
    val section = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
    val body = TextStyle(fontSize = 26.sp, lineHeight = 34.sp)
    val bodyStrong = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
    val step = TextStyle(fontSize = 28.sp, lineHeight = 38.sp)
    val clock = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Medium)
    val tab = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium)
    val button = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
}

/**
 * 18:00-Uhr-Kochmodus: grosse Typografie, interaktive Checklisten für Zutaten und Schritte,
 * Bildschirm bleibt an (FLAG_KEEP_SCREEN_ON), solange der Modus geöffnet ist.
 */
@Composable
fun CookingModeScreen(
    day: DayMenu,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KeepScreenOn()
    BackHandler(onBack = onClose)

    val courses = remember(day) { listOf(day.starter, day.mainCourse, day.dessert) }
    val progress = rememberCookingProgress(dayKey = day.mainCourse.id)
    var selectedCourse by rememberSaveable(day.mainCourse.id) { mutableIntStateOf(0) }
    val recipe = courses[selectedCourse]

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            CookingTopBar(day = day, onClose = onClose)
            PrimaryTabRow(selectedTabIndex = selectedCourse) {
                courses.forEachIndexed { index, course ->
                    Tab(
                        selected = index == selectedCourse,
                        onClick = { selectedCourse = index },
                        modifier = Modifier.height(72.dp),
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (progress.isRecipeDone(course)) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "erledigt",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = "${Formatters.courseLabel(course.courseType)} " +
                                        "${progress.doneSteps(course)}/${course.steps.size}",
                                    style = KitchenType.tab,
                                )
                            }
                        },
                    )
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth > 840.dp
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(0.4f).fillMaxSize(),
                            contentPadding = PaddingValues(24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recipeHeader(recipe)
                            ingredientItems(recipe, progress)
                        }
                        LazyColumn(
                            modifier = Modifier.weight(0.6f).fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentPadding = PaddingValues(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            stepItems(recipe, progress)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        recipeHeader(recipe)
                        ingredientItems(recipe, progress)
                        item { Spacer(Modifier.height(12.dp)) }
                        stepItems(recipe, progress)
                    }
                }
            }
            CookingBottomBar(
                recipe = recipe,
                progress = progress,
                hasNextCourse = selectedCourse < courses.lastIndex,
                nextCourseLabel = courses.getOrNull(selectedCourse + 1)?.let { Formatters.courseLabel(it.courseType) },
                onNextCourse = { selectedCourse = (selectedCourse + 1).coerceAtMost(courses.lastIndex) },
                onClose = onClose,
            )
        }
    }
}

@Composable
private fun CookingTopBar(day: DayMenu, onClose: () -> Unit) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1_000L * (60 - now.second).coerceAtLeast(1))
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose, modifier = Modifier.size(64.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Kochmodus beenden", modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "${day.dayOfWeek} · Kochmodus · ${Formatters.minutes(day.totalPrepTimeMinutes)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(text = day.mainCourse.title, style = KitchenType.section, maxLines = 1)
        }
        Text(text = now.format(CLOCK_FORMAT), style = KitchenType.clock)
    }
}

private fun LazyListScope.recipeHeader(recipe: Recipe) {
    item(key = "header-${recipe.id}") {
        Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = recipe.title, style = KitchenType.title)
            Text(
                text = "${Formatters.minutes(recipe.prepTimeMinutes)} · für 2 Personen",
                style = KitchenType.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(text = "Zutaten", style = KitchenType.section)
        }
    }
}

private fun LazyListScope.ingredientItems(recipe: Recipe, progress: CookingProgress) {
    recipe.ingredients.forEachIndexed { index, ingredient ->
        item(key = "ing-${recipe.id}-$index") {
            val checked = progress.isIngredientChecked(recipe, index)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { progress.toggleIngredient(recipe, index) }
                    .padding(vertical = 6.dp)
                    .alpha(if (checked) 0.5f else 1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { progress.toggleIngredient(recipe, index) },
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.width(8.dp))
                val decoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                Text(
                    text = Formatters.amount(ingredient.amount, ingredient.unit),
                    style = KitchenType.bodyStrong.copy(textDecoration = decoration),
                    modifier = Modifier.widthIn(min = 140.dp),
                )
                Text(text = ingredient.name, style = KitchenType.body.copy(textDecoration = decoration))
            }
        }
    }
}

private fun LazyListScope.stepItems(recipe: Recipe, progress: CookingProgress) {
    item(key = "steps-title-${recipe.id}") {
        Text(text = "Zubereitung", style = KitchenType.section, modifier = Modifier.padding(bottom = 4.dp))
    }
    recipe.steps.forEachIndexed { index, step ->
        item(key = "step-${recipe.id}-$index") {
            val done = progress.isStepDone(recipe, index)
            val current = progress.currentStepIndex(recipe) == index
            Card(
                onClick = { progress.toggleStep(recipe, index) },
                modifier = Modifier.fillMaxWidth().alpha(if (done) 0.5f else 1f),
                colors = CardDefaults.cardColors(
                    containerColor = if (current) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                border = if (current) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            Icon(
                                Icons.Outlined.Done,
                                contentDescription = "erledigt",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                        } else {
                            Text(text = "${index + 1}", style = KitchenType.bodyStrong)
                        }
                    }
                    Spacer(Modifier.width(20.dp))
                    Text(
                        text = step,
                        style = KitchenType.step.copy(
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingBottomBar(
    recipe: Recipe,
    progress: CookingProgress,
    hasNextCourse: Boolean,
    nextCourseLabel: String?,
    onNextCourse: () -> Unit,
    onClose: () -> Unit,
) {
    val currentStep = progress.currentStepIndex(recipe)
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (currentStep) {
                    null -> "${Formatters.courseLabel(recipe.courseType)} fertig!"
                    else -> "Schritt ${currentStep + 1} von ${recipe.steps.size}"
                },
                style = KitchenType.body,
                modifier = Modifier.weight(1f),
            )
            if (currentStep != null) {
                Button(
                    onClick = { progress.toggleStep(recipe, currentStep) },
                    modifier = Modifier.height(72.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp),
                ) {
                    Text("Schritt erledigt", style = KitchenType.button)
                }
            } else if (hasNextCourse && nextCourseLabel != null) {
                Button(
                    onClick = onNextCourse,
                    modifier = Modifier.height(72.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp),
                ) {
                    Text("Weiter: $nextCourseLabel", style = KitchenType.button)
                }
            } else {
                FilledTonalButton(
                    onClick = onClose,
                    modifier = Modifier.height(72.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp),
                ) {
                    Text("En Guete!", style = KitchenType.button)
                }
            }
        }
    }
}

private val CLOCK_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
