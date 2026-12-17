package com.example.rezeptplan.data.repository

/** Fortschritt der Wochen-Generierung (für den Ladezustand im UI). */
sealed interface GenerationProgress {

    /** Gemini erstellt die 21 Rezepte. */
    data class GeneratingRecipes(val attempt: Int, val maxAttempts: Int) : GenerationProgress

    /** Plan wird in Room gespeichert. */
    data object SavingPlan : GenerationProgress

    /** Rezeptbilder werden erzeugt und gecacht. */
    data class GeneratingImages(val completed: Int, val total: Int, val failed: Int) : GenerationProgress {
        val fraction: Float get() = if (total == 0) 1f else completed.toFloat() / total
    }
}

/** Ergebnis der Bildgenerierung einer Woche. */
data class ImageGenerationResult(
    val generated: Int,
    val alreadyCached: Int,
    val failed: Int,
    val firstError: Throwable? = null,
)
