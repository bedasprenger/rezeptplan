package com.example.rezeptplan.domain.model

/**
 * Ein Tag: leichtes Frühstück sowie das Abendessen um 18:00 Uhr mit kleiner Vorspeise,
 * Hauptgang und Dessert. [totalPrepTimeMinutes] bezieht sich nur auf das Abendessen (max. 40–45 Min.).
 */
data class DayMenu(
    val dayOfWeek: String,
    /** Leichtes Frühstück; `null` bei Plänen, die vor Einführung des Frühstücks erstellt wurden. */
    val breakfast: Recipe? = null,
    val starter: Recipe,
    val mainCourse: Recipe,
    val dessert: Recipe,
    val totalPrepTimeMinutes: Int
)
