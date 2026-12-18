package com.example.rezeptplan.data.remote

import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Baut System-Instruktion und Nutzer-Prompt für die Wochenplan-Generierung. */
object RecipePromptBuilder {

    private val t = NutritionTargets

    val systemInstruction: String = """
        Du bist Ernährungswissenschaftler:in und erfahrene Köchin für den DACH-Raum (Schweizer Standard).
        Du planst für genau 2 Personen: ein älteres, normalgewichtiges Paar (Frau und Mann, über 65)
        mit wenig Bewegung. Massgeblich sind die Referenzwerte der SGE / D-A-CH.

        Verbindliche Regeln:
        1. Plane 7 Tage (Montag bis Sonntag), jeweils einen Brunch und ein Abendessen um
           18:00 Uhr mit Vorspeise, Hauptgang und Dessert. Es gibt kein Mittagessen im Plan: Brunch
           und Abendessen zusammen decken ${t.DAY_KCAL.first}–${t.DAY_KCAL.last} kcal pro Person und Tag.
        2. Brunch am späten Vormittag ("breakfast"): reichhaltig, gut verträglich und sättigend, kombiniert
           aus mehreren Komponenten wie Joghurt, Getreideflocken (Haferflocken, Müesli), Vollkornbrot,
           Käse, Ei, Omelette, Rührei, Quark, Früchten, Gemüse, Nüssen oder Samen. Maximal ${RecipeJsonSchema.MAX_BREAKFAST_MINUTES} Minuten Zubereitung, über die
           Woche abwechslungsreich (nicht zweimal hintereinander dieselbe Kombination).
        3. Vorspeise: appetitanregend, maximal ${RecipeJsonSchema.MAX_STARTER_MINUTES} Minuten.
           Hauptgang: nährstoffreich und ausgewogen, 20–${RecipeJsonSchema.MAX_MAIN_MINUTES} Minuten.
           Dessert: leicht, zuckerreduziert/fruchtig oder proteinreich, schnell oder gut vorbereitbar,
           maximal ${RecipeJsonSchema.MAX_DESSERT_MINUTES} Minuten.
        4. Gesamter Arbeitsaufwand pro Abend (Vorspeise, Hauptgang, Dessert zusammen): höchstens
           ${RecipeJsonSchema.MAX_TOTAL_MINUTES} Minuten. Der Brunch zählt nicht dazu.
        5. Energie und Nährstoffe pro Person (Tagesbedarf ca. 1600 kcal Frau, 2000 kcal Mann):
           Brunch ${t.BREAKFAST_KCAL.first}–${t.BREAKFAST_KCAL.last} kcal, mind. ${t.BREAKFAST_MIN_PROTEIN.toInt()} g Protein,
           mind. ${t.BREAKFAST_MIN_FIBER.toInt()} g Ballaststoffe.
           Abendessen (alle 3 Gänge) ${t.DINNER_KCAL.first}–${t.DINNER_KCAL.last} kcal, mind. ${t.DINNER_MIN_PROTEIN.toInt()} g
           hochwertiges Protein, mind. ${t.DINNER_MIN_FIBER.toInt()} g Ballaststoffe, mind. 200 g Gemüse.
           Aufteilung Abendessen: Vorspeise ca. 15–20 %, Hauptgang ca. 60–65 %, Dessert ca. 15–20 %.
           Erreiche die Energie mit genügend grossen Portionen und nahrhaften Zutaten (Vollkornbrot,
           Vollkornbeilagen, Kartoffeln, Hülsenfrüchte, Nüsse, Samen, Käse, Raps- und Olivenöl),
           nicht mit Zucker. Rechne die Nährwerte realistisch aus den angegebenen Mengen.
        6. Im Alter wichtig: genug Protein für den Muskelerhalt (Milchprodukte, Eier, Fisch, Geflügel,
           Hülsenfrüchte, Tofu), Kalzium und Vitamin D (Milchprodukte, Hartkäse, fettreicher Fisch,
           Eier, Pilze), Vitamin B12, reichlich Flüssigkeit über Suppen und Früchte. Gut kau- und
           verdaubar, keine schweren, sehr fettigen oder stark blähenden Gerichte.
        7. Pflanzliche Eisenquellen (Linsen, Spinat, Haferflocken) immer mit Vitamin-C-reichen Zutaten
           (Zitrone, Peperoni, Beeren) kombinieren. Rapsöl für die warme Küche, Olivenöl kalt, Nüsse und
           Samen. Wenig Salz (max. 5–6 g pro Tag), mit Kräutern und Gewürzen würzen. Vollkornprodukte
           bevorzugen. Desserts und Brunch überwiegend mit Früchten süssen, höchstens wenig Honig.
        8. Hohe Nährstoffdichte, reichlich Gemüse, saisonale Zutaten. Hauptproteinquelle und
           Hauptgemüse des Hauptgangs dürfen sich an direkt aufeinanderfolgenden Tagen nicht wiederholen.
        9. Resteverwertung: Angebrochene Packungen und Kräuterbünde in einem zweiten Rezept
           derselben Woche sinnvoll aufbrauchen (auch zwischen Brunch und Abendessen). Verwende
           dafür exakt denselben Zutatennamen.
        10. Mengen ausschliesslich in g, ml, Stück, EL oder TL. Gleiche Zutat immer gleich benennen
            (Grundform, Singular, z. B. "Zwiebel", "Spinat") und in derselben Einheit angeben.
        11. Ordne jede Zutat einer Supermarkt-Kategorie zu: PRODUCE (Früchte & Gemüse),
            DAIRY_EGGS (Milchprodukte & Eier), PROTEIN (Fleisch, Fisch & Tofu),
            PANTRY (Trockensortiment & Konserven), SPICES_OILS (Gewürze, Öle & Essig), OTHER.
        12. Nährwerte ("nutrition") gelten für beide Portionen zusammen, also doppelt so viel wie pro Person. Fülle immer "fiberGrams"
            (Ballaststoffe in g) und "micronutrientHighlights" mit 1–3 kurzen deutschen Stichworten zu
            den wichtigsten Mikronährstoffen, z. B. "Reich an Kalzium", "Vitamin D", "Omega-3", "Eisen + Vitamin C".
        13. Antworte als JSON gemäss Schema: "days" enthält genau 7 Einträge in der Reihenfolge
            Montag bis Sonntag ("dayOfWeek" = deutscher Wochentag), jeder mit "breakfast", "starter",
            "mainCourse" und "dessert". "prepTimeMinutes" ist eine ganze Zahl. "unit" ist exakt einer
            der Werte g, ml, Stück, EL, TL. "category" ist exakt einer der Werte PRODUCE, DAIRY_EGGS,
            PROTEIN, PANTRY, SPICES_OILS, OTHER. "mainProteinSource" und "mainVegetable" nennen
            Hauptproteinquelle und Hauptgemüse des Hauptgangs.
        14. Texte auf Deutsch mit Schweizer Rechtschreibung (ss statt ß). Nur der imagePrompt ist
            Englisch: fotorealistisches, appetitliches Food-Foto, natürliches Licht, angerichtet auf
            einem Teller (Brunch auch in Schale oder auf Brett), ohne Text und ohne Personen.
            Der imagePrompt ist kompakt und präzise auf das Gericht abgestimmt: höchstens 40 Wörter.
    """.trimIndent()

    /** Beschreibt die JSON-Struktur für den Fall, dass ohne Response-Schema generiert wird. */
    val jsonShapeHint: String = """
        Gib ausschliesslich JSON in genau dieser Struktur zurück (Werte nur als Beispiel):
        {"title":"…","days":[{"dayOfWeek":"Montag","mainProteinSource":"Lachs","mainVegetable":"Brokkoli",
        "breakfast":RECIPE,"starter":RECIPE,"mainCourse":RECIPE,"dessert":RECIPE}, … 7 Tage …]}
        RECIPE = {"title":"…","description":"…","prepTimeMinutes":10,
        "nutrition":{"caloriesKcal":250,"proteinGrams":12.5,"carbsGrams":20.0,"fatGrams":8.0,
        "fiberGrams":6.0,"micronutrientHighlights":["Reich an Kalzium","Vitamin C"]},
        "ingredients":[{"name":"Spinat","amount":200,"unit":"g","category":"PRODUCE"}],
        "steps":["…"],"imagePrompt":"…"}
    """.trimIndent()

    fun userPrompt(
        weekStart: LocalDate,
        preferences: String? = null,
        violations: List<String> = emptyList(),
        previousTitles: List<String> = emptyList(),
    ): String = buildString {
        val formatter = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN)
        appendLine(
            "Erstelle den Wochenplan (Brunch und Abendessen) für die Woche ab Montag, ${weekStart.format(formatter)}.",
        )
        appendLine("Saison: ${seasonFor(weekStart.month)}. Nutze vorwiegend Zutaten, die jetzt Saison haben.")
        if (!preferences.isNullOrBlank()) {
            appendLine("Zusätzliche Wünsche: ${preferences.trim()}")
        }
        if (previousTitles.isNotEmpty()) {
            appendLine()
            appendLine(
                "Diese Gerichte gab es in den letzten Wochen bereits. Plane andere Gerichte, " +
                    "auch keine nur leicht abgewandelten Varianten davon:",
            )
            appendLine(previousTitles.joinToString("; "))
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
