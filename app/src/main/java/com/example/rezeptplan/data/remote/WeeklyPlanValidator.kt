package com.example.rezeptplan.data.remote

import com.example.rezeptplan.data.remote.dto.DayMenuDto
import com.example.rezeptplan.data.remote.dto.RecipeDto
import com.example.rezeptplan.data.remote.dto.WeeklyPlanDto
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Prüft einen KI-Wochenplan gegen die fachlichen Regeln des Skills.
 * Die Meldungen werden bei einem erneuten Versuch an Gemini zurückgegeben.
 */
object WeeklyPlanValidator {

    val WEEK_DAYS = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")

    /** Strukturelle Fehler machen den Plan unbrauchbar. */
    fun structuralViolations(plan: WeeklyPlanDto): List<String> = buildList {
        if (plan.days.size != 7) add("Der Plan muss genau 7 Tage enthalten (geliefert: ${plan.days.size}).")
        plan.days.forEachIndexed { index, day ->
            coursesOf(day).forEach { recipe ->
                if (recipe.title.isBlank()) add("${dayName(index)}: Ein Gang hat keinen Titel.")
                if (recipe.ingredients.isEmpty()) add("${dayName(index)}, ${recipe.title}: keine Zutaten.")
                if (recipe.steps.isEmpty()) add("${dayName(index)}, ${recipe.title}: keine Zubereitungsschritte.")
            }
        }
    }

    /** Alle Regelverletzungen (strukturell und fachlich). */
    fun violations(plan: WeeklyPlanDto, previousTitles: Collection<String> = emptyList()): List<String> = buildList {
        addAll(structuralViolations(plan))
        addAll(repetitionViolations(plan, previousTitles))

        plan.days.forEachIndexed { index, day ->
            val name = dayName(index)
            if (day.starter.prepTimeMinutes > RecipeJsonSchema.MAX_STARTER_MINUTES) {
                add("$name: Vorspeise dauert ${day.starter.prepTimeMinutes} Min. (max. ${RecipeJsonSchema.MAX_STARTER_MINUTES}).")
            }
            if (day.mainCourse.prepTimeMinutes > RecipeJsonSchema.MAX_MAIN_MINUTES) {
                add("$name: Hauptgang dauert ${day.mainCourse.prepTimeMinutes} Min. (max. ${RecipeJsonSchema.MAX_MAIN_MINUTES}).")
            }
            val total = totalMinutes(day)
            if (total > RecipeJsonSchema.MAX_TOTAL_MINUTES) {
                add("$name: Gesamtaufwand $total Min. (max. ${RecipeJsonSchema.MAX_TOTAL_MINUTES}).")
            }
            // Fehlendes Brunch ist kein Strukturfehler: Notfalls bleibt der Abendplan nutzbar.
            if (day.breakfast == null) add("$name: Der Brunch fehlt.")
            day.breakfast?.let { breakfast ->
                if (breakfast.prepTimeMinutes > RecipeJsonSchema.MAX_BREAKFAST_MINUTES) {
                    add("$name: Brunch dauert ${breakfast.prepTimeMinutes} Min. (max. ${RecipeJsonSchema.MAX_BREAKFAST_MINUTES}).")
                }
                addAll(
                    nutritionViolations(
                        label = "$name, Brunch",
                        recipes = listOf(breakfast),
                        kcalRange = NutritionTargets.BREAKFAST_KCAL,
                        minProtein = NutritionTargets.BREAKFAST_MIN_PROTEIN,
                        minFiber = NutritionTargets.BREAKFAST_MIN_FIBER,
                    ),
                )
            }
            addAll(
                nutritionViolations(
                    label = "$name, Abendessen",
                    recipes = listOf(day.starter, day.mainCourse, day.dessert),
                    kcalRange = NutritionTargets.DINNER_KCAL,
                    minProtein = NutritionTargets.DINNER_MIN_PROTEIN,
                    minFiber = NutritionTargets.DINNER_MIN_FIBER,
                ),
            )
            coursesOf(day).forEach { addAll(ingredientViolations(name, it)) }
        }

        plan.days.zipWithNext().forEachIndexed { index, (today, tomorrow) ->
            val pair = "${dayName(index)}/${dayName(index + 1)}"
            if (same(today.mainProteinSource, tomorrow.mainProteinSource)) {
                add("$pair: Hauptproteinquelle \"${tomorrow.mainProteinSource}\" wiederholt sich an aufeinanderfolgenden Tagen.")
            }
            if (same(today.mainVegetable, tomorrow.mainVegetable)) {
                add("$pair: Hauptgemüse \"${tomorrow.mainVegetable}\" wiederholt sich an aufeinanderfolgenden Tagen.")
            }
        }
    }

    /** Meldet Gerichte, die es in früheren Wochen schon gab (Titelvergleich ohne Gross-/Kleinschreibung). */
    fun repetitionViolations(plan: WeeklyPlanDto, previousTitles: Collection<String>): List<String> {
        if (previousTitles.isEmpty()) return emptyList()
        val known = previousTitles.map(::normalizeTitle).toSet()
        return plan.days.flatMapIndexed { index, day ->
            coursesOf(day)
                .filter { normalizeTitle(it.title) in known }
                .map { "${dayName(index)}: \"${it.title.trim()}\" gab es in einer früheren Woche schon." }
        }
    }

    fun normalizeTitle(title: String): String =
        title.trim().lowercase(Locale.GERMAN).replace(Regex("\\s+"), " ")

    /** Alle vorhandenen Gänge eines Tages inkl. Brunch. */
    fun coursesOf(day: DayMenuDto): List<RecipeDto> =
        listOfNotNull(day.breakfast, day.starter, day.mainCourse, day.dessert)

    /**
     * Prüft Energie, Protein und Ballaststoffe pro Person. Gemeldet wird nur eine deutliche
     * Abweichung (Toleranz), weil KI-Nährwerte Schätzungen sind und jeder Neuversuch API-Kontingent kostet.
     */
    private fun nutritionViolations(
        label: String,
        recipes: List<RecipeDto>,
        kcalRange: IntRange,
        minProtein: Double,
        minFiber: Double,
    ): List<String> = buildList {
        val persons = NutritionTargets.PERSONS
        val tolerance = NutritionTargets.KCAL_TOLERANCE
        val kcal = recipes.sumOf { it.nutrition.caloriesKcal } / persons
        val protein = recipes.sumOf { it.nutrition.proteinGrams } / persons
        val fiber = recipes.sumOf { it.nutrition.fiberGrams } / persons
        if (kcal < kcalRange.first * (1 - tolerance) || kcal > kcalRange.last * (1 + tolerance)) {
            add("$label: $kcal kcal pro Person (Ziel ${kcalRange.first}–${kcalRange.last} kcal).")
        }
        if (protein < minProtein * (1 - tolerance)) {
            add("$label: nur ${protein.roundToInt()} g Protein pro Person (mind. ${minProtein.roundToInt()} g).")
        }
        if (fiber < minFiber * (1 - tolerance)) {
            add("$label: nur ${fiber.roundToInt()} g Ballaststoffe pro Person (mind. ${minFiber.roundToInt()} g).")
        }
    }

    /** Arbeitsaufwand des Abendessens (ohne Brunch). */
    fun totalMinutes(day: DayMenuDto): Int =
        day.starter.prepTimeMinutes + day.mainCourse.prepTimeMinutes + day.dessert.prepTimeMinutes

    private fun ingredientViolations(dayName: String, recipe: RecipeDto): List<String> =
        recipe.ingredients.mapNotNull { ingredient ->
            when {
                ingredient.unit !in RecipeJsonSchema.ALLOWED_UNITS ->
                    "$dayName, ${recipe.title}: Einheit \"${ingredient.unit}\" bei ${ingredient.name} ist nicht erlaubt."
                ShoppingCategoryType.entries.none { it.name == ingredient.category } ->
                    "$dayName, ${recipe.title}: unbekannte Kategorie \"${ingredient.category}\"."
                ingredient.amount <= 0.0 ->
                    "$dayName, ${recipe.title}: Menge von ${ingredient.name} muss grösser als 0 sein."
                else -> null
            }
        }

    private fun same(a: String, b: String): Boolean =
        a.isNotBlank() && a.trim().lowercase(Locale.GERMAN) == b.trim().lowercase(Locale.GERMAN)

    private fun dayName(index: Int): String = WEEK_DAYS.getOrElse(index) { "Tag ${index + 1}" }
}
