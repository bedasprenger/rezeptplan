package com.example.rezeptplan.data.remote

import com.google.genai.Client
import com.google.genai.types.HttpOptions

/**
 * Stellt den Google-Gen-AI-Client bereit. Der Schlüssel kommt ausschliesslich aus
 * `BuildConfig.GEMINI_API_KEY` (Umgebungsvariable bzw. local.properties beim Build).
 */
class GeminiClientProvider(private val apiKey: String) {

    @Volatile
    private var client: Client? = null

    val isConfigured: Boolean get() = apiKey.isNotBlank()

    fun get(): Client {
        if (!isConfigured) throw AiGenerationException.MissingApiKey()
        return client ?: synchronized(this) {
            client ?: Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder().timeout(REQUEST_TIMEOUT_MS).build())
                .build()
                .also { client = it }
        }
    }

    private companion object {
        /** Ein kompletter Wochenplan mit 21 Rezepten kann gut eine Minute dauern. */
        const val REQUEST_TIMEOUT_MS = 180_000
    }
}
