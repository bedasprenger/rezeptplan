package com.example.rezeptplan.data.remote

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * JSON-Schema (OpenAPI-Teilmenge der Gemini-API) für Structured Outputs.
 *
 * Bewusst schlank gehalten: Gemini lehnt Schemas mit vielen Zustands-Constraints ab
 * («too many states for serving»). Deshalb enthält das Schema nur Struktur und Pflichtfelder,
 * aber keine Zahlengrenzen (minimum/maximum), Array-Längen (minItems/maxItems) oder Enums.
 * Diese Regeln stehen im Prompt und werden nach der Antwort vom [WeeklyPlanValidator] geprüft;
 * bei Verstössen fragt [GeminiRecipeService] mit konkretem Feedback erneut nach.
 */
object RecipeJsonSchema {

    val ALLOWED_UNITS = listOf("g", "ml", "Stück", "EL", "TL")

    const val MAX_BREAKFAST_MINUTES = 10
    const val MAX_STARTER_MINUTES = 10
    const val MAX_MAIN_MINUTES = 30
    const val MAX_DESSERT_MINUTES = 15
    const val MAX_TOTAL_MINUTES = 45

    val weeklyPlan: JsonObject by lazy {
        val recipe = recipeSchema()
        objectSchema(
            "title" to stringSchema(),
            "days" to arraySchema(
                objectSchema(
                    "dayOfWeek" to stringSchema(),
                    "mainProteinSource" to stringSchema(),
                    "mainVegetable" to stringSchema(),
                    "breakfast" to recipe,
                    "starter" to recipe,
                    "mainCourse" to recipe,
                    "dessert" to recipe,
                ),
            ),
        )
    }

    private fun recipeSchema(): JsonObject = objectSchema(
        "title" to stringSchema(),
        "description" to stringSchema(),
        "prepTimeMinutes" to typeSchema("INTEGER"),
        "nutrition" to objectSchema(
            "caloriesKcal" to typeSchema("INTEGER"),
            "proteinGrams" to typeSchema("NUMBER"),
            "carbsGrams" to typeSchema("NUMBER"),
            "fatGrams" to typeSchema("NUMBER"),
            "fiberGrams" to typeSchema("NUMBER"),
            "micronutrientHighlights" to arraySchema(stringSchema()),
        ),
        "ingredients" to arraySchema(
            objectSchema(
                "name" to stringSchema(),
                "amount" to typeSchema("NUMBER"),
                "unit" to stringSchema(),
                "category" to stringSchema(),
            ),
        ),
        "steps" to arraySchema(stringSchema()),
        "imagePrompt" to stringSchema(),
    )

    private fun objectSchema(vararg properties: Pair<String, JsonObject>): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        put("properties", JsonObject(properties.toMap()))
        val names = buildJsonArray { properties.forEach { add(JsonPrimitive(it.first)) } }
        put("required", names)
        put("propertyOrdering", names)
    }

    private fun arraySchema(items: JsonObject): JsonObject = buildJsonObject {
        put("type", "ARRAY")
        put("items", items)
    }

    private fun stringSchema(): JsonObject = typeSchema("STRING")

    private fun typeSchema(type: String): JsonObject = buildJsonObject { put("type", type) }
}
