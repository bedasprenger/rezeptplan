package com.example.rezeptplan.data.image

import android.content.Context
import android.util.Log
import com.example.rezeptplan.data.remote.AiGenerationException
import com.example.rezeptplan.data.remote.GeminiClientProvider
import com.example.rezeptplan.data.remote.GeminiRecipeService
import com.example.rezeptplan.domain.model.Recipe
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.GenerateImagesConfig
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
 * Reihenfolge: zuerst die Gemini-Bildgenerierung ([geminiImageModel], vom SDK empfohlen);
 * schlägt sie fehl (z. B. Modell im Tarif nicht freigeschaltet), folgt Imagen ([imagenModel]).
 */
class RecipeImageService(
    context: Context,
    private val clientProvider: GeminiClientProvider,
    private val imagenModel: String = DEFAULT_IMAGEN_MODEL,
    private val geminiImageModel: String = DEFAULT_GEMINI_IMAGE_MODEL,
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
            generateWithGemini(prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "Gemini-Bildmodell fehlgeschlagen für ${recipe.id}, versuche Imagen", e)
            try {
                generateWithImagen(prompt)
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

    /** Imagen-API; im SDK als veraltet markiert, dient nur noch als Fallback. */
    @Suppress("DEPRECATION")
    private suspend fun generateWithImagen(prompt: String): GeneratedImageBytes {
        val config = GenerateImagesConfig.builder()
            .numberOfImages(1)
            .aspectRatio(ASPECT_RATIO)
            .outputMimeType("image/jpeg")
            .build()
        val response = clientProvider.get().async.models
            .generateImages(imagenModel, prompt, config)
            .await()
        val image = response.generatedImages().orElse(emptyList())
            .firstNotNullOfOrNull { it.image().orElse(null) }
            ?: throw AiGenerationException.NoImage("Imagen hat kein Bild geliefert")
        val bytes = image.imageBytes().orElse(null)
            ?: throw AiGenerationException.NoImage("Imagen-Antwort ohne Bilddaten")
        return GeneratedImageBytes(bytes, image.mimeType().orElse("image/jpeg"))
    }

    private suspend fun generateWithGemini(prompt: String): GeneratedImageBytes {
        val config = GenerateContentConfig.builder()
            .responseModalities("IMAGE")
            .imageConfig(ImageConfig.builder().aspectRatio(ASPECT_RATIO).build())
            .build()
        val response = clientProvider.get().async.models
            .generateContent(geminiImageModel, prompt, config)
            .await()
        val blob = response.parts().orEmpty()
            .firstNotNullOfOrNull { part -> part.inlineData().orElse(null)?.takeIf { it.data().isPresent } }
            ?: throw AiGenerationException.NoImage("Gemini hat kein Bild geliefert")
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
        const val DEFAULT_IMAGEN_MODEL = "imagen-4.0-generate-001"
        const val DEFAULT_GEMINI_IMAGE_MODEL = "gemini-2.5-flash-image"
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
