package com.example.rezeptplan.data.remote.dto

import kotlinx.serialization.Serializable

/** JSON-Antwort von Gemini; Struktur entspricht exakt [com.example.rezeptplan.data.remote.RecipeJsonSchema]. */
@Serializable
data class WeeklyPlanDto(
    val title: String,
    val days: List<DayMenuDto>,
)

@Serializable
data class DayMenuDto(
    val dayOfWeek: String,
    /** Hauptproteinquelle des Hauptgangs (für die Abwechslungsprüfung). */
    val mainProteinSource: String,
    /** Hauptgemüse des Hauptgangs (für die Abwechslungsprüfung). */
    val mainVegetable: String,
    /** Leichtes Frühstück; optional, damit ältere Antworten/Fallbacks weiter parsen. */
    val breakfast: RecipeDto? = null,
    val starter: RecipeDto,
    val mainCourse: RecipeDto,
    val dessert: RecipeDto,
)

@Serializable
data class RecipeDto(
    val title: String,
    val description: String,
    val prepTimeMinutes: Int,
    val nutrition: NutritionDto,
    val ingredients: List<IngredientDto>,
    val steps: List<String>,
    val imagePrompt: String,
)

@Serializable
data class NutritionDto(
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double = 0.0,
    val micronutrientHighlights: List<String> = emptyList(),
)

@Serializable
data class IngredientDto(
    val name: String,
    val amount: Double,
    val unit: String,
    val category: String,
)
