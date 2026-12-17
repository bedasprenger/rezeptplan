package com.example.rezeptplan.data.remote

import com.example.rezeptplan.data.remote.dto.DayMenuDto
import com.example.rezeptplan.data.remote.dto.IngredientDto
import com.example.rezeptplan.data.remote.dto.NutritionDto
import com.example.rezeptplan.data.remote.dto.RecipeDto
import com.example.rezeptplan.data.remote.dto.WeeklyPlanDto

/** Testdaten: ein regelkonformer Wochenplan. */
object TestPlans {

    private val proteins = listOf("Lachs", "Linsen", "Poulet", "Tofu", "Eier", "Kichererbsen", "Rindfleisch")
    private val vegetables = listOf("Brokkoli", "Lauch", "Rüebli", "Spinat", "Kürbis", "Fenchel", "Rosenkohl")

    /** Standard-Nährwerte (beide Portionen): 3 Gänge ergeben 600 kcal, 30 g Protein, 12 g Ballaststoffe p. P. */
    val dinnerCourseNutrition = NutritionDto(
        caloriesKcal = 400, proteinGrams = 20.0, carbsGrams = 40.0, fatGrams = 12.0, fiberGrams = 8.0,
        micronutrientHighlights = listOf("Vitamin C"),
    )

    /** Frühstück (beide Portionen): 350 kcal, 16 g Protein, 7 g Ballaststoffe p. P. */
    val breakfastNutrition = NutritionDto(
        caloriesKcal = 700, proteinGrams = 32.0, carbsGrams = 80.0, fatGrams = 20.0, fiberGrams = 14.0,
        micronutrientHighlights = listOf("Reich an Kalzium"),
    )

    fun recipe(
        title: String,
        minutes: Int,
        vararg ingredients: IngredientDto,
        nutrition: NutritionDto = dinnerCourseNutrition,
    ) = RecipeDto(
        title = title,
        description = "Beschreibung $title",
        prepTimeMinutes = minutes,
        nutrition = nutrition,
        ingredients = ingredients.toList().ifEmpty { listOf(IngredientDto("Salz", 1.0, "TL", "SPICES_OILS")) },
        steps = listOf("Schritt 1", "Schritt 2"),
        imagePrompt = "A plate of $title",
    )

    fun validPlan(): WeeklyPlanDto = WeeklyPlanDto(
        title = "Winterwoche",
        days = WeeklyPlanValidator.WEEK_DAYS.mapIndexed { index, day ->
            DayMenuDto(
                dayOfWeek = day,
                mainProteinSource = proteins[index],
                mainVegetable = vegetables[index],
                breakfast = recipe(
                    "Frühstück $index",
                    7,
                    IngredientDto("Joghurt nature", 360.0, "g", "DAIRY_EGGS"),
                    IngredientDto("Haferflocken", 80.0, "g", "PANTRY"),
                    nutrition = breakfastNutrition,
                ),
                starter = recipe("Vorspeise $index", 8, IngredientDto("Nüsslisalat", 60.0, "g", "PRODUCE")),
                mainCourse = recipe(
                    "Hauptgang $index",
                    25,
                    IngredientDto(vegetables[index], 300.0, "g", "PRODUCE"),
                    IngredientDto("Olivenöl", 1.0, "EL", "SPICES_OILS"),
                ),
                dessert = recipe("Dessert $index", 10, IngredientDto("Joghurt nature", 180.0, "g", "DAIRY_EGGS")),
            )
        },
    )
}
