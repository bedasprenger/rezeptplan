package com.example.rezeptplan.ui.shopping

import com.example.rezeptplan.domain.model.ShoppingCategory
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import com.example.rezeptplan.domain.model.ShoppingItem
import com.example.rezeptplan.domain.model.WeeklyPlan
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListPrinterTest {

    private val plan = WeeklyPlan(
        weekId = "2026-W52",
        title = "Winter <Woche>",
        days = emptyList(),
        shoppingList = listOf(
            ShoppingCategory(
                ShoppingCategoryType.PRODUCE,
                listOf(ShoppingItem("Lauch", 2.0, "Stück"), ShoppingItem("Spinat", 350.0, "g", isChecked = true)),
            ),
            ShoppingCategory(ShoppingCategoryType.DAIRY_EGGS, listOf(ShoppingItem("Joghurt nature", 1500.0, "g"))),
        ),
    )

    @Test
    fun `Druckvorlage enthaelt Kategorien und Mengen und maskiert HTML`() {
        val html = ShoppingListPrinter.buildHtml(plan, includeChecked = true)
        assertTrue(html.contains("Früchte &amp; Gemüse"))
        assertTrue(html.contains("Milchprodukte &amp; Eier"))
        assertTrue(html.contains("Lauch"))
        assertTrue(html.contains("class=\"done\""))
        assertTrue(html.contains("Winter &lt;Woche&gt;"))
        assertFalse(html.contains("<Woche>"))
    }

    @Test
    fun `abgehakte Artikel lassen sich ausblenden`() {
        val html = ShoppingListPrinter.buildHtml(plan, includeChecked = false)
        assertFalse(html.contains("Spinat"))
        assertTrue(html.contains("Joghurt nature"))
    }
}
