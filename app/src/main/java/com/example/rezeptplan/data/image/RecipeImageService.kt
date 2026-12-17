package com.example.rezeptplan.data.image

import android.content.Context
import android.util.Log
import com.example.rezeptplan.data.remote.AiGenerationException
import com.example.rezeptplan.data.remote.GeminiClientProvider
import com.example.rezeptplan.data.remote.GeminiRecipeService
import com.example.rezeptplan.domain.model.Recipe
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.ImageConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Erzeugt Food-Fotos anhand von [Recipe.imagePrompt] und cached sie dauerhaft unter
 * `context.filesDir/recipe_images/<rezept-id>.<ext>`, damit sie offline verfügbar sind.
 *
 * Reihenfolge: zuerst [primaryModel] (Nano Banana 2.1); schlägt es fehl (z. B. im Tarif nicht
 * freigeschaltet), folgt das günstigere [fallbackModel]. Imagen 4 wurde im August 2026 abgeschaltet.
 */
class RecipeImageService(
    context: Context,
    private val clientProvider: GeminiClientProvider,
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
            generateImage(primaryModel, prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "$primaryModel fehlgeschlagen für ${recipe.id}, versuche $fallbackModel", e)
            try {
                generateImage(fallbackModel, prompt)
            } catch (e2: CancellationException) {
                throw e2
            } catch (e2: Throwable) {
                throw GeminiRecipeService.mapError(e2)
            }
        }
        writeAtomically(recipe.id, image).absolutePath
    }

    /** Löscht alle gecachten Bilder, die zu keinem der übergebenen Rezepte mehr gehören. */
    suspend fun deleteImagesExcept(keepRecipeIds: Set<String>) = withContext(Dispatchers.IO) {
        val keep = keepRecipeIds.map(::safeName).toSet()
        imageDir.listFiles()?.forEach { file ->
            if (file.nameWithoutExtension !in keep) file.delete()
        }
    }

    private suspend fun generateImage(model: String, prompt: String): GeneratedImageBytes {
        val config = GenerateContentConfig.builder()
            .responseModalities("IMAGE")
            .imageConfig(ImageConfig.builder().aspectRatio(ASPECT_RATIO).build())
            .build()
        val response = clientProvider.get().async.models
            .generateContent(model, prompt, config)
            .await()
        val blob = response.parts().orEmpty()
            .firstNotNullOfOrNull { part -> part.inlineData().orElse(null)?.takeIf { it.data().isPresent } }
            ?: throw AiGenerationException.NoImage("$model hat kein Bild geliefert")
        return GeneratedImageBytes(blob.data().get(), blob.mimeType().orElse("image/png"))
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
        return "$base. Professional food photography, plated dish for two, natural soft daylight, " +
            "shallow depth of field, appetizing, high detail, no text, no people, no hands."
    }

    private fun safeName(recipeId: String): String = recipeId.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private class GeneratedImageBytes(val bytes: ByteArray, val mimeType: String)

    companion object {
        const val DEFAULT_IMAGE_MODEL = "gemini-nano-banana-2.1"
        const val FALLBACK_IMAGE_MODEL = "gemini-3.1-flash-lite-image"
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
