package com.example.rezeptplan.data.remote

import android.util.Log
import com.example.rezeptplan.data.remote.dto.WeeklyPlanDto
import com.google.genai.errors.ApiException
import com.google.genai.types.Content
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.Part
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.LocalDate

/**
 * Generiert den Wochenplan über `gemini-3.8-flash` (aktuelles stabiles Flash-Modell, GA seit
 * September 2026) mit Structured Output (JSON-Schema).
 * Verletzt die Antwort fachliche Regeln, wird Gemini bis zu [MAX_ATTEMPTS]-mal mit den
 * konkreten Verletzungen erneut gefragt.
 */
class GeminiRecipeService(
    private val clientProvider: GeminiClientProvider,
    private val model: String = DEFAULT_MODEL,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val schemaConfig: GenerateContentConfig by lazy {
        GenerateContentConfig.builder()
            .systemInstruction(Content.fromParts(Part.fromText(RecipePromptBuilder.systemInstruction)))
            .responseMimeType("application/json")
            .responseSchema(RecipeJsonSchema.weeklyPlan)
            .build()
    }

    /** Rückfallebene ohne Schema: JSON-Modus, Struktur kommt aus dem Prompt (Beispiel-JSON). */
    private val jsonOnlyConfig: GenerateContentConfig by lazy {
        GenerateContentConfig.builder()
            .systemInstruction(
                Content.fromParts(
                    Part.fromText(RecipePromptBuilder.systemInstruction + "\n\n" + RecipePromptBuilder.jsonShapeHint),
                ),
            )
            .responseMimeType("application/json")
            .build()
    }

    /**
     * @param onAttempt wird vor jedem Versuch mit (Versuch, maximale Versuche) aufgerufen.
     */
    suspend fun generateWeeklyPlan(
        weekStart: LocalDate,
        preferences: String? = null,
        onAttempt: (attempt: Int, maxAttempts: Int) -> Unit = { _, _ -> },
    ): WeeklyPlanDto = withContext(Dispatchers.IO) {
        val client = clientProvider.get()
        var violations = emptyList<String>()
        var bestPlan: WeeklyPlanDto? = null
        var lastError: Throwable? = null
        var useSchema = true

        for (attempt in 1..MAX_ATTEMPTS) {
            onAttempt(attempt, MAX_ATTEMPTS)
            val prompt = RecipePromptBuilder.userPrompt(weekStart, preferences, violations)
            try {
                val config = if (useSchema) schemaConfig else jsonOnlyConfig
                val response = client.async.models.generateContent(model, prompt, config).await()
                val text = response.text()
                    ?: throw AiGenerationException.InvalidResponse("leere Antwort")
                val plan = json.decodeFromString(WeeklyPlanDto.serializer(), text)

                if (WeeklyPlanValidator.structuralViolations(plan).isEmpty()) {
                    bestPlan = plan
                }
                violations = WeeklyPlanValidator.violations(plan)
                if (violations.isEmpty()) return@withContext plan
                Log.w(TAG, "Versuch $attempt verletzt ${violations.size} Regel(n): $violations")
            } catch (e: CancellationException) {
                throw e
            } catch (e: SerializationException) {
                lastError = e
                violations = listOf("Die Antwort war kein gültiges JSON gemäss Schema.")
            } catch (e: IllegalArgumentException) {
                lastError = e
                violations = listOf("Die Antwort entsprach nicht dem JSON-Schema.")
            } catch (e: Throwable) {
                val mapped = mapError(e)
                // Lehnt Gemini das Schema selbst ab (z. B. «too many states»), ohne Schema weiterversuchen.
                if (useSchema && isSchemaRejection(e)) {
                    Log.w(TAG, "Schema abgelehnt, wechsle auf JSON-Modus ohne Schema", e)
                    useSchema = false
                    lastError = mapped
                    violations = emptyList()
                } else {
                    throw mapped
                }
            }
        }

        // Fachliche Abweichungen (z. B. 47 statt 45 Minuten) sind nach allen Versuchen tolerierbar,
        // strukturelle Fehler nicht.
        bestPlan ?: throw AiGenerationException.InvalidResponse(
            violations.firstOrNull() ?: "unbekannter Fehler",
            lastError,
        )
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.8-flash"
        const val MAX_ATTEMPTS = 3
        private const val TAG = "GeminiRecipeService"

        /** Erkennt eine 400-Antwort, die sich auf das Response-Schema bezieht. */
        fun isSchemaRejection(error: Throwable): Boolean {
            val api = generateSequence(error) { it.cause }.filterIsInstance<ApiException>().firstOrNull()
                ?: return false
            val text = (api.message() ?: api.message ?: "").lowercase()
            return api.code() == 400 && ("schema" in text || "too many states" in text)
        }

        /** Übersetzt SDK- und Netzwerkfehler in [AiGenerationException]. */
        fun mapError(error: Throwable): AiGenerationException {
            val root = generateSequence(error) { it.cause }.firstOrNull {
                it is AiGenerationException || it is ApiException || it is IOException
            } ?: error
            return when (root) {
                is AiGenerationException -> root
                is ApiException -> AiGenerationException.Api(root.code(), root.message(), root)
                is IOException -> AiGenerationException.Network(root)
                else -> AiGenerationException.InvalidResponse(root.message ?: root.javaClass.simpleName, root)
            }
        }
    }
}
