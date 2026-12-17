package com.example.rezeptplan.data.remote

import com.example.rezeptplan.data.remote.dto.DayMenuDto
import com.example.rezeptplan.data.remote.dto.RecipeDto
import com.example.rezeptplan.data.remote.dto.WeeklyPlanDto
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import java.util.Locale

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
            listOf(day.starter, day.mainCourse, day.dessert).forEach { recipe ->
                if (recipe.title.isBlank()) add("${dayName(index)}: Ein Gang hat keinen Titel.")
                if (recipe.ingredients.isEmpty()) add("${dayName(index)}, ${recipe.title}: keine Zutaten.")
                if (recipe.steps.isEmpty()) add("${dayName(index)}, ${recipe.title}: keine Zubereitungsschritte.")
            }
        }
    }

    /** Alle Regelverletzungen (strukturell und fachlich). */
    fun violations(plan: WeeklyPlanDto): List<String> = buildList {
        addAll(structuralViolations(plan))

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
            listOf(day.starter, day.mainCourse, day.dessert).forEach { addAll(ingredientViolations(name, it)) }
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
