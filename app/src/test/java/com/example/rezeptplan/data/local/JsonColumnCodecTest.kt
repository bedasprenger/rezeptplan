package com.example.rezeptplan.data.local

import com.example.rezeptplan.domain.model.Ingredient
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonColumnCodecTest {

    private val converters = Converters()

    @Test
    fun `Zutaten und Schritte ueberstehen Hin- und Rueckweg`() {
        val ingredients = listOf(
            Ingredient("Rüebli", 250.0, "g", ShoppingCategoryType.PRODUCE),
            Ingredient("Rapsöl", 1.5, "EL", ShoppingCategoryType.SPICES_OILS),
        )
        assertEquals(ingredients, converters.jsonToIngredients(converters.ingredientsToJson(ingredients)))

        val steps = listOf("Gemüse \"rüsten\".", "Kochen")
        assertEquals(steps, converters.jsonToStringList(converters.stringListToJson(steps)))
        assertEquals(emptyList<String>(), converters.jsonToStringList(""))
    }

    @Test
    fun `unbekannte Kategorie faellt auf OTHER zurueck`() {
        val json = """[{"name":"X","amount":1.0,"unit":"g","category":"NEU"}]"""
        assertEquals(ShoppingCategoryType.OTHER, converters.jsonToIngredients(json).single().category)
    }
}
