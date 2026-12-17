package com.example.rezeptplan.data.remote

import com.example.rezeptplan.domain.model.ShoppingCategoryType
import com.google.genai.types.Schema
import com.google.genai.types.Type

/**
 * Striktes JSON-Schema für Gemini Structured Outputs.
 * Gemini liefert damit garantiert genau die Felder, die [com.example.rezeptplan.data.remote.dto.WeeklyPlanDto] erwartet.
 */
object RecipeJsonSchema {

    val ALLOWED_UNITS = listOf("g", "ml", "Stück", "EL", "TL")

    const val MAX_STARTER_MINUTES = 10
    const val MAX_MAIN_MINUTES = 30
    const val MAX_DESSERT_MINUTES = 15
    const val MAX_TOTAL_MINUTES = 45

    val weeklyPlan: Schema by lazy {
        objectSchema(
            "title" to stringSchema("Kurzer, appetitlicher Titel für die Woche"),
            "days" to Schema.builder()
                .type(Type.Known.ARRAY)
                .description("Genau 7 Tage in der Reihenfolge Montag bis Sonntag")
                .minItems(7L)
                .maxItems(7L)
                .items(daySchema())
                .build(),
        )
    }

    private fun daySchema(): Schema = objectSchema(
        "dayOfWeek" to Schema.builder()
            .type(Type.Known.STRING)
            .enum_("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
            .build(),
        "mainProteinSource" to stringSchema("Hauptproteinquelle des Hauptgangs, z. B. Lachs, Linsen, Poulet"),
        "mainVegetable" to stringSchema("Hauptgemüse des Hauptgangs, z. B. Brokkoli"),
        "starter" to recipeSchema("Kleine, leichte Vorspeise", MAX_STARTER_MINUTES),
        "mainCourse" to recipeSchema("Nährstoffreicher, ausgewogener Hauptgang", MAX_MAIN_MINUTES),
        "dessert" to recipeSchema("Leichtes, zuckerreduziertes oder proteinreiches Dessert", MAX_DESSERT_MINUTES),
    )

    private fun recipeSchema(description: String, maxMinutes: Int): Schema = Schema.builder()
        .type(Type.Known.OBJECT)
        .description(description)
        .properties(
            mapOf(
                "title" to stringSchema("Rezepttitel auf Deutsch"),
                "description" to stringSchema("1–2 Sätze zum Gericht"),
                "prepTimeMinutes" to Schema.builder()
                    .type(Type.Known.INTEGER)
                    .description("Aktive Zubereitungszeit in Minuten")
                    .minimum(1.0)
                    .maximum(maxMinutes.toDouble())
                    .build(),
                "nutrition" to nutritionSchema(),
                "ingredients" to Schema.builder()
                    .type(Type.Known.ARRAY)
                    .description("Zutaten für 2 Personen")
                    .minItems(1L)
                    .items(ingredientSchema())
                    .build(),
                "steps" to Schema.builder()
                    .type(Type.Known.ARRAY)
                    .description("Zubereitungsschritte in sinnvoller Reihenfolge")
                    .minItems(1L)
                    .items(Schema.builder().type(Type.Known.STRING).build())
                    .build(),
                "imagePrompt" to stringSchema(
                    "Englischer Bildprompt für ein fotorealistisches Food-Foto des angerichteten Gerichts",
                ),
            ),
        )
        .required(RECIPE_FIELDS)
        .propertyOrdering(RECIPE_FIELDS)
        .build()

    private fun nutritionSchema(): Schema = objectSchema(
        "caloriesKcal" to Schema.builder().type(Type.Known.INTEGER).minimum(0.0)
            .description("Kalorien für beide Portionen zusammen").build(),
        "proteinGrams" to numberSchema("Protein in g (beide Portionen)"),
        "carbsGrams" to numberSchema("Kohlenhydrate in g (beide Portionen)"),
        "fatGrams" to numberSchema("Fett in g (beide Portionen)"),
    )

    private fun ingredientSchema(): Schema = objectSchema(
        "name" to stringSchema("Zutatenname im Singular/Grundform, z. B. Zwiebel, Spinat"),
        "amount" to numberSchema("Menge für 2 Personen"),
        "unit" to Schema.builder()
            .type(Type.Known.STRING)
            .enum_(ALLOWED_UNITS)
            .build(),
        "category" to Schema.builder()
            .type(Type.Known.STRING)
            .enum_(ShoppingCategoryType.entries.map { it.name })
            .build(),
    )

    private val RECIPE_FIELDS = listOf(
        "title", "description", "prepTimeMinutes", "nutrition", "ingredients", "steps", "imagePrompt",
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

    private fun stringSchema(description: String): Schema =
        Schema.builder().type(Type.Known.STRING).description(description).build()

    private fun numberSchema(description: String): Schema =
        Schema.builder().type(Type.Known.NUMBER).minimum(0.0).description(description).build()
}
