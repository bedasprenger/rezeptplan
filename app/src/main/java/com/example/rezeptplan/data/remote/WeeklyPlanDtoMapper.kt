package com.example.rezeptplan.data.remote

import com.example.rezeptplan.data.remote.dto.IngredientDto
import com.example.rezeptplan.data.remote.dto.RecipeDto
import com.example.rezeptplan.data.remote.dto.WeeklyPlanDto
import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.Ingredient
import com.example.rezeptplan.domain.model.NutritionInfo
import com.example.rezeptplan.domain.model.Recipe
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import com.example.rezeptplan.domain.model.WeeklyPlan
import com.example.rezeptplan.domain.usecase.ShoppingListConsolidator

/** Wandelt die Gemini-Antwort in das Domain-Model um. */
class WeeklyPlanDtoMapper(
    private val consolidator: ShoppingListConsolidator,
) {

    /**
     * @param generationId eindeutiges Kürzel pro Generierung, damit Rezept-IDs (und damit
     *   gecachte Bilddateien) bei einer Neugenerierung derselben Woche nicht kollidieren.
     */
    fun toDomain(dto: WeeklyPlanDto, weekId: String, generationId: String): WeeklyPlan {
        val days = dto.days.take(7).mapIndexed { index, day ->
            val breakfast = day.breakfast?.toDomain(
                recipeId(weekId, generationId, index, CourseType.BREAKFAST),
                CourseType.BREAKFAST,
            )
            val starter = day.starter.toDomain(recipeId(weekId, generationId, index, CourseType.STARTER), CourseType.STARTER)
            val main = day.mainCourse.toDomain(recipeId(weekId, generationId, index, CourseType.MAIN), CourseType.MAIN)
            val dessert = day.dessert.toDomain(recipeId(weekId, generationId, index, CourseType.DESSERT), CourseType.DESSERT)
            DayMenu(
                // Wochentag immer aus der Position ableiten (robust gegenüber KI-Abweichungen).
                dayOfWeek = WeeklyPlanValidator.WEEK_DAYS[index],
                breakfast = breakfast,
                starter = starter,
                mainCourse = main,
                dessert = dessert,
                // Nur das Abendessen (Frühstück zählt nicht zum 45-Minuten-Aufwand).
                totalPrepTimeMinutes = starter.prepTimeMinutes + main.prepTimeMinutes + dessert.prepTimeMinutes,
            )
        }
        return WeeklyPlan(
            weekId = weekId,
            title = dto.title.trim(),
            days = days,
            shoppingList = consolidator(days),
        )
    }

    private fun RecipeDto.toDomain(id: String, courseType: CourseType) = Recipe(
        id = id,
        courseType = courseType,
        title = title.trim(),
        description = description.trim(),
        prepTimeMinutes = prepTimeMinutes.coerceAtLeast(1),
        nutrition = NutritionInfo(
            caloriesKcal = nutrition.caloriesKcal.coerceAtLeast(0),
            proteinGrams = nutrition.proteinGrams.coerceAtLeast(0.0),
            carbsGrams = nutrition.carbsGrams.coerceAtLeast(0.0),
            fatGrams = nutrition.fatGrams.coerceAtLeast(0.0),
            fiberGrams = nutrition.fiberGrams.coerceAtLeast(0.0),
            micronutrientHighlights = nutrition.micronutrientHighlights
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_HIGHLIGHTS),
        ),
        ingredients = ingredients.map { it.toDomain() },
        steps = steps.map { it.trim() }.filter { it.isNotEmpty() },
        imagePrompt = imagePrompt.trim(),
        localImagePath = null,
    )

    private fun IngredientDto.toDomain(): Ingredient {
        val normalized = ShoppingListConsolidator.normalizeUnit(unit)
        return Ingredient(
            name = name.trim(),
            amount = amount * normalized.factor,
            unit = normalized.unit,
            category = ShoppingCategoryType.entries.firstOrNull { it.name == category }
                ?: ShoppingCategoryType.OTHER,
        )
    }

    private fun recipeId(weekId: String, generationId: String, dayIndex: Int, courseType: CourseType) =
        "$weekId-$generationId-d$dayIndex-${courseType.name.lowercase()}"

    private companion object {
        const val MAX_HIGHLIGHTS = 4
    }
}
