package com.example.rezeptplan.data.remote

import com.google.genai.types.Schema
import com.google.genai.types.Type

/**
 * JSON-Schema für Gemini Structured Outputs.
 *
 * Bewusst schlank gehalten: Gemini lehnt Schemas mit vielen Zustands-Constraints ab
 * («too many states for serving»). Deshalb enthält das Schema nur Struktur und Pflichtfelder,
 * aber keine Zahlengrenzen (minimum/maximum), Array-Längen (minItems/maxItems) oder Enums.
 * Diese Regeln stehen im Prompt und werden nach der Antwort vom [WeeklyPlanValidator] geprüft;
 * bei Verstössen fragt [GeminiRecipeService] mit konkretem Feedback erneut nach.
 */
object RecipeJsonSchema {

    val ALLOWED_UNITS = listOf("g", "ml", "Stück", "EL", "TL")

    const val MAX_STARTER_MINUTES = 10
    const val MAX_MAIN_MINUTES = 30
    const val MAX_DESSERT_MINUTES = 15
    const val MAX_TOTAL_MINUTES = 45

    val weeklyPlan: Schema by lazy {
        val recipe = recipeSchema()
        objectSchema(
            "title" to stringSchema(),
            "days" to arraySchema(
                objectSchema(
                    "dayOfWeek" to stringSchema(),
                    "mainProteinSource" to stringSchema(),
                    "mainVegetable" to stringSchema(),
                    "starter" to recipe,
                    "mainCourse" to recipe,
                    "dessert" to recipe,
                ),
            ),
        )
    }

    private fun recipeSchema(): Schema = objectSchema(
        "title" to stringSchema(),
        "description" to stringSchema(),
        "prepTimeMinutes" to Schema.builder().type(Type.Known.INTEGER).build(),
        "nutrition" to objectSchema(
            "caloriesKcal" to Schema.builder().type(Type.Known.INTEGER).build(),
            "proteinGrams" to numberSchema(),
            "carbsGrams" to numberSchema(),
            "fatGrams" to numberSchema(),
        ),
        "ingredients" to arraySchema(
            objectSchema(
                "name" to stringSchema(),
                "amount" to numberSchema(),
                "unit" to stringSchema(),
                "category" to stringSchema(),
            ),
        ),
        "steps" to arraySchema(stringSchema()),
        "imagePrompt" to stringSchema(),
    )

    private fun objectSchema(vararg properties: Pair<String, Schema>): Schema {
        val names = properties.map { it.first }
        return Schema.builder()
            .type(Type.Known.OBJECT)
            .properties(properties.toMap())
            .required(names)
            .propertyOrdering(names)
            .build()
    }

    private fun arraySchema(items: Schema): Schema =
        Schema.builder().type(Type.Known.ARRAY).items(items).build()

    private fun stringSchema(): Schema = Schema.builder().type(Type.Known.STRING).build()

    private fun numberSchema(): Schema = Schema.builder().type(Type.Known.NUMBER).build()
}
