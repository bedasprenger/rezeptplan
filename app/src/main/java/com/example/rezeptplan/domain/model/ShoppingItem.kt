package com.example.rezeptplan.domain.model

/** Ein konsolidierter Artikel der Wochen-Einkaufsliste. */
data class ShoppingItem(
    val name: String,
    val totalAmount: Double,
    val unit: String,
    val isChecked: Boolean = false
)
