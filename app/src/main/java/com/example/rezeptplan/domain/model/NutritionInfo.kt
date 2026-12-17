package com.example.rezeptplan.domain.model

/** Nährwerte eines Rezepts (für die Portion von 2 Personen). */
data class NutritionInfo(
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double
)
