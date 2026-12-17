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
    fun `erkennt unerlaubte Einheiten`() {
        val plan = TestPlans.validPlan().let { p ->
            p.copy(days = p.days.mapIndexed { i, d ->
                if (i == 0) d.copy(dessert = TestPlans.recipe("Dessert", 5, IngredientDto("Honig", 1.0, "Prise", "PANTRY"))) else d
            })
        }
        assertTrue(WeeklyPlanValidator.violations(plan).any { "Einheit \"Prise\"" in it })
    }
}
