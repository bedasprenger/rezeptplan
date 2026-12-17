package com.example.rezeptplan.data.local

import com.example.rezeptplan.data.local.entity.DayMenuEntity
import com.example.rezeptplan.data.local.entity.NutritionEmbedded
import com.example.rezeptplan.data.local.entity.RecipeEntity
import com.example.rezeptplan.data.local.entity.WeeklyPlanEntity
import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.NutritionInfo
import com.example.rezeptplan.domain.model.Recipe
import com.example.rezeptplan.domain.model.ShoppingCategory
import com.example.rezeptplan.domain.model.WeeklyPlan

fun RecipeEntity.toDomain() = Recipe(
    id = id,
    courseType = courseType,
    title = title,
    description = description,
    prepTimeMinutes = prepTimeMinutes,
    nutrition = NutritionInfo(
        caloriesKcal = nutrition.caloriesKcal,
        proteinGrams = nutrition.proteinGrams,
        carbsGrams = nutrition.carbsGrams,
        fatGrams = nutrition.fatGrams,
        fiberGrams = nutrition.fiberGrams,
        micronutrientHighlights = nutrition.micronutrientHighlights,
    ),
    ingredients = ingredients,
    steps = steps,
    imagePrompt = imagePrompt,
    localImagePath = localImagePath,
)

fun Recipe.toEntity(weekId: String, dayIndex: Int) = RecipeEntity(
    id = id,
    weekId = weekId,
    dayIndex = dayIndex,
    courseType = courseType,
    title = title,
    description = description,
    prepTimeMinutes = prepTimeMinutes,
    nutrition = NutritionEmbedded(
        caloriesKcal = nutrition.caloriesKcal,
        proteinGrams = nutrition.proteinGrams,
        carbsGrams = nutrition.carbsGrams,
        fatGrams = nutrition.fatGrams,
        fiberGrams = nutrition.fiberGrams,
        micronutrientHighlights = nutrition.micronutrientHighlights,
    ),
    ingredients = ingredients,
    steps = steps,
    imagePrompt = imagePrompt,
    localImagePath = localImagePath,
)

/**
 * Setzt einen Wochenplan aus den Room-Zeilen zusammen. Tage mit unvollständigen Gängen
 * werden ausgelassen (kann nur bei inkonsistenten Daten passieren).
 */
fun assembleWeeklyPlan(
    plan: WeeklyPlanEntity,
    days: List<DayMenuEntity>,
    recipes: List<RecipeEntity>,
    shoppingList: List<ShoppingCategory>,
): WeeklyPlan {
    val byDay = recipes.groupBy { it.dayIndex }
    val dayMenus = days.sortedBy { it.dayIndex }.mapNotNull { day ->
        val courses = byDay[day.dayIndex].orEmpty().associateBy { it.courseType }
        val starter = courses[CourseType.STARTER] ?: return@mapNotNull null
        val main = courses[CourseType.MAIN] ?: return@mapNotNull null
        val dessert = courses[CourseType.DESSERT] ?: return@mapNotNull null
        DayMenu(
            dayOfWeek = day.dayOfWeek,
            breakfast = courses[CourseType.BREAKFAST]?.toDomain(),
            starter = starter.toDomain(),
            mainCourse = main.toDomain(),
            dessert = dessert.toDomain(),
            totalPrepTimeMinutes = day.totalPrepTimeMinutes,
        )
    }
    return WeeklyPlan(
        weekId = plan.weekId,
        title = plan.title,
        days = dayMenus,
        shoppingList = shoppingList,
    )
}

fun WeeklyPlan.toEntities(createdAtMillis: Long): Triple<WeeklyPlanEntity, List<DayMenuEntity>, List<RecipeEntity>> {
    val planEntity = WeeklyPlanEntity(weekId = weekId, title = title, createdAtMillis = createdAtMillis)
    val dayEntities = days.mapIndexed { index, day ->
        DayMenuEntity(
            weekId = weekId,
            dayIndex = index,
            dayOfWeek = day.dayOfWeek,
            totalPrepTimeMinutes = day.totalPrepTimeMinutes,
        )
    }
    val recipeEntities = days.flatMapIndexed { index, day ->
        listOfNotNull(day.breakfast, day.starter, day.mainCourse, day.dessert).map { it.toEntity(weekId, index) }
    }
    return Triple(planEntity, dayEntities, recipeEntities)
}
