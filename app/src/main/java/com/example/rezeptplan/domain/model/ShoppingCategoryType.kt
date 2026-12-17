package com.example.rezeptplan.domain.model

/** Supermarkt-Kategorien; die Deklarationsreihenfolge ist die Sortierung der Einkaufsliste. */
enum class ShoppingCategoryType(val displayName: String) {
    PRODUCE("Früchte & Gemüse"),
    DAIRY_EGGS("Milchprodukte & Eier"),
    PROTEIN("Fleisch, Fisch & Tofu"),
    PANTRY("Trockensortiment & Konserven"),
    SPICES_OILS("Gewürze, Öle & Essig"),
    OTHER("Sonstiges")
}
