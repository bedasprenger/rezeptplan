package com.example.rezeptplan.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Kompakter Verlauf früherer Wochenpläne: nur die Gerichtstitel (zeilengetrennt, ca. 1 KB pro Woche),
 * damit Gemini bei einer Neugenerierung keine Menüs wiederholt. Bleibt erhalten, auch wenn der
 * vollständige Plan samt Bildern längst gelöscht ist.
 */
@Entity(tableName = "menu_history", indices = [Index("createdAtMillis")])
data class MenuHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekId: String,
    val createdAtMillis: Long,
    /** Gerichtstitel, durch `\n` getrennt. */
    val titles: String,
)
