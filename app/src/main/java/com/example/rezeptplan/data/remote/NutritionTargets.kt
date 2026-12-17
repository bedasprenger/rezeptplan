package com.example.rezeptplan.data.remote

/**
 * Ernährungsziele für ein älteres, normalgewichtiges Paar (Mann und Frau, 65+) mit wenig Bewegung
 * (PAL ca. 1,4), abgeleitet aus dem Skill `gesunde-ernaehrung` (SGE / D-A-CH):
 *
 * - Tagesbedarf ab 51/65 J. am unteren Rand: Frau ca. 1'600 kcal, Mann ca. 2'000 kcal
 *   → im Schnitt ca. 1'800 kcal pro Person und Tag.
 * - Vorgabe Beda (17.12.2026): 1'500–2'200 kcal pro Person und Tag, verteilt auf nur zwei
 *   Mahlzeiten (kein Mittagessen im Plan): Brunch ca. 35 %, Abendessen ca. 65 %.
 *   → Brunch 550–750 kcal, Abendessen 1'000–1'350 kcal, zusammen ca. 1'550–2'100 kcal.
 * - Protein ab 65 J.: 1,0–1,2 g/kg → Brunch mind. 25 g, Abendessen mind. 40 g pro Person.
 * - Ballaststoffe: mind. 30 g/Tag → Brunch mind. 12 g, Abendessen mind. 18 g pro Person.
 *
 * Alle Werte hier gelten **pro Person**; Rezepte liefern Nährwerte für beide Portionen zusammen.
 */
object NutritionTargets {
    const val PERSONS = 2

    val DAY_KCAL = 1500..2200
    val BREAKFAST_KCAL = 550..750
    val DINNER_KCAL = 1000..1350
    const val BREAKFAST_MIN_PROTEIN = 25.0
    const val DINNER_MIN_PROTEIN = 40.0
    const val BREAKFAST_MIN_FIBER = 12.0
    const val DINNER_MIN_FIBER = 18.0

    /** Toleranz, ab der der Validator eine Abweichung an Gemini zurückmeldet. */
    const val KCAL_TOLERANCE = 0.15
}
