package com.example.rezeptplan.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeJsonSchemaTest {

    @Test
    fun `Schema enthaelt alle Pflichtfelder`() {
        val json = RecipeJsonSchema.weeklyPlan.toString()
        listOf("days", "breakfast", "fiberGrams", "micronutrientHighlights", "starter", "mainCourse", "dessert", "ingredients", "steps", "imagePrompt", "mainProteinSource")
            .forEach { assertTrue("fehlt: $it", json.contains(it)) }
    }

    @Test
    fun `Schema verzichtet auf zustandsreiche Constraints`() {
        // Gemini lehnt sonst mit "too many states for serving" ab; Regeln prüft der Validator.
        val json = RecipeJsonSchema.weeklyPlan.toString()
        listOf("minimum", "maximum", "minItems", "maxItems", "enum", "format", "pattern")
            .forEach { assertFalse("unerwünscht: $it", json.contains("\"$it\"")) }
    }

    @Test
    fun `Prompt enthaelt Kernregeln und Korrekturen`() {
        val prompt = RecipePromptBuilder.userPrompt(
            java.time.LocalDate.of(2026, 12, 21),
            violations = listOf("Montag: Gesamtaufwand 50 Min."),
            previousTitles = listOf("Linsen-Dal", "Birchermüesli"),
        )
        assertTrue(prompt.contains("Linsen-Dal; Birchermüesli"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("höchstens 40 Wörter"))
        assertTrue(prompt.contains("21. Dezember 2026"))
        assertTrue(prompt.contains("Winter"))
        assertTrue(prompt.contains("Montag: Gesamtaufwand 50 Min."))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("2 Personen"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("45 Minuten"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("g, ml, Stück, EL, TL"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("SPICES_OILS"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("über 65"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("wenig Bewegung"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("Brunch"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("Vitamin-C"))
        assertTrue(RecipePromptBuilder.systemInstruction.contains("1500–2200 kcal pro Person und Tag"))
        assertTrue(RecipePromptBuilder.jsonShapeHint.contains("\"breakfast\""))
    }
}
