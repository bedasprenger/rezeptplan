package com.example.rezeptplan.data.image

import com.example.rezeptplan.data.remote.AiGenerationException
import com.example.rezeptplan.data.remote.GeminiApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RecipeImageServiceTest {

    @Test
    fun `kuerzt Bild-Prompts auf 40 Woerter`() {
        val long = (1..60).joinToString(" ") { "word$it" } + "."
        val limited = RecipeImageService.limitWords(long, RecipeImageService.MAX_PROMPT_WORDS)
        assertEquals(40, limited.split(" ").size)
        assertTrue(limited.endsWith("word40"))
        assertEquals("Lentil soup", RecipeImageService.limitWords("  Lentil   soup. ", 40))
    }

    @Test
    fun `wiederholt nur voruebergehende Fehler`() {
        assertTrue(RecipeImageService.isTransient(GeminiApiException(429, "RESOURCE_EXHAUSTED", "quota")))
        assertTrue(RecipeImageService.isTransient(GeminiApiException(503, "UNAVAILABLE", "overloaded")))
        assertTrue(RecipeImageService.isTransient(IOException("timeout")))
        assertFalse(RecipeImageService.isTransient(GeminiApiException(400, "INVALID_ARGUMENT", "bad")))
        assertFalse(RecipeImageService.isTransient(AiGenerationException.NoImage("kein Bild")))
    }

    @Test
    fun `fordert standardmaessig Flash Lite in 1K an`() {
        assertEquals("gemini-3.1-flash-lite-image", RecipeImageService.DEFAULT_IMAGE_MODEL)
        assertEquals("1K", RecipeImageService.IMAGE_SIZE)
    }
}
