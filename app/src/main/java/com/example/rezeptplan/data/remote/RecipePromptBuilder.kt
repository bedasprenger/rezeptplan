package com.example.rezeptplan.data.remote

import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Baut System-Instruktion und Nutzer-Prompt für die Wochenplan-Generierung. */
object RecipePromptBuilder {

    val systemInstruction: String = """
        Du bist Ernährungswissenschaftler:in und erfahrene Köchin für den DACH-Raum (Schweizer Standard).
        Du planst Abendessen für genau 2 Personen.

        Verbindliche Regeln:
        1. Plane 7 Tage (Montag bis Sonntag), jeweils 1 Abendessen um 18:00 Uhr mit
           kleiner Vorspeise, Hauptgang und Dessert.
        2. Vorspeise: leicht, appetitanregend, maximal ${RecipeJsonSchema.MAX_STARTER_MINUTES} Minuten.
           Hauptgang: nährstoffreich und ausgewogen, 20–${RecipeJsonSchema.MAX_MAIN_MINUTES} Minuten.
           Dessert: leicht, zuckerreduziert/fruchtig oder proteinreich, schnell oder gut vorbereitbar,
           maximal ${RecipeJsonSchema.MAX_DESSERT_MINUTES} Minuten.
        3. Gesamter Arbeitsaufwand pro Abend (alle 3 Gänge zusammen): höchstens ${RecipeJsonSchema.MAX_TOTAL_MINUTES} Minuten.
        4. Hohe Nährstoffdichte, ausgewogene Makronährstoffe (komplexe Kohlenhydrate, hochwertige
           Proteine, gesunde Fette), reichlich Gemüse, saisonale Zutaten.
        5. Hauptproteinquelle und Hauptgemüse dürfen sich an direkt aufeinanderfolgenden Tagen
           nicht wiederholen.
        6. Resteverwertung: Angebrochene Packungen und Kräuterbünde in einem zweiten Rezept
           derselben Woche sinnvoll aufbrauchen. Verwende dafür exakt denselben Zutatennamen.
        7. Mengen ausschliesslich in g, ml, Stück, EL oder TL. Gleiche Zutat immer gleich benennen
           (Grundform, Singular, z. B. "Zwiebel", "Spinat") und in derselben Einheit angeben.
        8. Ordne jede Zutat einer Supermarkt-Kategorie zu: PRODUCE (Früchte & Gemüse),
           DAIRY_EGGS (Milchprodukte & Eier), PROTEIN (Fleisch, Fisch & Tofu),
           PANTRY (Trockensortiment & Konserven), SPICES_OILS (Gewürze, Öle & Essig), OTHER.
        9. Nährwerte gelten für beide Portionen zusammen.
        10. Antworte als JSON gemäss Schema: "days" enthält genau 7 Einträge in der Reihenfolge
            Montag bis Sonntag ("dayOfWeek" = deutscher Wochentag). "prepTimeMinutes" ist eine ganze
            Zahl. "unit" ist exakt einer der Werte g, ml, Stück, EL, TL. "category" ist exakt einer der
            Werte PRODUCE, DAIRY_EGGS, PROTEIN, PANTRY, SPICES_OILS, OTHER. "mainProteinSource" und
            "mainVegetable" nennen Hauptproteinquelle und Hauptgemüse des Hauptgangs.
        11. Texte auf Deutsch mit Schweizer Rechtschreibung (ss statt ß). Nur der imagePrompt ist
            Englisch: fotorealistisches, appetitliches Food-Foto, natürliches Licht, angerichtet auf
            einem Teller, ohne Text und ohne Personen.
    """.trimIndent()

    /** Beschreibt die JSON-Struktur für den Fall, dass ohne Response-Schema generiert wird. */
    val jsonShapeHint: String = """
        Gib ausschliesslich JSON in genau dieser Struktur zurück (Werte nur als Beispiel):
        {"title":"…","days":[{"dayOfWeek":"Montag","mainProteinSource":"Lachs","mainVegetable":"Brokkoli",
        "starter":RECIPE,"mainCourse":RECIPE,"dessert":RECIPE}, … 7 Tage …]}
        RECIPE = {"title":"…","description":"…","prepTimeMinutes":10,
        "nutrition":{"caloriesKcal":250,"proteinGrams":12.5,"carbsGrams":20.0,"fatGrams":8.0},
        "ingredients":[{"name":"Spinat","amount":200,"unit":"g","category":"PRODUCE"}],
        "steps":["…"],"imagePrompt":"…"}
    """.trimIndent()

    fun userPrompt(
        weekStart: LocalDate,
        preferences: String? = null,
        violations: List<String> = emptyList(),
    ): String = buildString {
        val formatter = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN)
        appendLine(
            "Erstelle den Abendessen-Wochenplan für die Woche ab Montag, ${weekStart.format(formatter)}.",
        )
        appendLine("Saison: ${seasonFor(weekStart.month)}. Nutze vorwiegend Zutaten, die jetzt Saison haben.")
        if (!preferences.isNullOrBlank()) {
            appendLine("Zusätzliche Wünsche: ${preferences.trim()}")
        }
        if (violations.isNotEmpty()) {
            appendLine()
            appendLine("Dein letzter Vorschlag verletzte diese Regeln. Korrigiere sie unbedingt:")
            violations.forEach { appendLine("- $it") }
        }
    }

    private fun seasonFor(month: Month): String = when (month) {
        Month.DECEMBER, Month.JANUARY, Month.FEBRUARY ->
            "Winter (z. B. Kohl, Lauch, Wurzelgemüse, Kürbis, Randen, Nüsslisalat, Äpfel, Birnen, Zitrusfrüchte)"
        Month.MARCH, Month.APRIL, Month.MAY ->
            "Frühling (z. B. Spargel, Bärlauch, Spinat, Radiesli, Rhabarber, Frühlingszwiebeln)"
        Month.JUNE, Month.JULY, Month.AUGUST ->
            "Sommer (z. B. Tomaten, Zucchetti, Peperoni, Auberginen, Beeren, Steinobst)"
        else ->
            "Herbst (z. B. Kürbis, Pilze, Randen, Fenchel, Trauben, Zwetschgen, Äpfel)"
    }
}
