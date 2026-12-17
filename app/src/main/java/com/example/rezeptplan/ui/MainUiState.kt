package com.example.rezeptplan.ui

import com.example.rezeptplan.domain.model.WeeklyPlan

/** Gesamter UI-Zustand der Wochenansicht. */
data class MainUiState(
    /** `true`, bis Room zum ersten Mal geantwortet hat. */
    val isLoadingPlan: Boolean = true,
    val plan: WeeklyPlan? = null,
    val generation: GenerationStatus = GenerationStatus.Idle,
    /** Anzahl Rezepte ohne lokal gespeichertes Bild. */
    val missingImageCount: Int = 0,
    val isApiKeyConfigured: Boolean = true,
    val message: UserMessage? = null,
) {
    val isBusy: Boolean get() = generation != GenerationStatus.Idle
}

/** Fortschritt der KI-Generierung für Ladebalken und Statustexte. */
sealed interface GenerationStatus {

    data object Idle : GenerationStatus

    data class GeneratingRecipes(val attempt: Int, val maxAttempts: Int) : GenerationStatus

    data object SavingPlan : GenerationStatus

    data class GeneratingImages(val completed: Int, val total: Int, val failed: Int) : GenerationStatus {
        val progress: Float get() = if (total == 0) 1f else completed.toFloat() / total
    }
}

/** Einmalige Meldung an den Nutzer (Fehler oder Hinweis). */
data class UserMessage(
    val text: String,
    val isError: Boolean,
    /** Bietet im UI eine «Erneut versuchen»-Aktion an. */
    val retry: RetryAction? = null,
    val id: Long = System.nanoTime(),
)

enum class RetryAction { GENERATE_WEEK, GENERATE_IMAGES }
