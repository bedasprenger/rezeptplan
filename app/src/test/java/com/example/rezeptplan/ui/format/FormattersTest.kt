package com.example.rezeptplan.ui.format

import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.NutritionInfo
import com.example.rezeptplan.domain.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `formatiert Mengen ohne unnoetige Nachkommastellen`() {
        assertEquals("350 g", Formatters.amount(350.0, "g"))
        assertEquals("0.5 Stück", Formatters.amount(0.5, "Stück"))
        assertEquals("1.33 EL", Formatters.amount(1.3333, "EL"))
        assertEquals("1’500 ml", Formatters.amount(1500.0, "ml").replace('\'', '’'))
    }

    @Test
    fun `rechnet Tagesnaehrwerte pro Person`() {
        fun r(kcal: Int, p: Double) = Recipe(
            id = "x", courseType = CourseType.MAIN, title = "", description = "", prepTimeMinutes = 1,
            nutrition = NutritionInfo(kcal, p, 10.0, 4.0), ingredients = emptyList(), steps = emptyList(),
            imagePrompt = "",
        )
        val day = DayMenu(
            dayOfWeek = "Montag",
            starter = r(200, 10.0),
            mainCourse = r(1000, 60.0),
            dessert = r(301, 20.0),
            totalPrepTimeMinutes = 40,
            breakfast = r(400, 20.0),
        )
        val perPerson = Formatters.dayPerPerson(day)
        assertEquals(751, perPerson.caloriesKcal)
        assertEquals(45.0, perPerson.proteinGrams, 0.0)
        assertEquals(15.0, perPerson.carbsGrams, 0.0)
        // Ganzer Tag inkl. Frühstück.
        assertEquals(951, Formatters.fullDayPerPerson(day).caloriesKcal)
    }
}
