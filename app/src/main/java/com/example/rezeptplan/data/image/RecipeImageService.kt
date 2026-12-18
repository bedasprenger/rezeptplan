package com.example.rezeptplan.data.image

import android.content.Context
import android.util.Log
import com.example.rezeptplan.data.remote.AiGenerationException
import com.example.rezeptplan.data.remote.GeminiApiException
import com.example.rezeptplan.data.remote.GeminiRestClient
import com.example.rezeptplan.data.remote.GeminiRecipeService
import com.example.rezeptplan.domain.model.Recipe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Erzeugt Food-Fotos anhand von [Recipe.imagePrompt] und cached sie dauerhaft unter
 * `context.filesDir/recipe_images/<rezept-id>.<ext>`, damit sie offline verfügbar sind.
 *
 * Reihenfolge: zuerst [primaryModel] (Flash Lite Image: schnell, fix 1K); schlägt es fehl, folgt
 * [fallbackModel] (Nano Banana 2.1). Beide kosten 0.0336 $ pro 1K-Bild; `imageSize = "1K"` verhindert
 * teurere 2K/4K-Abrechnungen. Vorübergehende Fehler (429, 5xx, Netzwerk) werden mit Backoff wiederholt.
 * Gespeichert wird als WebP (max. [ImageCompressor.MAX_WIDTH] px).
 */
class RecipeImageService(
    context: Context,
    private val client: GeminiRestClient,
    private val primaryModel: String = DEFAULT_IMAGE_MODEL,
    private val fallbackModel: String = FALLBACK_IMAGE_MODEL,
) {

    private val imageDir = File(context.applicationContext.filesDir, IMAGE_DIR_NAME)

    /** Bereits gecachtes Bild eines Rezepts oder `null`. */
    fun cachedImage(recipeId: String): File? =
        EXTENSIONS.values.distinct()
            .map { File(imageDir, "${safeName(recipeId)}.$it") }
            .firstOrNull { it.isFile && it.length() > 0 }

    /** Liefert den absoluten Pfad des (ggf. neu generierten) Rezeptbilds. */
    suspend fun getOrCreateImage(recipe: Recipe): String = withContext(Dispatchers.IO) {
        recipe.localImagePath
            ?.let(::File)
            ?.takeIf { it.isFile && it.length() > 0 }
            ?.let { return@withContext it.absolutePath }
        cachedImage(recipe.id)?.let { return@withContext it.absolutePath }

        val prompt = buildPrompt(recipe)
        val image = try {
            withRetry { generateImage(primaryModel, prompt) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "$primaryModel fehlgeschlagen für ${recipe.id}, versuche $fallbackModel", e)
            try {
                withRetry { generateImage(fallbackModel, prompt) }
            } catch (e2: CancellationException) {
                throw e2
            } catch (e2: Throwable) {
                throw GeminiRecipeService.mapError(e2)
            }
        }
        val webp = ImageCompressor.toWebp(image.bytes)
        val stored = if (webp != null) GeneratedImageBytes(webp, "image/webp") else image
        writeAtomically(recipe.id, stored).absolutePath
    }

    /** Wiederholt vorübergehende Fehler (Rate-Limit, Serverfehler, Netzwerk) mit exponentiellem Backoff. */
    private suspend fun <T> withRetry(block: suspend () -> T): T {
        var delayMs = INITIAL_RETRY_DELAY_MS
        repeat(MAX_RETRIES) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (!isTransient(e)) throw e
                Log.w(TAG, "Vorübergehender Fehler, neuer Versuch in $delayMs ms", e)
                delay(delayMs)
                delayMs *= 2
            }
        }
        return block()
    }

    /** Löscht alle gecachten Bilder, die zu keinem der übergebenen Rezepte mehr gehören. */
    suspend fun deleteImagesExcept(keepRecipeIds: Set<String>) = withContext(Dispatchers.IO) {
        val keep = keepRecipeIds.map(::safeName).toSet()
        imageDir.listFiles()?.forEach { file ->
            if (file.nameWithoutExtension !in keep) file.delete()
        }
    }

    private suspend fun generateImage(model: String, prompt: String): GeneratedImageBytes {
        val request = GeminiRestClient.buildRequest(
            userPrompt = prompt,
            responseModalities = listOf("IMAGE"),
            imageAspectRatio = ASPECT_RATIO,
            imageSize = IMAGE_SIZE,
        )
        val image = client.generateContent(model, request).firstImage
            ?: throw AiGenerationException.NoImage("$model hat kein Bild geliefert")
        return GeneratedImageBytes(image.inlineData!!, image.inlineMimeType ?: "image/png")
    }

    private fun writeAtomically(recipeId: String, image: GeneratedImageBytes): File {
        if (!imageDir.exists()) imageDir.mkdirs()
        val extension = EXTENSIONS[image.mimeType.lowercase()] ?: "img"
        val target = File(imageDir, "${safeName(recipeId)}.$extension")
        val temp = File(imageDir, "${target.name}.tmp")
        temp.writeBytes(image.bytes)
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return target
    }

    private fun buildPrompt(recipe: Recipe): String {
        val base = recipe.imagePrompt.ifBlank { "${recipe.title}: ${recipe.description}" }
        return "${limitWords(base, MAX_PROMPT_WORDS)}. Food photography, natural daylight, no text, no people."
    }

    private fun safeName(recipeId: String): String = recipeId.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private class GeneratedImageBytes(val bytes: ByteArray, val mimeType: String)

    companion object {
        /** Kürzt einen Prompt auf höchstens [max] Wörter. */
        fun limitWords(text: String, max: Int): String =
            text.trim().split(Regex("\\s+")).take(max).joinToString(" ").trimEnd('.', ',', ';')

        /** 429 (Rate-Limit), 5xx und Netzwerkfehler sind vorübergehend. */
        fun isTransient(error: Throwable): Boolean =
            generateSequence(error) { it.cause }.any { cause ->
                (cause is GeminiApiException && (cause.code == 429 || cause.code >= 500)) ||
                    cause is java.io.IOException
            }

        /** Austauschbar über den Konstruktor (siehe AppContainer). */
        const val DEFAULT_IMAGE_MODEL = "gemini-3.1-flash-lite-image"
        const val FALLBACK_IMAGE_MODEL = "gemini-nano-banana-2.1"
        const val IMAGE_SIZE = "1K"
        const val MAX_PROMPT_WORDS = 40
        private const val MAX_RETRIES = 3
        private const val INITIAL_RETRY_DELAY_MS = 2_000L
        private const val IMAGE_DIR_NAME = "recipe_images"
        private const val ASPECT_RATIO = "4:3"
        private const val TAG = "RecipeImageService"

        private val EXTENSIONS = mapOf(
            "image/jpeg" to "jpg",
            "image/jpg" to "jpg",
            "image/png" to "png",
            "image/webp" to "webp",
        )
    }
}
