package com.example.rezeptplan.data.remote

import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeJsonSchemaTest {

    @Test
    fun `Schema erzwingt 7 Tage, Einheiten und Kategorien`() {
        val json = RecipeJsonSchema.weeklyPlan.toJson()
        assertTrue(json, json.contains("\"minItems\":\"7\"") || json.contains("\"minItems\":7"))
        listOf("Stück", "EL", "TL", "PRODUCE", "SPICES_OILS", "Sonntag", "imagePrompt", "mainProteinSource")
            .forEach { assertTrue("fehlt: $it", json.contains(it)) }
    }

    @Test
    fun `Prompt enthaelt Kernregeln und Korrekturen`() {
        val prompt = RecipePromptBuilder.userPrompt(
            java.time.LocalDate.of(2026, 12, 21),
            violations = listOf("Montag: Gesamtaufwand 50 Min."),
        )
        assertTrue(prompt.contains("21. Dezember 2026"))
        assertTrue(prompt.contains("Winter"))
        assertTrue(prompt.contains("Montag: Gesamtaufwand 50 Min."))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("2 Personen"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("45 Minuten"))
    }
}
