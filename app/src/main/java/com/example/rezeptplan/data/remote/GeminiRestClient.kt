package com.example.rezeptplan.data.remote

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.ByteString.Companion.decodeBase64
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Schlanker Client für die Gemini-REST-API (`generateContent`) auf Basis von OkHttp.
 *
 * Ersetzt das Google-Gen-AI-Java-SDK, das Java-Funktionen (`invokedynamic`/`BootstrapMethodError`)
 * voraussetzt, die es erst ab Android 8 gibt. So läuft die App auch auf Android 7.0.
 * Der Schlüssel stammt ausschliesslich aus `BuildConfig.GEMINI_API_KEY`.
 */
class GeminiRestClient(
    private val apiKey: String,
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val baseUrl: String = BASE_URL,
) {

    val isConfigured: Boolean get() = apiKey.isNotBlank()

    /** Ruft `models/{model}:generateContent` auf und liefert die Teile des ersten Kandidaten. */
    suspend fun generateContent(model: String, request: JsonObject): GeminiResponse {
        if (!isConfigured) throw AiGenerationException.MissingApiKey()
        val httpRequest = Request.Builder()
            .url("$baseUrl/models/$model:generateContent")
            .header("x-goog-api-key", apiKey)
            .post(request.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val body = httpClient.newCall(httpRequest).await().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) throw parseError(response.code, text)
            text
        }
        return parseResponse(body)
    }

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val json = Json { ignoreUnknownKeys = true }

        /** Ein kompletter Wochenplan mit 21 Rezepten kann gut eine Minute dauern. */
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .callTimeout(240, TimeUnit.SECONDS)
            .build()

        /**
         * Baut den Request-Body für `generateContent`.
         *
         * @param responseSchema JSON-Schema für Structured Outputs (optional).
         * @param responseModalities z. B. `listOf("IMAGE")` für Bildmodelle.
         */
        fun buildRequest(
            userPrompt: String,
            systemInstruction: String? = null,
            responseMimeType: String? = null,
            responseSchema: JsonObject? = null,
            responseModalities: List<String>? = null,
            imageAspectRatio: String? = null,
            imageSize: String? = null,
        ): JsonObject = buildJsonObject {
            if (systemInstruction != null) {
                putJsonObject("systemInstruction") {
                    putJsonArray("parts") { add(buildJsonObject { put("text", systemInstruction) }) }
                }
            }
            putJsonArray("contents") {
                add(
                    buildJsonObject {
                        put("role", "user")
                        putJsonArray("parts") { add(buildJsonObject { put("text", userPrompt) }) }
                    },
                )
            }
            putJsonObject("generationConfig") {
                if (responseMimeType != null) put("responseMimeType", responseMimeType)
                if (responseSchema != null) put("responseSchema", responseSchema)
                if (responseModalities != null) {
                    put("responseModalities", buildJsonArray { responseModalities.forEach { add(JsonPrimitive(it)) } })
                }
                if (imageAspectRatio != null || imageSize != null) {
                    putJsonObject("imageConfig") {
                        if (imageAspectRatio != null) put("aspectRatio", imageAspectRatio)
                        if (imageSize != null) put("imageSize", imageSize)
                    }
                }
            }
        }

        /** Liest Text- und Bildteile aus der Antwort. */
        fun parseResponse(body: String): GeminiResponse {
            val root = json.parseToJsonElement(body).jsonObject
            val candidate = (root["candidates"] as? JsonArray)?.firstOrNull()?.jsonObject
            if (candidate == null) {
                val reason = root["promptFeedback"]?.jsonObject?.get("blockReason")?.jsonPrimitive?.contentOrNull
                throw AiGenerationException.InvalidResponse(
                    if (reason != null) "Anfrage blockiert: $reason" else "keine Antwort von Gemini",
                )
            }
            val parts = candidate["content"]?.jsonObject?.get("parts")?.jsonArray.orEmpty()
                .map { it.jsonObject }
                .map { part ->
                    val inline = (part["inlineData"] ?: part["inline_data"])?.jsonObject
                    GeminiPart(
                        text = part["text"]?.jsonPrimitive?.contentOrNull,
                        isThought = part["thought"]?.jsonPrimitive?.contentOrNull == "true",
                        inlineMimeType = (inline?.get("mimeType") ?: inline?.get("mime_type"))?.jsonPrimitive?.contentOrNull,
                        inlineData = inline?.get("data")?.jsonPrimitive?.contentOrNull?.decodeBase64()?.toByteArray(),
                    )
                }
            val finishReason = candidate["finishReason"]?.jsonPrimitive?.contentOrNull
            return GeminiResponse(parts, finishReason)
        }

        /** Übersetzt eine Fehlerantwort (`{"error":{"code","message","status"}}`). */
        fun parseError(httpCode: Int, body: String): GeminiApiException {
            val error = runCatching { json.parseToJsonElement(body).jsonObject["error"]?.jsonObject }.getOrNull()
            return GeminiApiException(
                code = error?.get("code")?.jsonPrimitive?.intOrNull ?: httpCode,
                status = error?.get("status")?.jsonPrimitive?.contentOrNull,
                message = error?.get("message")?.jsonPrimitive?.contentOrNull ?: body.take(300),
            )
        }

        private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { cancel() }
            enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) {
                        continuation.resume(response)
                    }

                    override fun onFailure(call: Call, e: IOException) {
                        if (!continuation.isCancelled) continuation.resumeWithException(e)
                    }
                },
            )
        }

        private fun JsonArray?.orEmpty(): List<JsonElement> = this ?: emptyList()
    }
}

/** Antwort von `generateContent`: alle Teile des ersten Kandidaten. */
data class GeminiResponse(
    val parts: List<GeminiPart>,
    val finishReason: String? = null,
) {
    /** Zusammengesetzter Antworttext (ohne «Thinking»-Teile). */
    val text: String?
        get() = parts.filter { !it.isThought }.mapNotNull { it.text }.joinToString("").ifBlank { null }

    /** Erstes Bild der Antwort. */
    val firstImage: GeminiPart?
        get() = parts.firstOrNull { it.inlineData != null && it.inlineData.isNotEmpty() }
}

class GeminiPart(
    val text: String?,
    val isThought: Boolean = false,
    val inlineMimeType: String? = null,
    val inlineData: ByteArray? = null,
)

/** HTTP-Fehler der Gemini-API. */
class GeminiApiException(
    val code: Int,
    val status: String?,
    override val message: String,
) : Exception("Gemini $code ${status.orEmpty()}: $message")
