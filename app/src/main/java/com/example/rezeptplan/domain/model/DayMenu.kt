package com.example.rezeptplan.domain.model

/**
 * Ein Tag: Brunch sowie das Abendessen um 18:00 Uhr mit kleiner Vorspeise,
 * Hauptgang und Dessert. [totalPrepTimeMinutes] bezieht sich nur auf das Abendessen (max. 40–45 Min.).
 */
data class DayMenu(
    val dayOfWeek: String,
    /** Brunch; `null` bei Plänen, die vor Einführung des Brunchs erstellt wurden. */
    val breakfast: Recipe? = null,
    val starter: Recipe,
    val mainCourse: Recipe,
    val dessert: Recipe,
    val totalPrepTimeMinutes: Int
)
