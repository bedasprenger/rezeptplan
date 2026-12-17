package com.example.rezeptplan.domain.model

/** Eine Supermarkt-Kategorie mit ihren konsolidierten Einkaufsartikeln. */
data class ShoppingCategory(
    val type: ShoppingCategoryType,
    val items: List<ShoppingItem>
)
