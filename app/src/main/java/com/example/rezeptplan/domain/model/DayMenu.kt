package com.example.rezeptplan.domain.model

/** Ein Abendessen um 18:00 Uhr: kleine Vorspeise, Hauptgang und Dessert (max. 40–45 Min. gesamt). */
data class DayMenu(
    val dayOfWeek: String,
    val starter: Recipe,
    val mainCourse: Recipe,
    val dessert: Recipe,
    val totalPrepTimeMinutes: Int
)
