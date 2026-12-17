package com.example.rezeptplan.domain.usecase

import com.example.rezeptplan.domain.model.DayMenu
import com.example.rezeptplan.domain.model.Ingredient
import com.example.rezeptplan.domain.model.Recipe
import com.example.rezeptplan.domain.model.ShoppingCategory
import com.example.rezeptplan.domain.model.ShoppingCategoryType
import com.example.rezeptplan.domain.model.ShoppingItem
import java.text.Collator
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Fasst alle Zutaten der Einzelrezepte einer Woche (7 Tage × Frühstück, Vorspeise, Hauptgang, Dessert)
 * zu einer Einkaufsliste zusammen.
 *
 * - Gruppierung nach Name (ohne Gross-/Kleinschreibung und überflüssige Leerzeichen) und Einheit.
 * - Einheiten werden auf die Basiseinheiten `g`, `ml`, `Stück`, `EL`, `TL` normalisiert
 *   (z. B. `kg` → `g`, `dl`/`l` → `ml`, `Stk.` → `Stück`), damit gleiche Zutaten addiert werden:
 *   `200 g Spinat` + `0.15 kg Spinat` = `350 g Spinat`.
 * - `EL` und `TL` bleiben getrennt (keine Umrechnung zwischen Löffelmassen).
 * - Unbekannte Einheiten (z. B. `Bund`, `Prise`) werden unverändert übernommen und
 *   nur mit exakt derselben Einheit addiert.
 * - Ergebnis: Kategorien in der Reihenfolge von [ShoppingCategoryType] (Supermarkt-Laufweg),
 *   Artikel innerhalb einer Kategorie alphabetisch (deutsche Sortierung).
 */
class ShoppingListConsolidator {

    /** Konsolidiert die Einkaufsliste für alle Tagesmenüs einer Woche. */
    operator fun invoke(
        days: List<DayMenu>,
        checkedItemKeys: Set<String> = emptySet(),
    ): List<ShoppingCategory> = consolidate(
        recipes = days.flatMap { listOfNotNull(it.breakfast, it.starter, it.mainCourse, it.dessert) },
        checkedItemKeys = checkedItemKeys,
    )

    /**
     * Konsolidiert die Zutaten beliebiger Rezepte.
     *
     * @param checkedItemKeys bereits abgehakte Artikel (siehe [itemKey]), z. B. aus Room geladen.
     */
    fun consolidate(
        recipes: List<Recipe>,
        checkedItemKeys: Set<String> = emptySet(),
    ): List<ShoppingCategory> {
        val accumulators = LinkedHashMap<String, Accumulator>()

        recipes.asSequence()
            .flatMap { it.ingredients.asSequence() }
            .filter { it.name.isNotBlank() }
            .forEach { ingredient -> add(accumulators, ingredient) }

        val collator = Collator.getInstance(Locale.GERMAN).apply { strength = Collator.SECONDARY }

        return accumulators.values
            .map { acc ->
                acc.category() to ShoppingItem(
                    name = acc.displayName,
                    totalAmount = roundAmount(acc.totalAmount),
                    unit = acc.unit,
                    isChecked = itemKey(acc.displayName, acc.unit) in checkedItemKeys,
                )
            }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .toSortedMap(compareBy { it.ordinal })
            .map { (type, items) ->
                ShoppingCategory(
                    type = type,
                    items = items.sortedWith { a, b ->
                        collator.compare(a.name, b.name).takeIf { it != 0 }
                            ?: a.unit.compareTo(b.unit)
                    },
                )
            }
    }

    private fun add(accumulators: MutableMap<String, Accumulator>, ingredient: Ingredient) {
        val normalized = normalizeUnit(ingredient.unit)
        val displayName = cleanName(ingredient.name)
        val key = itemKey(displayName, normalized.unit)
        val amount = ingredient.amount
            .takeIf { it.isFinite() && it > 0.0 }
            ?.times(normalized.factor)
            ?: 0.0

        val acc = accumulators.getOrPut(key) {
            Accumulator(displayName = displayName, unit = normalized.unit)
        }
        acc.totalAmount += amount
        acc.categoryVotes[ingredient.category] = (acc.categoryVotes[ingredient.category] ?: 0) + 1
    }

    private class Accumulator(
        val displayName: String,
        val unit: String,
    ) {
        var totalAmount: Double = 0.0
        val categoryVotes: LinkedHashMap<ShoppingCategoryType, Int> = LinkedHashMap()

        /** Häufigste Kategorie; bei Gleichstand gewinnt die zuerst gesehene. */
        fun category(): ShoppingCategoryType =
            categoryVotes.entries.maxByOrNull { it.value }?.key ?: ShoppingCategoryType.OTHER
    }

    /** Normalisierte Einheit mit Umrechnungsfaktor zur Basiseinheit. */
    data class NormalizedUnit(val unit: String, val factor: Double)

    companion object {
        const val UNIT_GRAM = "g"
        const val UNIT_MILLILITER = "ml"
        const val UNIT_PIECE = "Stück"
        const val UNIT_TABLESPOON = "EL"
        const val UNIT_TEASPOON = "TL"

        private val UNIT_ALIASES: Map<String, NormalizedUnit> = buildMap {
            fun alias(target: String, factor: Double, vararg names: String) =
                names.forEach { put(it, NormalizedUnit(target, factor)) }

            alias(UNIT_GRAM, 1.0, "g", "gr", "gramm", "gram", "grams")
            alias(UNIT_GRAM, 1000.0, "kg", "kilogramm", "kilo")
            alias(UNIT_GRAM, 0.001, "mg")
            alias(UNIT_MILLILITER, 1.0, "ml", "milliliter")
            alias(UNIT_MILLILITER, 10.0, "cl", "zentiliter")
            alias(UNIT_MILLILITER, 100.0, "dl", "deziliter")
            alias(UNIT_MILLILITER, 1000.0, "l", "liter", "litre")
            alias(UNIT_PIECE, 1.0, "", "stück", "stueck", "stk", "st", "pcs", "pc", "piece", "pieces", "x")
            alias(UNIT_TABLESPOON, 1.0, "el", "esslöffel", "essloeffel", "tbsp")
            alias(UNIT_TEASPOON, 1.0, "tl", "teelöffel", "teeloeffel", "tsp")
        }

        private val WHITESPACE = Regex("\\s+")

        /** Stabiler Schlüssel eines Einkaufsartikels, z. B. zum Speichern des Abhak-Status in Room. */
        fun itemKey(name: String, unit: String): String =
            "${cleanName(name).lowercase(Locale.GERMAN)}|${normalizeUnit(unit).unit.lowercase(Locale.GERMAN)}"

        /** Normalisiert eine Einheit auf `g`, `ml`, `Stück`, `EL` oder `TL` (sonst unverändert, getrimmt). */
        fun normalizeUnit(rawUnit: String): NormalizedUnit {
            val trimmed = rawUnit.trim()
            val lookup = trimmed.lowercase(Locale.GERMAN).trimEnd('.')
            return UNIT_ALIASES[lookup] ?: NormalizedUnit(trimmed, 1.0)
        }

        private fun cleanName(name: String): String = name.trim().replace(WHITESPACE, " ")

        /** Rundet auf 2 Nachkommastellen, um Gleitkomma-Artefakte (0.1 + 0.2) zu vermeiden. */
        private fun roundAmount(value: Double): Double = (value * 100.0).roundToLong() / 100.0
    }
}
