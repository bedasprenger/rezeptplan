package com.example.rezeptplan.domain.usecase

import com.example.rezeptplan.domain.model.CourseType
import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.Ingredient
import com.example.rezeptplan.domain.model.NutritionInfo
import com.example.rezeptplan.domain.model.Recipe
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import com.example.rezeptplan.domain.model.ShoppingCategoryType.DAIRY_EGGS
import com.example.rezeptplan.domain.model.ShoppingCategoryType.PANTRY
import com.example.rezeptplan.domain.model.ShoppingCategoryType.PRODUCE
import com.example.rezeptplan.domain.model.ShoppingCategoryType.PROTEIN
import com.example.rezeptplan.domain.model.ShoppingCategoryType.SPICES_OILS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListConsolidatorTest {

    private val consolidator = ShoppingListConsolidator()

    @Test
    fun `addiert gleiche Zutat mit gleicher Einheit`() {
        val result = consolidator.consolidate(
            listOf(
                recipe("1", ing("Spinat", 200.0, "g", PRODUCE)),
                recipe("2", ing("Spinat", 150.0, "g", PRODUCE)),
            ),
        )
        val spinat = result.single().items.single()
        assertEquals("Spinat", spinat.name)
        assertEquals(350.0, spinat.totalAmount, 0.0)
        assertEquals("g", spinat.unit)
    }

    @Test
    fun `normalisiert Name und Einheiten vor dem Addieren`() {
        val result = consolidator.consolidate(
            listOf(
                recipe("1", ing("Spinat", 200.0, "g", PRODUCE), ing("Milch", 2.0, "dl", DAIRY_EGGS)),
                recipe("2", ing("  spinat ", 0.15, "kg", PRODUCE), ing("Milch", 0.1, "l", DAIRY_EGGS)),
                recipe("3", ing("Ei", 2.0, "Stk.", DAIRY_EGGS), ing("Ei", 1.0, "Stück", DAIRY_EGGS)),
            ),
        )
        val items = result.flatMap { it.items }.associateBy { it.name }
        assertEquals(350.0, items.getValue("Spinat").totalAmount, 0.0)
        assertEquals(300.0, items.getValue("Milch").totalAmount, 0.0)
        assertEquals("ml", items.getValue("Milch").unit)
        assertEquals(3.0, items.getValue("Ei").totalAmount, 0.0)
        assertEquals("Stück", items.getValue("Ei").unit)
    }

    @Test
    fun `verschiedene Einheiten bleiben getrennt`() {
        val result = consolidator.consolidate(
            listOf(
                recipe("1", ing("Olivenöl", 2.0, "EL", SPICES_OILS)),
                recipe("2", ing("Olivenöl", 1.0, "TL", SPICES_OILS)),
                recipe("3", ing("Olivenöl", 1.0, "el", SPICES_OILS)),
            ),
        )
        val items = result.single().items
        assertEquals(2, items.size)
        assertEquals(3.0, items.first { it.unit == "EL" }.totalAmount, 0.0)
        assertEquals(1.0, items.first { it.unit == "TL" }.totalAmount, 0.0)
    }

    @Test
    fun `sortiert Kategorien nach Supermarkt-Reihenfolge und Artikel alphabetisch`() {
        val result = consolidator.consolidate(
            listOf(
                recipe(
                    "1",
                    ing("Salz", 1.0, "TL", SPICES_OILS),
                    ing("Zucchetti", 1.0, "Stück", PRODUCE),
                    ing("Lachs", 250.0, "g", PROTEIN),
                    ing("Äpfel", 2.0, "Stück", PRODUCE),
                    ing("Quinoa", 120.0, "g", PANTRY),
                    ing("Karotten", 200.0, "g", PRODUCE),
                ),
            ),
        )
        assertEquals(listOf(PRODUCE, PROTEIN, PANTRY, SPICES_OILS), result.map { it.type })
        assertEquals(listOf("Äpfel", "Karotten", "Zucchetti"), result.first().items.map { it.name })
    }

    @Test
    fun `konsolidiert eine komplette Woche mit 21 Rezepten`() {
        val days = (1..7).map { day ->
            DayMenu(
                dayOfWeek = "Tag $day",
                starter = recipe("s$day", ing("Rucola", 30.0, "g", PRODUCE)),
                mainCourse = recipe("m$day", ing("Zwiebel", 1.0, "Stück", PRODUCE), ing("Olivenöl", 1.0, "EL", SPICES_OILS)),
                dessert = recipe("d$day", ing("Joghurt nature", 0.5, "dl", DAIRY_EGGS)),
                totalPrepTimeMinutes = 40,
            )
        }
        val items = consolidator(days).flatMap { it.items }.associateBy { it.name }
        assertEquals(210.0, items.getValue("Rucola").totalAmount, 0.0)
        assertEquals(7.0, items.getValue("Zwiebel").totalAmount, 0.0)
        assertEquals(7.0, items.getValue("Olivenöl").totalAmount, 0.0)
        assertEquals(350.0, items.getValue("Joghurt nature").totalAmount, 0.0)
        assertEquals(4, items.size)
    }

    @Test
    fun `rundet Gleitkomma-Artefakte und uebernimmt Abhak-Status`() {
        val checked = setOf(ShoppingListConsolidator.itemKey("zitrone", "stk"))
        val result = consolidator.consolidate(
            listOf(
                recipe("1", ing("Zitrone", 0.1, "Stück", PRODUCE), ing("Petersilie", 1.0, "Bund", PRODUCE)),
                recipe("2", ing("Zitrone", 0.2, "Stück", PRODUCE), ing("Petersilie", 1.0, "bund", PRODUCE)),
            ),
            checkedItemKeys = checked,
        )
        val items = result.single().items.associateBy { it.name }
        assertEquals(0.3, items.getValue("Zitrone").totalAmount, 0.0)
        assertTrue(items.getValue("Zitrone").isChecked)
        assertEquals(2.0, items.getValue("Petersilie").totalAmount, 0.0)
        assertFalse(items.getValue("Petersilie").isChecked)
    }

    @Test
    fun `leere Eingabe ergibt leere Liste`() {
        assertTrue(consolidator(emptyList()).isEmpty())
    }

    private fun ing(name: String, amount: Double, unit: String, category: ShoppingCategoryType) =
        Ingredient(name = name, amount = amount, unit = unit, category = category)

    private fun recipe(id: String, vararg ingredients: Ingredient) = Recipe(
        id = id,
        courseType = CourseType.MAIN,
        title = "Rezept $id",
        description = "",
        prepTimeMinutes = 20,
        nutrition = NutritionInfo(caloriesKcal = 500, proteinGrams = 30.0, carbsGrams = 50.0, fatGrams = 15.0),
        ingredients = ingredients.toList(),
        steps = emptyList(),
        imagePrompt = "",
    )
}
