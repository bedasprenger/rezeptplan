package com.example.rezeptplan.domain.model

/** Nährwerte eines Rezepts (für die Portion von 2 Personen). */
data class NutritionInfo(
    val caloriesKcal: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    /** Ballaststoffe in g (SGE: mind. 30 g pro Person und Tag). */
    val fiberGrams: Double = 0.0,
    /** Kurze Hinweise auf wertvolle Mikronährstoffe, z. B. «Vitamin D», «Reich an Eisen». */
    val micronutrientHighlights: List<String> = emptyList()
)
