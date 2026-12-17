package com.example.rezeptplan.domain.model

/** Zutat mit Menge in DACH-/Schweizer Einheiten. */
data class Ingredient(
    val name: String,
    val amount: Double,
    val unit: String, // g, ml, Stück, EL, TL
    val category: ShoppingCategoryType
)
