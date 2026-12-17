package com.example.rezeptplan.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiRecipeServiceTest {

    @Test
    fun `erkennt abgelehntes Schema auch verpackt`() {
        val api = GeminiApiException(
            400,
            "INVALID_ARGUMENT",
            "The specified schema produces a constraint that has too many states for serving.",
        )
        assertTrue(GeminiRecipeService.isSchemaRejection(RuntimeException(api)))
    }

    @Test
    fun `andere Fehler sind keine Schema-Ablehnung`() {
        assertFalse(GeminiRecipeService.isSchemaRejection(GeminiApiException(429, "RESOURCE_EXHAUSTED", "quota")))
        assertFalse(GeminiRecipeService.isSchemaRejection(GeminiApiException(400, "INVALID_ARGUMENT", "API key not valid")))
        assertFalse(GeminiRecipeService.isSchemaRejection(IllegalStateException("x")))
    }

    @Test
    fun `uebersetzt API-Fehler in verstaendliche Meldungen`() {
        val quota = GeminiRecipeService.mapError(GeminiApiException(429, "RESOURCE_EXHAUSTED", "quota"))
        assertTrue(quota.userMessage.contains("Kontingent"))
        val network = GeminiRecipeService.mapError(java.io.IOException("timeout"))
        assertTrue(network is AiGenerationException.Network)
    }
}
