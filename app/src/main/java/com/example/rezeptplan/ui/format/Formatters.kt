package com.example.rezeptplan.ui.format

import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.NutritionInfo
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

/** Anzeige-Formatierung (Schweizer Schreibweise). */
object Formatters {

    /** Rezepte sind für 2 Personen berechnet; Nährwerte im UI pro Person. */
    const val SERVINGS = 2

    private val swissLocale: Locale = Locale.forLanguageTag("de-CH")

    private fun amountFormat() = DecimalFormat("#,##0.##", DecimalFormatSymbols(swissLocale))

    /** `350.0, "g"` → `350 g`, `0.5, "Stück"` → `0.5 Stück`, `1500.0, "g"` → `1'500 g`. */
    fun amount(amount: Double, unit: String): String {
        val number = amountFormat().format(amount)
        return if (unit.isBlank()) number else "$number $unit"
    }

    fun minutes(minutes: Int): String = "$minutes Min."

    fun courseLabel(courseType: CourseType): String = when (courseType) {
        CourseType.BREAKFAST -> "Frühstück"
        CourseType.STARTER -> "Vorspeise"
        CourseType.MAIN -> "Hauptgang"
        CourseType.DESSERT -> "Dessert"
    }

    /** Nährwerte eines Rezepts pro Person. */
    fun perPerson(nutrition: NutritionInfo): NutritionInfo = NutritionInfo(
        caloriesKcal = (nutrition.caloriesKcal.toDouble() / SERVINGS).roundToInt(),
        proteinGrams = nutrition.proteinGrams / SERVINGS,
        carbsGrams = nutrition.carbsGrams / SERVINGS,
        fatGrams = nutrition.fatGrams / SERVINGS,
        fiberGrams = nutrition.fiberGrams / SERVINGS,
        micronutrientHighlights = nutrition.micronutrientHighlights,
    )

    /** Summe der Nährwerte aller drei Gänge eines Abends pro Person. */
    fun dayPerPerson(day: DayMenu): NutritionInfo =
        sumPerPerson(listOf(day.starter, day.mainCourse, day.dessert).map { it.nutrition })

    /** Nährwerte des ganzen Tages (Frühstück und Abendessen) pro Person. */
    fun fullDayPerPerson(day: DayMenu): NutritionInfo =
        sumPerPerson(listOfNotNull(day.breakfast, day.starter, day.mainCourse, day.dessert).map { it.nutrition })

    private fun sumPerPerson(courses: List<NutritionInfo>): NutritionInfo = perPerson(
        NutritionInfo(
            caloriesKcal = courses.sumOf { it.caloriesKcal },
            proteinGrams = courses.sumOf { it.proteinGrams },
            carbsGrams = courses.sumOf { it.carbsGrams },
            fatGrams = courses.sumOf { it.fatGrams },
            fiberGrams = courses.sumOf { it.fiberGrams },
        ),
    )

    fun kcal(value: Int): String = "${amountFormat().format(value)} kcal"

    fun grams(value: Double): String = "${value.roundToInt()} g"
}
