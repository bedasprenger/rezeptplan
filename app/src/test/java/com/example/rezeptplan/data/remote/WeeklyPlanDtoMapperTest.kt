package com.example.rezeptplan.data.remote

import com.example.rezeptplan.data.remote.dto.WeeklyPlanDto
import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import com.example.rezeptplan.domain.usecase.ShoppingListConsolidator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WeeklyPlanDtoMapperTest {

    private val mapper = WeeklyPlanDtoMapper(ShoppingListConsolidator())
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `mappt Plan mit 21 Rezepten, Gesamtzeit und Einkaufsliste`() {
        val plan = mapper.toDomain(TestPlans.validPlan(), weekId = "2026-W52", generationId = "abc")

        assertEquals(7, plan.days.size)
        assertEquals("Montag", plan.days.first().dayOfWeek)
        assertEquals("Sonntag", plan.days.last().dayOfWeek)
        assertEquals(43, plan.days.first().totalPrepTimeMinutes)
        assertEquals(CourseType.DESSERT, plan.days[3].dessert.courseType)
        assertEquals("2026-W52-abc-d3-main", plan.days[3].mainCourse.id)

        val breakfast = plan.days[2].breakfast!!
        assertEquals(CourseType.BREAKFAST, breakfast.courseType)
        assertEquals("2026-W52-abc-d2-breakfast", breakfast.id)
        assertEquals(14.0, breakfast.nutrition.fiberGrams, 0.0)
        assertEquals(listOf("Reich an Kalzium"), breakfast.nutrition.micronutrientHighlights)

        val items = plan.shoppingList.flatMap { it.items }.associateBy { it.name }
        assertEquals(420.0, items.getValue("Nüsslisalat").totalAmount, 0.0)
        assertEquals(7.0, items.getValue("Olivenöl").totalAmount, 0.0)
        // Frühstück fliesst in die Einkaufsliste ein: 7 × 360 g + 7 × 180 g Joghurt.
        assertEquals(3780.0, items.getValue("Joghurt nature").totalAmount, 0.0)
        assertEquals(ShoppingCategoryType.PRODUCE, plan.shoppingList.first().type)
    }

    @Test
    fun `IDs unterscheiden sich pro Generierung`() {
        val a = mapper.toDomain(TestPlans.validPlan(), "2026-W52", "g1")
        val b = mapper.toDomain(TestPlans.validPlan(), "2026-W52", "g2")
        assertNotEquals(a.days[0].starter.id, b.days[0].starter.id)
    }

    @Test
    fun `parst Gemini-JSON und toleriert unbekannte Felder`() {
        val input = """
            {"title":"Test","extra":true,"days":[{"dayOfWeek":"Montag","mainProteinSource":"Tofu",
            "mainVegetable":"Lauch","starter":{"title":"A","description":"d","prepTimeMinutes":5,
            "nutrition":{"caloriesKcal":100,"proteinGrams":2,"carbsGrams":10.5,"fatGrams":3},
            "ingredients":[{"name":"Lauch","amount":1,"unit":"Stück","category":"PRODUCE"}],
            "steps":["x"],"imagePrompt":"p"},
            "mainCourse":{"title":"B","description":"d","prepTimeMinutes":25,
            "nutrition":{"caloriesKcal":600,"proteinGrams":30,"carbsGrams":60,"fatGrams":20},
            "ingredients":[{"name":"Tofu","amount":0.4,"unit":"kg","category":"PROTEIN"}],
            "steps":["y"],"imagePrompt":"p"},
            "dessert":{"title":"C","description":"d","prepTimeMinutes":10,
            "nutrition":{"caloriesKcal":200,"proteinGrams":10,"carbsGrams":20,"fatGrams":5},
            "ingredients":[{"name":"Quark","amount":250,"unit":"g","category":"DAIRY_EGGS"}],
            "steps":["z"],"imagePrompt":"p"}}]}
        """.trimIndent()
        val dto = json.decodeFromString(WeeklyPlanDto.serializer(), input)
        val plan = mapper.toDomain(dto, "2026-W52", "x")
        assertEquals(null, plan.days.single().breakfast)
        val tofu = plan.days.single().mainCourse.ingredients.single()
        assertEquals(400.0, tofu.amount, 0.0001)
        assertEquals("g", tofu.unit)
    }
}
