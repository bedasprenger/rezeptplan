package com.example.rezeptplan.domain.model

/**
 * Wochenplan für 2 Personen: 7 Abendessen (18:00 Uhr) von Montag bis Sonntag
 * plus die konsolidierte, nach Supermarkt-Kategorien sortierte Einkaufsliste.
 */
data class WeeklyPlan(
    val weekId: String,
    val title: String,
    val days: List<DayMenu>, // Immer exakt 7 Einträge (Mo–So)
    val shoppingList: List<ShoppingCategory>
)
