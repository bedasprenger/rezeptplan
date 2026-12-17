package com.example.rezeptplan.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rezeptplan.data.AppContainer
import com.example.rezeptplan.data.remote.AiGenerationException
import com.example.rezeptplan.data.repository.GenerationProgress
import com.example.rezeptplan.data.repository.WeeklyPlanRepository
import com.example.rezeptplan.domain.model.ShoppingItem
import com.example.rezeptplan.domain.model.WeeklyPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel der Wochenansicht: beobachtet den Plan aus Room, startet die KI-Generierung
 * (Rezepte, danach Bilder) und verwaltet Fortschritt und Fehler als [StateFlow].
 */
class MainViewModel(
    private val repository: WeeklyPlanRepository,
    isApiKeyConfigured: Boolean,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState(isApiKeyConfigured = isApiKeyConfigured))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var generationJob: Job? = null

    /** Bilder werden pro Woche nur einmal automatisch nachgeladen, nicht nach jedem Fehler erneut. */
    private var autoImageAttemptedForWeek: String? = null

    init {
        viewModelScope.launch {
            repository.observeCurrentPlan()
                .catch { error ->
                    _uiState.update {
                        it.copy(isLoadingPlan = false, message = errorMessage(error, retry = null))
                    }
                }
                .collect { plan ->
                    _uiState.update {
                        it.copy(isLoadingPlan = false, plan = plan, missingImageCount = countMissingImages(plan))
                    }
                    resumeMissingImages(plan)
                }
        }
    }

    /** Generiert einen neuen Wochenplan und anschliessend alle Rezeptbilder. */
    fun generateWeek(preferences: String? = null) {
        if (generationJob?.isActive == true) return
        if (!requireApiKey()) return

        generationJob = viewModelScope.launch {
            try {
                val plan = repository.generateWeek(preferences) { progress ->
                    _uiState.update { it.copy(generation = progress.toStatus()) }
                }
                autoImageAttemptedForWeek = plan.weekId
                runImageGeneration(plan.weekId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(message = errorMessage(e, RetryAction.GENERATE_WEEK)) }
            } finally {
                _uiState.update { it.copy(generation = GenerationStatus.Idle) }
            }
        }
    }

    /** Erzeugt fehlende Bilder des aktuellen Plans (z. B. nach Netzwerkfehlern). */
    fun generateMissingImages() {
        val weekId = _uiState.value.plan?.weekId ?: return
        if (generationJob?.isActive == true) return
        if (!requireApiKey()) return
        generationJob = viewModelScope.launch {
            try {
                runImageGeneration(weekId)
            } finally {
                _uiState.update { it.copy(generation = GenerationStatus.Idle) }
            }
        }
    }

    /** Bricht eine laufende Generierung ab; bereits gespeicherte Daten bleiben erhalten. */
    fun cancelGeneration() {
        generationJob?.cancel()
        _uiState.update { it.copy(generation = GenerationStatus.Idle) }
    }

    fun retry(action: RetryAction) {
        dismissMessage()
        when (action) {
            RetryAction.GENERATE_WEEK -> generateWeek()
            RetryAction.GENERATE_IMAGES -> generateMissingImages()
        }
    }

    fun setShoppingItemChecked(item: ShoppingItem, checked: Boolean) {
        val weekId = _uiState.value.plan?.weekId ?: return
        viewModelScope.launch {
            runCatching { repository.setShoppingItemChecked(weekId, item.name, item.unit, checked) }
                .onFailure { e -> _uiState.update { it.copy(message = errorMessage(e, retry = null)) } }
        }
    }

    fun resetShoppingList() {
        val weekId = _uiState.value.plan?.weekId ?: return
        viewModelScope.launch { repository.resetShoppingList(weekId) }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private suspend fun runImageGeneration(weekId: String) {
        try {
            val result = repository.generateMissingImages(weekId) { progress ->
                _uiState.update { it.copy(generation = progress.toStatus()) }
            }
            if (result.failed > 0) {
                val reason = (result.firstError as? AiGenerationException)?.userMessage
                    ?: result.firstError?.message.orEmpty()
                _uiState.update {
                    it.copy(
                        message = UserMessage(
                            text = "${result.failed} von ${result.failed + result.generated + result.alreadyCached} " +
                                "Bildern fehlen noch. $reason".trim(),
                            isError = true,
                            retry = RetryAction.GENERATE_IMAGES,
                        ),
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _uiState.update { it.copy(message = errorMessage(e, RetryAction.GENERATE_IMAGES)) }
        }
    }

    /** Setzt die Bildgenerierung nach einem App-Neustart automatisch fort (einmal pro Woche). */
    private fun resumeMissingImages(plan: WeeklyPlan?) {
        if (plan == null || !_uiState.value.isApiKeyConfigured) return
        if (generationJob?.isActive == true || autoImageAttemptedForWeek == plan.weekId) return
        if (countMissingImages(plan) == 0) return
        autoImageAttemptedForWeek = plan.weekId
        generateMissingImages()
    }

    private fun requireApiKey(): Boolean {
        if (_uiState.value.isApiKeyConfigured) return true
        _uiState.update { it.copy(message = errorMessage(AiGenerationException.MissingApiKey(), retry = null)) }
        return false
    }

    private fun errorMessage(error: Throwable, retry: RetryAction?) = UserMessage(
        text = (error as? AiGenerationException)?.userMessage
            ?: error.message
            ?: "Unbekannter Fehler (${error.javaClass.simpleName}).",
        isError = true,
        retry = retry,
    )

    companion object {
        private fun countMissingImages(plan: WeeklyPlan?): Int =
            plan?.days.orEmpty()
                .flatMap { listOfNotNull(it.breakfast, it.starter, it.mainCourse, it.dessert) }
                .count { recipe -> recipe.localImagePath?.let { File(it).isFile } != true }

        private fun GenerationProgress.toStatus(): GenerationStatus = when (this) {
            is GenerationProgress.GeneratingRecipes -> GenerationStatus.GeneratingRecipes(attempt, maxAttempts)
            GenerationProgress.SavingPlan -> GenerationStatus.SavingPlan
            is GenerationProgress.GeneratingImages -> GenerationStatus.GeneratingImages(completed, total, failed)
        }

        /** Factory für `viewModel(factory = MainViewModel.factory(container))`. */
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = container.weeklyPlanRepository,
                    isApiKeyConfigured = container.geminiClient.isConfigured,
                )
            }
        }
    }
}
