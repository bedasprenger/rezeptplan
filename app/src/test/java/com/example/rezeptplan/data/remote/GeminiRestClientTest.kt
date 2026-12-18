package com.example.rezeptplan.data.remote

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiRestClientTest {

    @Test
    fun `baut Request mit Schema und Systeminstruktion`() {
        val request = GeminiRestClient.buildRequest(
            userPrompt = "Plane",
            systemInstruction = "Regeln",
            responseMimeType = "application/json",
            responseSchema = RecipeJsonSchema.weeklyPlan,
        )
        assertEquals(
            "Regeln",
            request["systemInstruction"]!!.jsonObject["parts"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content,
        )
        val config = request["generationConfig"]!!.jsonObject
        assertEquals("application/json", config["responseMimeType"]!!.jsonPrimitive.content)
        assertEquals("OBJECT", config["responseSchema"]!!.jsonObject["type"]!!.jsonPrimitive.content)
    }

    @Test
    fun `baut Bild-Request mit Modalitaet und Seitenverhaeltnis`() {
        val config = GeminiRestClient.buildRequest(
            userPrompt = "Foto",
            responseModalities = listOf("IMAGE"),
            imageAspectRatio = "4:3",
            imageSize = "1K",
        )["generationConfig"]!!.jsonObject
        assertEquals("IMAGE", config["responseModalities"]!!.jsonArray[0].jsonPrimitive.content)
        assertEquals("4:3", config["imageConfig"]!!.jsonObject["aspectRatio"]!!.jsonPrimitive.content)
        assertEquals("1K", config["imageConfig"]!!.jsonObject["imageSize"]!!.jsonPrimitive.content)
    }

    @Test
    fun `liest Text ohne Thinking-Teile und Bilddaten`() {
        val body = """
            {"candidates":[{"content":{"parts":[
              {"text":"Überlegung","thought":true},
              {"text":"{\"a\":"},{"text":"1}"},
              {"inlineData":{"mimeType":"image/png","data":"AQID"}}
            ]},"finishReason":"STOP"}]}
        """.trimIndent()
        val response = GeminiRestClient.parseResponse(body)
        assertEquals("{\"a\":1}", response.text)
        assertEquals("image/png", response.firstImage!!.inlineMimeType)
        assertArrayEquals(byteArrayOf(1, 2, 3), response.firstImage!!.inlineData)
    }

    @Test(expected = AiGenerationException.InvalidResponse::class)
    fun `blockierte Anfrage wirft verstaendlichen Fehler`() {
        GeminiRestClient.parseResponse("""{"promptFeedback":{"blockReason":"SAFETY"}}""")
    }

    @Test
    fun `liest Fehlerantwort`() {
        val error = GeminiRestClient.parseError(
            400,
            """{"error":{"code":400,"message":"too many states","status":"INVALID_ARGUMENT"}}""",
        )
        assertEquals(400, error.code)
        assertEquals("INVALID_ARGUMENT", error.status)
        assertEquals("too many states", error.message)
        assertNull(GeminiRestClient.parseResponse("""{"candidates":[{"content":{"parts":[]}}]}""").text)
    }
}
