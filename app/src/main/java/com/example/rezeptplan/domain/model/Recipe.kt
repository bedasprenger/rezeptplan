package com.example.rezeptplan.domain.model

/** Ein einzelner Gang, berechnet für 2 Personen. */
data class Recipe(
    val id: String,
    val courseType: CourseType, // STARTER, MAIN, DESSERT
    val title: String,
    val description: String,
    val prepTimeMinutes: Int,
    val nutrition: NutritionInfo,
    val ingredients: List<Ingredient>,
    val steps: List<String>,
    val imagePrompt: String,
    val localImagePath: String? = null
)
