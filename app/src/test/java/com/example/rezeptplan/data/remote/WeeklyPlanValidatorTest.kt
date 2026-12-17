package com.example.rezeptplan.data.remote

import com.example.rezeptplan.data.remote.dto.IngredientDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyPlanValidatorTest {

    @Test
    fun `gueltiger Plan hat keine Verletzungen`() {
        assertEquals(emptyList<String>(), WeeklyPlanValidator.violations(TestPlans.validPlan()))
    }

    @Test
    fun `falsche Anzahl Tage ist strukturell ungueltig`() {
        val plan = TestPlans.validPlan().let { it.copy(days = it.days.take(6)) }
        assertTrue(WeeklyPlanValidator.structuralViolations(plan).any { "7 Tage" in it })
    }

    @Test
    fun `erkennt zu langen Gesamtaufwand und zu lange Vorspeise`() {
        val plan = TestPlans.validPlan().let { p ->
            p.copy(days = p.days.mapIndexed { i, d ->
                if (i == 2) d.copy(starter = TestPlans.recipe("Lange Vorspeise", 15)) else d
            })
        }
        val violations = WeeklyPlanValidator.violations(plan)
        assertTrue(violations.any { it.startsWith("Mittwoch: Vorspeise dauert 15") })
        assertTrue(violations.any { it.startsWith("Mittwoch: Gesamtaufwand 50") })
        assertTrue(WeeklyPlanValidator.structuralViolations(plan).isEmpty())
    }

    @Test
    fun `erkennt Wiederholung von Protein und Gemuese an Folgetagen`() {
        val plan = TestPlans.validPlan().let { p ->
            p.copy(days = p.days.mapIndexed { i, d ->
                if (i == 1) d.copy(mainProteinSource = " lachs ", mainVegetable = p.days[0].mainVegetable) else d
            })
        }
        val violations = WeeklyPlanValidator.violations(plan)
        assertTrue(violations.any { it.startsWith("Montag/Dienstag: Hauptproteinquelle") })
        assertTrue(violations.any { it.startsWith("Montag/Dienstag: Hauptgemüse") })
    }

    @Test
    fun `erkennt zu langes und fehlendes Fruehstueck ohne Strukturfehler`() {
        val days = TestPlans.validPlan().days.toMutableList()
        days[0] = days[0].copy(breakfast = days[0].breakfast!!.copy(prepTimeMinutes = 20))
        days[1] = days[1].copy(breakfast = null)
        val plan = TestPlans.validPlan().copy(days = days)

        assertTrue(WeeklyPlanValidator.structuralViolations(plan).isEmpty())
        val violations = WeeklyPlanValidator.violations(plan)
        assertTrue(violations.any { it.startsWith("Montag: Frühstück dauert 20 Min.") })
        assertTrue(violations.any { it == "Dienstag: Das Frühstück fehlt." })
        // Frühstück zählt nicht zum Abend-Gesamtaufwand.
        assertEquals(43, WeeklyPlanValidator.totalMinutes(days[0]))
    }

    @Test
    fun `meldet nur deutliche Abweichungen bei Naehrwerten pro Person`() {
        val days = TestPlans.validPlan().days.toMutableList()
        val heavy = days[0].mainCourse.nutrition.copy(caloriesKcal = 1400, fiberGrams = 0.0)
        days[0] = days[0].copy(mainCourse = days[0].mainCourse.copy(nutrition = heavy))
        // 330 statt 350 kcal Frühstück liegt innerhalb der Toleranz.
        val lighter = days[1].breakfast!!.nutrition.copy(caloriesKcal = 660)
        days[1] = days[1].copy(breakfast = days[1].breakfast!!.copy(nutrition = lighter))

        val violations = WeeklyPlanValidator.violations(TestPlans.validPlan().copy(days = days))
        assertTrue(violations.any { it.startsWith("Montag, Abendessen: 1100 kcal pro Person") })
        assertTrue(violations.any { it.startsWith("Montag, Abendessen: nur 8 g Ballaststoffe") })
        assertTrue(violations.none { it.startsWith("Dienstag") })
    }

    @Test
    fun `erkennt unerlaubte Einheiten`() {
        val plan = TestPlans.validPlan().let { p ->
            p.copy(days = p.days.mapIndexed { i, d ->
                if (i == 0) d.copy(dessert = TestPlans.recipe("Dessert", 5, IngredientDto("Honig", 1.0, "Prise", "PANTRY"))) else d
            })
        }
        assertTrue(WeeklyPlanValidator.violations(plan).any { "Einheit \"Prise\"" in it })
    }
}
