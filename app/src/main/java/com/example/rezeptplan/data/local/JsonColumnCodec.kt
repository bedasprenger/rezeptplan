package com.example.rezeptplan.data.local

import com.example.rezeptplan.domain.model.Ingredient
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** JSON-Kodierung für Listen-Spalten in Room. */
internal object JsonColumnCodec {

    private val json = Json { ignoreUnknownKeys = true }
    private val stringListSerializer = ListSerializer(String.serializer())
    private val ingredientListSerializer = ListSerializer(StoredIngredient.serializer())

    fun encodeStrings(value: List<String>): String = json.encodeToString(stringListSerializer, value)

    fun decodeStrings(value: String): List<String> =
        if (value.isBlank()) emptyList() else json.decodeFromString(stringListSerializer, value)

    fun encodeIngredients(value: List<Ingredient>): String =
        json.encodeToString(ingredientListSerializer, value.map { it.toStored() })

    fun decodeIngredients(value: String): List<Ingredient> =
        if (value.isBlank()) emptyList()
        else json.decodeFromString(ingredientListSerializer, value).map { it.toDomain() }

    private fun Ingredient.toStored() = StoredIngredient(name, amount, unit, category.name)

    private fun StoredIngredient.toDomain() = Ingredient(
        name = name,
        amount = amount,
        unit = unit,
        category = ShoppingCategoryType.entries.firstOrNull { it.name == category }
            ?: ShoppingCategoryType.OTHER,
    )
}

/** Speicherformat einer Zutat (entkoppelt vom Domain-Model, Kategorie als Enum-Name). */
@Serializable
internal data class StoredIngredient(
    val name: String,
    val amount: Double,
    val unit: String,
    val category: String,
)
