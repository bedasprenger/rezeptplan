package com.example.rezeptplan.data.remote

import com.google.genai.errors.ApiException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CompletionException

class GeminiRecipeServiceTest {

    @Test
    fun `erkennt abgelehntes Schema auch verpackt in CompletionException`() {
        val api = ApiException(
            400,
            "INVALID_ARGUMENT",
            "The specified schema produces a constraint that has too many states for serving.",
        )
        assertTrue(GeminiRecipeService.isSchemaRejection(CompletionException(api)))
    }

    @Test
    fun `andere Fehler sind keine Schema-Ablehnung`() {
        assertFalse(GeminiRecipeService.isSchemaRejection(ApiException(429, "RESOURCE_EXHAUSTED", "quota")))
        assertFalse(GeminiRecipeService.isSchemaRejection(ApiException(400, "INVALID_ARGUMENT", "API key not valid")))
        assertFalse(GeminiRecipeService.isSchemaRejection(IllegalStateException("x")))
    }
}
